package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

/**
 * Product Variant Entity for Silky Whisper Shop
 * Represents different options for a product (size, color, material, etc.)
 */
@Entity
@Table(name = "product_variants", indexes = {
    @Index(name = "idx_product_variant_product", columnList = "product_id"),
    @Index(name = "idx_product_variant_sku", columnList = "sku", unique = true),
    @Index(name = "idx_product_variant_available", columnList = "is_available"),
    @Index(name = "idx_product_variant_inventory", columnList = "inventory_quantity"),
    @Index(name = "idx_product_variant_price", columnList = "price")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductVariant extends BaseEntity {

    // Relationship to parent product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Variant Identification
    @NotBlank(message = "Variant SKU is required")
    @Size(max = 50, message = "SKU must not exceed 50 characters")
    @Column(name = "sku", unique = true, nullable = false, length = 50)
    private String sku;

    @NotBlank(message = "Variant title is required")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    @Column(name = "title", nullable = false)
    private String title;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    // Variant Options (size, color, material, etc.)
    @Size(max = 100, message = "Option 1 must not exceed 100 characters")
    @Column(name = "option1_name", length = 100)
    private String option1Name; // e.g., "Size"

    @Size(max = 100, message = "Option 1 value must not exceed 100 characters")
    @Column(name = "option1_value", length = 100)
    private String option1Value; // e.g., "Small", "Medium", "Large"

    @Size(max = 100, message = "Option 2 must not exceed 100 characters")
    @Column(name = "option2_name", length = 100)
    private String option2Name; // e.g., "Color"

    @Size(max = 100, message = "Option 2 value must not exceed 100 characters")
    @Column(name = "option2_value", length = 100)
    private String option2Value; // e.g., "Red", "Blue", "Black"

    @Size(max = 100, message = "Option 3 must not exceed 100 characters")
    @Column(name = "option3_name", length = 100)
    private String option3Name; // e.g., "Material"

    @Size(max = 100, message = "Option 3 value must not exceed 100 characters")
    @Column(name = "option3_value", length = 100)
    private String option3Value; // e.g., "Silk", "Cotton", "Lace"

    // Pricing
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    @Column(name = "price", precision = 10, scale = 2)
    private BigDecimal price;

    @DecimalMin(value = "0.0", message = "Compare at price must be 0 or greater")
    @Column(name = "compare_at_price", precision = 10, scale = 2)
    private BigDecimal compareAtPrice;

    @DecimalMin(value = "0.0", message = "Cost must be 0 or greater")
    @Column(name = "cost", precision = 10, scale = 2)
    private BigDecimal cost;

    // Physical Properties
    @DecimalMin(value = "0.0", message = "Weight must be 0 or greater")
    @Column(name = "weight", precision = 8, scale = 3)
    private BigDecimal weight;

    @Column(name = "weight_unit", length = 10)
    @Builder.Default
    private String weightUnit = "g";

    @Column(name = "dimensions_length", precision = 8, scale = 2)
    private BigDecimal dimensionsLength;

    @Column(name = "dimensions_width", precision = 8, scale = 2)
    private BigDecimal dimensionsWidth;

    @Column(name = "dimensions_height", precision = 8, scale = 2)
    private BigDecimal dimensionsHeight;

    @Column(name = "dimensions_unit", length = 10)
    @Builder.Default
    private String dimensionsUnit = "cm";

    // Inventory Management
    @Min(value = 0, message = "Inventory quantity must be 0 or greater")
    @Column(name = "inventory_quantity")
    @Builder.Default
    private Integer inventoryQuantity = 0;

    @Column(name = "track_inventory", nullable = false)
    @Builder.Default
    private Boolean trackInventory = true;

    @Column(name = "allow_backorders", nullable = false)
    @Builder.Default
    private Boolean allowBackorders = false;

    @Column(name = "low_stock_threshold")
    @Builder.Default
    private Integer lowStockThreshold = 5;

    // Availability
    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    @Column(name = "position")
    @Builder.Default
    private Integer position = 0;

    // Barcode and External IDs
    @Size(max = 100, message = "Barcode must not exceed 100 characters")
    @Column(name = "barcode", length = 100)
    private String barcode;

    @Size(max = 100, message = "External ID must not exceed 100 characters")
    @Column(name = "external_id", length = 100)
    private String externalId;

    // Media
    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Size(max = 255, message = "Image alt text must not exceed 255 characters")
    @Column(name = "image_alt_text")
    private String imageAltText;

    // Requires Shipping
    @Column(name = "requires_shipping", nullable = false)
    @Builder.Default
    private Boolean requiresShipping = true;

    // Tax Configuration
    @Column(name = "is_taxable", nullable = false)
    @Builder.Default
    private Boolean isTaxable = true;

    @Size(max = 50, message = "Tax code must not exceed 50 characters")
    @Column(name = "tax_code", length = 50)
    private String taxCode;

    // Adult Content Compliance (inherited from product)
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = true;

    // Utility Methods
    public boolean isInStock() {
        return !trackInventory || (inventoryQuantity != null && inventoryQuantity > 0);
    }

    public boolean isLowStock() {
        return trackInventory && inventoryQuantity != null && 
               lowStockThreshold != null && inventoryQuantity <= lowStockThreshold;
    }

    public boolean isAvailableForPurchase() {
        return isAvailable && (isInStock() || allowBackorders);
    }

    public boolean isOnSale() {
        return compareAtPrice != null && price != null && price.compareTo(compareAtPrice) < 0;
    }

    public BigDecimal getSalePercentage() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal discount = compareAtPrice.subtract(price);
        return discount.divide(compareAtPrice, 4, BigDecimal.ROUND_HALF_UP)
                      .multiply(BigDecimal.valueOf(100));
    }

    public BigDecimal getSavingsAmount() {
        if (!isOnSale()) return BigDecimal.ZERO;
        return compareAtPrice.subtract(price);
    }

    public String getDisplayPrice() {
        if (price == null) return "Price not set";
        return String.format("$%.2f CAD", price);
    }

    public String getFormattedOptions() {
        StringBuilder options = new StringBuilder();
        
        if (option1Name != null && option1Value != null) {
            options.append(option1Name).append(": ").append(option1Value);
        }
        
        if (option2Name != null && option2Value != null) {
            if (options.length() > 0) options.append(" | ");
            options.append(option2Name).append(": ").append(option2Value);
        }
        
        if (option3Name != null && option3Value != null) {
            if (options.length() > 0) options.append(" | ");
            options.append(option3Name).append(": ").append(option3Value);
        }
        
        return options.toString();
    }

    public String getOptionValue(int optionNumber) {
        return switch (optionNumber) {
            case 1 -> option1Value;
            case 2 -> option2Value;
            case 3 -> option3Value;
            default -> null;
        };
    }

    public void setOptionValue(int optionNumber, String name, String value) {
        switch (optionNumber) {
            case 1 -> {
                this.option1Name = name;
                this.option1Value = value;
            }
            case 2 -> {
                this.option2Name = name;
                this.option2Value = value;
            }
            case 3 -> {
                this.option3Name = name;
                this.option3Value = value;
            }
            default -> throw new IllegalArgumentException("Option number must be 1, 2, or 3");
        }
    }

    public void updateInventory(int quantityChange) {
        if (trackInventory && inventoryQuantity != null) {
            this.inventoryQuantity = Math.max(0, inventoryQuantity + quantityChange);
        }
    }

    public void adjustInventory(int newQuantity, String reason) {
        if (trackInventory) {
            int oldQuantity = inventoryQuantity != null ? inventoryQuantity : 0;
            this.inventoryQuantity = Math.max(0, newQuantity);
            
            // Log inventory change (this would typically be handled by a service)
            // InventoryLog could be created here with the reason
        }
    }

    public boolean hasOptions() {
        return (option1Name != null && option1Value != null) ||
               (option2Name != null && option2Value != null) ||
               (option3Name != null && option3Value != null);
    }

    public boolean matchesOptions(String option1, String option2, String option3) {
        boolean matches = true;
        
        if (option1 != null) {
            matches = option1.equals(option1Value);
        }
        
        if (matches && option2 != null) {
            matches = option2.equals(option2Value);
        }
        
        if (matches && option3 != null) {
            matches = option3.equals(option3Value);
        }
        
        return matches;
    }

    public String generateSku() {
        if (product == null || product.getSku() == null) return null;
        
        StringBuilder variantSku = new StringBuilder(product.getSku());
        
        if (option1Value != null) {
            variantSku.append("-").append(option1Value.toUpperCase().replaceAll("[^A-Z0-9]", ""));
        }
        
        if (option2Value != null) {
            variantSku.append("-").append(option2Value.toUpperCase().replaceAll("[^A-Z0-9]", ""));
        }
        
        if (option3Value != null) {
            variantSku.append("-").append(option3Value.toUpperCase().replaceAll("[^A-Z0-9]", ""));
        }
        
        return variantSku.toString();
    }

    public void inheritFromProduct() {
        if (product == null) return;
        
        // Inherit pricing if not set
        if (price == null) {
            price = product.getPrice();
        }
        if (compareAtPrice == null) {
            compareAtPrice = product.getCompareAtPrice();
        }
        
        // Inherit physical properties if not set
        if (weight == null) {
            weight = product.getWeight();
            weightUnit = product.getWeightUnit();
        }
        
        // Inherit tax and shipping settings
        if (isTaxable == null) {
            isTaxable = true; // Default for adult products
        }
        if (requiresShipping == null) {
            requiresShipping = true;
        }
        
        // Inherit age restriction
        if (ageRestricted == null) {
            ageRestricted = product.getAgeRestricted();
        }
    }

    public BigDecimal getEffectivePrice() {
        return price != null ? price : (product != null ? product.getPrice() : BigDecimal.ZERO);
    }

    public BigDecimal getEffectiveWeight() {
        return weight != null ? weight : (product != null ? product.getWeight() : BigDecimal.ZERO);
    }

    @PrePersist
    @PreUpdate
    private void ensureDefaults() {
        // Auto-generate SKU if not provided
        if (sku == null || sku.trim().isEmpty()) {
            sku = generateSku();
        }
        
        // Inherit properties from product
        inheritFromProduct();
        
        // Ensure at least one option is set
        if (!hasOptions() && title == null) {
            title = "Default";
        }
    }
}