package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Email Campaign Recipient Entity for Silky Whisper Shop
 * Tracks individual recipient status for each email campaign
 */
@Entity
@Table(name = "email_campaign_recipients", indexes = {
    @Index(name = "idx_campaign_recipient_campaign", columnList = "campaign_id"),
    @Index(name = "idx_campaign_recipient_email", columnList = "email"),
    @Index(name = "idx_campaign_recipient_status", columnList = "status"),
    @Index(name = "idx_campaign_recipient_sent", columnList = "sent_at"),
    @Index(name = "idx_campaign_recipient_user", columnList = "user_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailCampaignRecipient extends BaseEntity {

    // Campaign and Recipient Information
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id", nullable = false)
    private EmailCampaign emailCampaign;

    @Column(name = "campaign_id", insertable = false, updatable = false)
    private Long campaignId;

    @Column(name = "user_id")
    private Long userId; // Can be null for non-registered customers

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    // Delivery Status
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private DeliveryStatus status = DeliveryStatus.PENDING;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "bounced_at")
    private LocalDateTime bouncedAt;

    @Column(name = "failed_at")
    private LocalDateTime failedAt;

    // Engagement Tracking
    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    @Column(name = "first_opened_at")
    private LocalDateTime firstOpenedAt;

    @Column(name = "last_opened_at")
    private LocalDateTime lastOpenedAt;

    @Column(name = "open_count")
    @Builder.Default
    private Integer openCount = 0;

    @Column(name = "clicked_at")
    private LocalDateTime clickedAt;

    @Column(name = "first_clicked_at")
    private LocalDateTime firstClickedAt;

    @Column(name = "last_clicked_at")
    private LocalDateTime lastClickedAt;

    @Column(name = "click_count")
    @Builder.Default
    private Integer clickCount = 0;

    // Unsubscribe Tracking
    @Column(name = "unsubscribed_at")
    private LocalDateTime unsubscribedAt;

    @Column(name = "complained_at")
    private LocalDateTime complainedAt;

    // Personalization Data
    @Column(name = "language_sent", length = 5)
    @Builder.Default
    private String languageSent = "en";

    @Column(name = "personalized_subject")
    private String personalizedSubject;

    @Column(name = "personalized_content", columnDefinition = "TEXT")
    private String personalizedContent;

    // A/B Testing
    @Column(name = "ab_test_variant", length = 10)
    private String abTestVariant; // "A" or "B"

    // Error Information
    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "bounce_reason", length = 255)
    private String bounceReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "bounce_type", length = 20)
    private BounceType bounceType;

    // Customer Segmentation at Send Time
    @Column(name = "customer_segment", length = 50)
    private String customerSegment;

    @Column(name = "province", length = 2)
    private String province;

    @Column(name = "total_orders_at_send")
    private Integer totalOrdersAtSend;

    @Column(name = "total_spent_at_send", precision = 10, scale = 2)
    private java.math.BigDecimal totalSpentAtSend;

    // Revenue Attribution
    @Column(name = "attributed_order_id")
    private Long attributedOrderId;

    @Column(name = "attributed_revenue", precision = 10, scale = 2)
    private java.math.BigDecimal attributedRevenue;

    @Column(name = "attribution_window_hours")
    @Builder.Default
    private Integer attributionWindowHours = 168; // 7 days default

    // Utility Methods
    public void markAsSent(String subject, String content) {
        this.status = DeliveryStatus.SENT;
        this.sentAt = LocalDateTime.now();
        this.personalizedSubject = subject;
        this.personalizedContent = content;
    }

    public void markAsDelivered() {
        this.status = DeliveryStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now();
    }

    public void markAsBounced(String reason, BounceType type) {
        this.status = DeliveryStatus.BOUNCED;
        this.bouncedAt = LocalDateTime.now();
        this.bounceReason = reason;
        this.bounceType = type;
    }

    public void markAsFailed(String errorMessage) {
        this.status = DeliveryStatus.FAILED;
        this.failedAt = LocalDateTime.now();
        this.errorMessage = errorMessage;
    }

    public void recordOpen() {
        LocalDateTime now = LocalDateTime.now();
        
        if (this.firstOpenedAt == null) {
            this.firstOpenedAt = now;
        }
        
        this.lastOpenedAt = now;
        this.openedAt = now;
        this.openCount = (this.openCount != null ? this.openCount : 0) + 1;
    }

    public void recordClick() {
        LocalDateTime now = LocalDateTime.now();
        
        if (this.firstClickedAt == null) {
            this.firstClickedAt = now;
        }
        
        this.lastClickedAt = now;
        this.clickedAt = now;
        this.clickCount = (this.clickCount != null ? this.clickCount : 0) + 1;
    }

    public void recordUnsubscribe() {
        this.unsubscribedAt = LocalDateTime.now();
    }

    public void recordComplaint() {
        this.complainedAt = LocalDateTime.now();
    }

    public void attributeRevenue(Long orderId, java.math.BigDecimal revenue) {
        this.attributedOrderId = orderId;
        this.attributedRevenue = revenue;
    }

    public boolean isWithinAttributionWindow() {
        if (clickedAt == null) return false;
        
        LocalDateTime windowEnd = clickedAt.plusHours(attributionWindowHours);
        return LocalDateTime.now().isBefore(windowEnd);
    }

    public String getFullName() {
        if (firstName != null && lastName != null) {
            return firstName + " " + lastName;
        } else if (firstName != null) {
            return firstName;
        } else if (lastName != null) {
            return lastName;
        }
        return "Valued Customer";
    }

    public boolean hasEngaged() {
        return openCount > 0 || clickCount > 0;
    }

    public boolean hasClicked() {
        return clickCount > 0;
    }

    public boolean hasOpened() {
        return openCount > 0;
    }

    public String getEngagementSummary() {
        StringBuilder summary = new StringBuilder();
        
        if (openCount > 0) {
            summary.append(String.format("Opened %d times", openCount));
        }
        
        if (clickCount > 0) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(String.format("Clicked %d times", clickCount));
        }
        
        if (attributedRevenue != null && attributedRevenue.compareTo(java.math.BigDecimal.ZERO) > 0) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(String.format("Generated $%.2f", attributedRevenue));
        }
        
        if (summary.length() == 0) {
            summary.append("No engagement");
        }
        
        return summary.toString();
    }

    public void updateCustomerProfile(String segment, String provinceCode, Integer orders, java.math.BigDecimal spent) {
        this.customerSegment = segment;
        this.province = provinceCode;
        this.totalOrdersAtSend = orders;
        this.totalSpentAtSend = spent;
    }

    // Enums
    public enum DeliveryStatus {
        PENDING("Pending"),
        SENT("Sent"),
        DELIVERED("Delivered"),
        OPENED("Opened"),
        CLICKED("Clicked"),
        BOUNCED("Bounced"),
        FAILED("Failed"),
        UNSUBSCRIBED("Unsubscribed"),
        COMPLAINED("Complained");

        private final String displayName;

        DeliveryStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum BounceType {
        HARD_BOUNCE("Hard Bounce"),
        SOFT_BOUNCE("Soft Bounce"),
        BLOCK("Block"),
        SPAM("Spam"),
        INVALID_EMAIL("Invalid Email"),
        MAILBOX_FULL("Mailbox Full"),
        TEMPORARY_FAILURE("Temporary Failure");

        private final String displayName;

        BounceType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processRecipient() {
        // Set default language if not specified
        if (languageSent == null) {
            languageSent = "en";
        }
        
        // Ensure attribution window is set
        if (attributionWindowHours == null) {
            attributionWindowHours = 168; // 7 days
        }
    }
}