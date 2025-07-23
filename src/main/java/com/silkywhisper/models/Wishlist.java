package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Wishlist Entity for Silky Whisper Shop
 * Manages user product wishlists with privacy controls and Canadian compliance
 */
@Entity
@Table(name = "wishlists", indexes = {
    @Index(name = "idx_wishlist_user", columnList = "user_id"),
    @Index(name = "idx_wishlist_name", columnList = "name"),
    @Index(name = "idx_wishlist_public", columnList = "is_public"),
    @Index(name = "idx_wishlist_active", columnList = "is_active"),
    @Index(name = "idx_wishlist_updated", columnList = "updated_at")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"wishlistItems"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wishlist extends BaseEntity {

    // User relationship (required)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Wishlist Identification
    @Size(max = 255, message = "Wishlist name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    @Builder.Default
    private String name = "My Wishlist";

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    // Privacy Settings
    @Column(name = "is_public", nullable = false)
    @Builder.Default
    private Boolean isPublic = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    // Sharing and Privacy Controls
    @Column(name = "allow_public_viewing", nullable = false)
    @Builder.Default
    private Boolean allowPublicViewing = false;

    @Column(name = "allow_sharing", nullable = false)
    @Builder.Default
    private Boolean allowSharing = false;

    @Column(name = "share_with_partner", nullable = false)
    @Builder.Default
    private Boolean shareWithPartner = false;

    @Size(max = 100, message = "Share code must not exceed 100 characters")
    @Column(name = "share_code", length = 100)
    private String shareCode;

    @Column(name = "share_code_expires_at")
    private LocalDateTime shareCodeExpiresAt;

    // Adult Content Privacy (Ontario compliance)
    @Column(name = "hide_adult_content_from_sharing", nullable = false)
    @Builder.Default
    private Boolean hideAdultContentFromSharing = true;

    @Column(name = "requires_age_verification_to_view", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerificationToView = true;

    @Column(name = "discreet_mode_enabled", nullable = false)
    @Builder.Default
    private Boolean discreetModeEnabled = true;

    // Wishlist Metadata
    @Column(name = "total_items")
    @Builder.Default
    private Integer totalItems = 0;

    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "share_count")
    @Builder.Default
    private Long shareCount = 0L;

    // Gift Registry Features
    @Column(name = "is_gift_registry", nullable = false)
    @Builder.Default
    private Boolean isGiftRegistry = false;

    @Column(name = "event_name", length = 255)
    private String eventName;

    @Column(name = "event_date")
    private LocalDateTime eventDate;

    @Size(max = 500, message = "Event description must not exceed 500 characters")
    @Column(name = "event_description", length = 500)
    private String eventDescription;

    // Notification Settings
    @Column(name = "notify_on_price_drop", nullable = false)
    @Builder.Default
    private Boolean notifyOnPriceDrop = true;

    @Column(name = "notify_on_back_in_stock", nullable = false)
    @Builder.Default
    private Boolean notifyOnBackInStock = true;

    @Column(name = "notify_on_sale", nullable = false)
    @Builder.Default
    private Boolean notifyOnSale = true;

    // Last interaction tracking
    @Column(name = "last_viewed_at")
    private LocalDateTime lastViewedAt;

    @Column(name = "last_shared_at")
    private LocalDateTime lastSharedAt;

    @Column(name = "last_item_added_at")
    private LocalDateTime lastItemAddedAt;

    // Relationships
    @OneToMany(mappedBy = "wishlist", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    private List<WishlistItem> wishlistItems = new ArrayList<>();

    // Utility Methods
    public boolean isEmpty() {
        return wishlistItems == null || wishlistItems.isEmpty();
    }

    public boolean canBeViewedBy(User viewer) {
        // Owner can always view
        if (user.equals(viewer)) {
            return true;
        }

        // Public wishlists can be viewed if public viewing is allowed
        if (isPublic && allowPublicViewing) {
            return true;
        }

        // Check if sharing is enabled and user has share code
        if (allowSharing && shareCode != null && 
            shareCodeExpiresAt != null && shareCodeExpiresAt.isAfter(LocalDateTime.now())) {
            return true;
        }

        return false;
    }

    public boolean canBeShared() {
        return isActive && allowSharing && (isPublic || shareCode != null);
    }

    public boolean containsAdultContent() {
        if (wishlistItems == null) return false;
        
        return wishlistItems.stream()
                .anyMatch(item -> item.getProduct() != null && 
                         Boolean.TRUE.equals(item.getProduct().getAgeRestricted()));
    }

    public boolean requiresAgeVerificationForViewing() {
        return containsAdultContent() && requiresAgeVerificationToView;
    }

    public void addWishlistItem(WishlistItem item) {
        if (wishlistItems == null) {
            wishlistItems = new ArrayList<>();
        }
        wishlistItems.add(item);
        item.setWishlist(this);
        this.totalItems = wishlistItems.size();
        this.lastItemAddedAt = LocalDateTime.now();
    }

    public void removeWishlistItem(WishlistItem item) {
        if (wishlistItems != null) {
            wishlistItems.remove(item);
            item.setWishlist(null);
            this.totalItems = wishlistItems.size();
        }
    }

    public WishlistItem findItemByProduct(Long productId, Long variantId) {
        if (wishlistItems == null) return null;
        
        return wishlistItems.stream()
                .filter(item -> {
                    boolean productMatches = item.getProduct() != null && 
                                           item.getProduct().getId().equals(productId);
                    
                    if (variantId == null) {
                        return productMatches && item.getProductVariant() == null;
                    } else {
                        return productMatches && item.getProductVariant() != null &&
                               item.getProductVariant().getId().equals(variantId);
                    }
                })
                .findFirst()
                .orElse(null);
    }

    public boolean containsProduct(Long productId, Long variantId) {
        return findItemByProduct(productId, variantId) != null;
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0L : this.viewCount) + 1;
        this.lastViewedAt = LocalDateTime.now();
    }

    public void incrementShareCount() {
        this.shareCount = (this.shareCount == null ? 0L : this.shareCount) + 1;
        this.lastSharedAt = LocalDateTime.now();
    }

    public String generateShareCode() {
        // Generate a unique share code
        this.shareCode = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        this.shareCodeExpiresAt = LocalDateTime.now().plusDays(30);
        return this.shareCode;
    }

    public void revokeShareCode() {
        this.shareCode = null;
        this.shareCodeExpiresAt = null;
    }

    public boolean isShareCodeValid(String code) {
        return shareCode != null && shareCode.equals(code) && 
               shareCodeExpiresAt != null && shareCodeExpiresAt.isAfter(LocalDateTime.now());
    }

    public void setAsDefault() {
        this.isDefault = true;
        this.name = "My Wishlist";
    }

    public void makePublic() {
        this.isPublic = true;
        this.allowPublicViewing = true;
        this.allowSharing = true;
    }

    public void makePrivate() {
        this.isPublic = false;
        this.allowPublicViewing = false;
        this.allowSharing = false;
        revokeShareCode();
    }

    public void enableDiscreetMode() {
        this.discreetModeEnabled = true;
        this.hideAdultContentFromSharing = true;
        this.requiresAgeVerificationToView = true;
    }

    public void disableDiscreetMode() {
        this.discreetModeEnabled = false;
        // Keep adult content restrictions for compliance
        this.hideAdultContentFromSharing = true;
        this.requiresAgeVerificationToView = true;
    }

    public void setupAsGiftRegistry(String eventName, LocalDateTime eventDate, String eventDescription) {
        this.isGiftRegistry = true;
        this.eventName = eventName;
        this.eventDate = eventDate;
        this.eventDescription = eventDescription;
        this.allowSharing = true;
        this.allowPublicViewing = true;
    }

    public void removeFromGiftRegistry() {
        this.isGiftRegistry = false;
        this.eventName = null;
        this.eventDate = null;
        this.eventDescription = null;
    }

    public List<WishlistItem> getItemsForSharing(boolean includeAdultContent) {
        if (wishlistItems == null) return new ArrayList<>();
        
        return wishlistItems.stream()
                .filter(item -> {
                    if (!includeAdultContent && hideAdultContentFromSharing) {
                        return item.getProduct() == null || 
                               !Boolean.TRUE.equals(item.getProduct().getAgeRestricted());
                    }
                    return true;
                })
                .filter(item -> item.getProduct() != null && item.getProduct().isAvailableForPurchase())
                .toList();
    }

    public List<WishlistItem> getAvailableItems() {
        if (wishlistItems == null) return new ArrayList<>();
        
        return wishlistItems.stream()
                .filter(item -> item.getProduct() != null && item.getProduct().isAvailableForPurchase())
                .filter(item -> item.getProductVariant() == null || item.getProductVariant().isAvailableForPurchase())
                .toList();
    }

    public List<WishlistItem> getOutOfStockItems() {
        if (wishlistItems == null) return new ArrayList<>();
        
        return wishlistItems.stream()
                .filter(item -> item.getProduct() != null && !item.getProduct().isInStock())
                .toList();
    }

    public List<WishlistItem> getItemsOnSale() {
        if (wishlistItems == null) return new ArrayList<>();
        
        return wishlistItems.stream()
                .filter(item -> {
                    if (item.getProductVariant() != null) {
                        return item.getProductVariant().isOnSale();
                    }
                    return item.getProduct() != null && item.getProduct().isOnSale();
                })
                .toList();
    }

    public String getDisplayName() {
        if (discreetModeEnabled && containsAdultContent()) {
            return "Personal Collection";
        }
        return name;
    }

    public String getSafeDescription() {
        if (discreetModeEnabled && containsAdultContent()) {
            return "A curated collection of selected items";
        }
        return description;
    }

    @PreUpdate
    private void updateMetadata() {
        if (wishlistItems != null) {
            this.totalItems = wishlistItems.size();
        }
    }
}