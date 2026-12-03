package com.threads.backend.service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.threads.backend.repository.OrderRepository;

@Component
public class OrderNumberGenerator {

    private static final String PREFIX = "THR";
    private static final String CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int SUFFIX_LENGTH = 6;
    private static final ZoneId TIME_ZONE = ZoneId.of("Asia/Kolkata");

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;

    public OrderNumberGenerator(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // Generates a unique-looking customer-facing order number.
    public String generateOrderNumber() {
        String date = LocalDate.now(TIME_ZONE)
                .format(DateTimeFormatter.BASIC_ISO_DATE);

        StringBuilder suffix = new StringBuilder(SUFFIX_LENGTH);

        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            int index = RANDOM.nextInt(CHARACTERS.length());
            suffix.append(CHARACTERS.charAt(index));
        }

        return PREFIX + "-" + date + "-" + suffix;
    }

    // Generates an order number that no existing order is using.
    public String generateUniqueOrderNumber() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String orderNumber = generateOrderNumber();
            if (!orderRepository.existsByOrderNumber(orderNumber)) {
                return orderNumber;
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique order number");
    }
}