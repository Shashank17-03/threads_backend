package com.threads.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.CustomerLoginRequestDTO;
import com.threads.backend.dto.CustomerLoginResponseDTO;
import com.threads.backend.dto.CustomerProfileUpdateRequestDTO;
import com.threads.backend.dto.CustomerRequestDTO;
import com.threads.backend.dto.CustomerResponseDTO;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.exception.InvalidCredentialsException;
import com.threads.backend.service.CustomerService;
import com.threads.backend.service.LoginAttemptService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final LoginAttemptService loginAttemptService;

    public CustomerController(
            CustomerService customerService,
            LoginAttemptService loginAttemptService) {

        this.customerService = customerService;
        this.loginAttemptService = loginAttemptService;
    }

    // Registers a new customer and returns the created customer details.
    @PostMapping("/register")
    public ResponseEntity<CustomerResponseDTO> register(
            @Valid @RequestBody CustomerRequestDTO request) {

        CustomerEntity customer = customerService.registerCustomer(
                request.getName(),
                request.getEmail(),
                request.getPassword()
        );

        CustomerResponseDTO response = new CustomerResponseDTO(
                customer.getId(),
                customer.getName(),
                customer.getEmail()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Authenticates a customer and returns a customer-specific JWT response.
    @PostMapping("/login")
    public ResponseEntity<CustomerLoginResponseDTO> login(
            @Valid @RequestBody CustomerLoginRequestDTO request,
            HttpServletRequest httpRequest) {

        // Repeated failures from one IP for one account are temporarily blocked.
        String attemptKey = loginAttemptService.keyFor(
                "customer", httpRequest.getRemoteAddr(), request.getEmail());

        loginAttemptService.checkNotLocked(attemptKey);

        CustomerLoginResponseDTO response;

        try {
            response = customerService.loginCustomer(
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

    // Returns the profile of the currently authenticated customer.
    @GetMapping("/me")
    public ResponseEntity<CustomerResponseDTO> getMyProfile(
            @AuthenticationPrincipal Jwt jwt) {

        Long customerId = Long.valueOf(jwt.getSubject());

        CustomerResponseDTO profile =
                customerService.getCustomerProfile(customerId);

        return ResponseEntity.ok(profile);
    }

    // Updates the profile of the currently authenticated customer.
    @PutMapping("/me")
    public ResponseEntity<CustomerResponseDTO> updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CustomerProfileUpdateRequestDTO request) {

        Long customerId = Long.valueOf(jwt.getSubject());

        CustomerResponseDTO updatedProfile =
                customerService.updateCustomerProfile(customerId, request);

        return ResponseEntity.ok(updatedProfile);
    }
}
