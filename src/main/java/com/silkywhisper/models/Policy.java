package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Policy Entity for Silky Whisper Shop
 * Handles store policies like Return Policy, Delivery Policy, Privacy Policy, Terms of Service
 * Supports bilingual content (English/French) for Canadian compliance
 */
@Entity
@Table(name = "policies", indexes = {
    @Index(name = "idx_policy_type", columnList = "policy_type"),
    @Index(name = "idx_policy_slug", columnList = "slug"),
    @Index(name = "idx_policy_active", columnList = "is_active"),
    @Index(name = "idx_policy_updated", columnList = "updated_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Policy extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "policy_type", nullable = false, length = 50)
    private PolicyType policyType;

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Size(max = 255, message = "French title must not exceed 255 characters")
    @Column(name = "title_fr", length = 255)
    private String titleFr;

    @NotBlank(message = "Slug is required")
    @Size(max = 255, message = "Slug must not exceed 255 characters")
    @Column(name = "slug", nullable = false, unique = true, length = 255)
    private String slug;

    @Column(name = "content", columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "content_fr", columnDefinition = "LONGTEXT")
    private String contentFr;

    @Size(max = 500, message = "Summary must not exceed 500 characters")
    @Column(name = "summary", length = 500)
    private String summary;

    @Size(max = 500, message = "French summary must not exceed 500 characters")
    @Column(name = "summary_fr", length = 500)
    private String summaryFr;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_required_acceptance", nullable = false)
    @Builder.Default
    private Boolean isRequiredAcceptance = false;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    // SEO fields
    @Size(max = 255, message = "SEO title must not exceed 255 characters")
    @Column(name = "seo_title", length = 255)
    private String seoTitle;

    @Size(max = 500, message = "SEO description must not exceed 500 characters")
    @Column(name = "seo_description", length = 500)
    private String seoDescription;

    @Size(max = 500, message = "SEO keywords must not exceed 500 characters")
    @Column(name = "seo_keywords", length = 500)
    private String seoKeywords;

    // Canadian compliance fields
    @Column(name = "compliance_notes", columnDefinition = "TEXT")
    private String complianceNotes;

    @Column(name = "applies_to_province", length = 255)
    private String appliesToProvince; // Comma-separated list of provinces

    @Column(name = "legal_reference", length = 500)
    private String legalReference;

    @Column(name = "effective_date")
    private java.time.LocalDate effectiveDate;

    @Column(name = "last_review_date")
    private java.time.LocalDate lastReviewDate;

    @Column(name = "next_review_date")
    private java.time.LocalDate nextReviewDate;

    // Footer menu organization
    @Column(name = "show_in_footer", nullable = false)
    @Builder.Default
    private Boolean showInFooter = true;

    @Column(name = "footer_section", length = 100)
    private String footerSection;

    @Column(name = "footer_order")
    @Builder.Default
    private Integer footerOrder = 0;

    // Policy Types
    public enum PolicyType {
        RETURN_POLICY("Return Policy"),
        DELIVERY_POLICY("Delivery Policy"),
        PRIVACY_POLICY("Privacy Policy"),
        TERMS_OF_SERVICE("Terms of Service"),
        ADULT_CONTENT_POLICY("Adult Content Policy"),
        SHIPPING_POLICY("Shipping Policy"),
        PAYMENT_POLICY("Payment Policy"),
        REFUND_POLICY("Refund Policy"),
        AGE_VERIFICATION_POLICY("Age Verification Policy"),
        COOKIE_POLICY("Cookie Policy"),
        GDPR_POLICY("GDPR Policy"),
        CASL_POLICY("CASL Policy"),
        PIPEDA_POLICY("PIPEDA Policy"),
        ACCESSIBILITY_POLICY("Accessibility Policy"),
        FAQ("Frequently Asked Questions");

        private final String displayName;

        PolicyType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Utility methods
    public String getDisplayTitle(String language) {
        if ("fr".equalsIgnoreCase(language) && titleFr != null && !titleFr.trim().isEmpty()) {
            return titleFr;
        }
        return title;
    }

    public String getDisplayContent(String language) {
        if ("fr".equalsIgnoreCase(language) && contentFr != null && !contentFr.trim().isEmpty()) {
            return contentFr;
        }
        return content;
    }

    public String getDisplaySummary(String language) {
        if ("fr".equalsIgnoreCase(language) && summaryFr != null && !summaryFr.trim().isEmpty()) {
            return summaryFr;
        }
        return summary;
    }

    public boolean isApplicableToProvince(String province) {
        if (appliesToProvince == null || appliesToProvince.trim().isEmpty()) {
            return true; // Applies to all provinces if not specified
        }
        return appliesToProvince.contains(province.toUpperCase());
    }

    public boolean needsReview() {
        if (nextReviewDate == null) return false;
        return nextReviewDate.isBefore(java.time.LocalDate.now());
    }

    public boolean isEffective() {
        if (effectiveDate == null) return isActive;
        return isActive && !effectiveDate.isAfter(java.time.LocalDate.now());
    }

    public String getFooterDisplayName() {
        // Use shorter names for footer
        return switch (policyType) {
            case RETURN_POLICY -> "Returns";
            case DELIVERY_POLICY -> "Delivery";
            case PRIVACY_POLICY -> "Privacy";
            case TERMS_OF_SERVICE -> "Terms";
            case ADULT_CONTENT_POLICY -> "Adult Content";
            case SHIPPING_POLICY -> "Shipping";
            case PAYMENT_POLICY -> "Payment";
            case REFUND_POLICY -> "Refunds";
            case AGE_VERIFICATION_POLICY -> "Age Verification";
            case COOKIE_POLICY -> "Cookies";
            case ACCESSIBILITY_POLICY -> "Accessibility";
            case FAQ -> "FAQ";
            default -> title;
        };
    }

    public String getCanonicalUrl() {
        return "/policies/" + slug;
    }

    public boolean isLegalPolicy() {
        return policyType == PolicyType.PRIVACY_POLICY ||
               policyType == PolicyType.TERMS_OF_SERVICE ||
               policyType == PolicyType.ADULT_CONTENT_POLICY ||
               policyType == PolicyType.GDPR_POLICY ||
               policyType == PolicyType.CASL_POLICY ||
               policyType == PolicyType.PIPEDA_POLICY;
    }

    public boolean isOperationalPolicy() {
        return policyType == PolicyType.RETURN_POLICY ||
               policyType == PolicyType.DELIVERY_POLICY ||
               policyType == PolicyType.SHIPPING_POLICY ||
               policyType == PolicyType.PAYMENT_POLICY ||
               policyType == PolicyType.REFUND_POLICY;
    }

    public String getCssClass() {
        return "policy-" + policyType.name().toLowerCase().replace("_", "-");
    }

    public String getIcon() {
        return switch (policyType) {
            case RETURN_POLICY -> "return-box";
            case DELIVERY_POLICY -> "truck";
            case PRIVACY_POLICY -> "shield-check";
            case TERMS_OF_SERVICE -> "file-text";
            case ADULT_CONTENT_POLICY -> "alert-triangle";
            case SHIPPING_POLICY -> "package";
            case PAYMENT_POLICY -> "credit-card";
            case REFUND_POLICY -> "dollar-sign";
            case AGE_VERIFICATION_POLICY -> "user-check";
            case COOKIE_POLICY -> "cookie";
            case ACCESSIBILITY_POLICY -> "accessibility";
            case FAQ -> "help-circle";
            default -> "file";
        };
    }
}