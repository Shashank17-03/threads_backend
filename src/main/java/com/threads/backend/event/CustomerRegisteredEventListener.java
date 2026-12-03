package com.threads.backend.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.threads.backend.service.EmailService;

@Component
public class CustomerRegisteredEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerRegisteredEventListener.class);

    private final EmailService emailService;

    public CustomerRegisteredEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    // Sends the welcome email in the background, only after registration is committed.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCustomerRegistered(CustomerRegisteredEvent event) {

        try {
            emailService.sendWelcomeEmail(
                    event.getCustomerEmail(),
                    event.getCustomerName()
            );
        } catch (Exception exception) {
            logger.error("Welcome email could not be sent", exception);
        }
    }
}
