package com.threads.backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.OrderResponseDTO;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.repository.OrderRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

// Read-only admin order listing: pagination plus optional filters.
// Kept apart from OrderService, which owns checkout and order state changes.
@Service
public class AdminOrderQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final OrderRepository orderRepository;

    public AdminOrderQueryService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // Returns one page of orders, newest first, matching every filter that is provided.
    @Transactional(readOnly = true)
    public Page<OrderResponseDTO> searchOrders(
            OrderStatus status,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            Boolean deliveryConfirmed,
            String search,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException(
                    "fromDate must not be after toDate");
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id")));

        String term = search == null || search.isBlank()
                ? null
                : search.trim().toLowerCase(Locale.ROOT);

        Specification<OrderEntity> specification = (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (paymentMethod != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            }

            if (paymentStatus != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus));
            }

            // true = customer already confirmed receipt, false = still waiting.
            if (deliveryConfirmed != null) {
                predicates.add(deliveryConfirmed
                        ? cb.isNotNull(root.get("deliveryConfirmedAt"))
                        : cb.isNull(root.get("deliveryConfirmedAt")));
            }

            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("createdAt"), fromDate.atStartOfDay()));
            }

            if (toDate != null) {
                // Inclusive end date: everything before the start of the next day.
                predicates.add(cb.lessThan(
                        root.get("createdAt"), toDate.plusDays(1).atStartOfDay()));
            }

            if (term != null) {
                Join<OrderEntity, CustomerEntity> customer = root.join("customer");
                String pattern = "%" + escapeLike(term) + "%";

                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderNumber")), pattern, '\\'),
                        cb.like(cb.lower(customer.get("email")), pattern, '\\'),
                        cb.like(cb.lower(customer.get("name")), pattern, '\\')));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return orderRepository
                .findAll(specification, pageable)
                .map(OrderResponseDTO::fromEntity);
    }

    // Makes %, _ and \ in user input match literally instead of acting as wildcards.
    private String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
