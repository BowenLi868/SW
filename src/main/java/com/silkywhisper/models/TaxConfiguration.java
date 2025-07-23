package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

/**
 * Tax Configuration Entity for Silky Whisper Shop
 * Implements comprehensive Canadian tax system for all provinces and territories
 * Supports both HST and GST+PST tax structures with admin configurability
 */
@Entity
@Table(name = "tax_configurations", indexes = {
    @Index(name = "idx_tax_config_province", columnList = "province", unique = true),
    @Index(name = "idx_tax_config_active", columnList = "is_active")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxConfiguration extends BaseEntity {

    @NotBlank(message = "Province code is required")
    @Column(name = "province", unique = true, nullable = false, length = 3)
    private String province; // ON, BC, AB, SK, MB, QC, NB, NS, PE, NL, YT, NT, NU

    @NotBlank(message = "Province name is required")
    @Column(name = "province_name", nullable = false, length = 100)
    private String provinceName;

    // Federal GST Rate (applies to all provinces)
    @NotNull(message = "GST rate is required")
    @DecimalMin(value = "0.0", message = "GST rate must be 0 or greater")
    @DecimalMax(value = "1.0", message = "GST rate must not exceed 100%")
    @Column(name = "gst_rate", nullable = false, precision = 6, scale = 5)
    @Builder.Default
    private BigDecimal gstRate = BigDecimal.valueOf(0.05); // 5% federal GST

    // Provincial Sales Tax Rate (for GST+PST provinces)
    @DecimalMin(value = "0.0", message = "PST rate must be 0 or greater")
    @DecimalMax(value = "1.0", message = "PST rate must not exceed 100%")
    @Column(name = "pst_rate", precision = 6, scale = 5)
    @Builder.Default
    private BigDecimal pstRate = BigDecimal.ZERO;

    // Harmonized Sales Tax Rate (for HST provinces)
    @DecimalMin(value = "0.0", message = "HST rate must be 0 or greater")
    @DecimalMax(value = "1.0", message = "HST rate must not exceed 100%")
    @Column(name = "hst_rate", precision = 6, scale = 5)
    @Builder.Default
    private BigDecimal hstRate = BigDecimal.ZERO;

    // Tax System Type
    @Column(name = "use_hst", nullable = false)
    @Builder.Default
    private Boolean useHst = false; // true for HST provinces, false for GST+PST

    // Quebec-specific QST (Quebec Sales Tax)
    @DecimalMin(value = "0.0", message = "QST rate must be 0 or greater")
    @DecimalMax(value = "1.0", message = "QST rate must not exceed 100%")
    @Column(name = "qst_rate", precision = 6, scale = 5)
    @Builder.Default
    private BigDecimal qstRate = BigDecimal.ZERO;

    @Column(name = "use_qst", nullable = false)
    @Builder.Default
    private Boolean useQst = false; // true only for Quebec

    // Administrative Controls
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "effective_date")
    private java.time.LocalDate effectiveDate;

    @Column(name = "description", length = 500)
    private String description;

    // Display Information
    @Column(name = "display_name", length = 100)
    private String displayName;

    @Column(name = "tax_label", length = 50)
    private String taxLabel; // "HST", "GST + PST", "GST Only"

    // Canadian Provinces and Territories Constants
    public static final String ONTARIO = "ON";
    public static final String BRITISH_COLUMBIA = "BC";
    public static final String ALBERTA = "AB";
    public static final String SASKATCHEWAN = "SK";
    public static final String MANITOBA = "MB";
    public static final String QUEBEC = "QC";
    public static final String NEW_BRUNSWICK = "NB";
    public static final String NOVA_SCOTIA = "NS";
    public static final String PRINCE_EDWARD_ISLAND = "PE";
    public static final String NEWFOUNDLAND_LABRADOR = "NL";
    public static final String YUKON = "YT";
    public static final String NORTHWEST_TERRITORIES = "NT";
    public static final String NUNAVUT = "NU";

    // Utility Methods
    public BigDecimal getTotalTaxRate() {
        if (useHst) {
            return hstRate;
        } else if (useQst) {
            // Quebec: GST + QST
            return gstRate.add(qstRate);
        } else {
            // Other provinces: GST + PST
            return gstRate.add(pstRate);
        }
    }

    public BigDecimal calculateTaxAmount(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return subtotal.multiply(getTotalTaxRate());
    }

    public BigDecimal calculateGstAmount(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return subtotal.multiply(gstRate);
    }

    public BigDecimal calculatePstAmount(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0 || useHst) {
            return BigDecimal.ZERO;
        }
        return subtotal.multiply(pstRate);
    }

    public BigDecimal calculateHstAmount(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0 || !useHst) {
            return BigDecimal.ZERO;
        }
        return subtotal.multiply(hstRate);
    }

    public BigDecimal calculateQstAmount(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0 || !useQst) {
            return BigDecimal.ZERO;
        }
        return subtotal.multiply(qstRate);
    }

    public boolean isHstProvince() {
        return useHst && hstRate.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isGstOnlyProvince() {
        return !useHst && !useQst && pstRate.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean isGstPstProvince() {
        return !useHst && !useQst && pstRate.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isQuebec() {
        return QUEBEC.equals(province);
    }

    public String getTaxBreakdown(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return "No tax applicable";
        }

        StringBuilder breakdown = new StringBuilder();
        
        if (useHst) {
            BigDecimal hstAmount = calculateHstAmount(subtotal);
            breakdown.append(String.format("HST (%s%%): $%.2f", 
                hstRate.multiply(BigDecimal.valueOf(100)), hstAmount));
        } else if (useQst) {
            BigDecimal gstAmount = calculateGstAmount(subtotal);
            BigDecimal qstAmount = calculateQstAmount(subtotal);
            breakdown.append(String.format("GST (%s%%): $%.2f, QST (%s%%): $%.2f", 
                gstRate.multiply(BigDecimal.valueOf(100)), gstAmount,
                qstRate.multiply(BigDecimal.valueOf(100)), qstAmount));
        } else {
            BigDecimal gstAmount = calculateGstAmount(subtotal);
            breakdown.append(String.format("GST (%s%%): $%.2f", 
                gstRate.multiply(BigDecimal.valueOf(100)), gstAmount));
            
            if (pstRate.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal pstAmount = calculatePstAmount(subtotal);
                breakdown.append(String.format(", PST (%s%%): $%.2f", 
                    pstRate.multiply(BigDecimal.valueOf(100)), pstAmount));
            }
        }
        
        return breakdown.toString();
    }

    public static String getProvinceFullName(String provinceCode) {
        return switch (provinceCode.toUpperCase()) {
            case ONTARIO -> "Ontario";
            case BRITISH_COLUMBIA -> "British Columbia";
            case ALBERTA -> "Alberta";
            case SASKATCHEWAN -> "Saskatchewan";
            case MANITOBA -> "Manitoba";
            case QUEBEC -> "Quebec";
            case NEW_BRUNSWICK -> "New Brunswick";
            case NOVA_SCOTIA -> "Nova Scotia";
            case PRINCE_EDWARD_ISLAND -> "Prince Edward Island";
            case NEWFOUNDLAND_LABRADOR -> "Newfoundland and Labrador";
            case YUKON -> "Yukon";
            case NORTHWEST_TERRITORIES -> "Northwest Territories";
            case NUNAVUT -> "Nunavut";
            default -> provinceCode;
        };
    }

    public static boolean isValidProvinceCode(String provinceCode) {
        return provinceCode != null && switch (provinceCode.toUpperCase()) {
            case ONTARIO, BRITISH_COLUMBIA, ALBERTA, SASKATCHEWAN, MANITOBA, QUEBEC,
                 NEW_BRUNSWICK, NOVA_SCOTIA, PRINCE_EDWARD_ISLAND, NEWFOUNDLAND_LABRADOR,
                 YUKON, NORTHWEST_TERRITORIES, NUNAVUT -> true;
            default -> false;
        };
    }

    @PrePersist
    @PreUpdate
    private void validateAndSetDefaults() {
        if (province != null) {
            province = province.toUpperCase();
            if (provinceName == null) {
                provinceName = getProvinceFullName(province);
            }
            if (displayName == null) {
                displayName = provinceName;
            }
            if (taxLabel == null) {
                if (useHst) {
                    taxLabel = "HST";
                } else if (useQst) {
                    taxLabel = "GST + QST";
                } else if (pstRate.compareTo(BigDecimal.ZERO) > 0) {
                    taxLabel = "GST + PST";
                } else {
                    taxLabel = "GST Only";
                }
            }
        }

        // Validate tax structure consistency
        if (useHst && useQst) {
            throw new IllegalStateException("Province cannot use both HST and QST");
        }
        
        if (useHst && hstRate.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalStateException("HST rate must be greater than 0 for HST provinces");
        }
        
        if (useQst && !QUEBEC.equals(province)) {
            throw new IllegalStateException("QST can only be used for Quebec");
        }
    }
}