package com.threads.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.InventoryRequestDTO;
import com.threads.backend.dto.InventoryResponseDTO;
import com.threads.backend.dto.StockUpdateRequestDTO;
import com.threads.backend.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // Initialize inventory for a product variant.
    @PostMapping
    public ResponseEntity<InventoryResponseDTO> initializeInventory(
            @Valid @RequestBody InventoryRequestDTO request) {

        InventoryResponseDTO response =
                inventoryService.initializeInventory(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all inventory records.
    @GetMapping
    public ResponseEntity<List<InventoryResponseDTO>> getAllInventory() {

        List<InventoryResponseDTO> inventory =
                inventoryService.getAllInventory();

        return ResponseEntity.ok(inventory);
    }

    // Get inventory by variant ID.
    @GetMapping("/variant/{variantId}")
    public ResponseEntity<InventoryResponseDTO> getInventoryByVariantId(
            @PathVariable Long variantId) {

        InventoryResponseDTO response =
                inventoryService.getInventoryByVariantId(variantId);

        return ResponseEntity.ok(response);
    }

    // Add available stock to a particular variant.
    @PutMapping("/variant/{variantId}")
    public ResponseEntity<InventoryResponseDTO> updateStock(
            @PathVariable Long variantId,
            @Valid @RequestBody StockUpdateRequestDTO request) {

        InventoryResponseDTO response =
                inventoryService.updateStock(variantId, request);

        return ResponseEntity.ok(response);
    }

    // Get low-stock variants.
    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryResponseDTO>> getLowStockProducts() {

        List<InventoryResponseDTO> inventory =
                inventoryService.getLowStockProducts();

        return ResponseEntity.ok(inventory);
    }
}
