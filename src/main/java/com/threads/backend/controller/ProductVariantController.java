
package com.threads.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.ProductVariantResponseDTO;
import com.threads.backend.dto.ProductVariantsCreateRequestDTO;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.service.ProductVariantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/variants")
public class ProductVariantController {

    private final ProductVariantService productVariantService;

    public ProductVariantController(ProductVariantService productVariantService) {
        this.productVariantService = productVariantService;
    }

    // Creates one or multiple size variants for a product.
    @PostMapping
    public ResponseEntity<List<ProductVariantResponseDTO>> createVariants(
            @Valid @RequestBody ProductVariantsCreateRequestDTO request) {

        List<ProductVariantResponseDTO> responses = productVariantService.createVariants(request)
                .stream()
                .map(ProductVariantResponseDTO::fromEntity)
                .toList();

        return ResponseEntity.status(HttpStatus.CREATED).body(responses);
    }

    // Returns all variants belonging to a product.
    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductVariantResponseDTO>> getVariantsByProductId(
            @PathVariable Long productId) {

        List<ProductVariantResponseDTO> responses = productVariantService.getVariantsByProductId(productId)
                .stream()
                .map(ProductVariantResponseDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(responses);
    }

    // Returns a variant using its ID.
    @GetMapping("/{variantId}")
    public ResponseEntity<ProductVariantResponseDTO> getVariantById(
            @PathVariable Long variantId) {

        ProductVariantEntity variant = productVariantService.getVariantById(variantId);

        return ResponseEntity.ok(ProductVariantResponseDTO.fromEntity(variant));
    }

    // Activates or deactivates a product variant.
    @PatchMapping("/{variantId}/status")
    public ResponseEntity<ProductVariantResponseDTO> updateVariantStatus(
            @PathVariable Long variantId,
            @RequestParam boolean active) {

        ProductVariantEntity variant = productVariantService.updateVariantStatus(variantId, active);

        return ResponseEntity.ok(ProductVariantResponseDTO.fromEntity(variant));
    }
}
