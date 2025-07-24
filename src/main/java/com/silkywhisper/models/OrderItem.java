package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Order Item Entity for Silky Whisper Shop
 * Represents individual products within an order with pricing and fulfillment tracking
 */
@Entity
@Table(name = "order_items", indexes = {
    @Index(name = "idx_order_item_order", columnList = "order_id"),
    @Index(name = "idx_order_item_product", columnList = "product_id"),
    @Index(name = "idx_order_item_variant", columnList = "product_variant_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    // Product Details (captured at time of order)
    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_sku", length = 50)
    private String productSku;

    @Column(name = "variant_name", length = 255)
    private String variantName;

    @Column(name = "variant_sku", length = 50)
    private String variantSku;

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

    @NotNull(message = "Line total is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Line total must be greater than 0")
    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "line_discount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal lineDiscount = BigDecimal.ZERO;

    // Product Properties (captured at time of order)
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

    // Fulfillment Status
    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment_status", nullable = false, length = 30)
    @Builder.Default
    private FulfillmentStatus fulfillmentStatus = FulfillmentStatus.UNFULFILLED;

    @Column(name = "quantity_fulfilled")
    @Builder.Default
    private Integer quantityFulfilled = 0;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Size(max = 255, message = "Tracking number must not exceed 255 characters")
    @Column(name = "tracking_number", length = 255)
    private String trackingNumber;

    // Return and refund tracking
    @Column(name = "returned_quantity")
    @Builder.Default
    private Integer returnedQuantity = 0;

    @Column(name = "refunded_quantity")
    @Builder.Default
    private Integer refundedQuantity = 0;

    @Column(name = "refunded_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(name = "return_reason", length = 500)
    private String returnReason;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    // Age restriction and adult content
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = false;

    // Inventory tracking
    @Column(name = "reserved_inventory", nullable = false)
    @Builder.Default
    private Boolean reservedInventory = false;

    @Column(name = "inventory_reserved_at")
    private LocalDateTime inventoryReservedAt;

    @Column(name = "inventory_committed_at")
    private LocalDateTime inventoryCommittedAt;

    // Product Image (captured at time of order)
    @Column(name = "product_image_url", length = 500)
    private String productImageUrl;

    @Column(name = "product_image_alt_text", length = 255)
    private String productImageAltText;

    // Custom Properties and Options
    @Column(name = "custom_properties", columnDefinition = "TEXT")
    private String customProperties; // JSON string for custom options

    @Column(name = "gift_message", length = 500)
    private String giftMessage;

    @Column(name = "is_gift", nullable = false)
    @Builder.Default
    private Boolean isGift = false;

    // Vendor Information
    @Column(name = "vendor", length = 100)
    private String vendor;

    @Column(name = "product_type", length = 100)
    private String productType;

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

    public boolean isFullyFulfilled() {
        return quantityFulfilled != null && quantityFulfilled.equals(quantity);
    }

    public boolean isPartiallyFulfilled() {
        return quantityFulfilled != null && quantityFulfilled > 0 && quantityFulfilled < quantity;
    }

    public boolean isFullyRefunded() {
        return quantityRefunded != null && quantityRefunded.equals(quantity);
    }

    public boolean isPartiallyRefunded() {
        return quantityRefunded != null && quantityRefunded > 0 && quantityRefunded < quantity;
    }

    public int getQuantityPending() {
        return quantity - (quantityFulfilled != null ? quantityFulfilled : 0);
    }

    public BigDecimal getRefundableAmount() {
        int refundableQuantity = quantity - (quantityRefunded != null ? quantityRefunded : 0);
        if (refundableQuantity <= 0) return BigDecimal.ZERO;
        
        BigDecimal unitRefundAmount = lineTotal.divide(BigDecimal.valueOf(quantity), 2, BigDecimal.ROUND_HALF_UP);
        return unitRefundAmount.multiply(BigDecimal.valueOf(refundableQuantity));
    }

    public boolean isOnSale() {
        return compareAtPrice != null && unitPrice.compareTo(compareAtPrice) < 0;
    }

    public BigDecimal getSavingsAmount() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal savings = compareAtPrice.subtract(unitPrice);
        return savings.multiply(BigDecimal.valueOf(quantity));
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

    public void fulfill(int quantityToFulfill) {
        if (quantityToFulfill <= 0) return;
        
        int currentFulfilled = quantityFulfilled != null ? quantityFulfilled : 0;
        int maxFulfillable = quantity - currentFulfilled;
        
        if (quantityToFulfill > maxFulfillable) {
            quantityToFulfill = maxFulfillable;
        }
        
        this.quantityFulfilled = currentFulfilled + quantityToFulfill;
    }

    public void refund(int quantityToRefund) {
        if (quantityToRefund <= 0) return;
        
        int currentRefunded = quantityRefunded != null ? quantityRefunded : 0;
        int maxRefundable = quantity - currentRefunded;
        
        if (quantityToRefund > maxRefundable) {
            quantityToRefund = maxRefundable;
        }
        
        this.quantityRefunded = currentRefunded + quantityToRefund;
    }

    // Fulfillment Status Enum
    public enum FulfillmentStatus {
        UNFULFILLED("Unfulfilled"),
        PARTIALLY_FULFILLED("Partially Fulfilled"),
        FULFILLED("Fulfilled"),
        SHIPPED("Shipped"),
        DELIVERED("Delivered"),
        RETURNED("Returned"),
        REFUNDED("Refunded"),
        CANCELLED("Cancelled");

        private final String displayName;

        FulfillmentStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isCompleted() {
            return this == FULFILLED || this == DELIVERED;
        }

        public boolean canBeShipped() {
            return this == UNFULFILLED || this == PARTIALLY_FULFILLED;
        }

        public boolean canBeReturned() {
            return this == DELIVERED || this == FULFILLED;
        }
    }

    // Enhanced utility methods
    public boolean requiresAgeVerification() {
        return Boolean.TRUE.equals(ageRestricted);
    }

    public boolean isEligibleForShipping() {
        return Boolean.TRUE.equals(requiresShipping);
    }

    public boolean isEligibleForTax() {
        return Boolean.TRUE.equals(isTaxable);
    }

    public boolean canBeFulfilled() {
        return fulfillmentStatus.canBeShipped() && quantityFulfilled < quantity;
    }

    public boolean canBeReturned() {
        return fulfillmentStatus.canBeReturned() && returnedQuantity < quantity;
    }

    public Integer getQuantityAvailableForReturn() {
        return quantity - returnedQuantity;
    }

    public Integer getQuantityAvailableForRefund() {
        return quantity - refundedQuantity;
    }

    public boolean isPartiallyReturned() {
        return returnedQuantity > 0 && returnedQuantity < quantity;
    }

    public boolean isFullyReturned() {
        return returnedQuantity >= quantity;
    }

    // Fulfill specific quantity
    public void fulfill(int quantityToFulfill) {
        if (quantityToFulfill <= 0) {
            throw new IllegalArgumentException("Quantity to fulfill must be positive");
        }
        
        int availableForFulfillment = quantity - quantityFulfilled;
        if (quantityToFulfill > availableForFulfillment) {
            throw new IllegalArgumentException("Cannot fulfill more than available quantity");
        }
        
        this.quantityFulfilled += quantityToFulfill;
        
        if (isFullyFulfilled()) {
            this.fulfillmentStatus = FulfillmentStatus.FULFILLED;
        } else {
            this.fulfillmentStatus = FulfillmentStatus.PARTIALLY_FULFILLED;
        }
    }

    // Return specific quantity
    public void returnItem(int quantityToReturn, String reason) {
        if (quantityToReturn <= 0) {
            throw new IllegalArgumentException("Quantity to return must be positive");
        }
        
        int availableForReturn = getQuantityAvailableForReturn();
        if (quantityToReturn > availableForReturn) {
            throw new IllegalArgumentException("Cannot return more than available quantity");
        }
        
        this.returnedQuantity += quantityToReturn;
        this.returnReason = reason;
        this.returnedAt = LocalDateTime.now();
        
        if (isFullyReturned()) {
            this.fulfillmentStatus = FulfillmentStatus.RETURNED;
        }
    }

    // Refund specific quantity with amount
    public void refund(int quantityToRefund, BigDecimal refundAmount) {
        if (quantityToRefund <= 0) {
            throw new IllegalArgumentException("Quantity to refund must be positive");
        }
        
        int availableForRefund = getQuantityAvailableForRefund();
        if (quantityToRefund > availableForRefund) {
            throw new IllegalArgumentException("Cannot refund more than available quantity");
        }
        
        this.refundedQuantity += quantityToRefund;
        this.refundedAmount = this.refundedAmount.add(refundAmount);
        this.refundedAt = LocalDateTime.now();
        
        if (refundedQuantity >= quantity) {
            this.fulfillmentStatus = FulfillmentStatus.REFUNDED;
        }
    }

    public void reserveInventory() {
        this.reservedInventory = true;
        this.inventoryReservedAt = LocalDateTime.now();
    }

    public void commitInventory() {
        this.inventoryCommittedAt = LocalDateTime.now();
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

    public BigDecimal getSavingsPercentage() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal savings = compareAtPrice.subtract(unitPrice);
        return savings.divide(compareAtPrice, 4, BigDecimal.ROUND_HALF_UP)
                     .multiply(BigDecimal.valueOf(100));
    }

    @PrePersist
    @PreUpdate
    private void calculateTotals() {
        calculateLineTotal();
    }

    // Sync product information from current product data
    public void syncFromProduct(Product product, ProductVariant variant) {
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
        calculateLineTotal();
    }
}