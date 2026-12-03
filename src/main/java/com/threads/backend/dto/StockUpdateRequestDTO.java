package com.threads.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class StockUpdateRequestDTO {

    @NotNull(message = "Quantity to add is required")
    @Positive(message = "Quantity to add must be greater than zero")
    private Integer quantityToAdd;

    public StockUpdateRequestDTO() {
    }

    public Integer getQuantityToAdd() {
        return quantityToAdd;
    }

    public void setQuantityToAdd(Integer quantityToAdd) {
        this.quantityToAdd = quantityToAdd;
    }
}
