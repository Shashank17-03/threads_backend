
package com.threads.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.threads.backend.service.AdminService;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminInitializer.class);

    private final AdminService adminService;

    @Value("${threads.admin.name:}")
    private String adminName;

    @Value("${threads.admin.email:}")
    private String adminEmail;

    @Value("${threads.admin.password:}")
    private String adminPassword;

    public AdminInitializer(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public void run(String... args) {

        if (adminName.isBlank()
                || adminEmail.isBlank()
                || adminPassword.isBlank()) {

            logger.warn("Admin credentials are not configured. "
                    + "Initial admin creation skipped.");

            return;
        }

        boolean created = adminService.createAdminIfNotExists(
                adminName.trim(),
                adminEmail.trim().toLowerCase(),
                adminPassword
        );

        if (created) {
            logger.info("==================================");
            logger.info("THREADS ADMIN ACCOUNT CREATED");
            logger.info("Admin Name: {}", adminName);
            logger.info("Admin Email: {}", adminEmail);
            logger.info("==================================");
        } else {
            logger.info("THREADS ADMIN ACCOUNT ALREADY EXISTS");
            logger.info("Admin Email: {}", adminEmail);
        }
    }
}
