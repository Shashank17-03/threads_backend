
package com.threads.backend.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.CashfreePaymentResponseDTO;
import com.threads.backend.dto.OrderResponseDTO;
import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderItemEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentAttemptEntity;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.event.OrderConfirmationEvent;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.OrderRepository;
import com.threads.backend.repository.PaymentAttemptRepository;

@Service
public class PaymentVerificationTransactionService {

    private final OrderRepository orderRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final InventoryService inventoryService;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentVerificationTransactionService(
            OrderRepository orderRepository,
            PaymentAttemptRepository paymentAttemptRepository,
            InventoryService inventoryService,
            ApplicationEventPublisher eventPublisher) {

        this.orderRepository = orderRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.inventoryService = inventoryService;
        this.eventPublisher = eventPublisher;
    }

    // Retrieves an order owned by the customer before payment verification.
    @Transactional(readOnly = true)
    public OrderResponseDTO getCustomerOrderForVerification(
            String orderNumber,
            Long customerId) {

        OrderEntity order = orderRepository
                .findByOrderNumberAndCustomerId(orderNumber, customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new ConflictException(
                    "This order does not use Cashfree payment");
        }

        if (order.getCashfreeOrderId() == null
                || order.getCashfreeOrderId().isBlank()) {
            throw new ConflictException(
                    "Cashfree order session has not been saved");
        }

        return OrderResponseDTO.fromEntity(order);
    }

    // Looks up the owner of an order so background jobs can reuse the customer verification flow.
    @Transactional(readOnly = true)
    public Long getCustomerIdByOrderNumber(String orderNumber) {

        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"))
                .getCustomer()
                .getId();
    }

    // Confirms a captured Cashfree payment and finalizes the order.
    @Transactional
    public OrderResponseDTO confirmSuccessfulPayment(
            String orderNumber,
            CashfreePaymentResponseDTO payment) {

        if (payment == null
                || payment.cfPaymentId() == null
                || !Boolean.TRUE.equals(payment.captured())
                || !"SUCCESS".equalsIgnoreCase(payment.paymentStatus())
                || !orderNumber.equals(payment.orderId())) {

            throw new ConflictException(
                    "Cashfree payment details are invalid");
        }

        OrderEntity order = orderRepository
                .findByOrderNumberForUpdate(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new ConflictException(
                    "This order does not use Cashfree payment");
        }

        // Verify that the Cashfree order reference was saved locally.
        if (order.getCashfreeOrderId() == null
                || order.getCashfreeOrderId().isBlank()) {
            throw new ConflictException(
                    "Cashfree order reference is missing");
        }

        // Cashfree payment order_id must match the THREADS order number.
        if (!orderNumber.equals(payment.orderId())) {
            throw new ConflictException(
                    "Cashfree merchant order ID does not match");
        }

        if (payment.paymentAmount() == null
                || order.getTotalAmount().compareTo(
                        payment.paymentAmount()) != 0
                || !"INR".equalsIgnoreCase(payment.paymentCurrency())) {

            throw new ConflictException(
                    "Cashfree payment amount or currency does not match");
        }

        String paymentId = String.valueOf(payment.cfPaymentId());

        PaymentAttemptEntity attempt = paymentAttemptRepository
                .findByCfPaymentId(paymentId)
                .orElseThrow(() -> new ConflictException(
                        "Cashfree payment attempt has not been recorded"));

        if (!attempt.getOrder().getId().equals(order.getId())) {
            throw new ConflictException(
                    "Cashfree payment belongs to another order");
        }

        // An already-paid order must never be fulfilled twice.
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return OrderResponseDTO.fromEntity(order);
        }

        // Preserve successful payments arriving after expiry or cancellation.
        if (order.getStatus() != OrderStatus.PENDING
                || order.getPaymentStatus() != PaymentStatus.PENDING) {

            attempt.setReconciliationRequired(true);
            paymentAttemptRepository.save(attempt);

            return OrderResponseDTO.fromEntity(order);
        }

