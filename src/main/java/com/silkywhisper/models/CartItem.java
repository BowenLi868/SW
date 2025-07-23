package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cart Item Entity for Silky Whisper Shop
 * Represents individual products in a shopping cart with quantity and pricing
 */
@Entity
@Table(name = "cart_items", indexes = {
    @Index(name = "idx_cart_item_cart", columnList = "cart_id"),
    @Index(name = "idx_cart_item_product", columnList = "product_id"),
    @Index(name = "idx_cart_item_variant", columnList = "product_variant_id"),
    @Index(name = "idx_cart_item_updated", columnList = "updated_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItem extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    // Quantity and Pricing
    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Unit price must be greater than 0")
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "compare_at_price", precision = 10, scale = 2)
    private BigDecimal compareAtPrice;

    @Column(name = "line_total", precision = 10, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "line_discount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal lineDiscount = BigDecimal.ZERO;

    // Product snapshot (captured when added to cart)
    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_sku", length = 50)
    private String productSku;

    @Column(name = "variant_name", length = 255)
    private String variantName;

    @Column(name = "variant_sku", length = 50)
    private String variantSku;

    @Column(name = "product_image_url", length = 500)
    private String productImageUrl;

    @Column(name = "product_image_alt_text", length = 255)
    private String productImageAltText;

    // Product properties (snapshot)
    @Column(name = "product_weight", precision = 8, scale = 3)
    private BigDecimal productWeight;

    @Column(name = "product_weight_unit", length = 10)
    private String productWeightUnit;

    @Column(name = "requires_shipping", nullable = false)
    @Builder.Default
    private Boolean requiresShipping = true;

    @Column(name = "is_taxable", nullable = false)
    @Builder.Default
    private Boolean isTaxable = true;

    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = false;

    // Inventory tracking
    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    @Column(name = "availability_checked_at")
    private LocalDateTime availabilityCheckedAt;

    @Column(name = "out_of_stock", nullable = false)
    @Builder.Default
    private Boolean outOfStock = false;

    // Customization and personalization
    @Column(name = "custom_properties", columnDefinition = "TEXT")
    private String customProperties; // JSON string for custom options

    @Column(name = "gift_message", length = 500)
    private String giftMessage;

    @Column(name = "is_gift", nullable = false)
    @Builder.Default
    private Boolean isGift = false;

    @Column(name = "special_instructions", length = 500)
    private String specialInstructions;

    // Vendor and category info (snapshot)
    @Column(name = "vendor", length = 100)
    private String vendor;

    @Column(name = "product_type", length = 100)
    private String productType;

    @Column(name = "category_name", length = 255)
    private String categoryName;

    // Utility Methods
    public void calculateLineTotal() {
        if (unitPrice != null && quantity != null) {
            this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            if (lineDiscount != null && lineDiscount.compareTo(BigDecimal.ZERO) > 0) {
                this.lineTotal = this.lineTotal.subtract(lineDiscount);
            }
        }
    }

    public BigDecimal getTotalWeight() {
        if (productWeight != null && quantity != null) {
            return productWeight.multiply(BigDecimal.valueOf(quantity));
        }
        return BigDecimal.ZERO;
    }

    public boolean isOnSale() {
        return compareAtPrice != null && unitPrice.compareTo(compareAtPrice) < 0;
    }

    public BigDecimal getSavingsAmount() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal savings = compareAtPrice.subtract(unitPrice);
        return savings.multiply(BigDecimal.valueOf(quantity));
    }

    public BigDecimal getSavingsPercentage() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal savings = compareAtPrice.subtract(unitPrice);
        return savings.divide(compareAtPrice, 4, BigDecimal.ROUND_HALF_UP)
                     .multiply(BigDecimal.valueOf(100));
    }

    public String getDisplayName() {
        if (variantName != null && !variantName.trim().isEmpty()) {
            return productName + " - " + variantName;
        }
        return productName;
    }

    public String getDisplaySku() {
        if (variantSku != null && !variantSku.trim().isEmpty()) {
            return variantSku;
        }
        return productSku;
    }

    public boolean canIncreaseQuantity(int maxQuantity) {
        return quantity < maxQuantity && isAvailable && !outOfStock;
    }

    public boolean canDecreaseQuantity() {
        return quantity > 1;
    }

    public void updateQuantity(int newQuantity) {
        if (newQuantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        this.quantity = newQuantity;
        calculateLineTotal();
        
        // Update cart totals if cart is present
        if (cart != null) {
            cart.recalculateTotals();
        }
    }

    public void incrementQuantity(int amount) {
        if (amount <= 0) return;
        updateQuantity(quantity + amount);
    }

    public void decrementQuantity(int amount) {
        if (amount <= 0) return;
        int newQuantity = Math.max(1, quantity - amount);
        updateQuantity(newQuantity);
    }

    public void updateAvailability(boolean available, boolean inStock) {
        this.isAvailable = available;
        this.outOfStock = !inStock;
        this.availabilityCheckedAt = LocalDateTime.now();
    }

    public boolean needsAvailabilityCheck() {
        return availabilityCheckedAt == null || 
               availabilityCheckedAt.isBefore(LocalDateTime.now().minusMinutes(15));
    }

    public void syncFromProduct(Product product, ProductVariant variant) {
        // Update product information
        this.productName = product.getName();
        this.productSku = product.getSku();
        this.unitPrice = variant != null ? variant.getPrice() : product.getPrice();
        this.compareAtPrice = variant != null ? variant.getCompareAtPrice() : product.getCompareAtPrice();
        this.productWeight = variant != null ? variant.getWeight() : product.getWeight();
        this.productWeightUnit = product.getWeightUnit();
        this.ageRestricted = product.getAgeRestricted();
        this.vendor = product.getVendor();
        this.productType = product.getProductType();
        
        if (product.getCategory() != null) {
            this.categoryName = product.getCategory().getName();
        }
        
        // Update variant information
        if (variant != null) {
            this.variantName = variant.getTitle();
            this.variantSku = variant.getSku();
            this.productImageUrl = variant.getImageUrl() != null ? 
                variant.getImageUrl() : product.getFeaturedImageUrl();
        } else {
            this.variantName = null;
            this.variantSku = null;
            this.productImageUrl = product.getFeaturedImageUrl();
        }
        
        this.productImageAltText = product.getFeaturedImageAltText();
        
        // Check availability
        boolean available = product.isAvailableForPurchase();
        boolean inStock = variant != null ? variant.isInStock() : product.isInStock();
        updateAvailability(available, inStock);
        
        // Recalculate totals
        calculateLineTotal();
    }

    public boolean requiresAgeVerification() {
        return Boolean.TRUE.equals(ageRestricted);
    }

    public boolean isEligibleForShipping() {
        return Boolean.TRUE.equals(requiresShipping) && isAvailable && !outOfStock;
    }

    public boolean isEligibleForTax() {
        return Boolean.TRUE.equals(isTaxable);
    }

    public String getFormattedUnitPrice() {
        return String.format("$%.2f CAD", unitPrice);
    }

    public String getFormattedLineTotal() {
        return String.format("$%.2f CAD", lineTotal);
    }

    public String getFormattedSavings() {
        if (!isOnSale()) return null;
        
        BigDecimal savings = getSavingsAmount();
        BigDecimal percentage = getSavingsPercentage();
        return String.format("Save $%.2f (%.0f%%)", savings, percentage);
    }

    @PrePersist
    @PreUpdate
    private void calculateTotals() {
        calculateLineTotal();
    }
}