
package com.threads.backend.dto;

import java.math.BigDecimal;

public class AdminDashboardStatsDTO {

    private BigDecimal totalRevenue;
    private long totalOrders;
    private long totalCustomers;
    private long totalProducts;

    public AdminDashboardStatsDTO(
            BigDecimal totalRevenue,
            long totalOrders,
            long totalCustomers,
            long totalProducts) {
        this.totalRevenue = totalRevenue;
        this.totalOrders = totalOrders;
        this.totalCustomers = totalCustomers;
        this.totalProducts = totalProducts;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public long getTotalProducts() {
        return totalProducts;
    }
}
