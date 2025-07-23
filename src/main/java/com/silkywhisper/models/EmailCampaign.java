package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Email Campaign Entity for Silky Whisper Shop
 * Manages promotional email campaigns with Canadian compliance and analytics
 */
@Entity
@Table(name = "email_campaigns", indexes = {
    @Index(name = "idx_email_campaign_status", columnList = "status"),
    @Index(name = "idx_email_campaign_type", columnList = "campaign_type"),
    @Index(name = "idx_email_campaign_scheduled", columnList = "scheduled_at"),
    @Index(name = "idx_email_campaign_created", columnList = "created_at"),
    @Index(name = "idx_email_campaign_active", columnList = "is_active")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"recipients"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailCampaign extends BaseEntity {

    // Basic Campaign Information
    @NotBlank(message = "Campaign name is required")
    @Size(max = 255, message = "Campaign name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "campaign_type", nullable = false, length = 30)
    @Builder.Default
    private CampaignType campaignType = CampaignType.PROMOTIONAL;

    // Email Content
    @NotBlank(message = "Subject line is required")
    @Size(max = 255, message = "Subject line must not exceed 255 characters")
    @Column(name = "subject_line", nullable = false)
    private String subjectLine;

    @Size(max = 255, message = "Preheader text must not exceed 255 characters")
    @Column(name = "preheader_text")
    private String preheaderText;

    @Column(name = "email_content", columnDefinition = "TEXT")
    private String emailContent; // HTML content

    @Column(name = "plain_text_content", columnDefinition = "TEXT")
    private String plainTextContent;

    // Template Information
    @Column(name = "email_template_id")
    private Long emailTemplateId;

    @Size(max = 100, message = "Template name must not exceed 100 characters")
    @Column(name = "template_name", length = 100)
    private String templateName;

    // Campaign Status and Scheduling
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private CampaignStatus status = CampaignStatus.DRAFT;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // Targeting and Segmentation
    @Enumerated(EnumType.STRING)
    @Column(name = "target_audience", length = 30)
    @Builder.Default
    private TargetAudience targetAudience = TargetAudience.ALL_CUSTOMERS;

    @Column(name = "targeting_rules", columnDefinition = "TEXT")
    private String targetingRules; // JSON string with targeting criteria

    @Column(name = "include_provinces", length = 500)
    private String includeProvinces; // Comma-separated province codes

    @Column(name = "exclude_provinces", length = 500)
    private String excludeProvinces;

    @Column(name = "min_order_count")
    private Integer minOrderCount;

    @Column(name = "min_total_spent", precision = 10, scale = 2)
    private java.math.BigDecimal minTotalSpent;

    @Column(name = "days_since_last_purchase")
    private Integer daysSinceLastPurchase;

    // Language and Localization
    @Size(max = 5, message = "Language must not exceed 5 characters")
    @Column(name = "primary_language", length = 5)
    @Builder.Default
    private String primaryLanguage = "en";

    @Column(name = "bilingual_campaign", nullable = false)
    @Builder.Default
    private Boolean bilingualCampaign = false;

    @Column(name = "french_subject_line")
    private String frenchSubjectLine;

    @Column(name = "french_content", columnDefinition = "TEXT")
    private String frenchContent;

    // Canadian Compliance
    @Column(name = "casl_compliant", nullable = false)
    @Builder.Default
    private Boolean caslCompliant = true;

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = false;

    @Column(name = "adult_content_campaign", nullable = false)
    @Builder.Default
    private Boolean adultContentCampaign = true; // Default for adult shop

    @Size(max = 500, message = "Compliance notes must not exceed 500 characters")
    @Column(name = "compliance_notes", length = 500)
    private String complianceNotes;

    // A/B Testing
    @Column(name = "is_ab_test", nullable = false)
    @Builder.Default
    private Boolean isAbTest = false;

    @Size(max = 255, message = "A/B test variant must not exceed 255 characters")
    @Column(name = "ab_test_variant", length = 255)
    private String abTestVariant; // "A" or "B"

    @Column(name = "ab_test_percentage")
    private Integer abTestPercentage; // Percentage for this variant

    @Column(name = "parent_campaign_id")
    private Long parentCampaignId; // For A/B test variants

    // Analytics and Performance
    @Column(name = "total_recipients")
    @Builder.Default
    private Integer totalRecipients = 0;

    @Column(name = "delivered_count")
    @Builder.Default
    private Integer deliveredCount = 0;

    @Column(name = "opened_count")
    @Builder.Default
    private Integer openedCount = 0;

    @Column(name = "clicked_count")
    @Builder.Default
    private Integer clickedCount = 0;

    @Column(name = "unsubscribed_count")
    @Builder.Default
    private Integer unsubscribedCount = 0;

    @Column(name = "bounced_count")
    @Builder.Default
    private Integer bouncedCount = 0;

    @Column(name = "complained_count")
    @Builder.Default
    private Integer complainedCount = 0;

    // Performance Metrics
    @Column(name = "delivery_rate", precision = 5, scale = 2)
    private java.math.BigDecimal deliveryRate;

    @Column(name = "open_rate", precision = 5, scale = 2)
    private java.math.BigDecimal openRate;

    @Column(name = "click_rate", precision = 5, scale = 2)
    private java.math.BigDecimal clickRate;

    @Column(name = "unsubscribe_rate", precision = 5, scale = 2)
    private java.math.BigDecimal unsubscribeRate;

    // Revenue Attribution
    @Column(name = "attributed_revenue", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal attributedRevenue = java.math.BigDecimal.ZERO;

    @Column(name = "attributed_orders")
    @Builder.Default
    private Integer attributedOrders = 0;

    @Column(name = "average_order_value", precision = 10, scale = 2)
    private java.math.BigDecimal averageOrderValue;

    // Campaign Settings
    @Column(name = "send_time_optimization", nullable = false)
    @Builder.Default
    private Boolean sendTimeOptimization = false;

    @Column(name = "max_send_rate_per_hour")
    @Builder.Default
    private Integer maxSendRatePerHour = 1000;

    @Column(name = "track_opens", nullable = false)
    @Builder.Default
    private Boolean trackOpens = true;

    @Column(name = "track_clicks", nullable = false)
    @Builder.Default
    private Boolean trackClicks = true;

    // Creator Information
    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Size(max = 100, message = "Creator name must not exceed 100 characters")
    @Column(name = "created_by_name", length = 100)
    private String createdByName;

    @Column(name = "approved_by_user_id")
    private Long approvedByUserId;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    // Relationships
    @OneToMany(mappedBy = "emailCampaign", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<EmailCampaignRecipient> recipients = new ArrayList<>();

    // Utility Methods
    public boolean isScheduled() {
        return status == CampaignStatus.SCHEDULED && scheduledAt != null;
    }

    public boolean isSent() {
        return status == CampaignStatus.SENT || status == CampaignStatus.COMPLETED;
    }

    public boolean canBeEdited() {
        return status == CampaignStatus.DRAFT || status == CampaignStatus.SCHEDULED;
    }

    public boolean canBeSent() {
        return status == CampaignStatus.DRAFT || status == CampaignStatus.SCHEDULED;
    }

    public void markAsSent() {
        this.status = CampaignStatus.SENT;
        this.sentAt = LocalDateTime.now();
    }

    public void markAsCompleted() {
        this.status = CampaignStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
    }

    public void markAsFailed(String reason) {
        this.status = CampaignStatus.FAILED;
        this.complianceNotes = reason;
    }

    public void calculateMetrics() {
        if (totalRecipients > 0) {
            deliveryRate = java.math.BigDecimal.valueOf(deliveredCount)
                .divide(java.math.BigDecimal.valueOf(totalRecipients), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));
        }

        if (deliveredCount > 0) {
            openRate = java.math.BigDecimal.valueOf(openedCount)
                .divide(java.math.BigDecimal.valueOf(deliveredCount), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));

            clickRate = java.math.BigDecimal.valueOf(clickedCount)
                .divide(java.math.BigDecimal.valueOf(deliveredCount), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));

            unsubscribeRate = java.math.BigDecimal.valueOf(unsubscribedCount)
                .divide(java.math.BigDecimal.valueOf(deliveredCount), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));
        }

        if (attributedOrders > 0 && attributedRevenue != null) {
            averageOrderValue = attributedRevenue
                .divide(java.math.BigDecimal.valueOf(attributedOrders), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    public String getPerformanceSummary() {
        StringBuilder summary = new StringBuilder();
        
        if (deliveryRate != null) {
            summary.append(String.format("Delivered: %.1f%% ", deliveryRate));
        }
        if (openRate != null) {
            summary.append(String.format("Opened: %.1f%% ", openRate));
        }
        if (clickRate != null) {
            summary.append(String.format("Clicked: %.1f%%", clickRate));
        }
        
        return summary.toString();
    }

    public boolean isReadyToSend() {
        return emailContent != null && !emailContent.isEmpty() &&
               subjectLine != null && !subjectLine.isEmpty() &&
               targetAudience != null &&
               caslCompliant;
    }

    public String getTargetingDescription() {
        StringBuilder desc = new StringBuilder();
        desc.append(targetAudience.getDisplayName());
        
        if (includeProvinces != null && !includeProvinces.isEmpty()) {
            desc.append(" in ").append(includeProvinces);
        }
        
        if (minOrderCount != null) {
            desc.append(", min ").append(minOrderCount).append(" orders");
        }
        
        if (minTotalSpent != null) {
            desc.append(", spent $").append(minTotalSpent).append("+");
        }
        
        return desc.toString();
    }

    public void updateLastModified(Long userId, String userName) {
        // For now, just track when it was last modified
        // In a full implementation, you could add lastModifiedAt and lastModifiedBy fields
    }

    // Enums
    public enum CampaignType {
        PROMOTIONAL("Promotional"),
        NEWSLETTER("Newsletter"),
        TRANSACTIONAL("Transactional"),
        WELCOME_SERIES("Welcome Series"),
        ABANDONED_CART("Abandoned Cart"),
        BACK_IN_STOCK("Back in Stock"),
        BIRTHDAY("Birthday Campaign"),
        SEASONAL("Seasonal Campaign"),
        VIP_EXCLUSIVE("VIP Exclusive"),
        SURVEY("Customer Survey");

        private final String displayName;

        CampaignType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum CampaignStatus {
        DRAFT("Draft"),
        SCHEDULED("Scheduled"),
        SENDING("Sending"),
        SENT("Sent"),
        COMPLETED("Completed"),
        PAUSED("Paused"),
        CANCELLED("Cancelled"),
        FAILED("Failed");

        private final String displayName;

        CampaignStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum TargetAudience {
        ALL_CUSTOMERS("All Customers"),
        RECENT_CUSTOMERS("Recent Customers"),
        LOYAL_CUSTOMERS("Loyal Customers"),
        HIGH_VALUE_CUSTOMERS("High Value Customers"),
        FIRST_TIME_BUYERS("First Time Buyers"),
        REPEAT_CUSTOMERS("Repeat Customers"),
        INACTIVE_CUSTOMERS("Inactive Customers"),
        VIP_CUSTOMERS("VIP Customers"),
        AGE_VERIFIED_ONLY("Age Verified Only"),
        SPECIFIC_PROVINCE("Specific Province"),
        CUSTOM_SEGMENT("Custom Segment");

        private final String displayName;

        TargetAudience(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processCampaign() {
        // Calculate metrics when saving
        calculateMetrics();
        
        // Set CASL compliance for Canadian campaigns
        if (includeProvinces != null && 
            (includeProvinces.contains("CA") || includeProvinces.contains("QC"))) {
            caslCompliant = true;
        }
        
        // Set age verification requirement for adult content
        if (adultContentCampaign) {
            requiresAgeVerification = true;
        }
        
        // Set default primary language
        if (primaryLanguage == null) {
            primaryLanguage = "en";
        }
    }
}