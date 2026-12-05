
package com.threads.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.PaymentStatus;

public interface OrderRepository extends JpaRepository<OrderEntity, Long>, JpaSpecificationExecutor<OrderEntity> {

    // Retrieves an order only if it belongs to the specified customer.
    Optional<OrderEntity> findByOrderNumberAndCustomerId(String orderNumber, Long customerId);

    // Retrieves all orders belonging to a customer, newest first.
    List<OrderEntity> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    // Admin order search: loads customer details in the same query to avoid N+1 queries.
    @Override
    @EntityGraph(attributePaths = "customer")
    Page<OrderEntity> findAll(Specification<OrderEntity> spec, Pageable pageable);

    // Retrieves an order only if it belongs to the specified customer.
    Optional<OrderEntity> findByIdAndCustomerId(Long orderId, Long customerId);

    // Checks whether a customer-facing order number already exists.
    boolean existsByOrderNumber(String orderNumber);

    // Retrieves an order using its customer-facing order number.
    Optional<OrderEntity> findByOrderNumber(String orderNumber);

    // Locks an order during cancellation or status updates.
    @Query(
        value = """
            SELECT *
            FROM orders
            WHERE id = :orderId
            FOR UPDATE
            """,
        nativeQuery = true
    )
    Optional<OrderEntity> findByIdForUpdate(@Param("orderId") Long orderId);

    // Retrieves expired unpaid online orders in batches of 50, oldest first.
    List<OrderEntity> findTop50ByPaymentMethodAndStatusAndPaymentStatusAndPaymentExpiresAtBeforeOrderByPaymentExpiresAtAsc(
            PaymentMethod paymentMethod,
            OrderStatus status,
            PaymentStatus paymentStatus,
            LocalDateTime expiredBefore);

    // Locks an order using its customer-facing order number.
    @Query(
        value = """
            SELECT *
            FROM orders
            WHERE order_number = :orderNumber
            FOR UPDATE
            """,
        nativeQuery = true
    )
    Optional<OrderEntity> findByOrderNumberForUpdate(
            @Param("orderNumber") String orderNumber
    );

    // Calculates revenue from paid orders, excluding cancelled orders.
    // COALESCE returns zero when no qualifying orders exist.
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM OrderEntity o
            WHERE o.paymentStatus = :paymentStatus
            AND o.status <> :cancelledStatus
            """)
    BigDecimal calculateTotalRevenue(
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("cancelledStatus") OrderStatus cancelledStatus);
}
