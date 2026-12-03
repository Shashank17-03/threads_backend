package com.threads.backend.job;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.repository.OrderRepository;
import com.threads.backend.service.OrderCheckoutTransactionService;
import com.threads.backend.service.OrderService;

// Frees the stock held by online orders that were never paid.
// Without this job, a customer who closes the payment page would keep the stock reserved forever.
@Component
public class PendingPaymentExpiryJob {

    private static final Logger logger =
            LoggerFactory.getLogger(PendingPaymentExpiryJob.class);

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    // Gives Cashfree a moment to mark its own order as expired before we ask.
    private static final long GRACE_MINUTES = 1;

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final OrderCheckoutTransactionService checkoutTransactionService;

    public PendingPaymentExpiryJob(
            OrderRepository orderRepository,
            OrderService orderService,
            OrderCheckoutTransactionService checkoutTransactionService) {

        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.checkoutTransactionService = checkoutTransactionService;
    }

    @Scheduled(
            fixedDelayString = "${threads.payments.expiry-check-ms:60000}",
            initialDelayString = "${threads.payments.expiry-initial-delay-ms:30000}")
    public void expireUnpaidOrders() {

        List<OrderEntity> overdueOrders = orderRepository
                .findTop50ByPaymentMethodAndStatusAndPaymentStatusAndPaymentExpiresAtBeforeOrderByPaymentExpiresAtAsc(
                        PaymentMethod.CASHFREE,
                        OrderStatus.PENDING,
                        PaymentStatus.PENDING,
                        LocalDateTime.now(IST).minusMinutes(GRACE_MINUTES));

        for (OrderEntity order : overdueOrders) {

            String orderNumber = order.getOrderNumber();

            try {
                if (order.getCashfreeOrderId() == null) {
                    // No Cashfree order was ever created, so nobody can have paid.
                    checkoutTransactionService.releaseUnpaidOrder(orderNumber);
                } else {
                    // Cashfree decides: paid orders are confirmed, expired ones are released.
                    orderService.reconcileCashfreeOrder(orderNumber);
                }

            } catch (RuntimeException exception) {
                logger.warn(
                        "Could not settle overdue order {}: {}",
                        orderNumber,
                        exception.getMessage());
            }
        }
    }
}
