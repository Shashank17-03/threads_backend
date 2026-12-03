
package com.threads.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.FitProfileResponseDTO;
import com.threads.backend.dto.FitRequestDTO;
import com.threads.backend.dto.FitResponseDTO;
import com.threads.backend.service.FitService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/fit")
public class FitController {

    private final FitService fitService;

    public FitController(FitService fitService) {
        this.fitService = fitService;
    }

    // Calculate estimated sizes and save customer measurements
    @PostMapping("/calculate")
    public ResponseEntity<FitResponseDTO> calculateFit(
            Authentication authentication,
            @Valid @RequestBody FitRequestDTO request) {

        Long customerId = getCustomerId(authentication);
        FitResponseDTO response = fitService.calculateFit(customerId, request);

        return ResponseEntity.ok(response);
    }

    // Retrieve the logged-in customer's saved FMF profile
    @GetMapping("/profile")
    public ResponseEntity<FitProfileResponseDTO> getMyFitProfile(
            Authentication authentication) {

        Long customerId = getCustomerId(authentication);
        FitProfileResponseDTO response = fitService.getMyFitProfile(customerId);

        return ResponseEntity.ok(response);
    }

    // Delete the logged-in customer's saved FMF profile
    @DeleteMapping("/profile")
    public ResponseEntity<Void> deleteMyFitProfile(
            Authentication authentication) {

        Long customerId = getCustomerId(authentication);
        fitService.deleteMyFitProfile(customerId);

        return ResponseEntity.noContent().build();
    }

    // The JWT subject is the customer ID.
    private Long getCustomerId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
