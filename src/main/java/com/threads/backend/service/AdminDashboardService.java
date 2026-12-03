
package com.threads.backend.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.AdminDashboardStatsDTO;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.repository.CustomerRepository;
import com.threads.backend.repository.OrderRepository;
import com.threads.backend.repository.ProductRepository;

@Service
public class AdminDashboardService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    public AdminDashboardService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
    }

    // Collects real-time statistics for the admin dashboard.
    @Transactional(readOnly = true)
    public AdminDashboardStatsDTO getDashboardStats() {

        // Revenue includes paid orders only and excludes cancelled orders.
        BigDecimal totalRevenue = orderRepository.calculateTotalRevenue(
                PaymentStatus.PAID,
                OrderStatus.CANCELLED);

        // Counts all orders, including pending and cancelled orders.
        long totalOrders = orderRepository.count();

        // Counts registered customers.
        long totalCustomers = customerRepository.count();

        // Counts products stored in the product table.
        long totalProducts = productRepository.count();

        return new AdminDashboardStatsDTO(
                totalRevenue,
                totalOrders,
                totalCustomers,
                totalProducts);
    }
}
