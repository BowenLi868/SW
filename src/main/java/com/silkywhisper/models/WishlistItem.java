package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Wishlist Item Entity for Silky Whisper Shop
 * Represents individual products in user wishlists with privacy and Canadian compliance
 */
@Entity
@Table(name = "wishlist_items", indexes = {
    @Index(name = "idx_wishlist_item_wishlist", columnList = "wishlist_id"),
    @Index(name = "idx_wishlist_item_product", columnList = "product_id"),
    @Index(name = "idx_wishlist_item_variant", columnList = "product_variant_id"),
    @Index(name = "idx_wishlist_item_added", columnList = "added_at"),
    @Index(name = "idx_wishlist_item_priority", columnList = "priority")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistItem extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wishlist_id", nullable = false)
    private Wishlist wishlist;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    // Item Details
    @Column(name = "added_at", nullable = false)
    @Builder.Default
    private LocalDateTime addedAt = LocalDateTime.now();

    @Column(name = "priority")
    @Builder.Default
    private Integer priority = 1; // 1=low, 2=medium, 3=high

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_level", length = 10)
    @Builder.Default
    private PriorityLevel priorityLevel = PriorityLevel.MEDIUM;

    // Product snapshot (captured when added to wishlist)
    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_sku", length = 50)
    private String productSku;

    @Column(name = "variant_name", length = 255)
    private String variantName;

    @Column(name = "variant_sku", length = 50)
    private String variantSku;

    @Column(name = "price_when_added", precision = 10, scale = 2)
    private BigDecimal priceWhenAdded;

    @Column(name = "current_price", precision = 10, scale = 2)
    private BigDecimal currentPrice;

    @Column(name = "compare_at_price", precision = 10, scale = 2)
    private BigDecimal compareAtPrice;

    @Column(name = "product_image_url", length = 500)
    private String productImageUrl;

    @Column(name = "product_image_alt_text", length = 255)
    private String productImageAltText;

    // Availability tracking
    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    @Column(name = "in_stock", nullable = false)
    @Builder.Default
    private Boolean inStock = true;

    @Column(name = "availability_checked_at")
    private LocalDateTime availabilityCheckedAt;

    // Price tracking
    @Column(name = "price_dropped", nullable = false)
    @Builder.Default
    private Boolean priceDropped = false;

    @Column(name = "price_drop_amount", precision = 10, scale = 2)
    private BigDecimal priceDropAmount;

    @Column(name = "price_drop_percentage", precision = 5, scale = 2)
    private BigDecimal priceDropPercentage;

    @Column(name = "on_sale", nullable = false)
    @Builder.Default
    private Boolean onSale = false;

    @Column(name = "last_price_check_at")
    private LocalDateTime lastPriceCheckAt;

    // User interaction
    @Size(max = 500, message = "Notes must not exceed 500 characters")
    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "view_count")
    @Builder.Default
    private Integer viewCount = 0;

    @Column(name = "last_viewed_at")
    private LocalDateTime lastViewedAt;

    @Column(name = "move_to_cart_count")
    @Builder.Default
    private Integer moveToCartCount = 0;

    @Column(name = "last_moved_to_cart_at")
    private LocalDateTime lastMovedToCartAt;

    // Privacy and Adult Content
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = false;

    @Column(name = "hide_from_sharing", nullable = false)
    @Builder.Default
    private Boolean hideFromSharing = false;

    @Column(name = "is_private_note", nullable = false)
    @Builder.Default
    private Boolean isPrivateNote = false;

    // Gift Registry Features
    @Column(name = "is_purchased_by_someone", nullable = false)
    @Builder.Default
    private Boolean isPurchasedBySomeone = false;

    @Column(name = "purchased_at")
    private LocalDateTime purchasedAt;

    @Column(name = "purchased_by_name", length = 100)
    private String purchasedByName;

    @Column(name = "quantity_needed")
    @Builder.Default
    private Integer quantityNeeded = 1;

    @Column(name = "quantity_purchased")
    @Builder.Default
    private Integer quantityPurchased = 0;

    // Notification preferences
    @Column(name = "notify_on_price_drop", nullable = false)
    @Builder.Default
    private Boolean notifyOnPriceDrop = true;

    @Column(name = "notify_on_back_in_stock", nullable = false)
    @Builder.Default
    private Boolean notifyOnBackInStock = true;

    @Column(name = "notify_on_sale", nullable = false)
    @Builder.Default
    private Boolean notifyOnSale = true;

    // Custom attributes for special occasions
    @Size(max = 100, message = "Occasion must not exceed 100 characters")
    @Column(name = "occasion", length = 100)
    private String occasion; // "Birthday", "Anniversary", "Valentine's Day", etc.

    @Column(name = "target_date")
    private LocalDateTime targetDate;

    @Size(max = 500, message = "Special instructions must not exceed 500 characters")
    @Column(name = "special_instructions", length = 500)
    private String specialInstructions;

    // Utility Methods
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

    public BigDecimal getEffectivePrice() {
        if (productVariant != null && productVariant.getPrice() != null) {
            return productVariant.getPrice();
        }
        return product != null ? product.getPrice() : currentPrice;
    }

    public boolean hasPriceDropped() {
        return priceDropped && priceDropAmount != null && 
               priceDropAmount.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isCurrentlyOnSale() {
        if (productVariant != null) {
            return productVariant.isOnSale();
        }
        return product != null ? product.isOnSale() : onSale;
    }

    public boolean isAvailableForPurchase() {
        if (productVariant != null) {
            return isAvailable && productVariant.isAvailableForPurchase();
        }
        return isAvailable && product != null && product.isAvailableForPurchase();
    }

    public boolean requiresAgeVerification() {
        return Boolean.TRUE.equals(ageRestricted);
    }

    public boolean canBeSharedPublicly() {
        return !hideFromSharing && (!ageRestricted || 
               (wishlist != null && !wishlist.getHideAdultContentFromSharing()));
    }

    public void updateFromProduct() {
        if (product == null) return;

        // Update basic product information
        this.productName = product.getName();
        this.productSku = product.getSku();
        this.ageRestricted = product.getAgeRestricted();
        this.productImageUrl = product.getFeaturedImageUrl();
        this.productImageAltText = product.getFeaturedImageAltText();

        // Update variant information if applicable
        if (productVariant != null) {
            this.variantName = productVariant.getTitle();
            this.variantSku = productVariant.getSku();
            this.currentPrice = productVariant.getPrice();
            this.compareAtPrice = productVariant.getCompareAtPrice();
            this.inStock = productVariant.isInStock();
            this.isAvailable = productVariant.isAvailableForPurchase();
            
            // Use variant image if available
            if (productVariant.getImageUrl() != null) {
                this.productImageUrl = productVariant.getImageUrl();
                this.productImageAltText = productVariant.getImageAltText();
            }
        } else {
            this.currentPrice = product.getPrice();
            this.compareAtPrice = product.getCompareAtPrice();
            this.inStock = product.isInStock();
            this.isAvailable = product.isAvailableForPurchase();
        }

        // Check for price drops
        checkForPriceDrop();
        
        // Update sale status
        this.onSale = isCurrentlyOnSale();
        this.availabilityCheckedAt = LocalDateTime.now();
        this.lastPriceCheckAt = LocalDateTime.now();
    }

    public void checkForPriceDrop() {
        if (priceWhenAdded != null && currentPrice != null) {
            if (currentPrice.compareTo(priceWhenAdded) < 0) {
                this.priceDropped = true;
                this.priceDropAmount = priceWhenAdded.subtract(currentPrice);
                this.priceDropPercentage = priceDropAmount
                    .divide(priceWhenAdded, 4, BigDecimal.ROUND_HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
            } else {
                this.priceDropped = false;
                this.priceDropAmount = null;
                this.priceDropPercentage = null;
            }
        }
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0 : this.viewCount) + 1;
        this.lastViewedAt = LocalDateTime.now();
    }

    public void recordMoveToCart() {
        this.moveToCartCount = (this.moveToCartCount == null ? 0 : this.moveToCartCount) + 1;
        this.lastMovedToCartAt = LocalDateTime.now();
    }

    public void markAsPurchased(String purchaserName, int quantity) {
        this.isPurchasedBySomeone = true;
        this.purchasedAt = LocalDateTime.now();
        this.purchasedByName = purchaserName;
        this.quantityPurchased = Math.min(quantityNeeded, 
            (this.quantityPurchased == null ? 0 : this.quantityPurchased) + quantity);
    }

    public void markAsUnpurchased() {
        this.isPurchasedBySomeone = false;
        this.purchasedAt = null;
        this.purchasedByName = null;
        this.quantityPurchased = 0;
    }

    public boolean isFullyPurchased() {
        return quantityPurchased != null && quantityNeeded != null && 
               quantityPurchased >= quantityNeeded;
    }

    public int getRemainingQuantityNeeded() {
        if (quantityNeeded == null) return 0;
        if (quantityPurchased == null) return quantityNeeded;
        return Math.max(0, quantityNeeded - quantityPurchased);
    }

    public void setPriority(PriorityLevel level) {
        this.priorityLevel = level;
        this.priority = level.getValue();
    }

    public void enablePrivateMode() {
        this.hideFromSharing = true;
        this.isPrivateNote = true;
    }

    public void disablePrivateMode() {
        this.hideFromSharing = false;
        this.isPrivateNote = false;
    }

    public boolean needsAvailabilityCheck() {
        return availabilityCheckedAt == null || 
               availabilityCheckedAt.isBefore(LocalDateTime.now().minusHours(6));
    }

    public boolean needsPriceCheck() {
        return lastPriceCheckAt == null || 
               lastPriceCheckAt.isBefore(LocalDateTime.now().minusHours(1));
    }

    public String getPriorityDisplay() {
        return priorityLevel != null ? priorityLevel.getDisplayName() : "Medium";
    }

    public String getFormattedCurrentPrice() {
        return currentPrice != null ? String.format("$%.2f CAD", currentPrice) : "Price not available";
    }

    public String getFormattedPriceWhenAdded() {
        return priceWhenAdded != null ? String.format("$%.2f CAD", priceWhenAdded) : "Unknown";
    }

    public String getFormattedSavings() {
        if (!hasPriceDropped()) return null;
        
        return String.format("Save $%.2f (%.1f%%)", priceDropAmount, priceDropPercentage);
    }

    public String getAvailabilityStatus() {
        if (!isAvailable) return "Discontinued";
        if (!inStock) return "Out of Stock";
        return "Available";
    }

    public boolean isTargetDateApproaching() {
        if (targetDate == null) return false;
        
        LocalDateTime oneWeekFromNow = LocalDateTime.now().plusWeeks(1);
        return targetDate.isBefore(oneWeekFromNow);
    }

    // Priority Level Enum
    public enum PriorityLevel {
        LOW("Low", 1),
        MEDIUM("Medium", 2),
        HIGH("High", 3),
        URGENT("Urgent", 4);

        private final String displayName;
        private final int value;

        PriorityLevel(String displayName, int value) {
            this.displayName = displayName;
            this.value = value;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getValue() {
            return value;
        }
    }

    @PrePersist
    @PreUpdate
    private void updateTimestamps() {
        if (addedAt == null) {
            addedAt = LocalDateTime.now();
        }
        
        // Set price when added if not set
        if (priceWhenAdded == null && currentPrice != null) {
            priceWhenAdded = currentPrice;
        }
        
        // Auto-hide adult content from sharing by default
        if (Boolean.TRUE.equals(ageRestricted) && hideFromSharing == null) {
            hideFromSharing = true;
        }
    }
}