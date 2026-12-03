
package com.threads.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.CheckoutRequestDTO;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final OrderService orderService;

    public CheckoutController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Processes checkout according to the selected payment method.
    @PostMapping
    public ResponseEntity<?> checkout(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CheckoutRequestDTO request) {

        Long customerId = Long.valueOf(jwt.getSubject());

        if (request.getPaymentMethod() == null) {
            throw new BadRequestException("Payment method is required");
        }

        if (request.getPaymentMethod() == PaymentMethod.COD) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(orderService.checkout(customerId, request));
        }

        if (request.getPaymentMethod() == PaymentMethod.CASHFREE) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(orderService.initiateCashfreeCheckout(
                            customerId, request));
        }

        throw new BadRequestException("Unsupported payment method");
    }

    // Returns the open payment session of an unpaid Cashfree order, so the customer can retry payment.
    @GetMapping("/{orderNumber}/payment-session")
    public ResponseEntity<?> getPaymentSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderNumber) {

        Long customerId = Long.valueOf(jwt.getSubject());

        return ResponseEntity.ok(
                orderService.getPaymentSession(orderNumber, customerId));
    }

    // Verifies a Cashfree payment for the logged-in customer.
    @PostMapping("/{orderNumber}/verify")
    public ResponseEntity<?> verifyPayment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderNumber) {

        Long customerId = Long.valueOf(jwt.getSubject());

        return ResponseEntity.ok(
                orderService.verifyCashfreePayment(
                        orderNumber, customerId));
    }
}
