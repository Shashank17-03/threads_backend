package com.threads.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.OrderResponseDTO;
import com.threads.backend.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Get an individual order belonging to the logged-in customer.
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponseDTO> getCustomerOrderById(
            @PathVariable Long orderId,
            @AuthenticationPrincipal Jwt jwt) {

        Long customerId = Long.valueOf(jwt.getSubject());

        OrderResponseDTO order =
                orderService.getCustomerOrderById(orderId, customerId);

        return ResponseEntity.ok(order);
    }

    // Get orders belonging to the logged-in customer.
    @GetMapping
    public ResponseEntity<List<OrderResponseDTO>> getMyOrders(
            @AuthenticationPrincipal Jwt jwt) {

        Long customerId = Long.valueOf(jwt.getSubject());

        List<OrderResponseDTO> orders =
                orderService.getMyOrders(customerId);

        return ResponseEntity.ok(orders);
    }

    // Confirm that a shipped order belonging to the logged-in customer was received.
    @PatchMapping("/{orderId}/confirm-delivery")
    public ResponseEntity<OrderResponseDTO> confirmDelivery(
            @PathVariable Long orderId,
            @AuthenticationPrincipal Jwt jwt) {

        Long customerId = Long.valueOf(jwt.getSubject());

        OrderResponseDTO response =
                orderService.confirmDelivery(orderId, customerId);

        return ResponseEntity.ok(response);
    }

    // Cancel an order belonging to the logged-in customer.
    @PatchMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponseDTO> cancelMyOrder(
            @PathVariable Long orderId,
            @AuthenticationPrincipal Jwt jwt) {

        Long customerId = Long.valueOf(jwt.getSubject());

        OrderResponseDTO response =
                orderService.cancelMyOrder(orderId, customerId);

        return ResponseEntity.ok(response);
    }
}
