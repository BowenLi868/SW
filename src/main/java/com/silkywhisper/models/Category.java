package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Category Entity for Silky Whisper Shop
 * Implements hierarchical product categories with SEO optimization
 */
@Entity
@Table(name = "categories", indexes = {
    @Index(name = "idx_category_name", columnList = "name"),
    @Index(name = "idx_category_handle", columnList = "handle", unique = true),
    @Index(name = "idx_category_parent", columnList = "parent_id"),
    @Index(name = "idx_category_published", columnList = "is_published"),
    @Index(name = "idx_category_sort_order", columnList = "sort_order")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"parent", "children", "products"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category extends BaseEntity {

    @NotBlank(message = "Category name is required")
    @Size(max = 255, message = "Category name must not exceed 255 characters")
    @Column(name = "name", nullable = false)
    private String name;

    @Size(max = 255, message = "Handle must not exceed 255 characters")
    @Column(name = "handle", unique = true)
    private String handle;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    @Column(name = "is_published", nullable = false)
    @Builder.Default
    private Boolean isPublished = true;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    // Ontario Compliance
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = true; // Default to true for adult categories

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = true;

    // SEO Fields
    @Size(max = 255, message = "SEO title must not exceed 255 characters")
    @Column(name = "seo_title")
    private String seoTitle;

    @Size(max = 500, message = "SEO description must not exceed 500 characters")
    @Column(name = "seo_description", length = 500)
    private String seoDescription;

    @Column(name = "seo_keywords", length = 1000)
    private String seoKeywords;

    // Media
    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "image_alt_text")
    private String imageAltText;

    @Column(name = "banner_image_url")
    private String bannerImageUrl;

    @Column(name = "banner_image_alt_text")
    private String bannerImageAltText;

    // Hierarchy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Category> children = new ArrayList<>();

    // Relationships
    @OneToMany(mappedBy = "category", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Product> products = new HashSet<>();

    // Analytics
    @Column(name = "product_count")
    @Builder.Default
    private Long productCount = 0L;

    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    // Utility Methods
    public boolean isRootCategory() {
        return parent == null;
    }

    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }

    public boolean isLeafCategory() {
        return !hasChildren();
    }

    public int getLevel() {
        int level = 0;
        Category current = this.parent;
        while (current != null) {
            level++;
            current = current.getParent();
        }
        return level;
    }

    public List<Category> getAncestors() {
        List<Category> ancestors = new ArrayList<>();
        Category current = this.parent;
        while (current != null) {
            ancestors.add(0, current); // Add at beginning to maintain order
            current = current.getParent();
        }
        return ancestors;
    }

    public List<Category> getAllDescendants() {
        List<Category> descendants = new ArrayList<>();
        addDescendantsRecursively(descendants);
        return descendants;
    }

    private void addDescendantsRecursively(List<Category> descendants) {
        if (children != null) {
            for (Category child : children) {
                descendants.add(child);
                child.addDescendantsRecursively(descendants);
            }
        }
    }

    public String getFullPath() {
        List<Category> ancestors = getAncestors();
        StringBuilder path = new StringBuilder();
        
        for (Category ancestor : ancestors) {
            path.append(ancestor.getName()).append(" > ");
        }
        path.append(this.name);
        
        return path.toString();
    }

    public String getUrlPath() {
        List<Category> ancestors = getAncestors();
        StringBuilder path = new StringBuilder();
        
        for (Category ancestor : ancestors) {
            if (ancestor.getHandle() != null) {
                path.append("/").append(ancestor.getHandle());
            }
        }
        if (this.handle != null) {
            path.append("/").append(this.handle);
        }
        
        return path.toString();
    }

    public boolean canUserAccess(boolean userAgeVerified) {
        if (!ageRestricted) return true;
        return userAgeVerified;
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0L : this.viewCount) + 1;
    }

    public void updateProductCount(long count) {
        this.productCount = count;
    }

    public void addChild(Category child) {
        if (children == null) {
            children = new ArrayList<>();
        }
        children.add(child);
        child.setParent(this);
    }

    public void removeChild(Category child) {
        if (children != null) {
            children.remove(child);
            child.setParent(null);
        }
    }

    @PrePersist
    @PreUpdate
    private void generateHandle() {
        if (handle == null || handle.trim().isEmpty()) {
            handle = generateHandleFromName();
        }
    }

    private String generateHandleFromName() {
        if (name == null) return null;
        
        return name.toLowerCase()
                   .replaceAll("[^a-z0-9\\s-]", "")
                   .replaceAll("\\s+", "-")
                   .replaceAll("-+", "-")
                   .replaceAll("^-|-$", "");
    }
}