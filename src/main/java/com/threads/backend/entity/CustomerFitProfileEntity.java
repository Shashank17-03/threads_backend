
package com.threads.backend.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "customer_fit_profiles")
public class CustomerFitProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Customer is required")
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "customer_id",
        nullable = false,
        unique = true
    )
    private CustomerEntity customer;

    @NotNull(message = "Height is required")
    @DecimalMin(value = "50.0")
    @DecimalMax(value = "250.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal height;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "10.0")
    @DecimalMax(value = "300.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @NotNull(message = "Chest measurement is required")
    @DecimalMin(value = "40.0")
    @DecimalMax(value = "200.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal chest;

    @NotNull(message = "Waist measurement is required")
    @DecimalMin(value = "40.0")
    @DecimalMax(value = "200.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal waist;

    @NotNull(message = "Shoulder measurement is required")
    @DecimalMin(value = "25.0")
    @DecimalMax(value = "80.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal shoulder;

    @NotNull(message = "Inseam measurement is required")
    @DecimalMin(value = "30.0")
    @DecimalMax(value = "120.0")
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal inseam;

    @NotNull(message = "Fit preference is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "fit_preference", nullable = false, length = 20)
    private FitPreference fitPreference;

    public CustomerFitProfileEntity() {
    }

    public Long getId() {
        return id;
    }

    public CustomerEntity getCustomer() {
        return customer;
    }

    public void setCustomer(CustomerEntity customer) {
        this.customer = customer;
    }

    public BigDecimal getHeight() {
        return height;
    }

    public void setHeight(BigDecimal height) {
        this.height = height;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getChest() {
        return chest;
    }

    public void setChest(BigDecimal chest) {
        this.chest = chest;
    }

    public BigDecimal getWaist() {
        return waist;
    }

    public void setWaist(BigDecimal waist) {
        this.waist = waist;
    }

    public BigDecimal getShoulder() {
        return shoulder;
    }

    public void setShoulder(BigDecimal shoulder) {
        this.shoulder = shoulder;
    }

    public BigDecimal getInseam() {
        return inseam;
    }

    public void setInseam(BigDecimal inseam) {
        this.inseam = inseam;
    }

    public FitPreference getFitPreference() {
        return fitPreference;
    }

    public void setFitPreference(FitPreference fitPreference) {
        this.fitPreference = fitPreference;
    }
}
