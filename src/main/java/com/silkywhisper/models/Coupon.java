package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Coupon Entity for Silky Whisper Shop
 * Manages discount coupons with Canadian tax compliance and usage tracking
 */
@Entity
@Table(name = "coupons", indexes = {
    @Index(name = "idx_coupon_code", columnList = "code", unique = true),
    @Index(name = "idx_coupon_active", columnList = "is_active"),
    @Index(name = "idx_coupon_valid_dates", columnList = "valid_from, valid_until"),
    @Index(name = "idx_coupon_type", columnList = "discount_type"),
    @Index(name = "idx_coupon_usage", columnList = "usage_count")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon extends BaseEntity {

    // Basic Information
    @NotBlank(message = "Coupon code is required")
    @Size(max = 50, message = "Coupon code must not exceed 50 characters")
    @Column(name = "code", unique = true, nullable = false, length = 50)
    private String code;

    @Size(max = 255, message = "Name must not exceed 255 characters")
    @Column(name = "name")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    // Discount Configuration
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    @Builder.Default
    private DiscountType discountType = DiscountType.PERCENTAGE;

    @NotNull(message = "Discount value is required")
    @DecimalMin(value = "0.0", message = "Discount value must be positive")
    @Column(name = "discount_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;

    @Column(name = "max_discount_amount", precision = 10, scale = 2)
    private BigDecimal maxDiscountAmount;

    @Column(name = "min_order_amount", precision = 10, scale = 2)
    private BigDecimal minOrderAmount;

    // Validity Period
    @Column(name = "valid_from")
    private LocalDateTime validFrom;

    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    // Usage Limits
    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "usage_limit_per_customer")
    private Integer usageLimitPerCustomer;

    @Column(name = "usage_count")
    @Builder.Default
    private Integer usageCount = 0;

    @Column(name = "first_time_customer_only", nullable = false)
    @Builder.Default
    private Boolean firstTimeCustomerOnly = false;

    // Product/Category Restrictions
    @Column(name = "applies_to", length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AppliesTo appliesTo = AppliesTo.ALL;

    @Column(name = "product_ids", columnDefinition = "TEXT")
    private String productIds; // JSON array of product IDs

    @Column(name = "category_ids", columnDefinition = "TEXT")
    private String categoryIds; // JSON array of category IDs

    @Column(name = "collection_ids", columnDefinition = "TEXT")
    private String collectionIds; // JSON array of collection IDs

    @Column(name = "excluded_product_ids", columnDefinition = "TEXT")
    private String excludedProductIds; // JSON array of excluded product IDs

    // Customer Restrictions
    @Column(name = "customer_eligibility", length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private CustomerEligibility customerEligibility = CustomerEligibility.ALL;

    @Column(name = "eligible_customer_ids", columnDefinition = "TEXT")
    private String eligibleCustomerIds; // JSON array of customer IDs

    @Column(name = "eligible_customer_tags", columnDefinition = "TEXT")
    private String eligibleCustomerTags; // JSON array of customer tags

    // Canadian Tax Compliance
    @Column(name = "applies_before_tax", nullable = false)
    @Builder.Default
    private Boolean appliesBeforeTax = true;

    @Column(name = "tax_inclusive", nullable = false)
    @Builder.Default
    private Boolean taxInclusive = false;

    @Column(name = "ontario_compliance_notes", length = 500)
    private String ontarioComplianceNotes;

    // Shipping and Fees
    @Column(name = "free_shipping_coupon", nullable = false)
    @Builder.Default
    private Boolean freeShippingCoupon = false;

    @Column(name = "exclude_shipping_from_discount", nullable = false)
    @Builder.Default
    private Boolean excludeShippingFromDiscount = true;

    @Column(name = "combine_with_other_discounts", nullable = false)
    @Builder.Default
    private Boolean combineWithOtherDiscounts = false;

    // Marketing and Tracking
    @Column(name = "campaign_id", length = 100)
    private String campaignId;

    @Column(name = "source", length = 50)
    private String source; // "email", "social", "affiliate", etc.

    @Column(name = "utm_source", length = 100)
    private String utmSource;

    @Column(name = "utm_medium", length = 100)
    private String utmMedium;

    @Column(name = "utm_campaign", length = 100)
    private String utmCampaign;

    // Analytics
    @Column(name = "total_savings_generated", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalSavingsGenerated = BigDecimal.ZERO;

    @Column(name = "total_orders_with_coupon")
    @Builder.Default
    private Integer totalOrdersWithCoupon = 0;

    @Column(name = "conversion_rate", precision = 5, scale = 4)
    private BigDecimal conversionRate;

    @Column(name = "average_order_value", precision = 10, scale = 2)
    private BigDecimal averageOrderValue;

    // Auto-generation Settings
    @Column(name = "auto_generated", nullable = false)
    @Builder.Default
    private Boolean autoGenerated = false;

    @Column(name = "generation_template", length = 50)
    private String generationTemplate;

    @Column(name = "prefix", length = 20)
    private String prefix;

    @Column(name = "suffix", length = 20)
    private String suffix;

    // Notification Settings
    @Column(name = "send_usage_notifications", nullable = false)
    @Builder.Default
    private Boolean sendUsageNotifications = false;

    @Column(name = "notify_at_usage_percentage")
    @Builder.Default
    private Integer notifyAtUsagePercentage = 80;

    @Column(name = "last_notification_sent_at")
    private LocalDateTime lastNotificationSentAt;

    // Utility Methods
    public boolean isValid() {
        if (!isActive) return false;
        
        LocalDateTime now = LocalDateTime.now();
        
        if (validFrom != null && validFrom.isAfter(now)) return false;
        if (validUntil != null && validUntil.isBefore(now)) return false;
        
        return true;
    }

    public boolean hasUsageLeft() {
        if (usageLimit == null) return true;
        return usageCount < usageLimit;
    }

    public boolean canCustomerUse(Long customerId, int customerUsageCount) {
        if (!isValid() || !hasUsageLeft()) return false;
        
        if (usageLimitPerCustomer != null && customerUsageCount >= usageLimitPerCustomer) {
            return false;
        }
        
        return true;
    }

    public BigDecimal calculateDiscount(BigDecimal orderSubtotal) {
        if (orderSubtotal == null || orderSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        
        // Check minimum order amount
        if (minOrderAmount != null && orderSubtotal.compareTo(minOrderAmount) < 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal discount = BigDecimal.ZERO;
        
        switch (discountType) {
            case PERCENTAGE:
                discount = orderSubtotal.multiply(discountValue.divide(new BigDecimal("100")));
                break;
            case FIXED_AMOUNT:
                discount = discountValue;
                break;
            case BUY_X_GET_Y:
                // This would need more complex logic based on cart items
                discount = BigDecimal.ZERO;
                break;
        }
        
        // Apply maximum discount limit
        if (maxDiscountAmount != null && discount.compareTo(maxDiscountAmount) > 0) {
            discount = maxDiscountAmount;
        }
        
        // Ensure discount doesn't exceed order total
        if (discount.compareTo(orderSubtotal) > 0) {
            discount = orderSubtotal;
        }
        
        return discount;
    }

    public void incrementUsage(BigDecimal discountAmount) {
        this.usageCount = (this.usageCount != null ? this.usageCount : 0) + 1;
        this.totalOrdersWithCoupon = (this.totalOrdersWithCoupon != null ? this.totalOrdersWithCoupon : 0) + 1;
        
        if (discountAmount != null) {
            this.totalSavingsGenerated = this.totalSavingsGenerated.add(discountAmount);
        }
        
        // Check if usage limit reached
        if (usageLimit != null && usageCount >= usageLimit) {
            this.isActive = false;
        }
    }

    public boolean isExpired() {
        return validUntil != null && validUntil.isBefore(LocalDateTime.now());
    }

    public boolean isExpiringSoon(int days) {
        if (validUntil == null) return false;
        return validUntil.isBefore(LocalDateTime.now().plusDays(days));
    }

    public int getRemainingUses() {
        if (usageLimit == null) return Integer.MAX_VALUE;
        return Math.max(0, usageLimit - usageCount);
    }

    public double getUsagePercentage() {
        if (usageLimit == null || usageLimit == 0) return 0.0;
        return (double) usageCount / usageLimit * 100.0;
    }

    public boolean needsUsageNotification() {
        if (!sendUsageNotifications) return false;
        if (notifyAtUsagePercentage == null) return false;
        if (lastNotificationSentAt != null) return false; // Already notified
        
        return getUsagePercentage() >= notifyAtUsagePercentage;
    }

    public void markNotificationSent() {
        this.lastNotificationSentAt = LocalDateTime.now();
    }

    public String getFormattedDiscount() {
        switch (discountType) {
            case PERCENTAGE:
                return discountValue.intValue() + "% off";
            case FIXED_AMOUNT:
                return "$" + discountValue + " CAD off";
            case BUY_X_GET_Y:
                return "Buy X Get Y";
            default:
                return "Discount";
        }
    }

    public String getValidityPeriod() {
        if (validFrom == null && validUntil == null) {
            return "No expiration";
        }
        
        if (validFrom != null && validUntil != null) {
            return "Valid from " + validFrom.toLocalDate() + " to " + validUntil.toLocalDate();
        }
        
        if (validUntil != null) {
            return "Valid until " + validUntil.toLocalDate();
        }
        
        return "Valid from " + validFrom.toLocalDate();
    }

    public static String generateCouponCode(String prefix, String suffix) {
        String random = java.util.UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();
        
        StringBuilder code = new StringBuilder();
        if (prefix != null) code.append(prefix);
        code.append(random);
        if (suffix != null) code.append(suffix);
        
        return code.toString();
    }

    // Enums
    public enum DiscountType {
        PERCENTAGE("Percentage"),
        FIXED_AMOUNT("Fixed Amount"),
        BUY_X_GET_Y("Buy X Get Y"),
        FREE_SHIPPING("Free Shipping");

        private final String displayName;

        DiscountType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum AppliesTo {
        ALL("All Products"),
        SPECIFIC_PRODUCTS("Specific Products"),
        SPECIFIC_CATEGORIES("Specific Categories"),
        SPECIFIC_COLLECTIONS("Specific Collections");

        private final String displayName;

        AppliesTo(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum CustomerEligibility {
        ALL("All Customers"),
        SPECIFIC_CUSTOMERS("Specific Customers"),
        CUSTOMER_TAGS("Customer Tags"),
        FIRST_TIME_ONLY("First Time Customers"),
        RETURNING_ONLY("Returning Customers");

        private final String displayName;

        CustomerEligibility(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processCoupon() {
        // Auto-generate code if not provided and auto-generation is enabled
        if (autoGenerated && (code == null || code.trim().isEmpty())) {
            code = generateCouponCode(prefix, suffix);
        }
        
        // Ensure code is uppercase
        if (code != null) {
            code = code.toUpperCase().replaceAll("\\s+", "");
        }
        
        // Set name if not provided
        if (name == null && code != null) {
            name = "Coupon " + code;
        }
        
        // For free shipping coupons, set appropriate flags
        if (discountType == DiscountType.FREE_SHIPPING) {
            freeShippingCoupon = true;
            excludeShippingFromDiscount = false;
        }
        
        // Deactivate if expired
        if (isExpired() && isActive) {
            isActive = false;
        }
    }
}