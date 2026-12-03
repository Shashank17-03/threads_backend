package com.threads.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.PageResponseDTO;
import com.threads.backend.dto.PaymentReconciliationResponseDTO;
import com.threads.backend.dto.ResolvePaymentRequestDTO;
import com.threads.backend.service.PaymentReconciliationService;

import jakarta.validation.Valid;

// Admin-only view and workflow for payments that need a manual decision.
@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {

    private final PaymentReconciliationService reconciliationService;

    public AdminPaymentController(
            PaymentReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    // Money was captured by Cashfree but the order could not be confirmed.
    @GetMapping("/reconciliation")
    public ResponseEntity<PageResponseDTO<PaymentReconciliationResponseDTO>> getPaymentsNeedingReview(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(PageResponseDTO.from(
                reconciliationService.getPaymentsNeedingReview(page, size)));
    }

    // Marks a reviewed payment as handled, recording who decided and why.
    @PatchMapping("/reconciliation/{attemptId}/resolve")
    public ResponseEntity<PaymentReconciliationResponseDTO> resolvePayment(
            @PathVariable Long attemptId,
            @Valid @RequestBody ResolvePaymentRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                reconciliationService.resolvePayment(
                        attemptId,
                        authentication.getName(),
                        request.note()));
    }
}
