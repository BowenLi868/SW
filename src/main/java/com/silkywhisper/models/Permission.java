package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Permission Entity for Silky Whisper Shop
 * Implements fine-grained access control for the e-commerce platform
 */
@Entity
@Table(name = "permissions", indexes = {
    @Index(name = "idx_permission_name", columnList = "name", unique = true),
    @Index(name = "idx_permission_category", columnList = "category")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Permission extends BaseEntity {

    @NotBlank(message = "Permission name is required")
    @Size(max = 100, message = "Permission name must not exceed 100 characters")
    @Column(name = "name", unique = true, nullable = false, length = 100)
    private String name;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    @Column(name = "description")
    private String description;

    @Size(max = 50, message = "Category must not exceed 50 characters")
    @Column(name = "category", length = 50)
    private String category;

    @Column(name = "is_system_permission", nullable = false)
    @Builder.Default
    private Boolean isSystemPermission = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @ManyToMany(mappedBy = "permissions", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    // Permission categories
    public static final String CATEGORY_USER = "USER";
    public static final String CATEGORY_PRODUCT = "PRODUCT";
    public static final String CATEGORY_ORDER = "ORDER";
    public static final String CATEGORY_PAYMENT = "PAYMENT";
    public static final String CATEGORY_COMPLIANCE = "COMPLIANCE";
    public static final String CATEGORY_ADMIN = "ADMIN";
    public static final String CATEGORY_ANALYTICS = "ANALYTICS";
    public static final String CATEGORY_CONTENT = "CONTENT";

    // Common permissions as constants
    // User Management
    public static final String USER_READ = "USER_READ";
    public static final String USER_CREATE = "USER_CREATE";
    public static final String USER_UPDATE = "USER_UPDATE";
    public static final String USER_DELETE = "USER_DELETE";
    public static final String USER_MANAGE_ROLES = "USER_MANAGE_ROLES";

    // Product Management
    public static final String PRODUCT_READ = "PRODUCT_READ";
    public static final String PRODUCT_CREATE = "PRODUCT_CREATE";
    public static final String PRODUCT_UPDATE = "PRODUCT_UPDATE";
    public static final String PRODUCT_DELETE = "PRODUCT_DELETE";
    public static final String PRODUCT_MANAGE_INVENTORY = "PRODUCT_MANAGE_INVENTORY";
    public static final String PRODUCT_MANAGE_PRICING = "PRODUCT_MANAGE_PRICING";

    // Order Management
    public static final String ORDER_READ = "ORDER_READ";
    public static final String ORDER_CREATE = "ORDER_CREATE";
    public static final String ORDER_UPDATE = "ORDER_UPDATE";
    public static final String ORDER_DELETE = "ORDER_DELETE";
    public static final String ORDER_MANAGE_STATUS = "ORDER_MANAGE_STATUS";
    public static final String ORDER_MANAGE_SHIPPING = "ORDER_MANAGE_SHIPPING";
    public static final String ORDER_REFUND = "ORDER_REFUND";

    // Payment Management
    public static final String PAYMENT_READ = "PAYMENT_READ";
    public static final String PAYMENT_PROCESS = "PAYMENT_PROCESS";
    public static final String PAYMENT_REFUND = "PAYMENT_REFUND";
    public static final String PAYMENT_MANAGE_SETTINGS = "PAYMENT_MANAGE_SETTINGS";

    // Compliance Management
    public static final String COMPLIANCE_READ = "COMPLIANCE_READ";
    public static final String COMPLIANCE_MANAGE = "COMPLIANCE_MANAGE";
    public static final String COMPLIANCE_AUDIT = "COMPLIANCE_AUDIT";
    public static final String COMPLIANCE_DATA_EXPORT = "COMPLIANCE_DATA_EXPORT";
    public static final String COMPLIANCE_DATA_DELETE = "COMPLIANCE_DATA_DELETE";

    // Admin
    public static final String ADMIN_SYSTEM_SETTINGS = "ADMIN_SYSTEM_SETTINGS";
    public static final String ADMIN_USER_MANAGEMENT = "ADMIN_USER_MANAGEMENT";
    public static final String ADMIN_FULL_ACCESS = "ADMIN_FULL_ACCESS";

    // Analytics
    public static final String ANALYTICS_READ = "ANALYTICS_READ";
    public static final String ANALYTICS_EXPORT = "ANALYTICS_EXPORT";
    public static final String ANALYTICS_MANAGE = "ANALYTICS_MANAGE";

    // Content Management
    public static final String CONTENT_READ = "CONTENT_READ";
    public static final String CONTENT_CREATE = "CONTENT_CREATE";
    public static final String CONTENT_UPDATE = "CONTENT_UPDATE";
    public static final String CONTENT_DELETE = "CONTENT_DELETE";
    public static final String CONTENT_PUBLISH = "CONTENT_PUBLISH";
}