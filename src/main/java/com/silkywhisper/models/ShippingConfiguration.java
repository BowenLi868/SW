package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Shipping Configuration Entity for Silky Whisper Shop
 * Implements configurable shipping rates, free shipping thresholds, and pickup options
 * Admin-configurable settings for Canadian e-commerce operations
 */
@Entity
@Table(name = "shipping_configurations", indexes = {
    @Index(name = "idx_shipping_config_active", columnList = "is_active")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShippingConfiguration extends BaseEntity {

    // Free Shipping Configuration
    @NotNull(message = "Free shipping threshold is required")
    @DecimalMin(value = "0.0", message = "Free shipping threshold must be 0 or greater")
    @Column(name = "free_shipping_threshold", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal freeShippingThreshold = BigDecimal.valueOf(75.00); // $75 CAD default

    @Column(name = "free_shipping_enabled", nullable = false)
    @Builder.Default
    private Boolean freeShippingEnabled = true;

    @Size(max = 255, message = "Free shipping message must not exceed 255 characters")
    @Column(name = "free_shipping_message")
    @Builder.Default
    private String freeShippingMessage = "Free shipping on orders over $75!";

    // Standard Shipping Configuration
    @NotNull(message = "Standard shipping rate is required")
    @DecimalMin(value = "0.0", message = "Standard shipping rate must be 0 or greater")
    @Column(name = "standard_shipping_rate", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal standardShippingRate = BigDecimal.valueOf(9.99);

    @Size(max = 100, message = "Standard shipping name must not exceed 100 characters")
    @Column(name = "standard_shipping_name", length = 100)
    @Builder.Default
    private String standardShippingName = "Standard Shipping";

    @Size(max = 255, message = "Standard shipping description must not exceed 255 characters")
    @Column(name = "standard_shipping_description")
    @Builder.Default
    private String standardShippingDescription = "5-7 business days delivery";

    @Column(name = "standard_shipping_min_days")
    @Builder.Default
    private Integer standardShippingMinDays = 5;

    @Column(name = "standard_shipping_max_days")
    @Builder.Default
    private Integer standardShippingMaxDays = 7;

    // Expedited Shipping Configuration
    @DecimalMin(value = "0.0", message = "Expedited shipping rate must be 0 or greater")
    @Column(name = "expedited_shipping_rate", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal expeditedShippingRate = BigDecimal.valueOf(19.99);

    @Column(name = "expedited_shipping_enabled", nullable = false)
    @Builder.Default
    private Boolean expeditedShippingEnabled = true;

    @Size(max = 100, message = "Expedited shipping name must not exceed 100 characters")
    @Column(name = "expedited_shipping_name", length = 100)
    @Builder.Default
    private String expeditedShippingName = "Express Shipping";

    @Size(max = 255, message = "Expedited shipping description must not exceed 255 characters")
    @Column(name = "expedited_shipping_description")
    @Builder.Default
    private String expeditedShippingDescription = "2-3 business days delivery";

    @Column(name = "expedited_shipping_min_days")
    @Builder.Default
    private Integer expeditedShippingMinDays = 2;

    @Column(name = "expedited_shipping_max_days")
    @Builder.Default
    private Integer expeditedShippingMaxDays = 3;

    // Pickup Configuration
    @Column(name = "pickup_enabled", nullable = false)
    @Builder.Default
    private Boolean pickupEnabled = true;

    @Size(max = 100, message = "Pickup name must not exceed 100 characters")
    @Column(name = "pickup_name", length = 100)
    @Builder.Default
    private String pickupName = "Store Pickup";

    @Size(max = 255, message = "Pickup description must not exceed 255 characters")
    @Column(name = "pickup_description")
    @Builder.Default
    private String pickupDescription = "Pick up your order at our store location";

    @DecimalMin(value = "0.0", message = "Pickup handling fee must be 0 or greater")
    @Column(name = "pickup_handling_fee", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal pickupHandlingFee = BigDecimal.ZERO; // Free pickup by default

    // Pickup Location Information
    @Size(max = 255, message = "Pickup address must not exceed 255 characters")
    @Column(name = "pickup_address")
    private String pickupAddress;

    @Size(max = 100, message = "Pickup city must not exceed 100 characters")
    @Column(name = "pickup_city", length = 100)
    private String pickupCity;

    @Size(max = 10, message = "Pickup province must not exceed 10 characters")
    @Column(name = "pickup_province", length = 10)
    private String pickupProvince;

    @Size(max = 20, message = "Pickup postal code must not exceed 20 characters")
    @Column(name = "pickup_postal_code", length = 20)
    private String pickupPostalCode;

    @Size(max = 20, message = "Pickup phone must not exceed 20 characters")
    @Column(name = "pickup_phone", length = 20)
    private String pickupPhone;

    @Size(max = 100, message = "Pickup email must not exceed 100 characters")
    @Column(name = "pickup_email", length = 100)
    private String pickupEmail;

    // Pickup Hours and Instructions
    @Column(name = "pickup_instructions", columnDefinition = "TEXT")
    private String pickupInstructions;

    @Column(name = "pickup_preparation_time_hours")
    @Builder.Default
    private Integer pickupPreparationTimeHours = 2; // 2 hours to prepare order

    @Size(max = 500, message = "Pickup hours must not exceed 500 characters")
    @Column(name = "pickup_hours", length = 500)
    private String pickupHours; // JSON string for flexible hours storage

    // Weight-based Shipping
    @Column(name = "weight_based_shipping_enabled", nullable = false)
    @Builder.Default
    private Boolean weightBasedShippingEnabled = false;

    @DecimalMin(value = "0.0", message = "Weight threshold must be 0 or greater")
    @Column(name = "weight_threshold_kg", precision = 8, scale = 3)
    private BigDecimal weightThresholdKg;

    @DecimalMin(value = "0.0", message = "Additional weight rate must be 0 or greater")
    @Column(name = "additional_weight_rate", precision = 10, scale = 2)
    private BigDecimal additionalWeightRate;

    // Geographic Restrictions
    @Column(name = "restrict_to_canada", nullable = false)
    @Builder.Default
    private Boolean restrictToCanada = true;

    @Column(name = "restricted_provinces", length = 500)
    private String restrictedProvinces; // Comma-separated list of restricted provinces

    @Column(name = "po_box_shipping_allowed", nullable = false)
    @Builder.Default
    private Boolean poBoxShippingAllowed = false; // Disallow PO Box for adult products

    // Discreet Packaging Options
    @Column(name = "discreet_packaging_default", nullable = false)
    @Builder.Default
    private Boolean discreetPackagingDefault = true;

    @Column(name = "discreet_packaging_fee", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal discreetPackagingFee = BigDecimal.ZERO;

    @Size(max = 100, message = "Discreet sender name must not exceed 100 characters")
    @Column(name = "discreet_sender_name", length = 100)
    @Builder.Default
    private String discreetSenderName = "Online Retail";

    // Administrative Settings
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "last_updated_by", length = 100)
    private String lastUpdatedBy;

    // Business Rules Methods
    public boolean qualifiesForFreeShipping(BigDecimal orderSubtotal) {
        if (!freeShippingEnabled || orderSubtotal == null) {
            return false;
        }
        return orderSubtotal.compareTo(freeShippingThreshold) >= 0;
    }

    public BigDecimal calculateShippingCost(BigDecimal orderSubtotal, BigDecimal totalWeight, 
                                          ShippingMethod shippingMethod) {
        // Free shipping check
        if (qualifiesForFreeShipping(orderSubtotal) && shippingMethod != ShippingMethod.STORE_PICKUP) {
            return BigDecimal.ZERO;
        }

        return switch (shippingMethod) {
            case STANDARD_SHIPPING -> calculateStandardShippingCost(totalWeight);
            case EXPEDITED_SHIPPING -> calculateExpeditedShippingCost(totalWeight);
            case STORE_PICKUP -> pickupHandlingFee != null ? pickupHandlingFee : BigDecimal.ZERO;
        };
    }

    private BigDecimal calculateStandardShippingCost(BigDecimal totalWeight) {
        BigDecimal baseCost = standardShippingRate;
        return addWeightBasedCost(baseCost, totalWeight);
    }

    private BigDecimal calculateExpeditedShippingCost(BigDecimal totalWeight) {
        if (!expeditedShippingEnabled) {
            return calculateStandardShippingCost(totalWeight);
        }
        BigDecimal baseCost = expeditedShippingRate;
        return addWeightBasedCost(baseCost, totalWeight);
    }

    private BigDecimal addWeightBasedCost(BigDecimal baseCost, BigDecimal totalWeight) {
        if (!weightBasedShippingEnabled || totalWeight == null || 
            weightThresholdKg == null || additionalWeightRate == null) {
            return baseCost;
        }

        if (totalWeight.compareTo(weightThresholdKg) > 0) {
            BigDecimal excessWeight = totalWeight.subtract(weightThresholdKg);
            BigDecimal additionalCost = excessWeight.multiply(additionalWeightRate);
            return baseCost.add(additionalCost);
        }

        return baseCost;
    }

    public String getShippingMethodDescription(ShippingMethod shippingMethod) {
        return switch (shippingMethod) {
            case STANDARD_SHIPPING -> standardShippingDescription;
            case EXPEDITED_SHIPPING -> expeditedShippingDescription;
            case STORE_PICKUP -> pickupDescription;
        };
    }

    public String getShippingMethodName(ShippingMethod shippingMethod) {
        return switch (shippingMethod) {
            case STANDARD_SHIPPING -> standardShippingName;
            case EXPEDITED_SHIPPING -> expeditedShippingName;
            case STORE_PICKUP -> pickupName;
        };
    }

    public String getDeliveryTimeframe(ShippingMethod shippingMethod) {
        return switch (shippingMethod) {
            case STANDARD_SHIPPING -> 
                String.format("%d-%d business days", standardShippingMinDays, standardShippingMaxDays);
            case EXPEDITED_SHIPPING -> 
                String.format("%d-%d business days", expeditedShippingMinDays, expeditedShippingMaxDays);
            case STORE_PICKUP -> 
                String.format("Ready in %d hours", pickupPreparationTimeHours);
        };
    }

    public boolean isShippingMethodAvailable(ShippingMethod shippingMethod) {
        return switch (shippingMethod) {
            case STANDARD_SHIPPING -> true; // Always available
            case EXPEDITED_SHIPPING -> expeditedShippingEnabled;
            case STORE_PICKUP -> pickupEnabled;
        };
    }

    public String getFullPickupAddress() {
        StringBuilder address = new StringBuilder();
        if (pickupAddress != null) address.append(pickupAddress);
        if (pickupCity != null) address.append(", ").append(pickupCity);
        if (pickupProvince != null) address.append(", ").append(pickupProvince);
        if (pickupPostalCode != null) address.append(" ").append(pickupPostalCode);
        return address.toString().trim();
    }

    public BigDecimal getAmountNeededForFreeShipping(BigDecimal currentSubtotal) {
        if (!freeShippingEnabled || currentSubtotal == null) {
            return null;
        }
        
        if (qualifiesForFreeShipping(currentSubtotal)) {
            return BigDecimal.ZERO;
        }
        
        return freeShippingThreshold.subtract(currentSubtotal);
    }

    public boolean isProvinceRestricted(String province) {
        if (restrictedProvinces == null || restrictedProvinces.trim().isEmpty()) {
            return false;
        }
        
        String[] restricted = restrictedProvinces.split(",");
        for (String restrictedProvince : restricted) {
            if (restrictedProvince.trim().equalsIgnoreCase(province)) {
                return true;
            }
        }
        return false;
    }

    public List<ShippingMethod> getAvailableShippingMethods() {
        List<ShippingMethod> available = new ArrayList<>();
        
        if (isShippingMethodAvailable(ShippingMethod.STANDARD_SHIPPING)) {
            available.add(ShippingMethod.STANDARD_SHIPPING);
        }
        
        if (isShippingMethodAvailable(ShippingMethod.EXPEDITED_SHIPPING)) {
            available.add(ShippingMethod.EXPEDITED_SHIPPING);
        }
        
        if (isShippingMethodAvailable(ShippingMethod.STORE_PICKUP)) {
            available.add(ShippingMethod.STORE_PICKUP);
        }
        
        return available;
    }

    // Shipping Method Enum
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
}