package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Cart;
import com.silkywhisper.models.CartItem;
import com.silkywhisper.models.Address;
import com.silkywhisper.services.CartService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shopping Cart REST API Controller for Silky Whisper Shop
 * Handles cart operations with Canadian tax integration
 */
@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class CartController {

    @Autowired
    private CartService cartService;

    // ⭐ CORE FEATURE: Get user's cart
    @GetMapping
    public ResponseEntity<Map<String, Object>> getCart(@RequestParam Long userId) {
        try {
            Map<String, Object> cartSummary = cartService.getCartSummary(userId);
            return ResponseEntity.ok(cartSummary);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get guest cart
    @GetMapping("/guest")
    public ResponseEntity<Map<String, Object>> getGuestCart(@RequestParam String sessionId) {
        try {
            Cart cart = cartService.getOrCreateGuestCart(sessionId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("cart", cart);
            response.put("items", cart.getCartItems());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Add product to cart
    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addToCart(@Valid @RequestBody AddToCartRequest request) {
        try {
            CartItem cartItem = cartService.addToCart(
                request.getUserId(), 
                request.getProductId(), 
                request.getQuantity(),
                request.getCustomizations() != null ? request.getCustomizations() : new HashMap<>()
            );
            
            // Get updated cart summary
            Map<String, Object> cartSummary = cartService.getCartSummary(request.getUserId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Product added to cart successfully");
            response.put("cartItem", cartItem);
            response.put("cart", cartSummary);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Update cart item quantity
    @PutMapping("/items/{cartItemId}")
    public ResponseEntity<Map<String, Object>> updateCartItem(
            @PathVariable Long cartItemId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        
        try {
            CartItem updatedItem = cartService.updateCartItemQuantity(
                request.getUserId(), cartItemId, request.getQuantity()
            );
            
            Map<String, Object> cartSummary = cartService.getCartSummary(request.getUserId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("cartItem", updatedItem);
            response.put("cart", cartSummary);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Remove item from cart
    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<Map<String, Object>> removeFromCart(
            @PathVariable Long cartItemId,
            @RequestParam Long userId) {
        
        try {
            cartService.removeFromCart(userId, cartItemId);
            
            Map<String, Object> cartSummary = cartService.getCartSummary(userId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Item removed from cart");
            response.put("cart", cartSummary);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Clear entire cart
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearCart(@RequestParam Long userId) {
        try {
            cartService.clearCart(userId);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Cart cleared successfully"
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ CORE FEATURE: Apply coupon
    @PostMapping("/coupon")
    public ResponseEntity<Map<String, Object>> applyCoupon(@Valid @RequestBody ApplyCouponRequest request) {
        try {
            Cart cart = cartService.applyCoupon(request.getUserId(), request.getCouponCode());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Coupon applied successfully");
            response.put("cart", cart);
            response.put("discountAmount", cart.getCouponDiscount());
            response.put("appliedCoupon", request.getCouponCode());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Remove coupon
    @DeleteMapping("/coupon")
    public ResponseEntity<Map<String, Object>> removeCoupon(@RequestParam Long userId) {
        try {
            Cart cart = cartService.removeCoupon(userId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Coupon removed successfully");
            response.put("cart", cart);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ CORE FEATURE: Calculate shipping
    @PostMapping("/shipping")
    public ResponseEntity<Map<String, Object>> calculateShipping(@Valid @RequestBody ShippingRequest request) {
        try {
            Address shippingAddress = Address.builder()
                .streetAddress(request.getStreetAddress())
                .city(request.getCity())
                .province(request.getProvince())
                .postalCode(request.getPostalCode())
                .country("CA")
                .build();
                
            Cart cart = cartService.calculateShipping(request.getUserId(), shippingAddress);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("shippingAmount", cart.getShippingAmount());
            response.put("taxAmount", cart.getTaxAmount());
            response.put("total", cart.getTotal());
            response.put("cart", cart);
            
            // Add estimated delivery date
            response.put("estimatedDelivery", cartService.estimateDeliveryDate(cart));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Validate cart for checkout
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateCart(@RequestParam Long userId) {
        try {
            Map<String, Object> validation = cartService.validateCartForCheckout(userId);
            return ResponseEntity.ok(validation);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get cart items count
    @GetMapping("/count")
    public ResponseEntity<Map<String, Object>> getCartCount(@RequestParam Long userId) {
        try {
            List<CartItem> items = cartService.getCartItems(userId);
            int totalItems = items.stream().mapToInt(CartItem::getQuantity).sum();
            
            return ResponseEntity.ok(Map.of("count", totalItems));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Save item for later (wishlist)
    @PostMapping("/save-for-later")
    public ResponseEntity<Map<String, Object>> saveForLater(@Valid @RequestBody SaveForLaterRequest request) {
        try {
            Cart cart = cartService.saveForLater(request.getUserId(), request.getCartItemId());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Item saved for later",
                "cart", cart
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Move saved item back to cart
    @PostMapping("/move-to-cart")
    public ResponseEntity<Map<String, Object>> moveToCart(@Valid @RequestBody SaveForLaterRequest request) {
        try {
            Cart cart = cartService.moveToCart(request.getUserId(), request.getCartItemId());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Item moved to cart",
                "cart", cart
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get saved items
    @GetMapping("/saved-items")
    public ResponseEntity<List<CartItem>> getSavedItems(@RequestParam Long userId) {
        try {
            List<CartItem> savedItems = cartService.getSavedItems(userId);
            return ResponseEntity.ok(savedItems);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Merge guest cart with user cart (on login)
    @PostMapping("/merge")
    public ResponseEntity<Map<String, Object>> mergeGuestCart(@Valid @RequestBody MergeCartRequest request) {
        try {
            Cart cart = cartService.mergeGuestCart(request.getGuestCartToken(), request.getUserId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Guest cart merged successfully");
            response.put("cart", cart);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Request DTOs
    @Data
    public static class AddToCartRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        
        private Map<String, String> customizations;
    }
    
    @Data
    public static class UpdateCartItemRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }
    
    @Data
    public static class ApplyCouponRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Coupon code is required")
        private String couponCode;
    }
    
    @Data
    public static class ShippingRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Street address is required")
        private String streetAddress;
        
        @NotNull(message = "City is required")
        private String city;
        
        @NotNull(message = "Province is required")
        private String province;
        
        @NotNull(message = "Postal code is required")
        private String postalCode;
    }
    
    @Data
    public static class SaveForLaterRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Cart item ID is required")
        private Long cartItemId;
    }
    
    @Data
    public static class MergeCartRequest {
        @NotNull(message = "Guest cart token is required")
        private String guestCartToken;
        
        @NotNull(message = "User ID is required")
        private Long userId;
    }

    // ⭐ NEW: Get cart with shipping options
    @PostMapping("/shipping-options")
    public ResponseEntity<Map<String, Object>> getCartWithShippingOptions(
            @Valid @RequestBody CartShippingRequest request) {
        
        try {
            Map<String, Object> cartWithShipping = cartService.getCartWithShippingOptions(
                request.getUserId(), 
                request.getShippingAddress()
            );
            return ResponseEntity.ok(cartWithShipping);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ NEW: Apply shipping rate to cart
    @PostMapping("/apply-shipping")
    public ResponseEntity<Map<String, Object>> applyShippingRate(
            @Valid @RequestBody ApplyShippingRequest request) {
        
        try {
            Cart updatedCart = cartService.applyShippingRate(request.getUserId(), request.getSelectedRate());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Shipping rate applied successfully");
            response.put("cart", updatedCart);
            response.put("shippingAmount", updatedCart.getShippingAmount());
            response.put("total", updatedCart.getTotal());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    @Data
    public static class CartShippingRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Shipping address is required")
        private Address shippingAddress;
    }

    @Data
    public static class ApplyShippingRequest {
        @NotNull(message = "User ID is required")
        private Long userId;
        
        @NotNull(message = "Selected shipping rate is required")
        private com.silkywhisper.services.ShippingService.ShippingRate selectedRate;
    }
}