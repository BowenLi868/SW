package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Email Subscription Entity for Silky Whisper Shop
 * Manages customer email subscription preferences and unsubscribe functionality
 * CASL compliant for Canadian email marketing laws
 */
@Entity
@Table(name = "email_subscriptions", indexes = {
    @Index(name = "idx_email_subscription_email", columnList = "email"),
    @Index(name = "idx_email_subscription_user", columnList = "user_id"),
    @Index(name = "idx_email_subscription_active", columnList = "is_subscribed"),
    @Index(name = "idx_email_subscription_type", columnList = "subscription_type"),
    @Index(name = "idx_email_subscription_opted_in", columnList = "opted_in_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailSubscription extends BaseEntity {

    // Customer Information
    @Column(name = "user_id")
    private Long userId; // Can be null for non-registered customers

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Size(max = 100, message = "First name must not exceed 100 characters")
    @Column(name = "first_name", length = 100)
    private String firstName;

    @Size(max = 100, message = "Last name must not exceed 100 characters")
    @Column(name = "last_name", length = 100)
    private String lastName;

    // Subscription Status
    @Column(name = "is_subscribed", nullable = false)
    @Builder.Default
    private Boolean isSubscribed = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_type", nullable = false, length = 30)
    @Builder.Default
    private SubscriptionType subscriptionType = SubscriptionType.PROMOTIONAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_status", nullable = false, length = 20)
    @Builder.Default
    private SubscriptionStatus subscriptionStatus = SubscriptionStatus.ACTIVE;

    // Consent and Compliance (CASL)
    @Column(name = "opted_in_at", nullable = false)
    @Builder.Default
    private LocalDateTime optedInAt = LocalDateTime.now();

    @Column(name = "opted_out_at")
    private LocalDateTime optedOutAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "consent_method", nullable = false, length = 30)
    @Builder.Default
    private ConsentMethod consentMethod = ConsentMethod.WEBSITE_SIGNUP;

    @Size(max = 500, message = "Consent details must not exceed 500 characters")
    @Column(name = "consent_details", length = 500)
    private String consentDetails;

    @Column(name = "double_opt_in_confirmed", nullable = false)
    @Builder.Default
    private Boolean doubleOptInConfirmed = false;

    @Column(name = "double_opt_in_token", length = 100)
    private String doubleOptInToken;

    @Column(name = "double_opt_in_confirmed_at")
    private LocalDateTime doubleOptInConfirmedAt;

    // Customer Preferences
    @Size(max = 5, message = "Language preference must not exceed 5 characters")
    @Column(name = "language_preference", length = 5)
    @Builder.Default
    private String languagePreference = "en";

    @Enumerated(EnumType.STRING)
    @Column(name = "email_frequency", length = 20)
    @Builder.Default
    private EmailFrequency emailFrequency = EmailFrequency.WEEKLY;

    // Content Preferences
    @Column(name = "promotional_emails", nullable = false)
    @Builder.Default
    private Boolean promotionalEmails = true;

    @Column(name = "newsletter_emails", nullable = false)
    @Builder.Default
    private Boolean newsletterEmails = true;

    @Column(name = "product_updates", nullable = false)
    @Builder.Default
    private Boolean productUpdates = true;

    @Column(name = "sale_notifications", nullable = false)
    @Builder.Default
    private Boolean saleNotifications = true;

    @Column(name = "back_in_stock_alerts", nullable = false)
    @Builder.Default
    private Boolean backInStockAlerts = false;

    @Column(name = "birthday_emails", nullable = false)
    @Builder.Default
    private Boolean birthdayEmails = true;

    @Column(name = "review_requests", nullable = false)
    @Builder.Default
    private Boolean reviewRequests = true;

    // Segmentation and Targeting
    @Column(name = "province", length = 2)
    private String province; // Canadian province code

    @Column(name = "age_verified", nullable = false)
    @Builder.Default
    private Boolean ageVerified = false;

    @Column(name = "vip_customer", nullable = false)
    @Builder.Default
    private Boolean vipCustomer = false;

    @Column(name = "customer_segment", length = 50)
    private String customerSegment; // High-value, New, Inactive, etc.

    @Column(name = "total_orders")
    @Builder.Default
    private Integer totalOrders = 0;

    @Column(name = "total_spent", precision = 10, scale = 2)
    @Builder.Default
    private java.math.BigDecimal totalSpent = java.math.BigDecimal.ZERO;

    @Column(name = "last_purchase_at")
    private LocalDateTime lastPurchaseAt;

    // Email Engagement Tracking
    @Column(name = "total_emails_sent")
    @Builder.Default
    private Integer totalEmailsSent = 0;

    @Column(name = "total_emails_opened")
    @Builder.Default
    private Integer totalEmailsOpened = 0;

    @Column(name = "total_emails_clicked")
    @Builder.Default
    private Integer totalEmailsClicked = 0;

    @Column(name = "last_email_sent_at")
    private LocalDateTime lastEmailSentAt;

    @Column(name = "last_email_opened_at")
    private LocalDateTime lastEmailOpenedAt;

    @Column(name = "last_email_clicked_at")
    private LocalDateTime lastEmailClickedAt;

    // Engagement Metrics
    @Column(name = "engagement_score", precision = 5, scale = 2)
    private java.math.BigDecimal engagementScore;

    @Column(name = "open_rate", precision = 5, scale = 2)
    private java.math.BigDecimal openRate;

    @Column(name = "click_rate", precision = 5, scale = 2)
    private java.math.BigDecimal clickRate;

    // Unsubscribe Information
    @Enumerated(EnumType.STRING)
    @Column(name = "unsubscribe_reason", length = 30)
    private UnsubscribeReason unsubscribeReason;

    @Size(max = 500, message = "Unsubscribe feedback must not exceed 500 characters")
    @Column(name = "unsubscribe_feedback", length = 500)
    private String unsubscribeFeedback;

    @Size(max = 100, message = "Unsubscribe source must not exceed 100 characters")
    @Column(name = "unsubscribe_source", length = 100)
    private String unsubscribeSource; // Email, website, customer service, etc.

    @Column(name = "unsubscribe_token", length = 100)
    private String unsubscribeToken;

    // Data Management and Compliance
    @Column(name = "data_retention_expires_at")
    private LocalDateTime dataRetentionExpiresAt;

    @Column(name = "gdpr_consent", nullable = false)
    @Builder.Default
    private Boolean gdprConsent = true;

    @Column(name = "marketing_consent_given", nullable = false)
    @Builder.Default
    private Boolean marketingConsentGiven = true;

    @Column(name = "last_consent_update")
    private LocalDateTime lastConsentUpdate;

    // Campaign Attribution
    @Column(name = "signup_campaign_id", length = 100)
    private String signupCampaignId;

    @Column(name = "signup_source", length = 100)
    private String signupSource; // Website, social media, referral, etc.

    @Column(name = "referrer_url", length = 500)
    private String referrerUrl;

    // Utility Methods
    public void unsubscribe(UnsubscribeReason reason, String feedback, String source) {
        this.isSubscribed = false;
        this.subscriptionStatus = SubscriptionStatus.UNSUBSCRIBED;
        this.optedOutAt = LocalDateTime.now();
        this.unsubscribeReason = reason;
        this.unsubscribeFeedback = feedback;
        this.unsubscribeSource = source;
    }

    public void resubscribe(ConsentMethod consentMethod, String details) {
        this.isSubscribed = true;
        this.subscriptionStatus = SubscriptionStatus.ACTIVE;
        this.optedInAt = LocalDateTime.now();
        this.optedOutAt = null;
        this.consentMethod = consentMethod;
        this.consentDetails = details;
        this.unsubscribeReason = null;
        this.unsubscribeFeedback = null;
        this.unsubscribeSource = null;
    }

    public void confirmDoubleOptIn(String token) {
        if (this.doubleOptInToken != null && this.doubleOptInToken.equals(token)) {
            this.doubleOptInConfirmed = true;
            this.doubleOptInConfirmedAt = LocalDateTime.now();
            this.subscriptionStatus = SubscriptionStatus.ACTIVE;
        }
    }

    public void recordEmailSent() {
        this.totalEmailsSent++;
        this.lastEmailSentAt = LocalDateTime.now();
        calculateEngagementMetrics();
    }

    public void recordEmailOpened() {
        this.totalEmailsOpened++;
        this.lastEmailOpenedAt = LocalDateTime.now();
        calculateEngagementMetrics();
    }

    public void recordEmailClicked() {
        this.totalEmailsClicked++;
        this.lastEmailClickedAt = LocalDateTime.now();
        calculateEngagementMetrics();
    }

    private void calculateEngagementMetrics() {
        if (totalEmailsSent > 0) {
            openRate = java.math.BigDecimal.valueOf(totalEmailsOpened)
                .divide(java.math.BigDecimal.valueOf(totalEmailsSent), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));

            clickRate = java.math.BigDecimal.valueOf(totalEmailsClicked)
                .divide(java.math.BigDecimal.valueOf(totalEmailsSent), 4, java.math.RoundingMode.HALF_UP)
                .multiply(java.math.BigDecimal.valueOf(100));

            // Simple engagement score calculation
            engagementScore = openRate.multiply(java.math.BigDecimal.valueOf(0.6))
                .add(clickRate.multiply(java.math.BigDecimal.valueOf(1.4)));
        }
    }

    public void updateCustomerProfile(Integer orderCount, java.math.BigDecimal totalSpending, LocalDateTime lastPurchase) {
        this.totalOrders = orderCount;
        this.totalSpent = totalSpending;
        this.lastPurchaseAt = lastPurchase;
        updateCustomerSegment();
    }

    private void updateCustomerSegment() {
        if (totalSpent != null && totalOrders != null) {
            if (totalSpent.compareTo(java.math.BigDecimal.valueOf(500)) >= 0) {
                customerSegment = "High Value";
                vipCustomer = true;
            } else if (totalOrders >= 5) {
                customerSegment = "Loyal";
            } else if (totalOrders == 1) {
                customerSegment = "First Time";
            } else if (lastPurchaseAt != null && lastPurchaseAt.isBefore(LocalDateTime.now().minusMonths(6))) {
                customerSegment = "Inactive";
            } else {
                customerSegment = "Regular";
            }
        }
    }

    public boolean isEligibleForCampaign(EmailCampaign.TargetAudience targetAudience) {
        if (!isSubscribed || subscriptionStatus != SubscriptionStatus.ACTIVE) {
            return false;
        }

        return switch (targetAudience) {
            case ALL_CUSTOMERS -> true;
            case RECENT_CUSTOMERS -> lastPurchaseAt != null && 
                lastPurchaseAt.isAfter(LocalDateTime.now().minusMonths(3));
            case LOYAL_CUSTOMERS -> totalOrders != null && totalOrders >= 5;
            case HIGH_VALUE_CUSTOMERS -> vipCustomer || 
                (totalSpent != null && totalSpent.compareTo(java.math.BigDecimal.valueOf(300)) >= 0);
            case FIRST_TIME_BUYERS -> totalOrders != null && totalOrders == 1;
            case REPEAT_CUSTOMERS -> totalOrders != null && totalOrders > 1;
            case INACTIVE_CUSTOMERS -> "Inactive".equals(customerSegment);
            case VIP_CUSTOMERS -> vipCustomer;
            case AGE_VERIFIED_ONLY -> ageVerified;
            default -> false;
        };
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

    public boolean shouldReceiveEmail(EmailTemplate.TemplateType templateType) {
        if (!isSubscribed || subscriptionStatus != SubscriptionStatus.ACTIVE) {
            return false;
        }

        return switch (templateType) {
            case PROMOTIONAL -> promotionalEmails;
            case NEWSLETTER -> newsletterEmails;
            case BACK_IN_STOCK -> backInStockAlerts;
            case BIRTHDAY -> birthdayEmails;
            case REVIEW_REQUEST -> reviewRequests;
            case WELCOME, ORDER_CONFIRMATION, SHIPPING_NOTIFICATION -> true; // Always send transactional
            default -> true;
        };
    }

    public void updatePreferences(Boolean promotional, Boolean newsletter, Boolean productUpdates, 
                                 Boolean saleNotifications, Boolean backInStock, Boolean birthday, 
                                 Boolean reviews, EmailFrequency frequency) {
        this.promotionalEmails = promotional != null ? promotional : this.promotionalEmails;
        this.newsletterEmails = newsletter != null ? newsletter : this.newsletterEmails;
        this.productUpdates = productUpdates != null ? productUpdates : this.productUpdates;
        this.saleNotifications = saleNotifications != null ? saleNotifications : this.saleNotifications;
        this.backInStockAlerts = backInStock != null ? backInStock : this.backInStockAlerts;
        this.birthdayEmails = birthday != null ? birthday : this.birthdayEmails;
        this.reviewRequests = reviews != null ? reviews : this.reviewRequests;
        this.emailFrequency = frequency != null ? frequency : this.emailFrequency;
        this.lastConsentUpdate = LocalDateTime.now();
    }

    public boolean isEngaged() {
        return engagementScore != null && 
               engagementScore.compareTo(java.math.BigDecimal.valueOf(20)) >= 0;
    }

    public String getEngagementLevel() {
        if (engagementScore == null) return "Unknown";
        
        if (engagementScore.compareTo(java.math.BigDecimal.valueOf(50)) >= 0) {
            return "Highly Engaged";
        } else if (engagementScore.compareTo(java.math.BigDecimal.valueOf(20)) >= 0) {
            return "Moderately Engaged";
        } else {
            return "Low Engagement";
        }
    }

    // Enums
    public enum SubscriptionType {
        PROMOTIONAL("Promotional Emails"),
        NEWSLETTER("Newsletter"),
        TRANSACTIONAL("Transactional Only"),
        ALL("All Email Types");

        private final String displayName;

        SubscriptionType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum SubscriptionStatus {
        ACTIVE("Active"),
        UNSUBSCRIBED("Unsubscribed"),
        BOUNCED("Bounced"),
        COMPLAINED("Complained"),
        PENDING_CONFIRMATION("Pending Confirmation"),
        SUPPRESSED("Suppressed");

        private final String displayName;

        SubscriptionStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ConsentMethod {
        WEBSITE_SIGNUP("Website Signup"),
        CHECKOUT_PROCESS("Checkout Process"),
        CUSTOMER_SERVICE("Customer Service"),
        SOCIAL_MEDIA("Social Media"),
        REFERRAL("Referral"),
        IMPORTED_LIST("Imported List"),
        PHONE_SIGNUP("Phone Signup"),
        EVENT_SIGNUP("Event Signup");

        private final String displayName;

        ConsentMethod(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum EmailFrequency {
        DAILY("Daily"),
        WEEKLY("Weekly"),
        MONTHLY("Monthly"),
        QUARTERLY("Quarterly"),
        MAJOR_SALES_ONLY("Major Sales Only");

        private final String displayName;

        EmailFrequency(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum UnsubscribeReason {
        TOO_FREQUENT("Too Frequent"),
        NOT_RELEVANT("Not Relevant"),
        NEVER_SIGNED_UP("Never Signed Up"),
        TOO_MANY_EMAILS("Too Many Emails"),
        CHANGED_EMAIL("Changed Email Address"),
        NO_LONGER_INTERESTED("No Longer Interested"),
        SPAM_COMPLAINT("Spam Complaint"),
        PRIVACY_CONCERNS("Privacy Concerns"),
        OTHER("Other");

        private final String displayName;

        UnsubscribeReason(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processSubscription() {
        // Set data retention expiry (3 years from opt-out for CASL compliance)
        if (optedOutAt != null && dataRetentionExpiresAt == null) {
            dataRetentionExpiresAt = optedOutAt.plusYears(3);
        }

        // Update customer segment
        updateCustomerSegment();

        // Calculate engagement metrics
        if (totalEmailsSent > 0) {
            calculateEngagementMetrics();
        }

        // Generate unsubscribe token if needed
        if (unsubscribeToken == null && isSubscribed) {
            unsubscribeToken = java.util.UUID.randomUUID().toString();
        }

        // Ensure language preference is set
        if (languagePreference == null) {
            languagePreference = "en";
        }
    }
}