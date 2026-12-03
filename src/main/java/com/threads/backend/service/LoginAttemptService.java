package com.threads.backend.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.threads.backend.exception.TooManyRequestsException;

// Slows down password guessing: after too many failed logins for the same
// account from the same IP address, further attempts are rejected for a while.
// State is kept in memory, so it resets on restart and is per server instance.
// For several instances behind a load balancer, move this to Redis or the database.
@Service
public class LoginAttemptService {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxFailures;
    private final Duration lockDuration;
    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${threads.security.login-max-failures:5}") int maxFailures,
            @Value("${threads.security.login-lock-minutes:15}") long lockMinutes) {

        this.maxFailures = maxFailures;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    // Failure counter for one key, plus the moment the window started.
    private static final class Attempt {
        int failures;
        Instant windowStart;
    }

    // Builds the tracking key, e.g. "customer|203.0.113.7|user@example.com".
    public String keyFor(String scope, String ipAddress, String email) {

        String normalizedEmail = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        return scope + "|" + ipAddress + "|" + normalizedEmail;
    }

    // Throws when this key is currently locked out.
    public void checkNotLocked(String key) {

        Attempt attempt = attempts.get(key);

        if (attempt == null) {
            return;
        }

        synchronized (attempt) {
            Instant now = Instant.now();
            Instant unlockAt = attempt.windowStart.plus(lockDuration);

            if (!now.isBefore(unlockAt)) {
                attempts.remove(key, attempt);
                return;
            }

            if (attempt.failures >= maxFailures) {
                long retryAfter = Math.max(
                        1, Duration.between(now, unlockAt).toSeconds());

                throw new TooManyRequestsException(
                        "Too many failed login attempts. Please try again later.",
                        retryAfter);
            }
        }
    }

    // Counts one failed login.
    public void recordFailure(String key) {

        if (attempts.size() > CLEANUP_THRESHOLD) {
            removeExpired();
        }

        Instant now = Instant.now();

        Attempt attempt = attempts.computeIfAbsent(key, k -> {
            Attempt created = new Attempt();
            created.windowStart = now;
            return created;
        });

        synchronized (attempt) {
            if (!now.isBefore(attempt.windowStart.plus(lockDuration))) {
                attempt.failures = 0;
                attempt.windowStart = now;
            }

            attempt.failures++;
        }
    }

    // A successful login clears the failure counter.
    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private void removeExpired() {
        Instant now = Instant.now();

        attempts.entrySet().removeIf(entry ->
                !now.isBefore(entry.getValue().windowStart.plus(lockDuration)));
    }
}
