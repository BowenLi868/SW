package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.regex.Matcher;

/**
 * Address Entity for Silky Whisper Shop
 * Implements Canadian postal code validation and adult content shipping compliance
 */
@Entity
@Table(name = "addresses", indexes = {
    @Index(name = "idx_address_user", columnList = "user_id"),
    @Index(name = "idx_address_postal_code", columnList = "postal_code"),
    @Index(name = "idx_address_province", columnList = "province"),
    @Index(name = "idx_address_default_shipping", columnList = "is_default_shipping"),
    @Index(name = "idx_address_default_billing", columnList = "is_default_billing"),
    @Index(name = "idx_address_active", columnList = "is_active")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Address extends BaseEntity {

    // Relationship to user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // Address Type
    @Enumerated(EnumType.STRING)
    @Column(name = "address_type", nullable = false, length = 20)
    @Builder.Default
    private AddressType addressType = AddressType.BOTH;

    @Column(name = "is_default_shipping", nullable = false)
    @Builder.Default
    private Boolean isDefaultShipping = false;

    @Column(name = "is_default_billing", nullable = false)
    @Builder.Default
    private Boolean isDefaultBilling = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    // Personal Information
    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must not exceed 50 characters")
    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must not exceed 50 characters")
    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Size(max = 100, message = "Company must not exceed 100 characters")
    @Column(name = "company", length = 100)
    private String company;

    // Address Lines
    @NotBlank(message = "Address line 1 is required")
    @Size(max = 255, message = "Address line 1 must not exceed 255 characters")
    @Column(name = "address_line1", nullable = false)
    private String addressLine1;

    @Size(max = 255, message = "Address line 2 must not exceed 255 characters")
    @Column(name = "address_line2")
    private String addressLine2;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    @Column(name = "city", nullable = false, length = 100)
    private String city;

    // Canadian Province/Territory
    @NotBlank(message = "Province is required")
    @Pattern(regexp = "^(ON|BC|AB|SK|MB|QC|NB|NS|PE|NL|YT|NT|NU)$", 
             message = "Province must be a valid Canadian province/territory code")
    @Column(name = "province", nullable = false, length = 3)
    private String province;

    // Canadian Postal Code with validation
    @NotBlank(message = "Postal code is required")
    @Pattern(regexp = "^[A-Za-z]\\d[A-Za-z][ -]?\\d[A-Za-z]\\d$", 
             message = "Postal code must be in valid Canadian format (e.g., K1A 0A9)")
    @Column(name = "postal_code", nullable = false, length = 10)
    private String postalCode;

    @NotBlank(message = "Country is required")
    @Size(max = 50, message = "Country must not exceed 50 characters")
    @Column(name = "country", nullable = false, length = 50)
    @Builder.Default
    private String country = "Canada";

    // Contact Information
    @Size(max = 20, message = "Phone must not exceed 20 characters")
    @Pattern(regexp = "^$|^\\+?[1-9]\\d{1,14}$", message = "Phone number format is invalid")
    @Column(name = "phone", length = 20)
    private String phone;

    @Size(max = 100, message = "Email must not exceed 100 characters")
    @Pattern(regexp = "^$|^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", 
             message = "Email format is invalid")
    @Column(name = "email", length = 100)
    private String email;

    // Adult Content Shipping Compliance
    @Column(name = "po_box_detected", nullable = false)
    @Builder.Default
    private Boolean poBoxDetected = false;

    @Column(name = "allows_adult_content_delivery", nullable = false)
    @Builder.Default
    private Boolean allowsAdultContentDelivery = true;

    @Size(max = 500, message = "Delivery instructions must not exceed 500 characters")
    @Column(name = "delivery_instructions", length = 500)
    private String deliveryInstructions;

    @Column(name = "requires_signature", nullable = false)
    @Builder.Default
    private Boolean requiresSignature = false;

    @Column(name = "discreet_delivery_requested", nullable = false)
    @Builder.Default
    private Boolean discreetDeliveryRequested = true;

    // Address Validation
    @Column(name = "is_validated", nullable = false)
    @Builder.Default
    private Boolean isValidated = false;

    @Column(name = "validation_source", length = 50)
    private String validationSource;

    @Column(name = "geocoded_latitude", precision = 10, scale = 7)
    private Double geocodedLatitude;

    @Column(name = "geocoded_longitude", precision = 10, scale = 7)
    private Double geocodedLongitude;

    // Timezone (for delivery scheduling)
    @Size(max = 50, message = "Timezone must not exceed 50 characters")
    @Column(name = "timezone", length = 50)
    private String timezone;

    // Address Labels
    @Size(max = 100, message = "Label must not exceed 100 characters")
    @Column(name = "label", length = 100)
    private String label; // "Home", "Work", "Other"

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    @Column(name = "notes", length = 500)
    private String notes;

    // Business Hours (for business addresses)
    @Size(max = 500, message = "Business hours must not exceed 500 characters")
    @Column(name = "business_hours", length = 500)
    private String businessHours; // JSON string

    // Utility Methods
    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getFormattedAddress() {
        StringBuilder address = new StringBuilder();
        
        if (company != null && !company.trim().isEmpty()) {
            address.append(company).append("\n");
        }
        
        address.append(getFullName()).append("\n");
        address.append(addressLine1);
        
        if (addressLine2 != null && !addressLine2.trim().isEmpty()) {
            address.append("\n").append(addressLine2);
        }
        
        address.append("\n").append(city).append(", ").append(province).append(" ").append(postalCode);
        address.append("\n").append(country);
        
        return address.toString();
    }

    public String getShortAddress() {
        StringBuilder address = new StringBuilder();
        address.append(addressLine1);
        
        if (addressLine2 != null && !addressLine2.trim().isEmpty()) {
            address.append(", ").append(addressLine2);
        }
        
        address.append(", ").append(city).append(", ").append(province).append(" ").append(postalCode);
        
        return address.toString();
    }

    public String getProvinceFullName() {
        return switch (province.toUpperCase()) {
            case "ON" -> "Ontario";
            case "BC" -> "British Columbia";
            case "AB" -> "Alberta";
            case "SK" -> "Saskatchewan";
            case "MB" -> "Manitoba";
            case "QC" -> "Quebec";
            case "NB" -> "New Brunswick";
            case "NS" -> "Nova Scotia";
            case "PE" -> "Prince Edward Island";
            case "NL" -> "Newfoundland and Labrador";
            case "YT" -> "Yukon";
            case "NT" -> "Northwest Territories";
            case "NU" -> "Nunavut";
            default -> province;
        };
    }

    public void detectPoBox() {
        if (addressLine1 != null) {
            String address = addressLine1.toUpperCase();
            this.poBoxDetected = address.contains("P.O. BOX") || 
                               address.contains("PO BOX") || 
                               address.contains("POST OFFICE BOX") ||
                               address.matches(".*\\bBOX\\s+\\d+.*");
        }
    }

    public boolean isValidForAdultContentShipping() {
        // PO Boxes are not allowed for adult content in many jurisdictions
        return !poBoxDetected && allowsAdultContentDelivery && isActive;
    }

    public boolean isCanadianAddress() {
        return "Canada".equalsIgnoreCase(country) || "CA".equalsIgnoreCase(country);
    }

    public String getFormattedPostalCode() {
        if (postalCode == null || postalCode.length() < 6) return postalCode;
        
        String clean = postalCode.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        if (clean.length() == 6) {
            return clean.substring(0, 3) + " " + clean.substring(3);
        }
        return postalCode;
    }

    public boolean isValidCanadianPostalCode() {
        if (postalCode == null) return false;
        
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
            "^[A-Za-z]\\d[A-Za-z][ -]?\\d[A-Za-z]\\d$"
        );
        return pattern.matcher(postalCode).matches();
    }

    public String getPostalCodePrefix() {
        if (postalCode == null || postalCode.length() < 3) return null;
        return postalCode.replaceAll("[^A-Za-z0-9]", "").substring(0, 3).toUpperCase();
    }

    public boolean isRuralPostalCode() {
        String prefix = getPostalCodePrefix();
        if (prefix == null || prefix.length() < 3) return false;
        
        // Rural postal codes typically have 0 as the second character
        return prefix.charAt(1) == '0';
    }

    public void setAsDefaultShipping(boolean isDefault) {
        this.isDefaultShipping = isDefault;
        if (isDefault && (addressType == AddressType.BILLING || addressType == AddressType.BOTH)) {
            this.addressType = AddressType.BOTH;
        }
    }

    public void setAsDefaultBilling(boolean isDefault) {
        this.isDefaultBilling = isDefault;
        if (isDefault && (addressType == AddressType.SHIPPING || addressType == AddressType.BOTH)) {
            this.addressType = AddressType.BOTH;
        }
    }

    public boolean canBeUsedForShipping() {
        return addressType == AddressType.SHIPPING || addressType == AddressType.BOTH;
    }

    public boolean canBeUsedForBilling() {
        return addressType == AddressType.BILLING || addressType == AddressType.BOTH;
    }

    public String getTimezone() {
        if (timezone != null) return timezone;
        
        // Set default timezone based on province
        return switch (province.toUpperCase()) {
            case "BC", "YT" -> "America/Vancouver";
            case "AB", "SK", "NT", "NU" -> "America/Edmonton";
            case "MB" -> "America/Winnipeg";
            case "ON", "QC" -> "America/Toronto";
            case "NB", "NS", "PE" -> "America/Halifax";
            case "NL" -> "America/St_Johns";
            default -> "America/Toronto";
        };
    }

    public boolean isSameAs(Address other) {
        if (other == null) return false;
        
        return addressLine1.equals(other.addressLine1) &&
               (addressLine2 != null ? addressLine2.equals(other.addressLine2) : other.addressLine2 == null) &&
               city.equals(other.city) &&
               province.equals(other.province) &&
               postalCode.replaceAll("[^A-Za-z0-9]", "").equalsIgnoreCase(
                   other.postalCode.replaceAll("[^A-Za-z0-9]", ""));
    }

    public void validate() {
        detectPoBox();
        
        // Format postal code consistently
        this.postalCode = getFormattedPostalCode();
        
        // Set timezone if not provided
        if (this.timezone == null) {
            this.timezone = getTimezone();
        }
        
        // Validate for adult content shipping
        if (poBoxDetected) {
            this.allowsAdultContentDelivery = false;
        }
    }

    // Address Type Enum
    public enum AddressType {
        SHIPPING("Shipping"),
        BILLING("Billing"),
        BOTH("Shipping & Billing");

        private final String displayName;

        AddressType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void preProcessing() {
        validate();
        
        // Ensure only one default shipping address per user
        if (isDefaultShipping && user != null) {
            // This would typically be handled by a service to update other addresses
        }
        
        // Ensure only one default billing address per user
        if (isDefaultBilling && user != null) {
            // This would typically be handled by a service to update other addresses
        }
    }
}