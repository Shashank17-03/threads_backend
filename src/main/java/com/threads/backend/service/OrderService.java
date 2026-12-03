
package com.threads.backend.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.config.CashfreeProperties;
import com.threads.backend.dto.CashfreeCheckoutResponseDTO;
import com.threads.backend.dto.CashfreeCreateOrderRequestDTO;
import com.threads.backend.dto.CashfreeCreateOrderResponseDTO;
import com.threads.backend.dto.CashfreeOrderStatusResponseDTO;
import com.threads.backend.dto.CashfreePaymentResponseDTO;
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
import com.threads.backend.event.OrderConfirmationEvent;
import com.threads.backend.event.OrderDeliveredEvent;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.CartRepository;
import com.threads.backend.repository.CustomerRepository;
import com.threads.backend.repository.OrderRepository;

@Service
public class OrderService {

	private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

	private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

	private final OrderRepository orderRepository;
	private final CustomerRepository customerRepository;
	private final CartRepository cartRepository;
	private final InventoryService inventoryService;
	private final ApplicationEventPublisher eventPublisher;
	private final OrderNumberGenerator orderNumberGenerator;
	private final OrderCheckoutTransactionService checkoutTransactionService;
	private final PaymentVerificationTransactionService paymentVerificationService;
	private final PaymentAttemptTransactionService paymentAttemptTransactionService;
	private final CashfreeService cashfreeService;
	private final CashfreeProperties cashfreeProperties;
	private final String frontendUrl;

	public OrderService(OrderRepository orderRepository, CustomerRepository customerRepository,
			CartRepository cartRepository, InventoryService inventoryService, ApplicationEventPublisher eventPublisher,
			OrderNumberGenerator orderNumberGenerator, OrderCheckoutTransactionService checkoutTransactionService,
			PaymentVerificationTransactionService paymentVerificationService,
			PaymentAttemptTransactionService paymentAttemptTransactionService, CashfreeService cashfreeService,
			CashfreeProperties cashfreeProperties, @Value("${threads.frontend.url}") String frontendUrl) {
		this.orderRepository = orderRepository;
		this.customerRepository = customerRepository;
		this.cartRepository = cartRepository;
		this.inventoryService = inventoryService;
		this.eventPublisher = eventPublisher;
		this.orderNumberGenerator = orderNumberGenerator;
		this.checkoutTransactionService = checkoutTransactionService;
		this.paymentVerificationService = paymentVerificationService;
		this.paymentAttemptTransactionService = paymentAttemptTransactionService;
		this.cashfreeService = cashfreeService;
		this.cashfreeProperties = cashfreeProperties;
		this.frontendUrl = frontendUrl;
	}

	// Converts the customer's cart into a COD order.
	@Transactional
	public OrderResponseDTO checkout(Long customerId, CheckoutRequestDTO request) {

		if (request.getPaymentMethod() == null) {
			throw new BadRequestException("Payment method is required");
		}

		if (request.getPaymentMethod() != PaymentMethod.COD) {
			throw new BadRequestException("Use the Cashfree checkout endpoint for online payments");
		}

		CustomerEntity customer = customerRepository.findById(customerId)
				.orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

		CartEntity cart = cartRepository.findByCustomerIdForUpdate(customerId)
				.orElseThrow(() -> new BadRequestException("Your cart is empty"));

		if (cart.getItems() == null || cart.getItems().isEmpty()) {
			throw new BadRequestException("Your cart is empty");
		}

		OrderEntity order = new OrderEntity();
		order.setOrderNumber(orderNumberGenerator.generateUniqueOrderNumber());
		order.setCustomer(customer);
		order.setShippingAddress(request.getShippingAddress().trim());
		order.setContactPhone(request.getContactPhone().trim());
		order.setStatus(OrderStatus.PENDING);
		order.setPaymentMethod(PaymentMethod.COD);
		order.setPaymentStatus(PaymentStatus.PENDING);

		BigDecimal totalAmount = BigDecimal.ZERO;

		// Sort items to maintain a consistent inventory lock order.
		List<CartItemEntity> cartItems = new ArrayList<>(cart.getItems());
		cartItems.sort(Comparator.comparing(item -> item.getVariant().getId()));

		for (CartItemEntity cartItem : cartItems) {
			ProductVariantEntity variant = cartItem.getVariant();

			if (!variant.isActive() || !variant.getProduct().isActive()) {
				throw new BadRequestException("Product variant " + variant.getSku() + " is no longer available");
			}

			Integer quantity = cartItem.getQuantity();

			if (quantity == null || quantity <= 0) {
				throw new BadRequestException("Invalid quantity in cart");
			}

			inventoryService.deductStock(variant.getId(), quantity);

			BigDecimal unitPrice = variant.getProduct().getPrice();
			BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

			totalAmount = totalAmount.add(subtotal);

			OrderItemEntity orderItem = new OrderItemEntity(variant, variant.getProduct().getName(), variant.getSize(),
					variant.getSku(), quantity, unitPrice);

			order.addItem(orderItem);
		}

		order.setTotalAmount(totalAmount);

		OrderEntity savedOrder = orderRepository.save(order);
		OrderResponseDTO orderResponse = OrderResponseDTO.fromEntity(savedOrder);

		cart.clearItems();

		eventPublisher.publishEvent(new OrderConfirmationEvent(customer.getEmail(), customer.getName(), orderResponse));

		return orderResponse;
	}

