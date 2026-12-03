
package com.threads.backend.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.CashfreeCreateOrderResponseDTO;
import com.threads.backend.dto.CheckoutRequestDTO;
import com.threads.backend.dto.OrderResponseDTO;
import com.threads.backend.entity.CartEntity;
import com.threads.backend.entity.CartItemEntity;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderItemEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.CartRepository;
import com.threads.backend.repository.CustomerRepository;
import com.threads.backend.repository.OrderRepository;

@Service
public class OrderCheckoutTransactionService {

    // Payment expiry times are stored as IST wall-clock time, so compare them in IST too.
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final InventoryService inventoryService;
    private final OrderNumberGenerator orderNumberGenerator;

    public OrderCheckoutTransactionService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            CartRepository cartRepository,
            InventoryService inventoryService,
            OrderNumberGenerator orderNumberGenerator) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.cartRepository = cartRepository;
        this.inventoryService = inventoryService;
        this.orderNumberGenerator = orderNumberGenerator;
    }

    // Creates a pending Cashfree order and reserves its inventory.
    @Transactional
    public OrderResponseDTO createCashfreePendingOrder(
            Long customerId,
            CheckoutRequestDTO request,
            LocalDateTime paymentExpiresAt) {

        if (request.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new BadRequestException(
                    "Invalid payment method for Cashfree checkout");
        }

        if (paymentExpiresAt == null
                || !paymentExpiresAt.isAfter(LocalDateTime.now(IST))) {
            throw new BadRequestException(
                    "Invalid Cashfree payment expiry time");
        }

        CustomerEntity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"));

        CartEntity cart = cartRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new BadRequestException(
                        "Your cart is empty"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        OrderEntity order = new OrderEntity();
        order.setOrderNumber(orderNumberGenerator.generateUniqueOrderNumber());
        order.setCustomer(customer);
        order.setShippingAddress(request.getShippingAddress().trim());
        order.setContactPhone(request.getContactPhone().trim());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentMethod(PaymentMethod.CASHFREE);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setPaymentExpiresAt(paymentExpiresAt);

        BigDecimal totalAmount = BigDecimal.ZERO;

        // Sort items to maintain a consistent inventory lock order.
        List<CartItemEntity> cartItems = new ArrayList<>(cart.getItems());
        cartItems.sort(Comparator.comparing(
                item -> item.getVariant().getId()));

        for (CartItemEntity cartItem : cartItems) {
            ProductVariantEntity variant = cartItem.getVariant();

            // Reject inactive products and variants.
            if (!variant.isActive() || !variant.getProduct().isActive()) {
                throw new BadRequestException(
                        "Product variant " + variant.getSku()
                                + " is no longer available");
            }

            Integer quantity = cartItem.getQuantity();
            if (quantity == null || quantity <= 0) {
                throw new BadRequestException(
                        "Invalid quantity in cart");
            }

            // Reserve stock until Cashfree confirms payment.
            inventoryService.reserveStock(variant.getId(), quantity);

            BigDecimal unitPrice = variant.getProduct().getPrice();
            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity));

            totalAmount = totalAmount.add(subtotal);

            // Preserve product details at the time of checkout.
            OrderItemEntity orderItem = new OrderItemEntity(
                    variant,
                    variant.getProduct().getName(),
                    variant.getSize(),
                    variant.getSku(),
                    quantity,
                    unitPrice);

            order.addItem(orderItem);
        }

        order.setTotalAmount(totalAmount);

        OrderEntity savedOrder = orderRepository.save(order);

        // Clear the cart only after creating the pending order.
        cart.clearItems();

        return OrderResponseDTO.fromEntity(savedOrder);
    }

    // Saves the Cashfree order ID and payment session.
    @Transactional
    public void saveCashfreeSession(
            String orderNumber,
            CashfreeCreateOrderResponseDTO response) {

        if (response == null
                || response.cfOrderId() == null
                || response.cfOrderId().isBlank()
                || response.paymentSessionId() == null
                || response.paymentSessionId().isBlank()) {
            throw new IllegalStateException(
                    "Cashfree returned an incomplete order response");
        }

        OrderEntity order = orderRepository
                .findByOrderNumberForUpdate(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE
                || order.getStatus() != OrderStatus.PENDING
                || order.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new ConflictException(
                    "This order is no longer awaiting payment");
        }

        if (order.getPaymentExpiresAt() == null
                || !order.getPaymentExpiresAt().isAfter(LocalDateTime.now(IST))) {
            throw new ConflictException(
                    "Cashfree payment session has expired");
        }

        if (!orderNumber.equals(response.orderId())
                || response.orderAmount() == null
                || order.getTotalAmount().compareTo(
                        response.orderAmount()) != 0
                || !"INR".equals(response.orderCurrency())) {
            throw new IllegalStateException(
                    "Cashfree order details do not match the THREADS order");
        }

        if (order.getCashfreeOrderId() != null
                || order.getCashfreePaymentSessionId() != null) {
            throw new ConflictException(
                    "Cashfree session has already been saved");
        }

        order.setCashfreeOrderId(response.cfOrderId());
        order.setCashfreePaymentSessionId(response.paymentSessionId());

        orderRepository.save(order);
    }

    // Releases the reserved stock of an online order whose payment session was never
    // handed to the customer (for example Cashfree was unreachable during checkout).
    // Orders that already have a Cashfree session are left to payment verification.
    @Transactional
    public void releaseUnpaidOrder(String orderNumber) {

        OrderEntity order = orderRepository
                .findByOrderNumberForUpdate(orderNumber)
                .orElse(null);

        if (order == null
                || order.getPaymentMethod() != PaymentMethod.CASHFREE
                || order.getStatus() != OrderStatus.PENDING
                || order.getPaymentStatus() != PaymentStatus.PENDING
                || order.getCashfreeOrderId() != null) {
            return;
        }

        List<OrderItemEntity> orderItems =
                new ArrayList<>(order.getItems());

        orderItems.sort(Comparator.comparing(
                item -> item.getVariant().getId()));

        for (OrderItemEntity item : orderItems) {
            inventoryService.releaseReservedStock(
                    item.getVariant().getId(),
                    item.getQuantity());
        }

        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.PAYMENT_EXPIRED);

        orderRepository.save(order);
    }
}