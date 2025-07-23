package com.silkywhisper.services;

import com.silkywhisper.models.TaxConfiguration;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * Service class for Canadian tax calculations with full provincial support
 */
@Service
public class TaxService {

    // Canadian tax rates by province (as of 2024)
    private static final Map<String, TaxConfiguration> TAX_RATES = new HashMap<>();
    
    static {
        // HST Provinces
        TAX_RATES.put("ON", new TaxConfiguration("ON", "Ontario", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("13.00"), BigDecimal.ZERO, true, false));
        TAX_RATES.put("NS", new TaxConfiguration("NS", "Nova Scotia", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.00"), BigDecimal.ZERO, true, false));
        TAX_RATES.put("NB", new TaxConfiguration("NB", "New Brunswick", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.00"), BigDecimal.ZERO, true, false));
        TAX_RATES.put("NL", new TaxConfiguration("NL", "Newfoundland and Labrador", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.00"), BigDecimal.ZERO, true, false));
        TAX_RATES.put("PE", new TaxConfiguration("PE", "Prince Edward Island", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.00"), BigDecimal.ZERO, true, false));
        
        // Quebec (GST + QST)
        TAX_RATES.put("QC", new TaxConfiguration("QC", "Quebec", new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("9.975"), false, true));
        
        // GST + PST Provinces
        TAX_RATES.put("BC", new TaxConfiguration("BC", "British Columbia", new BigDecimal("5.00"), new BigDecimal("7.00"), BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        TAX_RATES.put("SK", new TaxConfiguration("SK", "Saskatchewan", new BigDecimal("5.00"), new BigDecimal("6.00"), BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        TAX_RATES.put("MB", new TaxConfiguration("MB", "Manitoba", new BigDecimal("5.00"), new BigDecimal("7.00"), BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        
        // GST Only Territories
        TAX_RATES.put("AB", new TaxConfiguration("AB", "Alberta", new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        TAX_RATES.put("NT", new TaxConfiguration("NT", "Northwest Territories", new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        TAX_RATES.put("NU", new TaxConfiguration("NU", "Nunavut", new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, false));
        TAX_RATES.put("YT", new TaxConfiguration("YT", "Yukon", new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, false));
    }

    public TaxConfiguration getTaxConfiguration(String province) {
        return TAX_RATES.get(province.toUpperCase());
    }

    public BigDecimal calculateTotalTax(BigDecimal subtotal, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null) {
            throw new IllegalArgumentException("Invalid province code: " + province);
        }

        return config.calculateTotalTax(subtotal);
    }

    public Map<String, BigDecimal> calculateTaxBreakdown(BigDecimal subtotal, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null) {
            throw new IllegalArgumentException("Invalid province code: " + province);
        }

        Map<String, BigDecimal> breakdown = new HashMap<>();
        
        if (config.isHstProvince()) {
            BigDecimal hstAmount = config.calculateHstAmount(subtotal);
            breakdown.put("HST", hstAmount);
            breakdown.put("total", hstAmount);
        } else if (config.isQuebec()) {
            BigDecimal gstAmount = config.calculateGstAmount(subtotal);
            BigDecimal qstAmount = config.calculateQstAmount(subtotal);
            breakdown.put("GST", gstAmount);
            breakdown.put("QST", qstAmount);
            breakdown.put("total", gstAmount.add(qstAmount));
        } else {
            BigDecimal gstAmount = config.calculateGstAmount(subtotal);
            breakdown.put("GST", gstAmount);
            
            if (config.getPstRate() != null && config.getPstRate().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal pstAmount = config.calculatePstAmount(subtotal);
                breakdown.put("PST", pstAmount);
                breakdown.put("total", gstAmount.add(pstAmount));
            } else {
                breakdown.put("total", gstAmount);
            }
        }
        
        return breakdown;
    }

    public String getTaxDisplayString(String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null) {
            return "Tax information not available";
        }

        if (config.isHstProvince()) {
            return String.format("HST %s%%", config.getHstRate());
        } else if (config.isQuebec()) {
            return String.format("GST %s%% + QST %s%%", config.getGstRate(), config.getQstRate());
        } else {
            if (config.getPstRate() != null && config.getPstRate().compareTo(BigDecimal.ZERO) > 0) {
                return String.format("GST %s%% + PST %s%%", config.getGstRate(), config.getPstRate());
            } else {
                return String.format("GST %s%%", config.getGstRate());
            }
        }
    }

    public boolean isValidProvinceCode(String province) {
        return TAX_RATES.containsKey(province.toUpperCase());
    }

    public BigDecimal calculateGST(BigDecimal amount, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null || config.getGstRate() == null) {
            return BigDecimal.ZERO;
        }
        
        return amount.multiply(config.getGstRate())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculatePST(BigDecimal amount, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null || config.getPstRate() == null) {
            return BigDecimal.ZERO;
        }
        
        return amount.multiply(config.getPstRate())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateHST(BigDecimal amount, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null || config.getHstRate() == null) {
            return BigDecimal.ZERO;
        }
        
        return amount.multiply(config.getHstRate())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateQST(BigDecimal amount, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null || config.getQstRate() == null) {
            return BigDecimal.ZERO;
        }
        
        return amount.multiply(config.getQstRate())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    // For tax-inclusive pricing (reverse calculation)
    public BigDecimal extractTaxFromInclusivePrice(BigDecimal inclusivePrice, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalTaxRate = config.getTotalTaxRate();
        BigDecimal divisor = new BigDecimal("100").add(totalTaxRate);
        
        return inclusivePrice.multiply(totalTaxRate)
                           .divide(divisor, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getSubtotalFromInclusivePrice(BigDecimal inclusivePrice, String province) {
        TaxConfiguration config = getTaxConfiguration(province);
        if (config == null) {
            return inclusivePrice;
        }

        BigDecimal totalTaxRate = config.getTotalTaxRate();
        BigDecimal divisor = new BigDecimal("100").add(totalTaxRate);
        
        return inclusivePrice.multiply(new BigDecimal("100"))
                           .divide(divisor, 2, RoundingMode.HALF_UP);
    }

    // Utility methods for e-commerce
    public String formatTaxAmount(BigDecimal amount) {
        return String.format("$%.2f CAD", amount);
    }

    public String getProvinceName(String provinceCode) {
        TaxConfiguration config = getTaxConfiguration(provinceCode);
        return config != null ? config.getProvinceName() : "Unknown Province";
    }

    // For admin reporting
    public Map<String, TaxConfiguration> getAllTaxConfigurations() {
        return new HashMap<>(TAX_RATES);
    }

    // Tax exemption handling (for certain product categories if needed)
    public boolean isProductTaxExempt(String productCategory) {
        // Basic necessities might be tax-exempt in some provinces
        // This would be configured based on Canadian tax law
        return false; // Adult products are typically not tax-exempt
    }

    // For complex tax scenarios
    public BigDecimal calculateCompoundTax(BigDecimal subtotal, String province) {
        // Some provinces have compound tax (tax on tax)
        // Currently not applicable to any Canadian province for GST/PST/HST
        return calculateTotalTax(subtotal, province);
    }
}