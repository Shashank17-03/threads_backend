
package com.threads.backend.dto;

import java.math.BigDecimal;

public class FitProfileResponseDTO {

    private BigDecimal height;
    private BigDecimal weight;
    private BigDecimal chest;
    private BigDecimal waist;
    private BigDecimal shoulder;
    private BigDecimal inseam;
    private String fitPreference;

    public FitProfileResponseDTO() {}

    public FitProfileResponseDTO(
            BigDecimal height,
            BigDecimal weight,
            BigDecimal chest,
            BigDecimal waist,
            BigDecimal shoulder,
            BigDecimal inseam,
            String fitPreference) {
        this.height = height;
        this.weight = weight;
        this.chest = chest;
        this.waist = waist;
        this.shoulder = shoulder;
        this.inseam = inseam;
        this.fitPreference = fitPreference;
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

    public String getFitPreference() {
        return fitPreference;
    }

    public void setFitPreference(String fitPreference) {
        this.fitPreference = fitPreference;
    }
}