        // Validate the actual Cashfree payment timestamp.
        LocalDateTime cashfreePaymentTime;

        try {
            if (payment.paymentTime() == null
                    || payment.paymentTime().isBlank()) {
                throw new DateTimeParseException(
                        "Cashfree payment time is missing",
                        "",
                        0);
            }

            cashfreePaymentTime = OffsetDateTime
                    .parse(payment.paymentTime())
                    .atZoneSameInstant(ZoneId.of("Asia/Kolkata"))
                    .toLocalDateTime();

        } catch (DateTimeParseException exception) {

            attempt.setReconciliationRequired(true);
            paymentAttemptRepository.save(attempt);

            return OrderResponseDTO.fromEntity(order);
        }

        // Compare payment time with the original order expiry, not today's time.
        if (order.getPaymentExpiresAt() == null
                || cashfreePaymentTime.isAfter(
                        order.getPaymentExpiresAt())) {

            attempt.setReconciliationRequired(true);
            paymentAttemptRepository.save(attempt);

            return OrderResponseDTO.fromEntity(order);
        }

        // Store the verified Cashfree payment timestamp.
        attempt.setPaymentTime(cashfreePaymentTime);

        List<OrderItemEntity> orderItems =
                new ArrayList<>(order.getItems());

        orderItems.sort(Comparator.comparing(
                item -> item.getVariant().getId()));

        // Convert reserved stock into confirmed sales.
        for (OrderItemEntity item : orderItems) {

            inventoryService.confirmReservedStock(
                    item.getVariant().getId(),
                    item.getQuantity());
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.CONFIRMED);

        // Mark the accepted payment as reconciled in the same transaction.
        attempt.setReconciliationRequired(false);
        paymentAttemptRepository.save(attempt);

        OrderEntity confirmedOrder = orderRepository.save(order);

        // Send confirmation email only after transaction commit.
        eventPublisher.publishEvent(
                new OrderConfirmationEvent(
                        order.getCustomer().getEmail(),
                        order.getCustomer().getName(),
                        OrderResponseDTO.fromEntity(confirmedOrder)));

        return OrderResponseDTO.fromEntity(confirmedOrder);
    }

    // Expires a Cashfree order only after its remote payment state is verified.
    @Transactional
    public OrderResponseDTO expireCashfreeOrder(
            String orderNumber,
            boolean cashfreeOrderExpired,
            boolean noSuccessfulOrPendingPayments) {

        OrderEntity order = orderRepository
                .findByOrderNumberForUpdate(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new ConflictException(
                    "This order does not use Cashfree payment");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return OrderResponseDTO.fromEntity(order);
        }

        if (order.getStatus() == OrderStatus.PAYMENT_EXPIRED) {
            return OrderResponseDTO.fromEntity(order);
        }

        if (order.getStatus() != OrderStatus.PENDING
                || order.getPaymentStatus() != PaymentStatus.PENDING) {

            throw new ConflictException(
                    "This order is no longer awaiting payment");
        }

        if (order.getPaymentExpiresAt() == null
                || order.getPaymentExpiresAt().isAfter(
                        LocalDateTime.now(ZoneId.of("Asia/Kolkata")))) {

            throw new ConflictException(
                    "The local payment expiry time has not passed");
        }

        if (!cashfreeOrderExpired || !noSuccessfulOrPendingPayments) {
            throw new ConflictException(
                    "Cashfree payment is not yet safe to expire");
        }

        List<OrderItemEntity> orderItems =
                new ArrayList<>(order.getItems());

        orderItems.sort(Comparator.comparing(
                item -> item.getVariant().getId()));

        // Release reserved stock after Cashfree confirms expiry.
        for (OrderItemEntity item : orderItems) {

            inventoryService.releaseReservedStock(
                    item.getVariant().getId(),
                    item.getQuantity());
        }

        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.PAYMENT_EXPIRED);

        return OrderResponseDTO.fromEntity(
                orderRepository.save(order));
    }
}
