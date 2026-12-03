
package com.threads.backend.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.AdminDashboardStatsDTO;
import com.threads.backend.dto.AdminLoginRequestDTO;
import com.threads.backend.dto.AdminLoginResponseDTO;
import com.threads.backend.dto.AdminOrderStatusRequestDTO;
import com.threads.backend.dto.CustomerResponseDTO;
import com.threads.backend.dto.OrderResponseDTO;
import com.threads.backend.dto.PageResponseDTO;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.exception.InvalidCredentialsException;
import com.threads.backend.service.AdminDashboardService;
import com.threads.backend.service.AdminOrderQueryService;
import com.threads.backend.service.AdminService;
import com.threads.backend.service.LoginAttemptService;
import com.threads.backend.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final OrderService orderService;
    private final AdminOrderQueryService adminOrderQueryService;
    private final LoginAttemptService loginAttemptService;
    private final AdminDashboardService adminDashboardService;

    public AdminController(
            AdminService adminService,
            OrderService orderService,
            AdminOrderQueryService adminOrderQueryService,
            LoginAttemptService loginAttemptService,
            AdminDashboardService adminDashboardService) {

        this.adminService = adminService;
        this.orderService = orderService;
        this.adminOrderQueryService = adminOrderQueryService;
        this.loginAttemptService = loginAttemptService;
        this.adminDashboardService = adminDashboardService;
    }

    // Authenticates an admin and returns an admin-specific JWT response.
    @PostMapping("/login")
    public ResponseEntity<AdminLoginResponseDTO> login(
            @Valid @RequestBody AdminLoginRequestDTO request,
            HttpServletRequest httpRequest) {

        // Repeated failures from one IP for one account are temporarily blocked.
        String attemptKey = loginAttemptService.keyFor(
                "admin", httpRequest.getRemoteAddr(), request.getEmail());

        loginAttemptService.checkNotLocked(attemptKey);

        AdminLoginResponseDTO response;

        try {
            response = adminService.login(
                    request.getEmail(),
                    request.getPassword()
            );
        } catch (InvalidCredentialsException exception) {
            loginAttemptService.recordFailure(attemptKey);
            throw exception;
        }

        loginAttemptService.recordSuccess(attemptKey);

        return ResponseEntity.ok(response);
    }

    // Retrieves real revenue, order, customer and product statistics.
    @GetMapping("/dashboard/stats")
    public ResponseEntity<AdminDashboardStatsDTO> getDashboardStats() {

        return ResponseEntity.ok(
                adminDashboardService.getDashboardStats());
    }

    // Returns one page of registered customers; search matches name or email.
    @GetMapping("/customers")
    public ResponseEntity<PageResponseDTO<CustomerResponseDTO>> getCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                PageResponseDTO.from(
                        adminService.getCustomers(search, page, size)));
    }

    // Returns one page of orders (newest first) with optional filters.
    // deliveryConfirmed=true lists orders the customer has confirmed as received;
    // deliveryConfirmed=false lists orders still waiting for that confirmation.
    @GetMapping("/orders")
    public ResponseEntity<PageResponseDTO<OrderResponseDTO>> getOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) PaymentStatus paymentStatus,
            @RequestParam(required = false) Boolean deliveryConfirmed,
            @RequestParam(required = false) String search,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                PageResponseDTO.from(
                        adminOrderQueryService.searchOrders(
                                status, paymentMethod, paymentStatus,
                                deliveryConfirmed, search, fromDate, toDate, page, size)));
    }

    // Updates an order's status using the admin-provided request.
    // Moving a SHIPPED order to DELIVERED requires the customer's confirmation first.
    @PutMapping("/orders/{orderId}/status")
    public ResponseEntity<OrderResponseDTO> updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody AdminOrderStatusRequestDTO request) {

        OrderResponseDTO updatedOrder =
                orderService.updateOrderStatus(orderId, request.getStatus());

        return ResponseEntity.ok(updatedOrder);
    }
}
