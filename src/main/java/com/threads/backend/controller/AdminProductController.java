
package com.threads.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.threads.backend.dto.AdminProductResponseDTO;
import com.threads.backend.dto.PageResponseDTO;
import com.threads.backend.dto.ProductCreateRequestDTO;
import com.threads.backend.dto.ProductManagementRequestDTO;
import com.threads.backend.dto.ProductManagementResponseDTO;
import com.threads.backend.dto.ProductResponseDTO;
import com.threads.backend.entity.ProductEntity;
import com.threads.backend.service.ProductManagementService;
import com.threads.backend.service.ProductService;

import jakarta.validation.Valid;

// Admin-only product management endpoints.
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;
    private final ProductManagementService productManagementService;

    public AdminProductController(
            ProductService productService,
            ProductManagementService productManagementService) {

        this.productService = productService;
        this.productManagementService = productManagementService;
    }


    // ========================================
    // PRODUCT CREATION AND IMAGE MANAGEMENT
    // ========================================

    // Create a complete product: details, image, sizes, SKUs and starting stock.
    // Multipart request: JSON part "product" and an optional file part "image".
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductManagementResponseDTO> createCompleteProduct(
            @Valid @RequestPart("product") ProductManagementRequestDTO request,
            @RequestPart(value = "image", required = false) MultipartFile image) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productManagementService.createProduct(request, image));
    }

    // Replace the image of an existing product with a new upload.
    @PutMapping(
            value = "/{id}/image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ProductResponseDTO> replaceProductImage(
            @PathVariable Long id,
            @RequestPart("image") MultipartFile image) {

        return ResponseEntity.ok(
                productManagementService.replaceImage(id, image)
        );
    }


    // ========================================
    // ADMIN PANEL — PRODUCT LISTING AND SEARCH
    // ========================================

    // List and search all products, including inactive ones.
    @GetMapping
    public ResponseEntity<PageResponseDTO<ProductResponseDTO>> getAllProducts(
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PageResponseDTO<ProductResponseDTO> response =
                PageResponseDTO.from(
                        productService.getAllProductsForAdmin(
                                name,
                                page,
                                size
                        ).map(ProductResponseDTO::fromEntity)
                );

        return ResponseEntity.ok(response);
    }


    // ========================================
    // ADMIN PANEL — PRODUCT DETAILS
    // ========================================

    // Get product details along with all variants.
    @GetMapping("/{id}")
    public ResponseEntity<AdminProductResponseDTO> getAdminProductById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productService.getAdminProductById(id)
        );
    }


    // ========================================
    // PRODUCT UPDATES AND STATUS MANAGEMENT
    // ========================================

    // Update a product.
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductCreateRequestDTO request) {

        ProductEntity updatedProduct =
                productService.updateProduct(id, request.toEntity());

        return ResponseEntity.ok(
                ProductResponseDTO.fromEntity(updatedProduct)
        );
    }

    // Activate or deactivate a product.
    @PatchMapping("/{id}/status")
    public ResponseEntity<ProductResponseDTO> updateProductStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {

        ProductEntity product =
                productService.updateProductStatus(id, active);

        return ResponseEntity.ok(
                ProductResponseDTO.fromEntity(product)
        );
    }

    // Delete a product (soft delete: it is hidden from customers, not erased).
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }

}
