package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Product Entity for Silky Whisper Shop
 * Implements product catalog with SEO optimization and Ontario compliance features
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_product_sku", columnList = "sku", unique = true),
    @Index(name = "idx_product_name", columnList = "name"),
    @Index(name = "idx_product_status", columnList = "status"),
    @Index(name = "idx_product_published", columnList = "is_published"),
    @Index(name = "idx_product_created_at", columnList = "created_at"),
    @Index(name = "idx_product_price", columnList = "price"),
    @Index(name = "idx_product_category", columnList = "category_id"),
    @Index(name = "idx_product_age_restricted", columnList = "age_restricted")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product extends BaseEntity {

    @NotBlank(message = "Product name is required")
    @Size(max = 255, message = "Product name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    private String name;

    @NotBlank(message = "Product SKU is required")
    @Size(max = 50, message = "SKU must not exceed 50 characters")
    @Column(name = "sku", unique = true, nullable = false, length = 50)
    private String sku;

    @Size(max = 500, message = "Short description must not exceed 500 characters")
    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @Column(name = "long_description", columnDefinition = "TEXT")
    private String longDescription;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @DecimalMin(value = "0.0", message = "Compare at price must be 0 or greater")
    @Column(name = "compare_at_price", precision = 10, scale = 2)
    private BigDecimal compareAtPrice;

    @DecimalMin(value = "0.0", message = "Cost must be 0 or greater")
    @Column(name = "cost", precision = 10, scale = 2)
    private BigDecimal cost;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be 0 or greater")
    @Column(name = "weight", precision = 8, scale = 3)
    private BigDecimal weight;

    @Column(name = "weight_unit", length = 10)
    @Builder.Default
    private String weightUnit = "g";

    @Column(name = "dimensions_length", precision = 8, scale = 2)
    private BigDecimal dimensionsLength;

    @Column(name = "dimensions_width", precision = 8, scale = 2)
    private BigDecimal dimensionsWidth;

    @Column(name = "dimensions_height", precision = 8, scale = 2)
    private BigDecimal dimensionsHeight;

    @Column(name = "dimensions_unit", length = 10)
    @Builder.Default
    private String dimensionsUnit = "cm";

    // Inventory Management
    @NotNull(message = "Inventory quantity is required")
    @Min(value = 0, message = "Inventory quantity must be 0 or greater")
    @Column(name = "inventory_quantity", nullable = false)
    private Integer inventoryQuantity;

    @Column(name = "low_stock_threshold")
    @Builder.Default
    private Integer lowStockThreshold = 10;

    @Column(name = "track_inventory", nullable = false)
    @Builder.Default
    private Boolean trackInventory = true;

    @Column(name = "allow_backorders", nullable = false)
    @Builder.Default
    private Boolean allowBackorders = false;

    // Product Status
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ProductStatus status = ProductStatus.DRAFT;

    @Column(name = "is_published", nullable = false)
    @Builder.Default
    private Boolean isPublished = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    // Ontario Compliance
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = true; // Default to true for adult products

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = true;

    @Column(name = "shipping_restrictions", length = 500)
    private String shippingRestrictions;

    @Column(name = "legal_disclaimers", columnDefinition = "TEXT")
    private String legalDisclaimers;

    // Product Classification
    @Size(max = 100, message = "Product type must not exceed 100 characters")
    @Column(name = "product_type", length = 100)
    private String productType;

    @Size(max = 100, message = "Vendor must not exceed 100 characters")
    @Column(name = "vendor", length = 100)
    private String vendor;

    @Size(max = 50, message = "Brand must not exceed 50 characters")
    @Column(name = "brand", length = 50)
    private String brand;

    @Column(name = "tags", length = 1000)
    private String tags;

    // SEO Fields
    @Size(max = 255, message = "SEO title must not exceed 255 characters")
    @Column(name = "seo_title")
    private String seoTitle;

    @Size(max = 500, message = "SEO description must not exceed 500 characters")
    @Column(name = "seo_description", length = 500)
    private String seoDescription;

    @Size(max = 255, message = "SEO handle must not exceed 255 characters")
    @Column(name = "seo_handle")
    private String seoHandle;

    @Column(name = "seo_keywords", length = 1000)
    private String seoKeywords;

    // Media
    @Column(name = "featured_image_url")
    private String featuredImageUrl;

    @Column(name = "featured_image_alt_text")
    private String featuredImageAltText;

    // Ratings and Reviews
    @Column(name = "average_rating", precision = 3, scale = 2)
    @Builder.Default
    private BigDecimal averageRating = BigDecimal.ZERO;

    @Column(name = "review_count")
    @Builder.Default
    private Integer reviewCount = 0;

    // Analytics
    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "purchase_count")
    @Builder.Default
    private Long purchaseCount = 0L;

    @Column(name = "wishlist_count")
    @Builder.Default
    private Long wishlistCount = 0L;

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<ProductVariant> variants = new HashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<ProductImage> images = new HashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<ProductAttribute> attributes = new HashSet<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Review> reviews = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "product_collections",
        joinColumns = @JoinColumn(name = "product_id"),
        inverseJoinColumns = @JoinColumn(name = "collection_id")
    )
    @Builder.Default
    private Set<Collection> collections = new HashSet<>();

    // Utility Methods
    public boolean isInStock() {
        return !trackInventory || (inventoryQuantity != null && inventoryQuantity > 0);
    }

    public boolean isLowStock() {
        return trackInventory && inventoryQuantity != null && 
               lowStockThreshold != null && inventoryQuantity <= lowStockThreshold;
    }

    public boolean isAvailableForPurchase() {
        return isPublished && status == ProductStatus.ACTIVE && 
               (isInStock() || allowBackorders);
    }

    public boolean requiresAgeVerificationForViewing() {
        return ageRestricted && requiresAgeVerification;
    }

    public void publish() {
        this.isPublished = true;
        this.publishedAt = LocalDateTime.now();
        this.status = ProductStatus.ACTIVE;
    }

    public void unpublish() {
        this.isPublished = false;
        this.publishedAt = null;
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0L : this.viewCount) + 1;
    }

    public void incrementPurchaseCount() {
        this.purchaseCount = (this.purchaseCount == null ? 0L : this.purchaseCount) + 1;
    }

    public void incrementWishlistCount() {
        this.wishlistCount = (this.wishlistCount == null ? 0L : this.wishlistCount) + 1;
    }

    public void decrementWishlistCount() {
        this.wishlistCount = Math.max(0L, (this.wishlistCount == null ? 0L : this.wishlistCount) - 1);
    }

    public void updateInventory(int quantity) {
        if (trackInventory) {
            this.inventoryQuantity = Math.max(0, 
                (this.inventoryQuantity == null ? 0 : this.inventoryQuantity) + quantity);
        }
    }

    public void updateRating(BigDecimal newRating, int newReviewCount) {
        this.averageRating = newRating;
        this.reviewCount = newReviewCount;
    }

    public String getDisplayPrice() {
        return String.format("$%.2f CAD", price);
    }

    public boolean isOnSale() {
        return compareAtPrice != null && price.compareTo(compareAtPrice) < 0;
    }

    public BigDecimal getSalePercentage() {
        if (!isOnSale()) return BigDecimal.ZERO;
        
        BigDecimal discount = compareAtPrice.subtract(price);
        return discount.divide(compareAtPrice, 4, BigDecimal.ROUND_HALF_UP)
                      .multiply(BigDecimal.valueOf(100));
    }

    public enum ProductStatus {
        DRAFT,
        ACTIVE,
        ARCHIVED,
        DISCONTINUED
    }
}