	// Creates a Cashfree order and returns its checkout session.
	public CashfreeCheckoutResponseDTO initiateCashfreeCheckout(Long customerId, CheckoutRequestDTO request) {

		if (request.getPaymentMethod() != PaymentMethod.CASHFREE) {
			throw new BadRequestException("Cashfree payment method is required");
		}

		// Generate one expiry timestamp for both THREADS and Cashfree.
		OffsetDateTime expiryTime = OffsetDateTime.now(IST).plusMinutes(30).truncatedTo(ChronoUnit.SECONDS);

		LocalDateTime paymentExpiresAt = expiryTime.toLocalDateTime();

		OrderResponseDTO order = checkoutTransactionService.createCashfreePendingOrder(customerId, request,
				paymentExpiresAt);

		CashfreeCreateOrderRequestDTO cashfreeRequest = new CashfreeCreateOrderRequestDTO(order.getOrderNumber(),
				order.getTotalAmount(), "INR",
				new CashfreeCreateOrderRequestDTO.CustomerDetails(String.valueOf(customerId), order.getCustomerName(),
						order.getCustomerEmail(), request.getContactPhone().trim()),
				new CashfreeCreateOrderRequestDTO.OrderMeta(frontendUrl + "/payment/return?order_id={order_id}",
						cashfreeProperties.getWebhookUrl()),
				expiryTime.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));

