
package com.threads.backend.dto;

import java.math.BigDecimal;

import com.threads.backend.entity.FitPreference;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public class FitRequestDTO {

    @NotNull(message = "Height is required")
    @DecimalMin(value = "50.0", message = "Height must be at least 50 cm")
    @DecimalMax(value = "250.0", message = "Height cannot exceed 250 cm")
    private BigDecimal height;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "10.0", message = "Weight must be at least 10 kg")
    @DecimalMax(value = "300.0", message = "Weight cannot exceed 300 kg")
    private BigDecimal weight;

    @NotNull(message = "Chest measurement is required")
    @DecimalMin(value = "40.0", message = "Chest must be at least 40 cm")
    @DecimalMax(value = "200.0", message = "Chest cannot exceed 200 cm")
    private BigDecimal chest;

    @NotNull(message = "Waist measurement is required")
    @DecimalMin(value = "40.0", message = "Waist must be at least 40 cm")
    @DecimalMax(value = "200.0", message = "Waist cannot exceed 200 cm")
    private BigDecimal waist;

    @NotNull(message = "Shoulder measurement is required")
    @DecimalMin(value = "25.0", message = "Shoulder must be at least 25 cm")
    @DecimalMax(value = "80.0", message = "Shoulder cannot exceed 80 cm")
    private BigDecimal shoulder;

    @NotNull(message = "Inseam measurement is required")
    @DecimalMin(value = "30.0", message = "Inseam must be at least 30 cm")
    @DecimalMax(value = "120.0", message = "Inseam cannot exceed 120 cm")
    private BigDecimal inseam;

    @NotNull(message = "Fit preference is required")
    private FitPreference fitPreference;

    public FitRequestDTO() {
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
