
package com.threads.backend.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.AdminLoginResponseDTO;
import com.threads.backend.dto.CustomerResponseDTO;
import com.threads.backend.entity.AdminEntity;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.exception.InvalidCredentialsException;
import com.threads.backend.repository.AdminRepository;
import com.threads.backend.repository.CustomerRepository;

@Service
public class AdminService {

    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long expirationSeconds;
    // Used for unknown emails to reduce timing-based account enumeration.
    private final String dummyPasswordHash;

    public AdminService(
            AdminRepository adminRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${threads.jwt.expiration-seconds:1800}")
            long expirationSeconds) {

        this.adminRepository = adminRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.expirationSeconds = expirationSeconds;
        this.dummyPasswordHash = passwordEncoder.encode("threads-timing-placeholder");
    }

    // Creates the initial admin account only when the email does not already exist.
    @Transactional
    public boolean createAdminIfNotExists(
            String name, String email, String password) {

        if (adminRepository.existsByEmail(email)) {
            return false;
        }

        String hashedPassword = passwordEncoder.encode(password);
        AdminEntity admin = new AdminEntity(name, email, hashedPassword);

        adminRepository.save(admin);

        return true;
    }

    // Validates admin credentials and generates an admin-specific JWT.
    public AdminLoginResponseDTO login(String email, String password) {

        Optional<AdminEntity> found = adminRepository
                .findByEmail(email.trim().toLowerCase(Locale.ROOT));

        if (found.isEmpty()) {
            passwordEncoder.matches(password, dummyPasswordHash);

            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        AdminEntity admin = found.get();

        if (!passwordEncoder.matches(
                password, admin.getPasswordHash())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        String token = jwtService.generateToken(
                admin.getId(),
                admin.getEmail(),
                "ROLE_ADMIN"
        );

        return new AdminLoginResponseDTO(
                admin.getId(),
                admin.getName(),
                admin.getEmail(),
                token,
                expirationSeconds
        );
    }

    // Retrieves one page of customers, newest first, optionally filtered by name or email.
    @Transactional(readOnly = true)
    public Page<CustomerResponseDTO> getCustomers(
            String search, int page, int size) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));

        Page<CustomerEntity> customers;

        if (search == null || search.isBlank()) {
            customers = customerRepository.findAll(pageable);
        } else {
            String term = search.trim();

            customers = customerRepository
                    .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                            term, term, pageable);
        }

        return customers.map(customer -> new CustomerResponseDTO(
                customer.getId(),
                customer.getName(),
                customer.getEmail()));
    }
}
