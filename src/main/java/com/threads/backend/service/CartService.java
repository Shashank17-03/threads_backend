
package com.threads.backend.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.CartResponseDTO;
import com.threads.backend.entity.CartEntity;
import com.threads.backend.entity.CartItemEntity;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.exception.BadRequestException;
import com.threads.backend.exception.InsufficientStockException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.CartItemRepository;
import com.threads.backend.repository.CartRepository;
import com.threads.backend.repository.CustomerRepository;
import com.threads.backend.repository.InventoryRepository;
import com.threads.backend.repository.ProductVariantRepository;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;

    // Constructor injection
    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            CustomerRepository customerRepository,
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerRepository = customerRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
    }

    // FIND AN EXISTING CART OR CREATE A NEW CART

    @Transactional
    public CartEntity getOrCreateCart(Long customerId) {

        CustomerEntity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + customerId));

        return cartRepository.findByCustomerId(customerId).orElseGet(() -> {
            CartEntity cart = new CartEntity();
            cart.setCustomer(customer);
            try {
                return cartRepository.saveAndFlush(cart);
            } catch (DataIntegrityViolationException race) {
                return cartRepository.findByCustomerId(customerId).orElseThrow(() -> race);
            }
        });
    }

    // VALIDATE AVAILABLE STOCK

    private void validateStock(
            Long variantId,
            Integer requestedQuantity) {

        InventoryEntity inventory = inventoryRepository
                .findByVariantId(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Inventory not found for variant ID: " + variantId));

        if (inventory.getAvailableQuantity() < requestedQuantity) {

            throw new InsufficientStockException(
                    "Insufficient stock. Available quantity: "
                            + inventory.getAvailableQuantity());
        }
    }

    // VALIDATE PRODUCT VARIANT STATUS

    private void validateActiveVariant(ProductVariantEntity variant) {

        if (!variant.isActive() || !variant.getProduct().isActive()) {

            throw new BadRequestException(
                    "This product size is currently unavailable");
        }
    }

    // ADD A PRODUCT VARIANT TO THE CUSTOMER'S CART

    @Transactional
    public CartResponseDTO addToCart(
            Long customerId,
            Long variantId,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {

            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        ProductVariantEntity variant = productVariantRepository
                .findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found with ID: " + variantId));

        validateActiveVariant(variant);

        CartEntity cart = getOrCreateCart(customerId);

        CartItemEntity existingItem = cartItemRepository
                .findByCartIdAndVariantId(cart.getId(), variantId)
                .orElse(null);

        int newQuantity = quantity;

        // Merge quantity if the same variant already exists in the cart.
        if (existingItem != null) {

            try {
                newQuantity = Math.addExact(
                        existingItem.getQuantity(),
                        quantity
                );

            } catch (ArithmeticException ex) {

                throw new BadRequestException(
                        "Requested quantity is too large");
            }
        }

        validateStock(variantId, newQuantity);

        if (existingItem != null) {

            existingItem.setQuantity(newQuantity);
            cartItemRepository.save(existingItem);

        } else {

            CartItemEntity cartItem =
                    new CartItemEntity(cart, variant, quantity);

            cart.addItem(cartItem);

            cartItemRepository.save(cartItem);
        }

        return new CartResponseDTO(cart);
    }

    // GET THE CUSTOMER'S CART

    @Transactional
    public CartResponseDTO getCart(Long customerId) {

        CartEntity cart = getOrCreateCart(customerId);

        return new CartResponseDTO(cart);
    }

    // UPDATE THE QUANTITY OF A CART ITEM

    @Transactional
    public CartResponseDTO updateCartItemQuantity(
            Long customerId,
            Long variantId,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {

            throw new BadRequestException(
                    "Quantity must be greater than zero");
        }

        CartEntity cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart not found for customer ID: " + customerId));

        CartItemEntity cartItem = cartItemRepository
                .findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found in cart"));

        validateActiveVariant(cartItem.getVariant());

        validateStock(variantId, quantity);

        cartItem.setQuantity(quantity);

        cartItemRepository.save(cartItem);

        return new CartResponseDTO(cart);
    }

    // REMOVE A PARTICULAR VARIANT FROM THE CART

    @Transactional
    public CartResponseDTO removeCartItem(
            Long customerId,
            Long variantId) {

        CartEntity cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart not found for customer ID: " + customerId));

        CartItemEntity cartItem = cartItemRepository
                .findByCartIdAndVariantId(cart.getId(), variantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product variant not found in cart"));

        cart.removeItem(cartItem);

        return new CartResponseDTO(cart);
    }

    // CLEAR ALL ITEMS FROM THE CART

    @Transactional
    public CartResponseDTO clearCart(Long customerId) {

        CartEntity cart = cartRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart not found for customer ID: " + customerId));

        cart.clearItems();
        return new CartResponseDTO(cart);
    }
}
