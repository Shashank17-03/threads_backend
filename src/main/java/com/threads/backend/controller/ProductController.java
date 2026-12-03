
package com.threads.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.PageResponseDTO;
import com.threads.backend.dto.ProductResponseDTO;
import com.threads.backend.dto.ProductVariantPublicResponseDTO;
import com.threads.backend.service.ProductService;
import com.threads.backend.service.ProductVariantService;

// Public, read-only storefront endpoints.
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductVariantService productVariantService;

    public ProductController(
            ProductService productService,
            ProductVariantService productVariantService) {

        this.productService = productService;
        this.productVariantService = productVariantService;
    }

    // List active products with optional search, category filter, sorting and pagination.

@GetMapping
public ResponseEntity<PageResponseDTO<ProductResponseDTO>> getProducts(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size,
        @RequestParam(defaultValue = "FEATURED") String sortOption) {

    PageResponseDTO<ProductResponseDTO> response =
            PageResponseDTO.from(
                    productService.getProducts(
                            name, category, page, size, sortOption)
                            .map(ProductResponseDTO::fromEntity));

    return ResponseEntity.ok(response);
}

    // List the categories that currently have active products.
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        return ResponseEntity.ok(productService.getCategories());
    }

    // Get one active product by ID.
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> getProductById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ProductResponseDTO.fromEntity(
                        productService.getActiveProductById(id)));
    }

    // Get the available sizes (and whether each is in stock) for a product.
    @GetMapping("/{id}/variants")
    public ResponseEntity<List<ProductVariantPublicResponseDTO>> getProductVariants(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productVariantService.getPublicVariantsByProductId(id));
    }
}