		try {
			CashfreeCreateOrderResponseDTO cashfreeResponse = cashfreeService.createOrder(cashfreeRequest);

			checkoutTransactionService.saveCashfreeSession(order.getOrderNumber(), cashfreeResponse);

			return new CashfreeCheckoutResponseDTO(order.getOrderNumber(), cashfreeResponse.paymentSessionId(),
					order.getTotalAmount(), "INR");

		} catch (RuntimeException exception) {
			// The customer never received a payment session, so give the stock back now.
			releaseAfterFailedCheckout(order.getOrderNumber());
			throw exception;
		}
	}

	// Best-effort cleanup when Cashfree order creation fails during checkout.
	private void releaseAfterFailedCheckout(String orderNumber) {
		try {
			checkoutTransactionService.releaseUnpaidOrder(orderNumber);
		} catch (RuntimeException releaseFailure) {
			logger.error("Unable to release stock for unpaid order {}", orderNumber, releaseFailure);
		}
	}

	// Returns the open payment session so a customer can resume an unpaid online
	// order.
	@Transactional(readOnly = true)
	public CashfreeCheckoutResponseDTO getPaymentSession(String orderNumber, Long customerId) {

		OrderEntity order = orderRepository.findByOrderNumberAndCustomerId(orderNumber, customerId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));

		if (order.getPaymentMethod() != PaymentMethod.CASHFREE || order.getStatus() != OrderStatus.PENDING
				|| order.getPaymentStatus() != PaymentStatus.PENDING || order.getCashfreePaymentSessionId() == null) {
			throw new ConflictException("This order is not awaiting payment");
		}

		if (order.getPaymentExpiresAt() == null || !order.getPaymentExpiresAt().isAfter(LocalDateTime.now(IST))) {
			throw new ConflictException("The payment window for this order has closed");
		}

		return new CashfreeCheckoutResponseDTO(order.getOrderNumber(), order.getCashfreePaymentSessionId(),
				order.getTotalAmount(), "INR");
	}

	// Re-checks an unpaid online order with Cashfree; used by the expiry job.
	public OrderResponseDTO reconcileCashfreeOrder(String orderNumber) {

		Long customerId = paymentVerificationService.getCustomerIdByOrderNumber(orderNumber);

		return verifyCashfreePayment(orderNumber, customerId);
	}

	// Verifies Cashfree payments and records every payment attempt.
	public OrderResponseDTO verifyCashfreePayment(String orderNumber, Long customerId) {

		OrderResponseDTO order = paymentVerificationService.getCustomerOrderForVerification(orderNumber, customerId);

		// Retrieve the latest order status directly from Cashfree.
		CashfreeOrderStatusResponseDTO cashfreeOrder = cashfreeService.getOrder(orderNumber);

		if (!orderNumber.equals(cashfreeOrder.orderId()) || cashfreeOrder.orderAmount() == null
				|| order.getTotalAmount().compareTo(cashfreeOrder.orderAmount()) != 0
				|| !"INR".equalsIgnoreCase(cashfreeOrder.orderCurrency())) {
			throw new ConflictException("Cashfree order details do not match the THREADS order");
		}

		// Retrieve every payment attempt before deciding the order state.
		List<CashfreePaymentResponseDTO> payments = cashfreeService.getPaymentsForOrder(orderNumber);

		// Persist every valid payment attempt independently.
		for (CashfreePaymentResponseDTO payment : payments) {
			if (payment.cfPaymentId() == null || payment.paymentStatus() == null || payment.paymentStatus().isBlank()
					|| !orderNumber.equals(payment.orderId())) {
				continue;
			}

			LocalDateTime paymentTime = parsePaymentTime(payment.paymentTime());

			paymentAttemptTransactionService.recordPaymentAttempt(orderNumber, String.valueOf(payment.cfPaymentId()),
					payment.paymentStatus(), payment.paymentAmount(), payment.paymentCurrency(),
					payment.paymentMessage(), payment.captured(), paymentTime);
		}

		List<CashfreePaymentResponseDTO> successfulPayments = payments.stream()
				.filter(payment -> "SUCCESS".equalsIgnoreCase(payment.paymentStatus())
						&& Boolean.TRUE.equals(payment.captured()) && orderNumber.equals(payment.orderId()))
				.toList();

		if (successfulPayments.size() > 1) {
			throw new ConflictException(
					"Multiple successful payments detected. " + "Payment reconciliation is required");
		}

		if (successfulPayments.size() == 1) {
			return paymentVerificationService.confirmSuccessfulPayment(orderNumber, successfulPayments.get(0));
		}

		// Never expire an order while any payment attempt is unresolved.
		boolean noUnresolvedPayments = hasNoUnresolvedPaymentAttempts(payments);

		if (PaymentStatus.PAID.name().equals(order.getPaymentStatus())
				|| OrderStatus.PAYMENT_EXPIRED.name().equals(order.getStatus())) {
			return order;
		}

		if ("EXPIRED".equalsIgnoreCase(cashfreeOrder.orderStatus()) && noUnresolvedPayments) {
			return paymentVerificationService.expireCashfreeOrder(orderNumber, true, true);
		}

		return order;
	}

	// Converts Cashfree's payment timestamp into Indian local time.
	private LocalDateTime parsePaymentTime(String paymentTime) {

		if (paymentTime == null || paymentTime.isBlank()) {
			return null;
		}

		try {
			return OffsetDateTime.parse(paymentTime)
					.atZoneSameInstant(IST)
					.toLocalDateTime();

		} catch (DateTimeParseException exception) {
			logger.warn("Cashfree returned an invalid payment timestamp: {}", paymentTime);
			return null;
		}
	}

	// Allows expiry only when every returned payment attempt is terminal.
	private boolean hasNoUnresolvedPaymentAttempts(List<CashfreePaymentResponseDTO> payments) {

		return payments.stream().allMatch(payment -> {
			if (payment.paymentStatus() == null) {
				return false;
			}

			return switch (payment.paymentStatus().toUpperCase()) {
			case "FAILED", "USER_DROPPED", "CANCELLED", "NOT_ATTEMPTED" -> true;
			default -> false;
			};
		});
	}

	// Retrieves a single order belonging to the logged-in customer.
	@Transactional(readOnly = true)
	public OrderResponseDTO getCustomerOrderById(Long orderId, Long customerId) {

		OrderEntity order = orderRepository.findByIdAndCustomerId(orderId, customerId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));

		return OrderResponseDTO.fromEntity(order);
	}


    // Updates order status after validating the status transition.
    @Transactional
    public OrderResponseDTO updateOrderStatus(Long orderId, OrderStatus newStatus) {

        if (newStatus == null) {
            throw new BadRequestException("New order status is required");
        }

        OrderEntity order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderStatus currentStatus = order.getStatus();

        if (order.getPaymentMethod() == PaymentMethod.CASHFREE
                && newStatus == OrderStatus.CONFIRMED
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ConflictException(
                    "Cashfree orders can only be confirmed after payment verification");
        }

        if (order.getPaymentMethod() == PaymentMethod.CASHFREE
                && newStatus == OrderStatus.CANCELLED) {
            throw new ConflictException(
                    "Cashfree order cancellation requires payment reconciliation");
        }

        boolean validTransition = switch (currentStatus) {
        case PENDING -> newStatus == OrderStatus.CONFIRMED
                || newStatus == OrderStatus.CANCELLED;
        case CONFIRMED -> newStatus == OrderStatus.SHIPPED
                || newStatus == OrderStatus.CANCELLED;
        case SHIPPED -> newStatus == OrderStatus.DELIVERED;
        case DELIVERED, CANCELLED, PAYMENT_EXPIRED -> false;
        };

        if (!validTransition) {
            throw new ConflictException(
                    "Invalid order status transition from "
                            + currentStatus + " to " + newStatus);
        }

        // Customer receipt confirmation is required before delivery completion.
        if (newStatus == OrderStatus.DELIVERED
                && order.getDeliveryConfirmedAt() == null) {
            throw new ConflictException(
                    "The customer must confirm receipt before this order "
                            + "can be marked as delivered");
        }

        if (newStatus == OrderStatus.CANCELLED) {
            restoreOrderInventory(order);
        }

        if (newStatus == OrderStatus.DELIVERED
                && order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        order.setStatus(newStatus);

        OrderEntity updatedOrder = orderRepository.save(order);
        OrderResponseDTO response = OrderResponseDTO.fromEntity(updatedOrder);

        // Publish delivery email only for the actual SHIPPED to DELIVERED transition.
        if (currentStatus == OrderStatus.SHIPPED
                && newStatus == OrderStatus.DELIVERED) {

            eventPublisher.publishEvent(
                    new OrderDeliveredEvent(
                            order.getCustomer().getEmail(),
                            order.getCustomer().getName(),
                            response,
                            LocalDateTime.now(IST)
                    )
            );
        }

        return response;
    }


	// Lets the logged-in customer confirm that a shipped order has arrived.
	// The order stays SHIPPED; only the admin can then move it to DELIVERED.
	@Transactional
	public OrderResponseDTO confirmDelivery(Long orderId, Long customerId) {

		OrderEntity order = orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));

		// Hide other customers' orders behind the same "not found" response.
		if (!order.getCustomer().getId().equals(customerId)) {
			throw new ResourceNotFoundException("Order not found");
		}

		// Repeated clicks or retries are harmless: return the stored result.
		if (order.getDeliveryConfirmedAt() != null) {
			return OrderResponseDTO.fromEntity(order);
		}

		if (order.getStatus() != OrderStatus.SHIPPED) {
			throw new ConflictException("Delivery can only be confirmed for shipped orders");
		}

		order.setDeliveryConfirmedAt(LocalDateTime.now());

		OrderEntity confirmedOrder = orderRepository.save(order);

		return OrderResponseDTO.fromEntity(confirmedOrder);
	}

	// Cancels an order belonging to the logged-in customer.
	@Transactional
	public OrderResponseDTO cancelMyOrder(Long orderId, Long customerId) {

		OrderEntity order = orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found"));

		if (!order.getCustomer().getId().equals(customerId)) {
			throw new ResourceNotFoundException("Order not found");
		}

		if (order.getPaymentMethod() == PaymentMethod.CASHFREE) {
			throw new ConflictException("Cashfree order cancellation requires payment reconciliation");
		}

		OrderStatus currentStatus = order.getStatus();

		if (currentStatus != OrderStatus.PENDING && currentStatus != OrderStatus.CONFIRMED) {
			throw new ConflictException("This order cannot be cancelled");
		}

		restoreOrderInventory(order);

		order.setStatus(OrderStatus.CANCELLED);

		OrderEntity cancelledOrder = orderRepository.save(order);

		return OrderResponseDTO.fromEntity(cancelledOrder);
	}

	// Restores inventory when a COD order is cancelled.
	private void restoreOrderInventory(OrderEntity order) {
		List<OrderItemEntity> orderItems = new ArrayList<>(order.getItems());

		orderItems.sort(Comparator.comparing(item -> item.getVariant().getId()));

		for (OrderItemEntity item : orderItems) {
			inventoryService.restoreStock(item.getVariant().getId(), item.getQuantity());
		}
	}

	// Retrieves all orders for the logged-in customer.
	@Transactional(readOnly = true)
	public List<OrderResponseDTO> getMyOrders(Long customerId) {
		return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
				.map(OrderResponseDTO::fromEntity).toList();
	}
}
