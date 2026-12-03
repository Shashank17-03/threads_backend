package com.threads.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.threads.backend.dto.CartResponseDTO;
import com.threads.backend.service.CartService;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    // Constructor injection
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // GET THE LOGGED-IN CUSTOMER'S CART
    @GetMapping
    public ResponseEntity<CartResponseDTO> getCart(
            Authentication authentication) {

        Long customerId = getCustomerId(authentication);

        CartResponseDTO response = cartService.getCart(customerId);

        return ResponseEntity.ok(response);
    }

    // ADD A PRODUCT VARIANT TO THE CART
    @PostMapping("/items/{variantId}")
    public ResponseEntity<CartResponseDTO> addToCart(
            Authentication authentication,
            @PathVariable Long variantId,
            @RequestParam(defaultValue = "1") Integer quantity) {

        Long customerId = getCustomerId(authentication);

        CartResponseDTO response = cartService.addToCart(
                customerId,
                variantId,
                quantity
        );

        return ResponseEntity.ok(response);
    }

    // UPDATE THE QUANTITY OF A CART ITEM
    @PutMapping("/items/{variantId}")
    public ResponseEntity<CartResponseDTO> updateQuantity(
            Authentication authentication,
            @PathVariable Long variantId,
            @RequestParam Integer quantity) {

        Long customerId = getCustomerId(authentication);

        CartResponseDTO response = cartService.updateCartItemQuantity(
                customerId,
                variantId,
                quantity
        );

        return ResponseEntity.ok(response);
    }

    // REMOVE A PRODUCT VARIANT FROM THE CART
    @DeleteMapping("/items/{variantId}")
    public ResponseEntity<CartResponseDTO> removeItem(
            Authentication authentication,
            @PathVariable Long variantId) {

        Long customerId = getCustomerId(authentication);

        CartResponseDTO response = cartService.removeCartItem(
                customerId,
                variantId
        );

        return ResponseEntity.ok(response);
    }

    // CLEAR ALL ITEMS FROM THE CART
    @DeleteMapping
    public ResponseEntity<Void> clearCart(
            Authentication authentication) {

        Long customerId = getCustomerId(authentication);

        cartService.clearCart(customerId);

        return ResponseEntity.noContent().build();
    }

    // The JWT subject is the customer ID.
    private Long getCustomerId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
