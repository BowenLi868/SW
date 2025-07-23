package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Product Image Entity for Silky Whisper Shop
 * Manages product images with SEO optimization and adult content compliance
 */
@Entity
@Table(name = "product_images", indexes = {
    @Index(name = "idx_product_image_product", columnList = "product_id"),
    @Index(name = "idx_product_image_variant", columnList = "product_variant_id"),
    @Index(name = "idx_product_image_position", columnList = "position"),
    @Index(name = "idx_product_image_featured", columnList = "is_featured"),
    @Index(name = "idx_product_image_approved", columnList = "is_approved"),
    @Index(name = "idx_product_image_filename", columnList = "filename")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductImage extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    // Image File Information
    @NotBlank(message = "Filename is required")
    @Size(max = 255, message = "Filename must not exceed 255 characters")
    @Column(name = "filename", nullable = false)
    private String filename;

    @NotBlank(message = "Image URL is required")
    @Size(max = 500, message = "Image URL must not exceed 500 characters")
    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Size(max = 500, message = "Original URL must not exceed 500 characters")
    @Column(name = "original_url", length = 500)
    private String originalUrl;

    @Size(max = 500, message = "Thumbnail URL must not exceed 500 characters")
    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Size(max = 500, message = "Medium URL must not exceed 500 characters")
    @Column(name = "medium_url", length = 500)
    private String mediumUrl;

    @Size(max = 500, message = "Large URL must not exceed 500 characters")
    @Column(name = "large_url", length = 500)
    private String largeUrl;

    // Image Properties
    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;

    @Column(name = "file_size")
    private Long fileSize; // in bytes

    @Size(max = 20, message = "File format must not exceed 20 characters")
    @Column(name = "file_format", length = 20)
    private String fileFormat; // JPEG, PNG, WEBP, etc.

    @Size(max = 50, message = "MIME type must not exceed 50 characters")
    @Column(name = "mime_type", length = 50)
    private String mimeType;

    // SEO and Accessibility
    @NotBlank(message = "Alt text is required for SEO and accessibility")
    @Size(max = 255, message = "Alt text must not exceed 255 characters")
    @Column(name = "alt_text", nullable = false)
    private String altText;

    @Size(max = 500, message = "Caption must not exceed 500 characters")
    @Column(name = "caption", length = 500)
    private String caption;

    @Size(max = 500, message = "Title must not exceed 500 characters")
    @Column(name = "title", length = 500)
    private String title;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    @Column(name = "description", length = 1000)
    private String description;

    // Image Organization
    @Min(value = 0, message = "Position must be 0 or greater")
    @Column(name = "position")
    @Builder.Default
    private Integer position = 0;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private Boolean isPrimary = false;

    @Column(name = "is_visible", nullable = false)
    @Builder.Default
    private Boolean isVisible = true;

    // Image Categories
    @Enumerated(EnumType.STRING)
    @Column(name = "image_type", length = 20)
    @Builder.Default
    private ImageType imageType = ImageType.PRODUCT;

    @Size(max = 100, message = "Category must not exceed 100 characters")
    @Column(name = "category", length = 100)
    private String category; // "main", "detail", "lifestyle", "packaging", etc.

    @Size(max = 100, message = "Color variant must not exceed 100 characters")
    @Column(name = "color_variant", length = 100)
    private String colorVariant;

    // Adult Content Compliance and Moderation
    @Column(name = "contains_adult_content", nullable = false)
    @Builder.Default
    private Boolean containsAdultContent = true; // Default to true for adult products

    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = true;

    @Column(name = "is_approved", nullable = false)
    @Builder.Default
    private Boolean isApproved = false;

    @Column(name = "moderation_status", length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ModerationStatus moderationStatus = ModerationStatus.PENDING;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Size(max = 500, message = "Moderation notes must not exceed 500 characters")
    @Column(name = "moderation_notes", length = 500)
    private String moderationNotes;

    // Privacy and Discretion
    @Column(name = "requires_age_verification_to_view", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerificationToView = true;

    @Column(name = "blur_by_default", nullable = false)
    @Builder.Default
    private Boolean blurByDefault = true;

    @Column(name = "hide_from_gallery", nullable = false)
    @Builder.Default
    private Boolean hideFromGallery = false;

    @Column(name = "discreet_filename", nullable = false)
    @Builder.Default
    private Boolean discreetFilename = true;

    // Image Quality and Optimization
    @Min(value = 1, message = "Quality score must be at least 1")
    @Max(value = 100, message = "Quality score must not exceed 100")
    @Column(name = "quality_score")
    private Integer qualityScore;

    @Column(name = "is_optimized", nullable = false)
    @Builder.Default
    private Boolean isOptimized = false;

    @Column(name = "has_webp_version", nullable = false)
    @Builder.Default
    private Boolean hasWebpVersion = false;

    @Size(max = 500, message = "WebP URL must not exceed 500 characters")
    @Column(name = "webp_url", length = 500)
    private String webpUrl;

    @Column(name = "compression_ratio", precision = 5, scale = 2)
    private java.math.BigDecimal compressionRatio;

    // SEO and Schema Markup
    @Size(max = 500, message = "Schema properties must not exceed 500 characters")
    @Column(name = "schema_properties", length = 500)
    private String schemaProperties; // JSON string for structured data

    @Column(name = "seo_score")
    private Integer seoScore;

    @Column(name = "loading_priority", length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private LoadingPriority loadingPriority = LoadingPriority.NORMAL;

    // Usage Analytics
    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "download_count")
    @Builder.Default
    private Long downloadCount = 0L;

    @Column(name = "zoom_count")
    @Builder.Default
    private Long zoomCount = 0L;

    @Column(name = "last_viewed_at")
    private LocalDateTime lastViewedAt;

    // External References
    @Size(max = 255, message = "CDN URL must not exceed 255 characters")
    @Column(name = "cdn_url")
    private String cdnUrl;

    @Size(max = 100, message = "External ID must not exceed 100 characters")
    @Column(name = "external_id", length = 100)
    private String externalId;

    @Size(max = 500, message = "Backup URLs must not exceed 500 characters")
    @Column(name = "backup_urls", length = 500)
    private String backupUrls; // JSON array of backup URLs

    // Utility Methods
    public boolean canBeViewedBy(boolean isAgeVerified) {
        if (!isVisible || !isApproved) return false;
        if (!requiresAgeVerificationToView) return true;
        return isAgeVerified;
    }

    public boolean shouldBeBlurred(boolean isAgeVerified) {
        if (!containsAdultContent) return false;
        if (!blurByDefault) return false;
        return !isAgeVerified;
    }

    public String getOptimalImageUrl(String preferredFormat, boolean supportsWebP) {
        if (supportsWebP && hasWebpVersion && webpUrl != null) {
            return webpUrl;
        }
        
        if (cdnUrl != null) {
            return cdnUrl;
        }
        
        return imageUrl;
    }

    public String getResponsiveImageUrl(ImageSize size) {
        return switch (size) {
            case THUMBNAIL -> thumbnailUrl != null ? thumbnailUrl : imageUrl;
            case MEDIUM -> mediumUrl != null ? mediumUrl : imageUrl;
            case LARGE -> largeUrl != null ? largeUrl : imageUrl;
            case ORIGINAL -> originalUrl != null ? originalUrl : imageUrl;
        };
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
        this.isVisible = false;
    }

    public void flagForReview(String reason) {
        this.moderationStatus = ModerationStatus.FLAGGED;
        this.moderationNotes = reason;
        this.isVisible = false;
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0L : this.viewCount) + 1;
        this.lastViewedAt = LocalDateTime.now();
    }

    public void incrementDownloadCount() {
        this.downloadCount = (this.downloadCount == null ? 0L : this.downloadCount) + 1;
    }

    public void incrementZoomCount() {
        this.zoomCount = (this.zoomCount == null ? 0L : this.zoomCount) + 1;
    }

    public boolean isHighQuality() {
        return qualityScore != null && qualityScore >= 80;
    }

    public boolean requiresOptimization() {
        return !isOptimized || (fileSize != null && fileSize > 500000); // > 500KB
    }

    public String getAspectRatio() {
        if (width == null || height == null || height == 0) return "unknown";
        
        double ratio = (double) width / height;
        if (Math.abs(ratio - 1.0) < 0.1) return "1:1";
        if (Math.abs(ratio - 1.33) < 0.1) return "4:3";
        if (Math.abs(ratio - 1.77) < 0.1) return "16:9";
        return String.format("%.2f:1", ratio);
    }

    public boolean isSeoOptimized() {
        return altText != null && !altText.trim().isEmpty() &&
               title != null && !title.trim().isEmpty() &&
               filename != null && !filename.contains("IMG_") &&
               seoScore != null && seoScore >= 80;
    }

    public String generateSeoFriendlyFilename() {
        if (product == null) return filename;
        
        StringBuilder seoFilename = new StringBuilder();
        
        // Add product name (cleaned)
        String productName = product.getName()
            .toLowerCase()
            .replaceAll("[^a-z0-9\\s]", "")
            .replaceAll("\\s+", "-");
        seoFilename.append(productName);
        
        // Add variant info if applicable
        if (productVariant != null && colorVariant != null) {
            seoFilename.append("-").append(colorVariant.toLowerCase().replace(" ", "-"));
        }
        
        // Add image type
        if (category != null) {
            seoFilename.append("-").append(category.toLowerCase());
        }
        
        // Add file format
        if (fileFormat != null) {
            seoFilename.append(".").append(fileFormat.toLowerCase());
        }
        
        return seoFilename.toString();
    }

    public void optimizeForSeo() {
        // Generate SEO-friendly filename if needed
        if (filename.startsWith("IMG_") || filename.startsWith("DSC_")) {
            this.filename = generateSeoFriendlyFilename();
        }
        
        // Ensure alt text is descriptive
        if (altText == null || altText.trim().isEmpty()) {
            generateAltText();
        }
        
        // Set appropriate loading priority
        if (isPrimary || isFeatured) {
            this.loadingPriority = LoadingPriority.HIGH;
        }
        
        // Calculate SEO score
        calculateSeoScore();
    }

    private void generateAltText() {
        if (product == null) return;
        
        StringBuilder alt = new StringBuilder();
        alt.append(product.getName());
        
        if (productVariant != null && colorVariant != null) {
            alt.append(" in ").append(colorVariant);
        }
        
        if (category != null && !category.equals("main")) {
            alt.append(" - ").append(category).append(" view");
        }
        
        this.altText = alt.toString();
    }

    private void calculateSeoScore() {
        int score = 0;
        
        // Alt text quality (30 points)
        if (altText != null && altText.length() > 10 && altText.length() < 150) {
            score += 30;
        } else if (altText != null && !altText.trim().isEmpty()) {
            score += 15;
        }
        
        // Filename quality (20 points)
        if (filename != null && !filename.startsWith("IMG_") && 
            !filename.startsWith("DSC_") && filename.contains("-")) {
            score += 20;
        }
        
        // Title and description (20 points)
        if (title != null && !title.trim().isEmpty()) score += 10;
        if (description != null && !description.trim().isEmpty()) score += 10;
        
        // File optimization (20 points)
        if (isOptimized) score += 10;
        if (hasWebpVersion) score += 10;
        
        // Image quality (10 points)
        if (qualityScore != null && qualityScore >= 80) score += 10;
        
        this.seoScore = score;
    }

    // Enums
    public enum ImageType {
        PRODUCT("Product Image"),
        VARIANT("Variant Image"),
        LIFESTYLE("Lifestyle Image"),
        DETAIL("Detail View"),
        PACKAGING("Packaging"),
        INSTRUCTION("Instructions"),
        CERTIFICATE("Certificate");

        private final String displayName;

        ImageType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ModerationStatus {
        PENDING("Pending Review"),
        APPROVED("Approved"),
        REJECTED("Rejected"),
        FLAGGED("Flagged for Review"),
        AUTO_APPROVED("Auto-Approved");

        private final String displayName;

        ModerationStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum LoadingPriority {
        HIGH("High Priority"),
        NORMAL("Normal Priority"),
        LOW("Low Priority"),
        LAZY("Lazy Load");

        private final String displayName;

        LoadingPriority(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ImageSize {
        THUMBNAIL,
        MEDIUM,
        LARGE,
        ORIGINAL
    }

    @PrePersist
    @PreUpdate
    private void optimizationCheck() {
        // Auto-optimize for SEO
        optimizeForSeo();
        
        // Set moderation status if not set
        if (moderationStatus == null) {
            moderationStatus = ModerationStatus.PENDING;
        }
        
        // Auto-approve low-risk images (based on business rules)
        if (moderationStatus == ModerationStatus.PENDING && 
            !containsAdultContent && 
            imageType == ImageType.PACKAGING) {
            moderationStatus = ModerationStatus.AUTO_APPROVED;
            isApproved = true;
            approvedAt = LocalDateTime.now();
        }
    }
}