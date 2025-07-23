package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Email Template Entity for Silky Whisper Shop
 * Manages editable email templates for promotional campaigns
 */
@Entity
@Table(name = "email_templates", indexes = {
    @Index(name = "idx_email_template_name", columnList = "name"),
    @Index(name = "idx_email_template_type", columnList = "template_type"),
    @Index(name = "idx_email_template_active", columnList = "is_active"),
    @Index(name = "idx_email_template_default", columnList = "is_default"),
    @Index(name = "idx_email_template_language", columnList = "language")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailTemplate extends BaseEntity {

    // Basic Template Information
    @NotBlank(message = "Template name is required")
    @Size(max = 255, message = "Template name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "template_type", nullable = false, length = 30)
    @Builder.Default
    private TemplateType templateType = TemplateType.PROMOTIONAL;

    // Template Content
    @Size(max = 255, message = "Default subject must not exceed 255 characters")
    @Column(name = "default_subject", length = 255)
    private String defaultSubject;

    @Size(max = 255, message = "Preheader text must not exceed 255 characters")
    @Column(name = "preheader_text", length = 255)
    private String preheaderText;

    @Column(name = "html_content", columnDefinition = "TEXT")
    private String htmlContent;

    @Column(name = "plain_text_content", columnDefinition = "TEXT")
    private String plainTextContent;

    // Design and Layout
    @Enumerated(EnumType.STRING)
    @Column(name = "layout_type", length = 20)
    @Builder.Default
    private LayoutType layoutType = LayoutType.SINGLE_COLUMN;

    @Size(max = 7, message = "Primary color must be a valid hex color")
    @Column(name = "primary_color", length = 7)
    @Builder.Default
    private String primaryColor = "#E91E63"; // Silky Whisper pink

    @Size(max = 7, message = "Secondary color must be a valid hex color")
    @Column(name = "secondary_color", length = 7)
    @Builder.Default
    private String secondaryColor = "#F48FB1"; // Lighter pink

    @Size(max = 100, message = "Font family must not exceed 100 characters")
    @Column(name = "font_family", length = 100)
    @Builder.Default
    private String fontFamily = "Arial, sans-serif";

    // Template Status
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    @Column(name = "is_system_template", nullable = false)
    @Builder.Default
    private Boolean isSystemTemplate = false;

    // Language and Localization
    @Size(max = 5, message = "Language must not exceed 5 characters")
    @Column(name = "language", length = 5)
    @Builder.Default
    private String language = "en";

    @Column(name = "bilingual_support", nullable = false)
    @Builder.Default
    private Boolean bilingualSupport = false;

    @Column(name = "french_subject", length = 255)
    private String frenchSubject;

    @Column(name = "french_html_content", columnDefinition = "TEXT")
    private String frenchHtmlContent;

    @Column(name = "french_plain_text", columnDefinition = "TEXT")
    private String frenchPlainText;

    // Template Variables and Customization
    @Column(name = "available_variables", columnDefinition = "TEXT")
    private String availableVariables; // JSON array of available template variables

    @Column(name = "required_variables", length = 1000)
    private String requiredVariables; // Comma-separated list

    @Column(name = "custom_css", columnDefinition = "TEXT")
    private String customCss;

    @Column(name = "custom_javascript", columnDefinition = "TEXT")  
    private String customJavascript;

    // Usage and Performance
    @Column(name = "usage_count")
    @Builder.Default
    private Integer usageCount = 0;

    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    @Column(name = "average_open_rate", precision = 5, scale = 2)
    private java.math.BigDecimal averageOpenRate;

    @Column(name = "average_click_rate", precision = 5, scale = 2)
    private java.math.BigDecimal averageClickRate;

    // Template Creation and Management
    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Size(max = 100, message = "Creator name must not exceed 100 characters")
    @Column(name = "created_by_name", length = 100)
    private String createdByName;

    @Column(name = "last_modified_by_user_id")
    private Long lastModifiedByUserId;

    @Size(max = 100, message = "Modifier name must not exceed 100 characters")
    @Column(name = "last_modified_by_name", length = 100)
    private String lastModifiedByName;

    @Column(name = "last_modified_at")
    private LocalDateTime lastModifiedAt;

    // Template Preview and Testing
    @Column(name = "preview_image_url", length = 500)
    private String previewImageUrl;

    @Column(name = "test_email_sent", nullable = false)
    @Builder.Default
    private Boolean testEmailSent = false;

    @Column(name = "last_test_sent_at")
    private LocalDateTime lastTestSentAt;

    // Compliance and Safety
    @Column(name = "adult_content_template", nullable = false)
    @Builder.Default
    private Boolean adultContentTemplate = true; // Default for adult shop

    @Column(name = "casl_compliant", nullable = false)
    @Builder.Default
    private Boolean caslCompliant = true;

    @Column(name = "includes_unsubscribe_link", nullable = false)
    @Builder.Default
    private Boolean includesUnsubscribeLink = true;

    @Column(name = "gdpr_compliant", nullable = false)
    @Builder.Default
    private Boolean gdprCompliant = true;

    // Template Versioning
    @Column(name = "version_number")
    @Builder.Default
    private Integer versionNumber = 1;

    @Column(name = "parent_template_id")
    private Long parentTemplateId; // For template versions

    @Column(name = "is_archived", nullable = false)
    @Builder.Default
    private Boolean isArchived = false;

    // Utility Methods
    public void incrementUsage() {
        this.usageCount = (this.usageCount != null ? this.usageCount : 0) + 1;
        this.lastUsedAt = LocalDateTime.now();
    }

    public String getContentForLanguage(String requestedLanguage) {
        if ("fr".equalsIgnoreCase(requestedLanguage) && bilingualSupport && frenchHtmlContent != null) {
            return frenchHtmlContent;
        }
        return htmlContent;
    }

    public String getSubjectForLanguage(String requestedLanguage) {
        if ("fr".equalsIgnoreCase(requestedLanguage) && bilingualSupport && frenchSubject != null) {
            return frenchSubject;
        }
        return defaultSubject;
    }

    public String getPlainTextForLanguage(String requestedLanguage) {
        if ("fr".equalsIgnoreCase(requestedLanguage) && bilingualSupport && frenchPlainText != null) {
            return frenchPlainText;
        }
        return plainTextContent;
    }

    public boolean isReadyForUse() {
        return isActive && 
               htmlContent != null && !htmlContent.trim().isEmpty() &&
               defaultSubject != null && !defaultSubject.trim().isEmpty() &&
               includesUnsubscribeLink &&
               caslCompliant;
    }

    public void updateLastModified(Long userId, String userName) {
        this.lastModifiedByUserId = userId;
        this.lastModifiedByName = userName;
        this.lastModifiedAt = LocalDateTime.now();
    }

    public void createNewVersion() {
        this.versionNumber = (this.versionNumber != null ? this.versionNumber : 0) + 1;
        this.lastModifiedAt = LocalDateTime.now();
    }

    public String[] getAvailableVariablesArray() {
        if (availableVariables == null || availableVariables.trim().isEmpty()) {
            return getDefaultVariables();
        }
        
        // Parse JSON array - simplified for now
        return availableVariables.replace("[", "").replace("]", "")
                                .replace("\"", "").split(",");
    }

    public String[] getRequiredVariablesArray() {
        if (requiredVariables == null || requiredVariables.trim().isEmpty()) {
            return new String[0];
        }
        return requiredVariables.split(",");
    }

    private String[] getDefaultVariables() {
        return new String[]{
            "customerName", "customerEmail", "companyName", "unsubscribeUrl",
            "orderNumber", "orderTotal", "productName", "discountCode",
            "currentDate", "supportEmail", "websiteUrl", "socialLinks"
        };
    }

    public void archive() {
        this.isArchived = true;
        this.isActive = false;
    }

    public void restore() {
        this.isArchived = false;
        this.isActive = true;
    }

    public String getPerformanceDisplay() {
        StringBuilder perf = new StringBuilder();
        
        if (averageOpenRate != null) {
            perf.append(String.format("Opens: %.1f%% ", averageOpenRate));
        }
        if (averageClickRate != null) {
            perf.append(String.format("Clicks: %.1f%%", averageClickRate));
        }
        if (perf.length() == 0) {
            perf.append("No performance data");
        }
        
        return perf.toString();
    }

    // Static factory methods for common templates
    public static EmailTemplate createWelcomeTemplate() {
        return EmailTemplate.builder()
                .name("Welcome Email Template")
                .description("Template for welcoming new customers")
                .templateType(TemplateType.WELCOME)
                .defaultSubject("Welcome to Silky Whisper!")
                .layoutType(LayoutType.SINGLE_COLUMN)
                .isSystemTemplate(true)
                .availableVariables("[\"customerName\", \"welcomeCoupon\", \"unsubscribeUrl\"]")
                .requiredVariables("customerName,unsubscribeUrl")
                .build();
    }

    public static EmailTemplate createPromotionalTemplate() {
        return EmailTemplate.builder()
                .name("Promotional Email Template")
                .description("Template for promotional campaigns")
                .templateType(TemplateType.PROMOTIONAL)
                .defaultSubject("Special Offer Just for You!")
                .layoutType(LayoutType.TWO_COLUMN)
                .isSystemTemplate(true)
                .availableVariables("[\"customerName\", \"promoCode\", \"discountAmount\", \"unsubscribeUrl\"]")
                .requiredVariables("customerName,unsubscribeUrl")
                .build();
    }

    // Enums
    public enum TemplateType {
        PROMOTIONAL("Promotional"),
        TRANSACTIONAL("Transactional"),
        NEWSLETTER("Newsletter"),
        WELCOME("Welcome Email"),
        ABANDONED_CART("Abandoned Cart"), 
        ORDER_CONFIRMATION("Order Confirmation"),
        SHIPPING_NOTIFICATION("Shipping Notification"),
        REVIEW_REQUEST("Review Request"),
        BIRTHDAY("Birthday Email"),
        BACK_IN_STOCK("Back in Stock"),
        SURVEY("Customer Survey");

        private final String displayName;

        TemplateType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum LayoutType {
        SINGLE_COLUMN("Single Column"),
        TWO_COLUMN("Two Column"),
        THREE_COLUMN("Three Column"),
        HERO_IMAGE("Hero Image"),
        PRODUCT_GRID("Product Grid"),
        MINIMAL("Minimal"),
        MAGAZINE("Magazine Style");

        private final String displayName;

        LayoutType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processTemplate() {
        // Update modification timestamp
        if (lastModifiedAt == null) {
            lastModifiedAt = LocalDateTime.now();
        }
        
        // Ensure compliance flags are set
        if (htmlContent != null) {
            includesUnsubscribeLink = htmlContent.contains("unsubscribe") || 
                                    htmlContent.contains("{{unsubscribeUrl}}");
        }
        
        // Set bilingual support flag
        if (frenchHtmlContent != null && !frenchHtmlContent.trim().isEmpty()) {
            bilingualSupport = true;
        }
        
        // Ensure Silky Whisper branding colors
        if (primaryColor == null) {
            primaryColor = "#E91E63";
        }
        if (secondaryColor == null) {
            secondaryColor = "#F48FB1";
        }
    }
}