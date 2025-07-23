package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Inventory Log Entity for Silky Whisper Shop
 * Tracks all inventory changes for audit and compliance purposes
 */
@Entity
@Table(name = "inventory_logs", indexes = {
    @Index(name = "idx_inventory_log_product", columnList = "product_id"),
    @Index(name = "idx_inventory_log_variant", columnList = "product_variant_id"),
    @Index(name = "idx_inventory_log_type", columnList = "change_type"),
    @Index(name = "idx_inventory_log_user", columnList = "changed_by_user_id"),
    @Index(name = "idx_inventory_log_created", columnList = "created_at"),
    @Index(name = "idx_inventory_log_reference", columnList = "reference_type, reference_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryLog extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_variant_id")
    private ProductVariant productVariant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by_user_id")
    private User changedByUser;

    // Change Details
    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 30)
    @Builder.Default
    private ChangeType changeType = ChangeType.MANUAL_ADJUSTMENT;

    @NotNull(message = "Quantity change is required")
    @Column(name = "quantity_change", nullable = false)
    private Integer quantityChange;

    @Column(name = "quantity_before")
    private Integer quantityBefore;

    @Column(name = "quantity_after")
    private Integer quantityAfter;

    // Reason and Context
    @NotBlank(message = "Reason is required")
    @Size(max = 500, message = "Reason must not exceed 500 characters")
    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Size(max = 1000, message = "Notes must not exceed 1000 characters")
    @Column(name = "notes", length = 1000)
    private String notes;

    // Reference Information (what triggered this change)
    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", length = 20)
    private ReferenceType referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Size(max = 100, message = "Reference number must not exceed 100 characters")
    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    // Location and Warehouse
    @Size(max = 100, message = "Location must not exceed 100 characters")
    @Column(name = "location", length = 100)
    @Builder.Default
    private String location = "Main Warehouse";

    @Size(max = 100, message = "Bin location must not exceed 100 characters")
    @Column(name = "bin_location", length = 100)
    private String binLocation;

    @Size(max = 100, message = "Warehouse must not exceed 100 characters")
    @Column(name = "warehouse", length = 100)
    @Builder.Default
    private String warehouse = "Toronto Fulfillment Center";

    // Cost and Value Impact
    @Column(name = "unit_cost", precision = 10, scale = 4)
    private java.math.BigDecimal unitCost;

    @Column(name = "total_cost_impact", precision = 12, scale = 2)
    private java.math.BigDecimal totalCostImpact;

    @Column(name = "unit_value", precision = 10, scale = 2)
    private java.math.BigDecimal unitValue;

    @Column(name = "total_value_impact", precision = 12, scale = 2)
    private java.math.BigDecimal totalValueImpact;

    // System Information
    @Size(max = 100, message = "System source must not exceed 100 characters")
    @Column(name = "system_source", length = 100)
    @Builder.Default
    private String systemSource = "Silky Whisper Shop";

    @Size(max = 50, message = "IP address must not exceed 50 characters")
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Size(max = 500, message = "User agent must not exceed 500 characters")
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "is_system_generated", nullable = false)
    @Builder.Default
    private Boolean isSystemGenerated = false;

    @Column(name = "is_automated", nullable = false)
    @Builder.Default
    private Boolean isAutomated = false;

    // Approval and Verification
    @Column(name = "requires_approval", nullable = false)
    @Builder.Default
    private Boolean requiresApproval = false;

    @Column(name = "is_approved", nullable = false)
    @Builder.Default
    private Boolean isApproved = true;

    @Column(name = "approved_by_user_id")
    private Long approvedByUserId;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Size(max = 500, message = "Approval notes must not exceed 500 characters")
    @Column(name = "approval_notes", length = 500)
    private String approvalNotes;

    // Batch Information (for bulk operations)
    @Size(max = 100, message = "Batch ID must not exceed 100 characters")
    @Column(name = "batch_id", length = 100)
    private String batchId;

    @Column(name = "batch_size")
    private Integer batchSize;

    @Column(name = "batch_sequence")
    private Integer batchSequence;

    // Supplier/Vendor Information
    @Size(max = 100, message = "Supplier must not exceed 100 characters")
    @Column(name = "supplier", length = 100)
    private String supplier;

    @Size(max = 100, message = "Purchase order must not exceed 100 characters")
    @Column(name = "purchase_order", length = 100)
    private String purchaseOrder;

    @Size(max = 100, message = "Invoice number must not exceed 100 characters")
    @Column(name = "invoice_number", length = 100)
    private String invoiceNumber;

    // Expiry and Quality Information
    @Column(name = "expiry_date")
    private LocalDateTime expiryDate;

    @Size(max = 50, message = "Lot number must not exceed 50 characters")
    @Column(name = "lot_number", length = 50)
    private String lotNumber;

    @Size(max = 50, message = "Serial number must not exceed 50 characters")
    @Column(name = "serial_number", length = 50)
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "quality_status", length = 20)
    @Builder.Default
    private QualityStatus qualityStatus = QualityStatus.GOOD;

    // Canadian Compliance and Regulatory
    @Column(name = "ontario_compliance_notes", length = 500)
    private String ontarioComplianceNotes;

    @Column(name = "requires_age_verification", nullable = false)
    @Builder.Default
    private Boolean requiresAgeVerification = false;

    @Column(name = "health_canada_compliant", nullable = false)
    @Builder.Default
    private Boolean healthCanadaCompliant = true;

    // Integration and External Systems
    @Size(max = 100, message = "External system ID must not exceed 100 characters")
    @Column(name = "external_system_id", length = 100)
    private String externalSystemId;

    @Size(max = 100, message = "External reference must not exceed 100 characters")
    @Column(name = "external_reference", length = 100)
    private String externalReference;

    @Column(name = "sync_status", length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SyncStatus syncStatus = SyncStatus.SYNCED;

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    // Utility Methods
    public boolean isIncrease() {
        return quantityChange != null && quantityChange > 0;
    }

    public boolean isDecrease() {
        return quantityChange != null && quantityChange < 0;
    }

    public boolean isSignificantChange() {
        return Math.abs(quantityChange != null ? quantityChange : 0) >= 10;
    }

    public boolean needsApproval() {
        return requiresApproval && !isApproved;
    }

    public String getDisplayDescription() {
        StringBuilder desc = new StringBuilder();
        
        if (isIncrease()) {
            desc.append("Added ").append(quantityChange).append(" units");
        } else {
            desc.append("Removed ").append(Math.abs(quantityChange)).append(" units");
        }
        
        desc.append(" - ").append(changeType.getDisplayName());
        
        if (referenceNumber != null) {
            desc.append(" (").append(referenceNumber).append(")");
        }
        
        return desc.toString();
    }

    public String getProductDisplayName() {
        if (productVariant != null) {
            return product.getName() + " - " + productVariant.getTitle();
        }
        return product.getName();
    }

    public void approve(Long approverUserId, String notes) {
        this.isApproved = true;
        this.approvedByUserId = approverUserId;
        this.approvedAt = LocalDateTime.now();
        this.approvalNotes = notes;
    }

    public void calculateValueImpact() {
        if (quantityChange != null) {
            if (unitCost != null) {
                this.totalCostImpact = unitCost.multiply(java.math.BigDecimal.valueOf(quantityChange));
            }
            
            if (unitValue != null) {
                this.totalValueImpact = unitValue.multiply(java.math.BigDecimal.valueOf(quantityChange));
            }
        }
    }

    public boolean isRecentChange() {
        return getCreatedAt().isAfter(LocalDateTime.now().minusHours(24));
    }

    public boolean isLargeQuantityChange() {
        return Math.abs(quantityChange != null ? quantityChange : 0) >= 100;
    }

    public String getChangeTypeIcon() {
        return switch (changeType) {
            case PURCHASE -> "📦";
            case SALE -> "💰";
            case RETURN -> "↩️";
            case DAMAGED -> "⚠️";
            case EXPIRED -> "📅";
            case LOST -> "❌";
            case FOUND -> "✅";
            case TRANSFER_IN -> "📥";
            case TRANSFER_OUT -> "📤";
            case MANUAL_ADJUSTMENT -> "✏️";
            case SYSTEM_CORRECTION -> "🔧";
            default -> "📋";
        };
    }

    public String getLocationDisplay() {
        StringBuilder loc = new StringBuilder();
        
        if (warehouse != null) {
            loc.append(warehouse);
        }
        
        if (location != null) {
            if (loc.length() > 0) loc.append(" - ");
            loc.append(location);
        }
        
        if (binLocation != null) {
            if (loc.length() > 0) loc.append(" - ");
            loc.append("Bin: ").append(binLocation);
        }
        
        return loc.toString();
    }

    public boolean requiresQualityCheck() {
        return changeType == ChangeType.PURCHASE || 
               changeType == ChangeType.RETURN || 
               changeType == ChangeType.FOUND;
    }

    public void markForSync() {
        this.syncStatus = SyncStatus.PENDING;
    }

    public void markAsSynced() {
        this.syncStatus = SyncStatus.SYNCED;
        this.lastSyncedAt = LocalDateTime.now();
    }

    public void markSyncFailed() {
        this.syncStatus = SyncStatus.FAILED;
    }

    // Static factory methods for common inventory changes
    public static InventoryLog createPurchaseLog(Product product, ProductVariant variant, 
                                               int quantity, String reason, User user) {
        return InventoryLog.builder()
                .product(product)
                .productVariant(variant)
                .changeType(ChangeType.PURCHASE)
                .quantityChange(quantity)
                .reason(reason)
                .changedByUser(user)
                .referenceType(ReferenceType.PURCHASE_ORDER)
                .build();
    }

    public static InventoryLog createSaleLog(Product product, ProductVariant variant, 
                                           int quantity, String orderNumber, User user) {
        return InventoryLog.builder()
                .product(product)
                .productVariant(variant)
                .changeType(ChangeType.SALE)
                .quantityChange(-quantity)
                .reason("Sold to customer")
                .referenceNumber(orderNumber)
                .changedByUser(user)
                .referenceType(ReferenceType.ORDER)
                .isSystemGenerated(true)
                .build();
    }

    public static InventoryLog createAdjustmentLog(Product product, ProductVariant variant, 
                                                 int quantityChange, String reason, User user) {
        return InventoryLog.builder()
                .product(product)
                .productVariant(variant)
                .changeType(ChangeType.MANUAL_ADJUSTMENT)
                .quantityChange(quantityChange)
                .reason(reason)
                .changedByUser(user)
                .requiresApproval(Math.abs(quantityChange) >= 50)
                .build();
    }

    // Enums
    public enum ChangeType {
        PURCHASE("Purchase/Receiving"),
        SALE("Sale"),
        RETURN("Customer Return"),
        EXCHANGE("Exchange"),
        DAMAGED("Damaged/Defective"),
        EXPIRED("Expired"),
        LOST("Lost/Stolen"),
        FOUND("Found"),
        TRANSFER_IN("Transfer In"),
        TRANSFER_OUT("Transfer Out"),
        MANUAL_ADJUSTMENT("Manual Adjustment"),
        SYSTEM_CORRECTION("System Correction"),
        PROMOTION("Promotional Use"),
        SAMPLE("Sample/Demo"),
        DISPOSAL("Disposal"),
        CYCLE_COUNT("Cycle Count Adjustment");

        private final String displayName;

        ChangeType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum ReferenceType {
        ORDER("Order"),
        PURCHASE_ORDER("Purchase Order"),
        RETURN("Return"),
        TRANSFER("Transfer"),
        ADJUSTMENT("Adjustment"),
        CYCLE_COUNT("Cycle Count"),
        SUPPLIER_INVOICE("Supplier Invoice"),
        CUSTOMER_REFUND("Customer Refund");

        private final String displayName;

        ReferenceType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum QualityStatus {
        GOOD("Good"),
        DAMAGED("Damaged"),
        DEFECTIVE("Defective"),
        EXPIRED("Expired"),
        RETURNED("Returned"),
        SAMPLE("Sample"),
        QUARANTINE("Quarantine");

        private final String displayName;

        QualityStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum SyncStatus {
        PENDING("Pending Sync"),
        SYNCED("Synced"),
        FAILED("Sync Failed"),
        NOT_REQUIRED("Sync Not Required");

        private final String displayName;

        SyncStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processInventoryLog() {
        // Calculate value impact
        calculateValueImpact();
        
        // Set approval requirements for large changes
        if (Math.abs(quantityChange != null ? quantityChange : 0) >= 50) {
            this.requiresApproval = true;
            this.isApproved = false;
        }
        
        // Set system generated flag for automated changes
        if (changeType == ChangeType.SALE || changeType == ChangeType.SYSTEM_CORRECTION) {
            this.isSystemGenerated = true;
            this.isAutomated = true;
        }
        
        // Auto-approve small manual adjustments
        if (changeType == ChangeType.MANUAL_ADJUSTMENT && 
            Math.abs(quantityChange != null ? quantityChange : 0) < 10) {
            this.isApproved = true;
            this.approvedAt = LocalDateTime.now();
        }
        
        // Set age verification requirement for adult products
        if (product != null && Boolean.TRUE.equals(product.getAgeRestricted())) {
            this.requiresAgeVerification = true;
        }
    }
}