
package com.threads.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.InventoryRequestDTO;
import com.threads.backend.dto.InventoryResponseDTO;
import com.threads.backend.dto.StockUpdateRequestDTO;
import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.InsufficientStockException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.InventoryRepository;
import com.threads.backend.repository.ProductVariantRepository;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductVariantRepository productVariantRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            ProductVariantRepository productVariantRepository) {

        this.inventoryRepository = inventoryRepository;
        this.productVariantRepository = productVariantRepository;
    }

    // Initialize inventory for a product variant.
    @Transactional
    public InventoryResponseDTO initializeInventory(InventoryRequestDTO request) {

        Long variantId = request.getVariantId();

        if (inventoryRepository.existsByVariantId(variantId)) {
            throw new ConflictException(
                    "Inventory already exists for this variant");
        }

        ProductVariantEntity variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found: " + variantId));

        if (request.getAvailableQuantity() < 0
                || request.getReservedQuantity() < 0
                || request.getReorderLevel() < 0) {

            throw new BadRequestException(
                    "Inventory quantities cannot be negative");
        }

        if (request.getReservedQuantity() != 0) {
            throw new BadRequestException(
                    "Initial reserved quantity must be zero");
        }

        InventoryEntity inventory = new InventoryEntity(
                variant,
                request.getAvailableQuantity(),
                request.getReservedQuantity(),
                request.getReorderLevel()
        );

        return mapToResponse(inventoryRepository.save(inventory));
    }

    // Retrieve inventory for a particular variant.
    @Transactional(readOnly = true)
    public InventoryResponseDTO getInventoryByVariantId(Long variantId) {

        InventoryEntity inventory = inventoryRepository.findByVariantId(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        return mapToResponse(inventory);
    }

    // Retrieve all inventory records.
    @Transactional(readOnly = true)
    public List<InventoryResponseDTO> getAllInventory() {

        return inventoryRepository.findAllWithVariantAndProduct()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Add stock to a particular variant.
    @Transactional
    public InventoryResponseDTO updateStock(
            Long variantId,
            StockUpdateRequestDTO request) {

        if (request.getQuantityToAdd() <= 0) {
            throw new BadRequestException(
                    "Quantity to add must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getAvailableQuantity()
                > Integer.MAX_VALUE - request.getQuantityToAdd()) {
            throw new ConflictException(
                    "Available stock quantity limit exceeded");
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() + request.getQuantityToAdd());

        return mapToResponse(inventoryRepository.save(inventory));
    }

    // Retrieve variants that have reached their reorder level.
    @Transactional(readOnly = true)
    public List<InventoryResponseDTO> getLowStockProducts() {

        return inventoryRepository.findLowStockWithVariantAndProduct()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Deduct stock during COD checkout.
    @Transactional
    public void deductStock(Long variantId, int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getAvailableQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for variant: " + variantId);
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() - quantity);

        inventoryRepository.save(inventory);
    }

    // Reserve stock when a Cashfree payment is initiated.
    @Transactional
    public void reserveStock(Long variantId, int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getAvailableQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for variant: " + variantId);
        }

        if (inventory.getReservedQuantity() > Integer.MAX_VALUE - quantity) {
            throw new ConflictException(
                    "Reserved stock quantity limit exceeded");
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() - quantity);

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity);

        inventoryRepository.save(inventory);
    }

    // Confirm reserved stock after successful payment verification.
    @Transactional
    public void confirmReservedStock(Long variantId, int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getReservedQuantity() < quantity) {
            throw new ConflictException(
                    "Insufficient reserved stock for variant: " + variantId);
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity);

        inventoryRepository.save(inventory);
    }

    // Release reserved stock after payment definitively fails.
    @Transactional
    public void releaseReservedStock(Long variantId, int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getReservedQuantity() < quantity) {
            throw new ConflictException(
                    "Insufficient reserved stock for variant: " + variantId);
        }

        if (inventory.getAvailableQuantity() > Integer.MAX_VALUE - quantity) {
            throw new ConflictException(
                    "Available stock quantity limit exceeded");
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity);

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() + quantity);

        inventoryRepository.save(inventory);
    }

    // Restore stock when a COD order is cancelled.
    @Transactional
    public void restoreStock(Long variantId, int quantity) {

        if (quantity <= 0) {
            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        InventoryEntity inventory = inventoryRepository
                .findByVariantIdForUpdate(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant: " + variantId));

        if (inventory.getAvailableQuantity() > Integer.MAX_VALUE - quantity) {
            throw new ConflictException(
                    "Available stock quantity limit exceeded");
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() + quantity);

        inventoryRepository.save(inventory);
    }

    // Convert inventory entity into response DTO.
    private InventoryResponseDTO mapToResponse(InventoryEntity inventory) {

        return new InventoryResponseDTO(inventory);
    }
}
