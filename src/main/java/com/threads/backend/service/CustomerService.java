package com.threads.backend.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.CustomerLoginResponseDTO;
import com.threads.backend.dto.CustomerProfileUpdateRequestDTO;
import com.threads.backend.dto.CustomerResponseDTO;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.event.CustomerRegisteredEvent;
import com.threads.backend.exception.DuplicateEmailException;
import com.threads.backend.exception.InvalidCredentialsException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.CustomerRepository;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher eventPublisher;
    private final long expirationSeconds;
    // Compared against when the email is unknown, so response time does not reveal valid emails.
    private final String dummyPasswordHash;

    public CustomerService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            ApplicationEventPublisher eventPublisher,
            @Value("${threads.jwt.expiration-seconds:1800}")
            long expirationSeconds) {

        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.eventPublisher = eventPublisher;
        this.expirationSeconds = expirationSeconds;
        this.dummyPasswordHash = passwordEncoder.encode("threads-timing-placeholder");
    }

    // Emails are stored and compared in one normalized form.
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Registers a customer after checking email uniqueness and encoding the password.
    @Transactional
    public CustomerEntity registerCustomer(
            String name, String email, String password) {

        String normalizedEmail = normalizeEmail(email);

        if (customerRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(
                    "An account with this email already exists");
        }

        String hashedPassword = passwordEncoder.encode(password);

        CustomerEntity customer = new CustomerEntity(
                name.trim(), normalizedEmail, hashedPassword);

        CustomerEntity savedCustomer =
                customerRepository.save(customer);

        // The welcome email is sent in the background after the transaction commits,
        // so email problems can never block or roll back registration.
        eventPublisher.publishEvent(
                new CustomerRegisteredEvent(
                        savedCustomer.getEmail(),
                        savedCustomer.getName()
                )
        );

        return savedCustomer;
    }

    // Validates customer credentials and generates a customer-specific JWT.
    @Transactional(readOnly = true)
    public CustomerLoginResponseDTO loginCustomer(
            String email, String password) {

        Optional<CustomerEntity> found = customerRepository
                .findByEmail(normalizeEmail(email));

        if (found.isEmpty()) {
            passwordEncoder.matches(password, dummyPasswordHash);

            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        CustomerEntity customer = found.get();

        boolean passwordMatches = passwordEncoder.matches(
                password, customer.getPasswordHash());

        if (!passwordMatches) {
            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        String token = jwtService.generateToken(
                customer.getId(),
                customer.getEmail(),
                "ROLE_CUSTOMER"
        );

        return new CustomerLoginResponseDTO(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                token,
                expirationSeconds
        );
    }

    // Retrieves the profile of a customer using their ID.
    @Transactional(readOnly = true)
    public CustomerResponseDTO getCustomerProfile(Long customerId) {

        CustomerEntity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"));

        return new CustomerResponseDTO(
                customer.getId(),
                customer.getName(),
                customer.getEmail()
        );
    }

    // Updates the authenticated customer's name and email after checking uniqueness.
    @Transactional
    public CustomerResponseDTO updateCustomerProfile(
            Long customerId,
            CustomerProfileUpdateRequestDTO request) {

        CustomerEntity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found"));

        String normalizedEmail = normalizeEmail(request.getEmail());

        customerRepository.findByEmail(normalizedEmail)
                .ifPresent(existingCustomer -> {
                    if (!existingCustomer.getId().equals(customer.getId())) {
                        throw new DuplicateEmailException(
                                "This email is already registered");
                    }
                });

        customer.setName(request.getName().trim());
        customer.setEmail(normalizedEmail);

        CustomerEntity updatedCustomer =
                customerRepository.save(customer);

        return new CustomerResponseDTO(
                updatedCustomer.getId(),
                updatedCustomer.getName(),
                updatedCustomer.getEmail()
        );
    }
}
