package com.threads.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.threads.backend.dto.InventoryRequestDTO;
import com.threads.backend.dto.InventoryResponseDTO;
import com.threads.backend.dto.ProductManagementRequestDTO;
import com.threads.backend.dto.ProductManagementResponseDTO;
import com.threads.backend.dto.ProductResponseDTO;
import com.threads.backend.dto.ProductVariantCreateRequestDTO;
import com.threads.backend.dto.ProductVariantStockCreateRequestDTO;
import com.threads.backend.dto.ProductVariantsCreateRequestDTO;
import com.threads.backend.entity.ProductEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.repository.ProductVariantRepository;

// Creates a product, its sizes, SKUs, image and starting stock as one operation.
// If any step fails, the database changes roll back and the uploaded image is deleted.
@Service
public class ProductManagementService {

    private final ProductService productService;
    private final ProductVariantService productVariantService;
    private final InventoryService inventoryService;
    private final ProductImageStorageService imageStorageService;
    private final ProductVariantRepository productVariantRepository;

    public ProductManagementService(
            ProductService productService,
            ProductVariantService productVariantService,
            InventoryService inventoryService,
            ProductImageStorageService imageStorageService,
            ProductVariantRepository productVariantRepository) {

        this.productService = productService;
        this.productVariantService = productVariantService;
        this.inventoryService = inventoryService;
        this.imageStorageService = imageStorageService;
        this.productVariantRepository = productVariantRepository;
    }

    @Transactional
    public ProductManagementResponseDTO createProduct(
            ProductManagementRequestDTO request,
            MultipartFile image) {

        validateVariants(request.getVariants());

        boolean hasImageFile = image != null && !image.isEmpty();
        boolean hasImageUrl = request.getImageUrl() != null
                && !request.getImageUrl().isBlank();

        if (!hasImageFile && !hasImageUrl) {
            throw new BadRequestException(
                    "Upload a product image or provide an image URL");
        }

        // Cheap checks are done; only now is the image written to disk.
        String imageUrl = hasImageFile
                ? imageStorageService.store(image)
                : request.getImageUrl().trim();

        if (hasImageFile) {
            deleteImageUnlessCommitted(imageUrl);
        }

        ProductEntity product = productService.addDetails(
                new ProductEntity(
                        request.getName().trim(),
                        request.getPrice(),
                        request.getCategory().trim(),
                        request.getDescription(),
                        imageUrl));

        // Sizes and SKUs.
        List<ProductVariantCreateRequestDTO> variantRequests = new ArrayList<>();

        for (ProductVariantStockCreateRequestDTO item : request.getVariants()) {

            String size = ProductSizeSupport.normalize(item.getSize());

            ProductVariantCreateRequestDTO variantRequest =
                    new ProductVariantCreateRequestDTO();

            variantRequest.setSize(size);
            variantRequest.setSku(
                    buildSku(item.getSku(), product.getId(), size));

            variantRequests.add(variantRequest);
        }

        ProductVariantsCreateRequestDTO variantsRequest =
                new ProductVariantsCreateRequestDTO();

        variantsRequest.setProductId(product.getId());
        variantsRequest.setVariants(variantRequests);

        List<ProductVariantEntity> savedVariants =
                productVariantService.createVariants(variantsRequest);

        // Starting stock for every size.
        Map<String, ProductVariantStockCreateRequestDTO> stockBySize =
                request.getVariants().stream()
                        .collect(Collectors.toMap(
                                item -> ProductSizeSupport.normalize(item.getSize()),
                                Function.identity()));

        List<InventoryResponseDTO> inventory = new ArrayList<>();

        for (ProductVariantEntity variant : savedVariants) {

            ProductVariantStockCreateRequestDTO stock =
                    stockBySize.get(variant.getSize());

            InventoryRequestDTO inventoryRequest = new InventoryRequestDTO();
            inventoryRequest.setVariantId(variant.getId());
            inventoryRequest.setAvailableQuantity(stock.getAvailableQuantity());
            inventoryRequest.setReservedQuantity(0);
            inventoryRequest.setReorderLevel(stock.getReorderLevel());

            inventory.add(inventoryService.initializeInventory(inventoryRequest));
        }

        return new ProductManagementResponseDTO(
                ProductResponseDTO.fromEntity(product),
                inventory);
    }

    // Replaces a product's image with a new upload and removes the old file.
    @Transactional
    public ProductResponseDTO replaceImage(Long productId, MultipartFile image) {

        ProductEntity product = productService.getProductById(productId);

        String oldUrl = product.getImageUrl();
        String newUrl = imageStorageService.store(image);

        deleteImageUnlessCommitted(newUrl);

        product.setImageUrl(newUrl);

        ProductEntity saved = productService.updateProduct(productId, product);

        deleteImageAfterCommit(oldUrl);

        return ProductResponseDTO.fromEntity(saved);
    }

    // Checks the whole size list before anything is saved.
    private void validateVariants(List<ProductVariantStockCreateRequestDTO> variants) {

        Set<String> sizes = new HashSet<>();
        Set<String> skus = new HashSet<>();
        boolean hasNumeric = false;
        boolean hasLetter = false;

        for (ProductVariantStockCreateRequestDTO item : variants) {

            String size = ProductSizeSupport.normalize(item.getSize());

            if (!sizes.add(size)) {
                throw new ConflictException("Duplicate size in request: " + size);
            }

            if (size.chars().allMatch(Character::isDigit)) {
                hasNumeric = true;
            } else if (!size.equals("ONE SIZE")) {
                hasLetter = true;
            }

            String sku = item.getSku();

            if (sku != null && !sku.isBlank()) {

                String normalizedSku = sku.trim().toUpperCase(Locale.ROOT);

                if (!skus.add(normalizedSku)) {
                    throw new ConflictException(
                            "Duplicate SKU in request: " + normalizedSku);
                }

                if (productVariantRepository.existsBySku(normalizedSku)) {
                    throw new ConflictException(
                            "SKU already exists: " + normalizedSku);
                }
            }
        }

        if (hasNumeric && hasLetter) {
            throw new BadRequestException(
                    "Use either numeric sizes (28, 30 ...) or letter sizes (S, M ...) "
                            + "for one product, not both");
        }

        if (sizes.contains("ONE SIZE") && sizes.size() > 1) {
            throw new BadRequestException(
                    "ONE SIZE cannot be combined with other sizes");
        }
    }

    // Uses the given SKU, or builds THR-<productId>-<size>.
    private String buildSku(String sku, Long productId, String size) {

        if (sku != null && !sku.isBlank()) {
            return sku.trim().toUpperCase(Locale.ROOT);
        }

        return "THR-" + productId + "-" + size.replace(" ", "");
    }

    // Removes a stored image if the surrounding transaction does not commit.
    private void deleteImageUnlessCommitted(String imageUrl) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            imageStorageService.deleteQuietly(imageUrl);
                        }
                    }
                });
    }

    // Removes a stored image once the surrounding transaction has committed.
    private void deleteImageAfterCommit(String imageUrl) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        imageStorageService.deleteQuietly(imageUrl);
                    }
                });
    }
}
