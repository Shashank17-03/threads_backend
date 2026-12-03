
package com.threads.backend.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.threads.backend.service.EmailService;

@Component
public class OrderDeliveredEventListener {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderDeliveredEventListener.class);

    private final EmailService emailService;

    public OrderDeliveredEventListener(EmailService emailService) {
        this.emailService = emailService;
    }

    // Sends the delivery email only after the status update commits.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderDelivered(OrderDeliveredEvent event) {

        String orderNumber = event.getOrder().getOrderNumber();

        try {
            emailService.sendOrderDeliveredEmail(
                    event.getCustomerEmail(),
                    event.getCustomerName(),
                    event.getOrder(),
                    event.getDeliveredAt()
            );

            logger.info(
                    "Order delivered email sent for order number {}",
                    orderNumber
            );

        } catch (Exception exception) {
            logger.error(
                    "Order delivered email failed for order number {}",
                    orderNumber,
                    exception
            );
        }
    }
}
