
package com.threads.backend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.threads.backend.dto.ProductVariantCreateRequestDTO;
import com.threads.backend.dto.ProductVariantPublicResponseDTO;
import com.threads.backend.dto.ProductVariantsCreateRequestDTO;
import com.threads.backend.entity.ProductEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.InventoryRepository;
import com.threads.backend.repository.ProductRepository;
import com.threads.backend.repository.ProductVariantRepository;

@Service
public class ProductVariantService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;

    public ProductVariantService(
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
    }

    // Creates multiple size variants for one product in a single transaction.
    @Transactional
    public List<ProductVariantEntity> createVariants(ProductVariantsCreateRequestDTO request) {
        ProductEntity product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with ID: " + request.getProductId()));

        Set<String> requestedSizes = new HashSet<>();
        Set<String> requestedSkus = new HashSet<>();
        List<ProductVariantEntity> variants = new ArrayList<>();

        for (ProductVariantCreateRequestDTO item : request.getVariants()) {
            String size = ProductSizeSupport.normalize(item.getSize());
            String sku = item.getSku().trim().toUpperCase(Locale.ROOT);

            if (!requestedSizes.add(size)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate size in request: " + size);
            }

            if (!requestedSkus.add(sku)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate SKU in request: " + sku);
            }

            if (productVariantRepository.existsByProductIdAndSize(product.getId(), size)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This size already exists for the selected product: " + size);
            }

            if (productVariantRepository.existsBySku(sku)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "SKU already exists: " + sku);
            }

            variants.add(new ProductVariantEntity(product, size, sku));
        }

        return productVariantRepository.saveAll(variants);
    }

    // Returns all variants belonging to a product, including product details.
    @Transactional(readOnly = true)
    public List<ProductVariantEntity> getVariantsByProductId(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with ID: " + productId);
        }

        return productVariantRepository.findByProductIdWithProduct(productId);
    }

    // Returns a variant by ID, including its associated product.
    @Transactional(readOnly = true)
    public ProductVariantEntity getVariantById(Long variantId) {
        return productVariantRepository.findByIdWithProduct(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found with ID: " + variantId));
    }

    // Activates or deactivates a product variant.
    @Transactional
    public ProductVariantEntity updateVariantStatus(Long variantId, boolean active) {
        ProductVariantEntity variant = getVariantById(variantId);
        variant.setActive(active);
        return productVariantRepository.save(variant);
    }

    // Customer storefront: active sizes of an active product with stock availability.
    @Transactional(readOnly = true)
    public List<ProductVariantPublicResponseDTO> getPublicVariantsByProductId(Long productId) {

        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with ID: " + productId));

        if (!product.isActive()) {
            throw new ResourceNotFoundException(
                    "Product not found with ID: " + productId);
        }

        List<ProductVariantEntity> activeVariants =
                productVariantRepository.findByProductIdWithProduct(productId)
                        .stream()
                        .filter(ProductVariantEntity::isActive)
                        .sorted(Comparator.comparing(
                                ProductVariantEntity::getSize,
                                ProductSizeSupport.DISPLAY_ORDER))
                        .toList();

        if (activeVariants.isEmpty()) {
            return List.of();
        }

        // One query for all sizes instead of one query per size.
        Map<Long, Boolean> inStockByVariantId = new HashMap<>();

        inventoryRepository
                .findByVariantIdIn(activeVariants.stream()
                        .map(ProductVariantEntity::getId)
                        .toList())
                .forEach(inventory -> inStockByVariantId.put(
                        inventory.getVariant().getId(),
                        inventory.getAvailableQuantity() > 0));

        return activeVariants.stream()
                .map(variant -> new ProductVariantPublicResponseDTO(
                        variant,
                        inStockByVariantId.getOrDefault(variant.getId(), false)))
                .toList();
    }
}
