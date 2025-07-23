package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Shopping Cart Entity for Silky Whisper Shop
 * Supports both authenticated users and guest sessions with Canadian tax integration
 */
@Entity
@Table(name = "carts", indexes = {
    @Index(name = "idx_cart_user", columnList = "user_id"),
    @Index(name = "idx_cart_session", columnList = "session_id"),
    @Index(name = "idx_cart_active", columnList = "is_active"),
    @Index(name = "idx_cart_expires", columnList = "expires_at"),
    @Index(name = "idx_cart_updated", columnList = "updated_at")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"cartItems"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cart extends BaseEntity {

    // User relationship (null for guest carts)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // Session ID for guest carts
    @Size(max = 255, message = "Session ID must not exceed 255 characters")
    @Column(name = "session_id", length = 255)
    private String sessionId;

    // Cart Status
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "is_guest_cart", nullable = false)
    @Builder.Default
    private Boolean isGuestCart = false;

    // Financial Calculations
    @Column(name = "subtotal", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "shipping_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Size(max = 10, message = "Currency must not exceed 10 characters")
    @Column(name = "currency", length = 10)
    @Builder.Default
    private String currency = "CAD";

    // Canadian Tax Details
    @Column(name = "gst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(name = "pst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal pstAmount = BigDecimal.ZERO;

    @Column(name = "hst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal hstAmount = BigDecimal.ZERO;

    @Column(name = "qst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal qstAmount = BigDecimal.ZERO;

    @Size(max = 3, message = "Tax jurisdiction must not exceed 3 characters")
    @Column(name = "tax_jurisdiction", length = 3)
    private String taxJurisdiction;

    @Column(name = "tax_breakdown", length = 500)
    private String taxBreakdown;

    // Shipping Information
    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_method", length = 20)
    private ShippingMethod shippingMethod;

    @Column(name = "shipping_address_id")
    private Long shippingAddressId; // Reference to Address entity

    @Column(name = "is_free_shipping", nullable = false)
    @Builder.Default
    private Boolean isFreeShipping = false;

    @Column(name = "free_shipping_threshold_met", nullable = false)
    @Builder.Default
    private Boolean freeShippingThresholdMet = false;

    @Column(name = "amount_needed_for_free_shipping", precision = 10, scale = 2)
    private BigDecimal amountNeededForFreeShipping;

    // Coupons and Discounts
    @Size(max = 100, message = "Coupon code must not exceed 100 characters")
    @Column(name = "applied_coupon_code", length = 100)
    private String appliedCouponCode;

    @Column(name = "coupon_discount_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal couponDiscountAmount = BigDecimal.ZERO;

    // Cart Metadata
    @Column(name = "total_items")
    @Builder.Default
    private Integer totalItems = 0;

    @Column(name = "total_weight", precision = 8, scale = 3)
    @Builder.Default
    private BigDecimal totalWeight = BigDecimal.ZERO;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    @Column(name = "notes", length = 500)
    private String notes;

    // Abandoned Cart Recovery
    @Column(name = "abandoned_at")
    private LocalDateTime abandonedAt;

    @Column(name = "recovery_email_sent", nullable = false)
    @Builder.Default
    private Boolean recoveryEmailSent = false;

    @Column(name = "recovery_email_sent_at")
    private LocalDateTime recoveryEmailSentAt;

    @Column(name = "converted_to_order_id")
    private Long convertedToOrderId;

    @Column(name = "converted_at")
    private LocalDateTime convertedAt;

    // Age verification for adult content
    @Column(name = "age_verification_required", nullable = false)
    @Builder.Default
    private Boolean ageVerificationRequired = false;

    @Column(name = "age_verified", nullable = false)
    @Builder.Default
    private Boolean ageVerified = false;

    // Relationships
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    private List<CartItem> cartItems = new ArrayList<>();

    // Utility Methods
    public boolean isEmpty() {
        return cartItems == null || cartItems.isEmpty();
    }

    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }

    public boolean isOwner(User user) {
        return this.user != null && this.user.equals(user);
    }

    public boolean isOwner(String sessionId) {
        return this.sessionId != null && this.sessionId.equals(sessionId);
    }

    public void addCartItem(CartItem cartItem) {
        if (cartItems == null) {
            cartItems = new ArrayList<>();
        }
        cartItems.add(cartItem);
        cartItem.setCart(this);
        recalculateTotals();
    }

    public void removeCartItem(CartItem cartItem) {
        if (cartItems != null) {
            cartItems.remove(cartItem);
            cartItem.setCart(null);
            recalculateTotals();
        }
    }

    public void clearCart() {
        if (cartItems != null) {
            cartItems.clear();
            recalculateTotals();
        }
    }

    public CartItem findCartItemByProductAndVariant(Long productId, Long variantId) {
        if (cartItems == null) return null;
        
        return cartItems.stream()
                .filter(item -> {
                    boolean productMatches = item.getProduct() != null && 
                                           item.getProduct().getId().equals(productId);
                    
                    if (variantId == null) {
                        return productMatches && item.getProductVariant() == null;
                    } else {
                        return productMatches && item.getProductVariant() != null &&
                               item.getProductVariant().getId().equals(variantId);
                    }
                })
                .findFirst()
                .orElse(null);
    }

    public void recalculateTotals() {
        if (cartItems == null || cartItems.isEmpty()) {
            resetToZero();
            return;
        }

        // Calculate subtotal and totals
        this.subtotal = cartItems.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        this.totalItems = cartItems.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        this.totalWeight = cartItems.stream()
                .map(CartItem::getTotalWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Check if age verification is required
        this.ageVerificationRequired = cartItems.stream()
                .anyMatch(item -> item.getProduct() != null && 
                         Boolean.TRUE.equals(item.getProduct().getAgeRestricted()));

        // Calculate total (will be updated when tax and shipping are calculated)
        calculateTotal();
    }

    public void calculateCanadianTax(TaxConfiguration taxConfig) {
        if (taxConfig == null || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            resetTaxAmounts();
            return;
        }

        this.taxJurisdiction = taxConfig.getProvince();
        
        if (taxConfig.isHstProvince()) {
            // HST provinces
            this.hstAmount = taxConfig.calculateHstAmount(subtotal);
            this.taxAmount = hstAmount;
            this.gstAmount = BigDecimal.ZERO;
            this.pstAmount = BigDecimal.ZERO;
            this.qstAmount = BigDecimal.ZERO;
        } else if (taxConfig.isQuebec()) {
            // Quebec: GST + QST
            this.gstAmount = taxConfig.calculateGstAmount(subtotal);
            this.qstAmount = taxConfig.calculateQstAmount(subtotal);
            this.taxAmount = gstAmount.add(qstAmount);
            this.pstAmount = BigDecimal.ZERO;
            this.hstAmount = BigDecimal.ZERO;
        } else {
            // Other provinces: GST + PST or GST only
            this.gstAmount = taxConfig.calculateGstAmount(subtotal);
            this.pstAmount = taxConfig.calculatePstAmount(subtotal);
            this.taxAmount = gstAmount.add(pstAmount);
            this.hstAmount = BigDecimal.ZERO;
            this.qstAmount = BigDecimal.ZERO;
        }
        
        this.taxBreakdown = taxConfig.getTaxBreakdown(subtotal);
        calculateTotal();
    }

    public void calculateShipping(ShippingConfiguration shippingConfig) {
        if (shippingConfig == null || subtotal == null || shippingMethod == null) {
            this.shippingAmount = BigDecimal.ZERO;
            this.isFreeShipping = false;
            this.freeShippingThresholdMet = false;
            this.amountNeededForFreeShipping = null;
            calculateTotal();
            return;
        }

        // Calculate shipping cost
        this.shippingAmount = shippingConfig.calculateShippingCost(subtotal, totalWeight, shippingMethod);
        
        // Set free shipping flags
        this.freeShippingThresholdMet = shippingConfig.qualifiesForFreeShipping(subtotal);
        this.isFreeShipping = (shippingAmount.compareTo(BigDecimal.ZERO) == 0 && 
                              shippingMethod != ShippingMethod.STORE_PICKUP) || 
                             freeShippingThresholdMet;
        
        // Calculate amount needed for free shipping
        this.amountNeededForFreeShipping = shippingConfig.getAmountNeededForFreeShipping(subtotal);
        
        calculateTotal();
    }

    private void calculateTotal() {
        this.totalAmount = subtotal
                .add(taxAmount != null ? taxAmount : BigDecimal.ZERO)
                .add(shippingAmount != null ? shippingAmount : BigDecimal.ZERO)
                .subtract(discountAmount != null ? discountAmount : BigDecimal.ZERO)
                .subtract(couponDiscountAmount != null ? couponDiscountAmount : BigDecimal.ZERO);
    }

    private void resetToZero() {
        this.subtotal = BigDecimal.ZERO;
        this.totalAmount = BigDecimal.ZERO;
        this.totalItems = 0;
        this.totalWeight = BigDecimal.ZERO;
        this.ageVerificationRequired = false;
        resetTaxAmounts();
        resetShippingAmounts();
    }

    private void resetTaxAmounts() {
        this.taxAmount = BigDecimal.ZERO;
        this.gstAmount = BigDecimal.ZERO;
        this.pstAmount = BigDecimal.ZERO;
        this.hstAmount = BigDecimal.ZERO;
        this.qstAmount = BigDecimal.ZERO;
        this.taxJurisdiction = null;
        this.taxBreakdown = null;
    }

    private void resetShippingAmounts() {
        this.shippingAmount = BigDecimal.ZERO;
        this.isFreeShipping = false;
        this.freeShippingThresholdMet = false;
        this.amountNeededForFreeShipping = null;
    }

    public void markAsAbandoned() {
        this.abandonedAt = LocalDateTime.now();
    }

    public void markAsConverted(Long orderId) {
        this.convertedToOrderId = orderId;
        this.convertedAt = LocalDateTime.now();
        this.isActive = false;
    }

    public void extendExpiration(int hours) {
        this.expiresAt = LocalDateTime.now().plusHours(hours);
    }

    public void convertGuestCartToUserCart(User user) {
        this.user = user;
        this.sessionId = null;
        this.isGuestCart = false;
        // Extend expiration for user carts (30 days)
        this.expiresAt = LocalDateTime.now().plusDays(30);
    }

    public boolean canUserAccess() {
        if (!ageVerificationRequired) return true;
        return ageVerified;
    }

    public String getFreeShippingMessage(ShippingConfiguration shippingConfig) {
        if (shippingConfig == null || !shippingConfig.getFreeShippingEnabled()) {
            return null;
        }
        
        if (freeShippingThresholdMet) {
            return "🎉 You qualify for free shipping!";
        }
        
        if (amountNeededForFreeShipping != null && 
            amountNeededForFreeShipping.compareTo(BigDecimal.ZERO) > 0) {
            return String.format("Add $%.2f more for free shipping!", 
                amountNeededForFreeShipping);
        }
        
        return null;
    }

    // Shipping Method Enum (same as Order)
    public enum ShippingMethod {
        STANDARD_SHIPPING("Standard Shipping"),
        EXPEDITED_SHIPPING("Express Shipping"),
        STORE_PICKUP("Store Pickup");

        private final String displayName;

        ShippingMethod(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PreUpdate
    private void updateTimestamp() {
        // Reset abandoned status if cart is being updated
        if (abandonedAt != null) {
            abandonedAt = null;
            recoveryEmailSent = false;
            recoveryEmailSentAt = null;
        }
    }
}