
package com.threads.backend.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ResendEmailClient {

    private final RestClient restClient;
    private final String senderEmail;

    public ResendEmailClient(
            @Value("${RESEND_API_KEY:}") String apiKey,
            @Value("${threads.email.from:onboarding@resend.dev}") String senderEmail) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "RESEND_API_KEY is not configured");
        }

        this.senderEmail = senderEmail;

        // Create RestClient directly instead of injecting a Builder bean.
        this.restClient = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + apiKey)
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    // Sends HTML and plain-text emails through the Resend HTTPS API.
    public void send(
            String to,
            String subject,
            String plainText,
            String html) {

        Map<String, Object> request = Map.of(
                "from", "THREADS <" + senderEmail + ">",
                "to", List.of(to),
                "subject", subject,
                "text", plainText,
                "html", html
        );

        restClient.post()
                .uri("/emails")
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }
}
