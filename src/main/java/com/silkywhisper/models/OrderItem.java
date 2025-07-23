package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

/**
 * OrderItem Entity for Silky Whisper Shop
 * Represents individual line items within an order with product details and pricing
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

    // Fulfillment
    @Column(name = "quantity_fulfilled")
    @Builder.Default
    private Integer quantityFulfilled = 0;

    @Column(name = "quantity_refunded")
    @Builder.Default
    private Integer quantityRefunded = 0;

    @Column(name = "fulfillment_service", length = 50)
    private String fulfillmentService;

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

    @PrePersist
    @PreUpdate
    private void calculateTotals() {
        calculateLineTotal();
    }
}