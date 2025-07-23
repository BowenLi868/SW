package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Review Entity for Silky Whisper Shop
 * Manages product reviews with age verification, moderation, and Canadian compliance
 */
@Entity
@Table(name = "reviews", indexes = {
    @Index(name = "idx_review_product", columnList = "product_id"),
    @Index(name = "idx_review_user", columnList = "user_id"),
    @Index(name = "idx_review_rating", columnList = "rating"),
    @Index(name = "idx_review_approved", columnList = "is_approved"),
    @Index(name = "idx_review_helpful", columnList = "helpful_count"),
    @Index(name = "idx_review_created", columnList = "created_at"),
    @Index(name = "idx_review_verified_purchase", columnList = "is_verified_purchase")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    // Review Content
    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must not exceed 5")
    @Column(name = "rating", nullable = false)
    private Integer rating;

    @Size(max = 100, message = "Title must not exceed 100 characters")
    @Column(name = "title", length = 100)
    private String title;

    @Size(max = 2000, message = "Review text must not exceed 2000 characters")
    @Column(name = "review_text", length = 2000)
    private String reviewText;

    // Review Categories (for adult products)
    @Column(name = "quality_rating")
    @Min(value = 1) @Max(value = 5)
    private Integer qualityRating;

    @Column(name = "comfort_rating")
    @Min(value = 1) @Max(value = 5)
    private Integer comfortRating;

    @Column(name = "design_rating")
    @Min(value = 1) @Max(value = 5)
    private Integer designRating;

    @Column(name = "value_rating")
    @Min(value = 1) @Max(value = 5)
    private Integer valueRating;

    @Column(name = "size_accuracy_rating")
    @Min(value = 1) @Max(value = 5)
    private Integer sizeAccuracyRating;

    // Verification and Trust
    @Column(name = "is_verified_purchase", nullable = false)
    @Builder.Default
    private Boolean isVerifiedPurchase = false;

    @Column(name = "purchase_date")
    private LocalDateTime purchaseDate;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "days_since_purchase")
    private Integer daysSincePurchase;

    // Age Verification and Compliance
    @Column(name = "reviewer_age_verified", nullable = false)
    @Builder.Default
    private Boolean reviewerAgeVerified = false;

    @Column(name = "age_verification_method", length = 50)
    private String ageVerificationMethod;

    @Column(name = "contains_adult_content", nullable = false)
    @Builder.Default
    private Boolean containsAdultContent = false;

    @Column(name = "requires_age_verification_to_view", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerificationToView = true;

    // Moderation and Approval
    @Column(name = "is_approved", nullable = false)
    @Builder.Default
    private Boolean isApproved = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", length = 20)
    @Builder.Default
    private ModerationStatus moderationStatus = ModerationStatus.PENDING;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Size(max = 500, message = "Moderation notes must not exceed 500 characters")
    @Column(name = "moderation_notes", length = 500)
    private String moderationNotes;

    @Column(name = "auto_approved", nullable = false)
    @Builder.Default
    private Boolean autoApproved = false;

    // Content Quality and Spam Detection
    @Column(name = "spam_score", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal spamScore = BigDecimal.ZERO;

    @Column(name = "quality_score", precision = 5, scale = 2)
    private BigDecimal qualityScore;

    @Column(name = "helpfulness_score", precision = 5, scale = 2)
    private BigDecimal helpfulnessScore;

    @Column(name = "language_detected", length = 10)
    @Builder.Default
    private String languageDetected = "en";

    // User Interaction
    @Column(name = "helpful_count")
    @Builder.Default
    private Integer helpfulCount = 0;

    @Column(name = "not_helpful_count")
    @Builder.Default
    private Integer notHelpfulCount = 0;

    @Column(name = "report_count")
    @Builder.Default
    private Integer reportCount = 0;

    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    // Reviewer Information (anonymized for privacy)
    @Size(max = 50, message = "Display name must not exceed 50 characters")
    @Column(name = "reviewer_display_name", length = 50)
    private String reviewerDisplayName;

    @Column(name = "reviewer_location", length = 100)
    private String reviewerLocation; // Province/city only for privacy

    @Column(name = "is_anonymous", nullable = false)
    @Builder.Default
    private Boolean isAnonymous = false;

    @Column(name = "show_initials_only", nullable = false)
    @Builder.Default
    private Boolean showInitialsOnly = true;

    // Review Metadata
    @Enumerated(EnumType.STRING)
    @Column(name = "review_source", length = 20)
    @Builder.Default
    private ReviewSource reviewSource = ReviewSource.WEBSITE;

    @Column(name = "device_type", length = 20)
    private String deviceType;

    @Column(name = "ip_address_hash", length = 64)
    private String ipAddressHash; // Hashed for privacy compliance

    // Product Information Snapshot
    @Column(name = "product_name_at_time", length = 255)
    private String productNameAtTime;

    @Column(name = "variant_name_at_time", length = 255)
    private String variantNameAtTime;

    @Column(name = "price_at_time", precision = 10, scale = 2)
    private BigDecimal priceAtTime;

    // Response from Business
    @Size(max = 1000, message = "Business response must not exceed 1000 characters")
    @Column(name = "business_response", length = 1000)
    private String businessResponse;

    @Column(name = "business_response_date")
    private LocalDateTime businessResponseDate;

    @Column(name = "business_responder", length = 100)
    private String businessResponder;

    // Canadian Privacy Compliance
    @Column(name = "data_retention_consent", nullable = false)
    @Builder.Default
    private Boolean dataRetentionConsent = false;

    @Column(name = "marketing_consent", nullable = false)
    @Builder.Default
    private Boolean marketingConsent = false;

    @Column(name = "can_contact_for_followup", nullable = false)
    @Builder.Default
    private Boolean canContactForFollowup = false;

    @Column(name = "data_retention_expires_at")
    private LocalDateTime dataRetentionExpiresAt;

    // Review Incentives (if applicable)
    @Column(name = "incentivized_review", nullable = false)
    @Builder.Default
    private Boolean incentivizedReview = false;

    @Column(name = "incentive_type", length = 50)
    private String incentiveType; // "discount", "points", "free_sample", etc.

    @Size(max = 200, message = "Incentive disclosure must not exceed 200 characters")
    @Column(name = "incentive_disclosure", length = 200)
    private String incentiveDisclosure;

    // Media Attachments
    @Column(name = "has_images", nullable = false)
    @Builder.Default
    private Boolean hasImages = false;

    @Column(name = "has_videos", nullable = false)
    @Builder.Default
    private Boolean hasVideos = false;

    @Column(name = "image_urls", columnDefinition = "TEXT")
    private String imageUrls; // JSON array of image URLs

    @Column(name = "video_urls", columnDefinition = "TEXT")
    private String videoUrls; // JSON array of video URLs

    // Utility Methods
    public boolean canBeViewedBy(boolean viewerAgeVerified) {
        if (!isApproved || !isVisible()) return false;
        if (!requiresAgeVerificationToView) return true;
        return viewerAgeVerified;
    }

    public boolean isVisible() {
        return moderationStatus == ModerationStatus.APPROVED && isApproved;
    }

    public boolean isHighQuality() {
        return qualityScore != null && qualityScore.compareTo(new BigDecimal("75")) >= 0;
    }

    public boolean isHelpful() {
        if (helpfulCount == null) return false;
        int total = helpfulCount + (notHelpfulCount != null ? notHelpfulCount : 0);
        return total >= 5 && helpfulCount >= (total * 0.7); // 70% helpful threshold
    }

    public boolean isLikelySpam() {
        return spamScore != null && spamScore.compareTo(new BigDecimal("50")) > 0;
    }

    public boolean requiresManualReview() {
        return containsAdultContent || 
               reportCount > 2 || 
               isLikelySpam() ||
               (reviewText != null && reviewText.length() > 1500);
    }

    public void approve(String approverName) {
        this.isApproved = true;
        this.moderationStatus = ModerationStatus.APPROVED;
        this.approvedBy = approverName;
        this.approvedAt = LocalDateTime.now();
    }

    public void reject(String reason) {
        this.isApproved = false;
        this.moderationStatus = ModerationStatus.REJECTED;
        this.moderationNotes = reason;
    }

    public void flagForReview(String reason) {
        this.moderationStatus = ModerationStatus.FLAGGED;
        this.moderationNotes = reason;
        this.reportCount = (this.reportCount != null ? this.reportCount : 0) + 1;
    }

    public void markAsHelpful() {
        this.helpfulCount = (this.helpfulCount != null ? this.helpfulCount : 0) + 1;
        updateHelpfulnessScore();
    }

    public void markAsNotHelpful() {
        this.notHelpfulCount = (this.notHelpfulCount != null ? this.notHelpfulCount : 0) + 1;
        updateHelpfulnessScore();
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount != null ? this.viewCount : 0L) + 1;
    }

    private void updateHelpfulnessScore() {
        int total = helpfulCount + notHelpfulCount;
        if (total > 0) {
            this.helpfulnessScore = new BigDecimal(helpfulCount)
                .divide(new BigDecimal(total), 4, BigDecimal.ROUND_HALF_UP)
                .multiply(new BigDecimal("100"));
        }
    }

    public String getDisplayName() {
        if (isAnonymous) return "Anonymous";
        if (showInitialsOnly && reviewerDisplayName != null) {
            return getInitials(reviewerDisplayName);
        }
        return reviewerDisplayName != null ? reviewerDisplayName : "Anonymous";
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "A.";
        
        String[] parts = name.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        
        for (String part : parts) {
            if (!part.isEmpty()) {
                initials.append(part.charAt(0)).append(".");
            }
        }
        
        return initials.toString().toUpperCase();
    }

    public BigDecimal getOverallRating() {
        // Calculate weighted average if detailed ratings exist
        if (qualityRating != null && comfortRating != null && designRating != null) {
            BigDecimal total = new BigDecimal(qualityRating + comfortRating + designRating + valueRating);
            return total.divide(new BigDecimal("4"), 2, BigDecimal.ROUND_HALF_UP);
        }
        return new BigDecimal(rating);
    }

    public String getRatingStars() {
        StringBuilder stars = new StringBuilder();
        int fullStars = rating;
        
        for (int i = 0; i < 5; i++) {
            if (i < fullStars) {
                stars.append("★");
            } else {
                stars.append("☆");
            }
        }
        
        return stars.toString();
    }

    public boolean isRecentReview() {
        return getCreatedAt().isAfter(LocalDateTime.now().minusDays(30));
    }

    public boolean isVerifiedAndRecent() {
        return isVerifiedPurchase && isRecentReview();
    }

    public void addBusinessResponse(String response, String responder) {
        this.businessResponse = response;
        this.businessResponseDate = LocalDateTime.now();
        this.businessResponder = responder;
    }

    public boolean hasBusinessResponse() {
        return businessResponse != null && !businessResponse.trim().isEmpty();
    }

    public String getTimeSincePurchase() {
        if (daysSincePurchase == null) return "Unknown";
        
        if (daysSincePurchase < 7) return "Less than a week";
        if (daysSincePurchase < 30) return "A few weeks";
        if (daysSincePurchase < 90) return "A few months";
        return "Several months";
    }

    public void calculateDaysSincePurchase() {
        if (purchaseDate != null) {
            this.daysSincePurchase = (int) java.time.temporal.ChronoUnit.DAYS.between(
                purchaseDate.toLocalDate(), 
                LocalDateTime.now().toLocalDate()
            );
        }
    }

    // Enums
    public enum ModerationStatus {
        PENDING("Pending Review"),
        APPROVED("Approved"),
        REJECTED("Rejected"),
        FLAGGED("Flagged"),
        AUTO_APPROVED("Auto-Approved"),
        SPAM("Marked as Spam");

        private final String displayName;

        ModerationStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ReviewSource {
        WEBSITE("Website"),
        MOBILE_APP("Mobile App"),
        EMAIL_INVITATION("Email Invitation"),
        THIRD_PARTY("Third Party"),
        IMPORT("Imported");

        private final String displayName;

        ReviewSource(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processReview() {
        // Set product snapshot
        if (product != null) {
            this.productNameAtTime = product.getName();
            this.priceAtTime = product.getPrice();
            this.containsAdultContent = product.getAgeRestricted();
        }
        
        if (productVariant != null) {
            this.variantNameAtTime = productVariant.getTitle();
            if (productVariant.getPrice() != null) {
                this.priceAtTime = productVariant.getPrice();
            }
        }
        
        // Calculate days since purchase
        calculateDaysSincePurchase();
        
        // Auto-detect adult content and set age verification requirements
        if (Boolean.TRUE.equals(containsAdultContent)) {
            this.requiresAgeVerificationToView = true;
        }
        
        // Set display name if not provided
        if (reviewerDisplayName == null && user != null) {
            if (isAnonymous) {
                this.reviewerDisplayName = "Anonymous Customer";
            } else if (showInitialsOnly) {
                this.reviewerDisplayName = user.getFirstName();
            }
        }
        
        // Set data retention expiry (7 years for Canadian compliance)
        if (dataRetentionExpiresAt == null) {
            this.dataRetentionExpiresAt = LocalDateTime.now().plusYears(7);
        }
        
        // Auto-approve low-risk reviews
        if (moderationStatus == ModerationStatus.PENDING && 
            !containsAdultContent && 
            isVerifiedPurchase && 
            (spamScore == null || spamScore.compareTo(new BigDecimal("20")) < 0)) {
            this.moderationStatus = ModerationStatus.AUTO_APPROVED;
            this.isApproved = true;
            this.autoApproved = true;
            this.approvedAt = LocalDateTime.now();
        }
    }
}