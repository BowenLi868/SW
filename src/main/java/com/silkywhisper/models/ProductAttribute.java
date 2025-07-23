package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Product Attribute Entity for Silky Whisper Shop
 * Provides flexible key-value properties for products with Canadian compliance and SEO features
 */
@Entity
@Table(name = "product_attributes", indexes = {
    @Index(name = "idx_product_attribute_product", columnList = "product_id"),
    @Index(name = "idx_product_attribute_key", columnList = "attribute_key"),
    @Index(name = "idx_product_attribute_type", columnList = "attribute_type"),
    @Index(name = "idx_product_attribute_searchable", columnList = "is_searchable"),
    @Index(name = "idx_product_attribute_filterable", columnList = "is_filterable"),
    @Index(name = "idx_product_attribute_display_order", columnList = "display_order")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAttribute extends BaseEntity {

    // Relationship
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Attribute Definition
    @NotBlank(message = "Attribute key is required")
    @Size(max = 100, message = "Attribute key must not exceed 100 characters")
    @Column(name = "attribute_key", nullable = false, length = 100)
    private String attributeKey;

    @Size(max = 1000, message = "Attribute value must not exceed 1000 characters")
    @Column(name = "attribute_value", length = 1000)
    private String attributeValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "attribute_type", nullable = false, length = 20)
    @Builder.Default
    private AttributeType attributeType = AttributeType.TEXT;

    // Display Properties
    @Size(max = 100, message = "Display name must not exceed 100 characters")
    @Column(name = "display_name", length = 100)
    private String displayName;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "is_visible", nullable = false)
    @Builder.Default
    private Boolean isVisible = true;

    @Column(name = "is_required", nullable = false)
    @Builder.Default
    private Boolean isRequired = false;

    // Search and Filter Properties
    @Column(name = "is_searchable", nullable = false)
    @Builder.Default
    private Boolean isSearchable = false;

    @Column(name = "is_filterable", nullable = false)
    @Builder.Default
    private Boolean isFilterable = false;

    @Column(name = "is_comparable", nullable = false)
    @Builder.Default
    private Boolean isComparable = false;

    // Grouping and Categories
    @Size(max = 100, message = "Group name must not exceed 100 characters")
    @Column(name = "group_name", length = 100)
    private String groupName;

    @Size(max = 100, message = "Category must not exceed 100 characters")
    @Column(name = "category", length = 100)
    private String category;

    @Size(max = 50, message = "Unit must not exceed 50 characters")
    @Column(name = "unit", length = 50)
    private String unit;

    // Validation and Constraints
    @Size(max = 500, message = "Validation rules must not exceed 500 characters")
    @Column(name = "validation_rules", length = 500)
    private String validationRules; // JSON string for validation rules

    @Size(max = 1000, message = "Allowed values must not exceed 1000 characters")
    @Column(name = "allowed_values", length = 1000)
    private String allowedValues; // JSON array for dropdown/select options

    @Column(name = "min_value", precision = 10, scale = 4)
    private java.math.BigDecimal minValue;

    @Column(name = "max_value", precision = 10, scale = 4)
    private java.math.BigDecimal maxValue;

    @Column(name = "default_value", length = 500)
    private String defaultValue;

    // SEO and Marketing
    @Column(name = "is_seo_relevant", nullable = false)
    @Builder.Default
    private Boolean isSeoRelevant = false;

    @Size(max = 100, message = "SEO keyword must not exceed 100 characters")
    @Column(name = "seo_keyword", length = 100)
    private String seoKeyword;

    @Column(name = "is_promotional", nullable = false)
    @Builder.Default
    private Boolean isPromotional = false;

    @Column(name = "highlight_in_listing", nullable = false)
    @Builder.Default
    private Boolean highlightInListing = false;

    // Adult Content and Compliance
    @Column(name = "is_sensitive_content", nullable = false)
    @Builder.Default
    private Boolean isSensitiveContent = false;

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = false;

    @Column(name = "ontario_compliance_relevant", nullable = false)
    @Builder.Default
    private Boolean ontarioComplianceRelevant = false;

    @Size(max = 500, message = "Compliance notes must not exceed 500 characters")
    @Column(name = "compliance_notes", length = 500)
    private String complianceNotes;

    // Localization (English/French for Canada)
    @Size(max = 100, message = "French display name must not exceed 100 characters")
    @Column(name = "display_name_fr", length = 100)
    private String displayNameFr;

    @Size(max = 1000, message = "French value must not exceed 1000 characters")
    @Column(name = "attribute_value_fr", length = 1000)
    private String attributeValueFr;

    @Size(max = 500, message = "French description must not exceed 500 characters")
    @Column(name = "description_fr", length = 500)
    private String descriptionFr;

    // System Properties
    @Column(name = "is_system_attribute", nullable = false)
    @Builder.Default
    private Boolean isSystemAttribute = false;

    @Column(name = "is_inherited", nullable = false)
    @Builder.Default
    private Boolean isInherited = false;

    @Size(max = 100, message = "Source must not exceed 100 characters")
    @Column(name = "source", length = 100)
    private String source; // "manual", "import", "api", "calculated"

    // Utility Methods
    public String getDisplayValue() {
        if (attributeType == AttributeType.BOOLEAN) {
            return "true".equalsIgnoreCase(attributeValue) ? "Yes" : "No";
        }
        
        if (attributeType == AttributeType.NUMBER && unit != null) {
            return attributeValue + " " + unit;
        }
        
        return attributeValue;
    }

    public String getLocalizedDisplayName(String language) {
        if ("fr".equalsIgnoreCase(language) && displayNameFr != null) {
            return displayNameFr;
        }
        return displayName != null ? displayName : formatKey(attributeKey);
    }

    public String getLocalizedValue(String language) {
        if ("fr".equalsIgnoreCase(language) && attributeValueFr != null) {
            return attributeValueFr;
        }
        return attributeValue;
    }

    public String getLocalizedDescription(String language) {
        if ("fr".equalsIgnoreCase(language) && descriptionFr != null) {
            return descriptionFr;
        }
        return description;
    }

    private String formatKey(String key) {
        if (key == null) return "";
        return key.replaceAll("_", " ")
                  .replaceAll("([a-z])([A-Z])", "$1 $2")
                  .toLowerCase()
                  .replaceAll("\\b\\w", match -> match.toUpperCase());
    }

    public boolean isNumericType() {
        return attributeType == AttributeType.NUMBER || 
               attributeType == AttributeType.DECIMAL ||
               attributeType == AttributeType.CURRENCY;
    }

    public boolean hasValidValue() {
        if (attributeValue == null || attributeValue.trim().isEmpty()) {
            return !isRequired;
        }

        switch (attributeType) {
            case NUMBER:
                try {
                    Double value = Double.parseDouble(attributeValue);
                    return (minValue == null || value >= minValue.doubleValue()) &&
                           (maxValue == null || value <= maxValue.doubleValue());
                } catch (NumberFormatException e) {
                    return false;
                }
                
            case BOOLEAN:
                return "true".equalsIgnoreCase(attributeValue) || 
                       "false".equalsIgnoreCase(attributeValue);
                
            case EMAIL:
                return attributeValue.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
                
            case URL:
                return attributeValue.matches("^https?://.*");
                
            case PHONE:
                return attributeValue.matches("^\\+?[1-9]\\d{1,14}$");
                
            default:
                return true;
        }
    }

    public String[] getAllowedValuesArray() {
        if (allowedValues == null || allowedValues.trim().isEmpty()) {
            return new String[0];
        }
        
        // Simple parsing for comma-separated values
        // In production, you might want to use proper JSON parsing
        return allowedValues.split(",");
    }

    public boolean isValueAllowed(String value) {
        String[] allowed = getAllowedValuesArray();
        if (allowed.length == 0) return true;
        
        for (String allowedValue : allowed) {
            if (allowedValue.trim().equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    public void setValue(String value) {
        this.attributeValue = value;
        
        // Auto-set some flags based on key patterns
        if (attributeKey != null) {
            String keyLower = attributeKey.toLowerCase();
            
            if (keyLower.contains("material") || keyLower.contains("fabric")) {
                this.isFilterable = true;
                this.isSearchable = true;
                this.isSeoRelevant = true;
            }
            
            if (keyLower.contains("size") || keyLower.contains("dimension")) {
                this.isFilterable = true;
                this.isComparable = true;
            }
            
            if (keyLower.contains("color") || keyLower.contains("colour")) {
                this.isFilterable = true;
                this.highlightInListing = true;
            }
            
            if (keyLower.contains("care") || keyLower.contains("instruction")) {
                this.isSeoRelevant = true;
                this.ontarioComplianceRelevant = true;
            }
        }
    }

    public boolean isApplicableForAdultProducts() {
        if (attributeKey == null) return true;
        
        String keyLower = attributeKey.toLowerCase();
        return !keyLower.contains("child") && 
               !keyLower.contains("kid") && 
               !keyLower.contains("baby");
    }

    public void markAsSensitive() {
        this.isSensitiveContent = true;
        this.requiresAgeVerification = true;
        this.ontarioComplianceRelevant = true;
    }

    public String getComplianceStatus() {
        if (!ontarioComplianceRelevant) return "Not Applicable";
        if (isSensitiveContent && !requiresAgeVerification) return "Compliance Issue";
        if (complianceNotes != null && !complianceNotes.trim().isEmpty()) return "Reviewed";
        return "Compliant";
    }

    public void copyFrom(ProductAttribute other) {
        this.attributeKey = other.attributeKey;
        this.attributeType = other.attributeType;
        this.displayName = other.displayName;
        this.description = other.description;
        this.displayOrder = other.displayOrder;
        this.isVisible = other.isVisible;
        this.isRequired = other.isRequired;
        this.isSearchable = other.isSearchable;
        this.isFilterable = other.isFilterable;
        this.isComparable = other.isComparable;
        this.groupName = other.groupName;
        this.category = other.category;
        this.unit = other.unit;
        this.validationRules = other.validationRules;
        this.allowedValues = other.allowedValues;
        this.minValue = other.minValue;
        this.maxValue = other.maxValue;
        this.defaultValue = other.defaultValue;
        
        // Copy localization
        this.displayNameFr = other.displayNameFr;
        this.descriptionFr = other.descriptionFr;
        
        // Set as inherited
        this.isInherited = true;
        this.source = "inherited";
    }

    // Static factory methods for common attributes
    public static ProductAttribute createMaterialAttribute(Product product, String material) {
        return ProductAttribute.builder()
                .product(product)
                .attributeKey("material")
                .attributeValue(material)
                .attributeType(AttributeType.TEXT)
                .displayName("Material")
                .displayNameFr("Matériau")
                .isSearchable(true)
                .isFilterable(true)
                .isSeoRelevant(true)
                .groupName("Physical Properties")
                .displayOrder(1)
                .build();
    }

    public static ProductAttribute createSizeAttribute(Product product, String size) {
        return ProductAttribute.builder()
                .product(product)
                .attributeKey("size")
                .attributeValue(size)
                .attributeType(AttributeType.TEXT)
                .displayName("Size")
                .displayNameFr("Taille")
                .isFilterable(true)
                .isComparable(true)
                .highlightInListing(true)
                .groupName("Sizing")
                .displayOrder(2)
                .build();
    }

    public static ProductAttribute createColorAttribute(Product product, String color) {
        return ProductAttribute.builder()
                .product(product)
                .attributeKey("color")
                .attributeValue(color)
                .attributeType(AttributeType.TEXT)
                .displayName("Color")
                .displayNameFr("Couleur")
                .isFilterable(true)
                .highlightInListing(true)
                .isSeoRelevant(true)
                .groupName("Appearance")
                .displayOrder(3)
                .build();
    }

    public static ProductAttribute createCareInstructionsAttribute(Product product, String instructions) {
        return ProductAttribute.builder()
                .product(product)
                .attributeKey("care_instructions")
                .attributeValue(instructions)
                .attributeType(AttributeType.TEXT)
                .displayName("Care Instructions")
                .displayNameFr("Instructions d'entretien")
                .isSeoRelevant(true)
                .ontarioComplianceRelevant(true)
                .groupName("Care & Maintenance")
                .displayOrder(10)
                .build();
    }

    // Attribute Type Enum
    public enum AttributeType {
        TEXT("Text"),
        NUMBER("Number"),
        DECIMAL("Decimal"),
        BOOLEAN("Yes/No"),
        DATE("Date"),
        EMAIL("Email Address"),
        URL("Website URL"),
        PHONE("Phone Number"),
        COLOR("Color Code"),
        CURRENCY("Currency Amount"),
        PERCENTAGE("Percentage"),
        MULTI_SELECT("Multiple Choice"),
        RICH_TEXT("Rich Text");

        private final String displayName;

        AttributeType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void validateAndFormat() {
        // Set display name if not provided
        if (displayName == null && attributeKey != null) {
            displayName = formatKey(attributeKey);
        }
        
        // Auto-detect sensitive content
        if (attributeKey != null && attributeValue != null) {
            String keyLower = attributeKey.toLowerCase();
            String valueLower = attributeValue.toLowerCase();
            
            if (keyLower.contains("vibrat") || keyLower.contains("stimulat") ||
                valueLower.contains("intimate") || valueLower.contains("adult")) {
                markAsSensitive();
            }
        }
        
        // Ensure compliance for adult products
        if (product != null && Boolean.TRUE.equals(product.getAgeRestricted())) {
            this.ontarioComplianceRelevant = true;
        }
    }
}