package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Collection Entity for Silky Whisper Shop
 * Manages curated product groupings with SEO optimization and Canadian compliance
 */
@Entity
@Table(name = "collections", indexes = {
    @Index(name = "idx_collection_handle", columnList = "handle", unique = true),
    @Index(name = "idx_collection_published", columnList = "is_published"),
    @Index(name = "idx_collection_featured", columnList = "is_featured"),
    @Index(name = "idx_collection_type", columnList = "collection_type"),
    @Index(name = "idx_collection_sort_order", columnList = "sort_order"),
    @Index(name = "idx_collection_created", columnList = "created_at")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"products"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Collection extends BaseEntity {

    // Basic Information
    @NotBlank(message = "Collection name is required")
    @Size(max = 255, message = "Collection name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    private String name;

    @NotBlank(message = "Collection handle is required")
    @Size(max = 255, message = "Handle must not exceed 255 characters")
    @Column(name = "handle", unique = true, nullable = false)
    private String handle;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "long_description", columnDefinition = "TEXT")
    private String longDescription;

    // Collection Type and Organization
    @Enumerated(EnumType.STRING)
    @Column(name = "collection_type", nullable = false, length = 20)
    @Builder.Default
    private CollectionType collectionType = CollectionType.MANUAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "collection_category", length = 30)
    @Builder.Default
    private CollectionCategory collectionCategory = CollectionCategory.GENERAL;

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "products_sort_order", length = 20)
    @Builder.Default
    private ProductsSortOrder productsSortOrder = ProductsSortOrder.MANUAL;

    // Visibility and Status
    @Column(name = "is_published", nullable = false)
    @Builder.Default
    private Boolean isPublished = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    @Column(name = "is_visible", nullable = false)
    @Builder.Default
    private Boolean isVisible = true;

    // SEO and Marketing
    @Size(max = 255, message = "SEO title must not exceed 255 characters")
    @Column(name = "seo_title")
    private String seoTitle;

    @Size(max = 500, message = "SEO description must not exceed 500 characters")
    @Column(name = "seo_description", length = 500)
    private String seoDescription;

    @Column(name = "seo_keywords", length = 1000)
    private String seoKeywords;

    @Column(name = "canonical_url", length = 500)
    private String canonicalUrl;

    // Media and Visual Design
    @Column(name = "featured_image_url", length = 500)
    private String featuredImageUrl;

    @Size(max = 255, message = "Featured image alt text must not exceed 255 characters")
    @Column(name = "featured_image_alt_text")
    private String featuredImageAltText;

    @Column(name = "banner_image_url", length = 500)
    private String bannerImageUrl;

    @Size(max = 255, message = "Banner image alt text must not exceed 255 characters")
    @Column(name = "banner_image_alt_text")
    private String bannerImageAltText;

    @Size(max = 7, message = "Theme color must be a valid hex color")
    @Column(name = "theme_color", length = 7)
    private String themeColor; // Hex color code

    @Enumerated(EnumType.STRING)
    @Column(name = "layout_style", length = 20)
    @Builder.Default
    private LayoutStyle layoutStyle = LayoutStyle.GRID;

    // Adult Content and Age Verification
    @Column(name = "contains_adult_content", nullable = false)
    @Builder.Default
    private Boolean containsAdultContent = true; // Default for adult shop

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = true;

    @Column(name = "age_verification_prompt", length = 500)
    private String ageVerificationPrompt;

    @Column(name = "ontario_compliance_notes", length = 500)
    private String ontarioComplianceNotes;

    // Collection Rules (for automatic collections)
    @Column(name = "automatic_rules", columnDefinition = "TEXT")
    private String automaticRules; // JSON string defining rules

    @Column(name = "rule_conjunction", length = 10)
    @Builder.Default
    private String ruleConjunction = "AND"; // AND/OR for multiple rules

    // Promotional Features
    @Column(name = "is_promotional", nullable = false)
    @Builder.Default
    private Boolean isPromotional = false;

    @Column(name = "promotion_start_date")
    private LocalDateTime promotionStartDate;

    @Column(name = "promotion_end_date")
    private LocalDateTime promotionEndDate;

    @Size(max = 100, message = "Promotion badge must not exceed 100 characters")
    @Column(name = "promotion_badge", length = 100)
    private String promotionBadge; // "Sale", "New", "Limited Edition", etc.

    @Size(max = 7, message = "Badge color must be a valid hex color")
    @Column(name = "badge_color", length = 7)
    private String badgeColor;

    // Analytics and Performance
    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "product_count")
    @Builder.Default
    private Integer productCount = 0;

    @Column(name = "conversion_rate", precision = 5, scale = 4)
    private java.math.BigDecimal conversionRate;

    @Column(name = "average_order_value", precision = 10, scale = 2)
    private java.math.BigDecimal averageOrderValue;

    // Localization (English/French for Canada)
    @Size(max = 255, message = "French name must not exceed 255 characters")
    @Column(name = "name_fr")
    private String nameFr;

    @Size(max = 500, message = "French description must not exceed 500 characters")
    @Column(name = "description_fr", length = 500)
    private String descriptionFr;

    @Column(name = "long_description_fr", columnDefinition = "TEXT")
    private String longDescriptionFr;

    @Size(max = 255, message = "French SEO title must not exceed 255 characters")
    @Column(name = "seo_title_fr")
    private String seoTitleFr;

    @Size(max = 500, message = "French SEO description must not exceed 500 characters")
    @Column(name = "seo_description_fr", length = 500)
    private String seoDescriptionFr;

    // Navigation and Menu
    @Column(name = "show_in_main_menu", nullable = false)
    @Builder.Default
    private Boolean showInMainMenu = false;

    @Column(name = "menu_position")
    private Integer menuPosition;

    @Size(max = 100, message = "Menu display name must not exceed 100 characters")
    @Column(name = "menu_display_name", length = 100)
    private String menuDisplayName;

    // Relationships
    @ManyToMany(mappedBy = "collections", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Product> products = new HashSet<>();

    // Utility Methods
    public boolean isActive() {
        return isPublished && isVisible;
    }

    public boolean isPromotionActive() {
        if (!isPromotional) return false;
        
        LocalDateTime now = LocalDateTime.now();
        boolean startValid = promotionStartDate == null || promotionStartDate.isBefore(now);
        boolean endValid = promotionEndDate == null || promotionEndDate.isAfter(now);
        
        return startValid && endValid;
    }

    public boolean canBeViewedBy(boolean viewerAgeVerified) {
        if (!isActive()) return false;
        if (!requiresAgeVerification) return true;
        return viewerAgeVerified;
    }

    public void publish() {
        this.isPublished = true;
        this.publishedAt = LocalDateTime.now();
    }

    public void unpublish() {
        this.isPublished = false;
        this.publishedAt = null;
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount != null ? this.viewCount : 0L) + 1;
    }

    public String getDisplayName(String language) {
        if ("fr".equalsIgnoreCase(language) && nameFr != null) {
            return nameFr;
        }
        return name;
    }

    public String getDisplayDescription(String language) {
        if ("fr".equalsIgnoreCase(language) && descriptionFr != null) {
            return descriptionFr;
        }
        return description;
    }

    public String getLongDisplayDescription(String language) {
        if ("fr".equalsIgnoreCase(language) && longDescriptionFr != null) {
            return longDescriptionFr;
        }
        return longDescription;
    }

    public String getSeoTitle(String language) {
        if ("fr".equalsIgnoreCase(language) && seoTitleFr != null) {
            return seoTitleFr;
        }
        return seoTitle != null ? seoTitle : name;
    }

    public String getSeoDescription(String language) {
        if ("fr".equalsIgnoreCase(language) && seoDescriptionFr != null) {
            return seoDescriptionFr;
        }
        return seoDescription != null ? seoDescription : description;
    }

    public String generateHandle() {
        if (name == null) return null;
        
        return name.toLowerCase()
                  .replaceAll("[^a-z0-9\\s]", "")
                  .replaceAll("\\s+", "-")
                  .replaceAll("-+", "-")
                  .replaceAll("^-|-$", "");
    }

    public void updateProductCount() {
        this.productCount = products != null ? products.size() : 0;
    }

    public String getUrl() {
        return "/collections/" + handle;
    }

    public String getCanonicalUrl() {
        return canonicalUrl != null ? canonicalUrl : getUrl();
    }

    public boolean hasProducts() {
        return products != null && !products.isEmpty();
    }

    public boolean isAutomaticCollection() {
        return collectionType == CollectionType.AUTOMATIC;
    }

    public boolean requiresManualCuration() {
        return collectionType == CollectionType.MANUAL || 
               collectionCategory == CollectionCategory.CURATED;
    }

    public void applyTheme(String color, LayoutStyle layout) {
        this.themeColor = color;
        this.layoutStyle = layout;
    }

    public void setAsPromotional(String badge, String badgeColor, 
                                LocalDateTime startDate, LocalDateTime endDate) {
        this.isPromotional = true;
        this.promotionBadge = badge;
        this.badgeColor = badgeColor;
        this.promotionStartDate = startDate;
        this.promotionEndDate = endDate;
    }

    public void removePromotion() {
        this.isPromotional = false;
        this.promotionBadge = null;
        this.badgeColor = null;
        this.promotionStartDate = null;
        this.promotionEndDate = null;
    }

    public String getCssThemeClass() {
        if (themeColor == null) return "collection-default";
        
        // Convert hex to CSS class name
        return "collection-theme-" + themeColor.replace("#", "");
    }

    // Enums
    public enum CollectionType {
        MANUAL("Manual"),
        AUTOMATIC("Automatic"),
        SMART("Smart Collection");

        private final String displayName;

        CollectionType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum CollectionCategory {
        GENERAL("General"),
        SEASONAL("Seasonal"),
        CURATED("Curated"),
        NEW_ARRIVALS("New Arrivals"),
        BEST_SELLERS("Best Sellers"),
        SALE("Sale Items"),
        FEATURED("Featured"),
        BRAND("Brand Collection"),
        MATERIAL("By Material"),
        SIZE("By Size"),
        COLOR("By Color"),
        OCCASION("By Occasion");

        private final String displayName;

        CollectionCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ProductsSortOrder {
        MANUAL("Manual"),
        NAME_ASC("Name A-Z"),
        NAME_DESC("Name Z-A"),
        PRICE_ASC("Price Low to High"),
        PRICE_DESC("Price High to Low"),
        CREATED_ASC("Oldest First"),
        CREATED_DESC("Newest First"),
        BEST_SELLING("Best Selling"),
        MOST_POPULAR("Most Popular");

        private final String displayName;

        ProductsSortOrder(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum LayoutStyle {
        GRID("Grid Layout"),
        LIST("List Layout"),
        MASONRY("Masonry Layout"),
        CAROUSEL("Carousel Layout"),
        FEATURED("Featured Layout");

        private final String displayName;

        LayoutStyle(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processCollection() {
        // Auto-generate handle if not provided
        if (handle == null || handle.trim().isEmpty()) {
            handle = generateHandle();
        }
        
        // Set SEO title if not provided
        if (seoTitle == null) {
            seoTitle = name;
        }
        
        // Set SEO description if not provided
        if (seoDescription == null) {
            seoDescription = description;
        }
        
        // Update product count
        updateProductCount();
        
        // Set age verification for adult content
        if (containsAdultContent && ageVerificationPrompt == null) {
            ageVerificationPrompt = "This collection contains adult content. You must be 18+ to view.";
        }
        
        // Set menu display name if not provided
        if (menuDisplayName == null) {
            menuDisplayName = name;
        }
        
        // Apply Silky Whisper theme if no theme color set
        if (themeColor == null) {
            themeColor = "#E91E63"; // Pink from the logo
        }
    }
}