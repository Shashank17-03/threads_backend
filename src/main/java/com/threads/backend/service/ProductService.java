
package com.threads.backend.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.JpaSort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.AdminProductResponseDTO;
import com.threads.backend.dto.ProductVariantResponseDTO;
import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.InventoryRepository;
import com.threads.backend.repository.ProductRepository;
import com.threads.backend.repository.ProductVariantRepository;

@Service
public class ProductService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;

    public ProductService(
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository) {

        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
    }


    // ========================================
    // STOREFRONT — SORTING AND PAGINATION
    // ========================================

    // Builds sorting rules for the customer storefront.
    private Sort buildSort(String sortOption) {

        String option = sortOption == null
                ? "FEATURED"
                : sortOption.trim().toUpperCase(Locale.ROOT);

        return switch (option) {

            // Featured: Shirts, Trousers, T-Shirts, Sweatshirts.
            // Newest products appear first within each category.
            case "FEATURED" -> JpaSort.unsafe(
                    Sort.Direction.ASC,
                    "case " +
                    "when lower(category) in ('shirt', 'shirts') then 0 " +
                    "when lower(category) in ('trouser', 'trousers') then 1 " +
                    "when lower(category) in ('t-shirt', 't-shirts', 't shirt', 't shirts') then 2 " +
                    "when lower(category) in ('sweatshirt', 'sweatshirts') then 3 " +
                    "else 4 end"
            ).and(Sort.by(Sort.Direction.DESC, "id"));

            // Newest: newest products across all categories.
            case "NEWEST" ->
                    Sort.by(Sort.Direction.DESC, "id");

            // Lowest price first.
            case "PRICE_LOW" ->
                    Sort.by(Sort.Direction.ASC, "price")
                            .and(Sort.by(Sort.Direction.DESC, "id"));

            // Highest price first.
            case "PRICE_HIGH" ->
                    Sort.by(Sort.Direction.DESC, "price")
                            .and(Sort.by(Sort.Direction.DESC, "id"));

            default ->
                    Sort.by(Sort.Direction.DESC, "id");
        };
    }

    // Builds a safe page request with the selected sorting order.
    private Pageable buildPageable(int page, int size, String sortOption) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        return PageRequest.of(
                safePage,
                safeSize,
                buildSort(sortOption)
        );
    }

    // Treats blank filter values as "not provided".
    private String clean(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }


    // ========================================
    // PRODUCT CREATION
    // ========================================

    // Add a product.
    @Transactional
    public ProductEntity addDetails(ProductEntity product) {

        product.setActive(true);

        return productRepository.save(product);
    }


    // ========================================
    // CUSTOMER STOREFRONT — PRODUCT LISTING
    // ========================================

    // Maintains compatibility with existing callers using default sorting.
    @Transactional(readOnly = true)
    public Page<ProductEntity> getProducts(
            String name,
            String category,
            int page,
            int size) {

        return getProducts(name, category, page, size, "FEATURED");
    }

    // Customer storefront: active products with optional filters and sorting.
    @Transactional(readOnly = true)
    public Page<ProductEntity> getProducts(
            String name,
            String category,
            int page,
            int size,
            String sortOption) {

        Pageable pageable = buildPageable(page, size, sortOption);

        String cleanName = clean(name);
        String cleanCategory = clean(category);

        if (cleanName != null && cleanCategory != null) {

            return productRepository
                    .findByActiveTrueAndCategoryIgnoreCaseAndNameContainingIgnoreCase(
                            cleanCategory,
                            cleanName,
                            pageable
                    );
        }

        if (cleanName != null) {

            return productRepository
                    .findByActiveTrueAndNameContainingIgnoreCase(
                            cleanName,
                            pageable
                    );
        }

        if (cleanCategory != null) {

            return productRepository
                    .findByActiveTrueAndCategoryIgnoreCase(
                            cleanCategory,
                            pageable
                    );
        }

        return productRepository.findByActiveTrue(pageable);
    }


    // ========================================
    // ADMIN PANEL — PRODUCT LISTING AND SEARCH
    // ========================================

    // Maintains compatibility with existing callers without a search term.
    @Transactional(readOnly = true)
    public Page<ProductEntity> getAllProductsForAdmin(
            int page,
            int size) {

        return getAllProductsForAdmin(null, page, size);
    }

    // Admin: every product, including inactive ones, with optional name search.
    @Transactional(readOnly = true)
    public Page<ProductEntity> getAllProductsForAdmin(
            String name,
            int page,
            int size) {

        Pageable pageable = buildPageable(page, size, "NEWEST");

        String cleanName = clean(name);

        if (cleanName != null) {

            return productRepository.findByNameContainingIgnoreCase(
                    cleanName,
                    pageable
            );
        }

        return productRepository.findAll(pageable);
    }

    // Distinct categories of active products.
    @Transactional(readOnly = true)
    public List<String> getCategories() {

        return productRepository.findDistinctActiveCategories();
    }


    // ========================================
    // PRODUCT DETAILS
    // ========================================

    // Get any product by ID (admin use).
    @Transactional(readOnly = true)
    public ProductEntity getProductById(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id
                        )
                );
    }

    // Get an active product by ID (customer storefront).
    @Transactional(readOnly = true)
    public ProductEntity getActiveProductById(Long id) {

        ProductEntity product = getProductById(id);

        if (!product.isActive()) {

            throw new ResourceNotFoundException(
                    "Product not found with id: " + id
            );
        }

        return product;
    }


    // ========================================
    // PRODUCT UPDATES AND STATUS MANAGEMENT
    // ========================================

    // Update a product.
    @Transactional
    public ProductEntity updateProduct(Long id, ProductEntity product) {

        ProductEntity existingProduct = getProductById(id);

        existingProduct.setName(product.getName());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setCategory(product.getCategory());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setImageUrl(product.getImageUrl());

        return productRepository.save(existingProduct);
    }

    // Activate or deactivate a product (soft delete keeps old orders intact).
    @Transactional
    public ProductEntity updateProductStatus(Long id, boolean active) {

        ProductEntity product = getProductById(id);

        product.setActive(active);

        return productRepository.save(product);
    }

    // Delete a product (soft delete).
    @Transactional
    public void deleteProduct(Long id) {

        updateProductStatus(id, false);
    }


    // ========================================
    // ADMIN PANEL — PRODUCT DETAILS AND VARIANTS
    // ========================================

    // Returns product details along with all variants for admin view.
    @Transactional(readOnly = true)
    public AdminProductResponseDTO getAdminProductById(Long id) {

        ProductEntity product = getProductById(id);

        List<ProductVariantEntity> variantEntities =
                productVariantRepository.findByProductIdWithProduct(id)
                        .stream()
                        .sorted(Comparator.comparing(
                                ProductVariantEntity::getSize,
                                ProductSizeSupport.DISPLAY_ORDER
                        ))
                        .toList();

        // One query for the stock of every size.
        Map<Long, InventoryEntity> inventoryByVariantId =
                inventoryRepository
                        .findByVariantIdIn(
                                variantEntities.stream()
                                        .map(ProductVariantEntity::getId)
                                        .toList()
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                inventory -> inventory.getVariant().getId(),
                                Function.identity()
                        ));

        List<ProductVariantResponseDTO> variants =
                variantEntities.stream()
                        .map(variant -> ProductVariantResponseDTO.fromEntity(
                                variant,
                                inventoryByVariantId.get(variant.getId())
                        ))
                        .toList();

        return AdminProductResponseDTO.fromEntity(product, variants);
    }

}
