
package com.threads.backend.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.threads.backend.service.EmailService;

@Component
public class OrderConfirmationEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderConfirmationEventListener.class);

    private final EmailService emailService;

    public OrderConfirmationEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    // Sends the order email only after the checkout transaction commits.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderConfirmation(OrderConfirmationEvent event) {

        String orderNumber = event.getOrder().getOrderNumber();

        try {
            emailService.sendOrderConfirmationEmail(
                    event.getCustomerEmail(),
                    event.getCustomerName(),
                    event.getOrder()
            );

            logger.info(
                    "Order confirmation email sent for order number {}",
                    orderNumber
            );

        } catch (Exception exception) {

            logger.error(
                    "Order confirmation email failed for order number {}",
                    orderNumber,
                    exception
            );
        }
    }
}
