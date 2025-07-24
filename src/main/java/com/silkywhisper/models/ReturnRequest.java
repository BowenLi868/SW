package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Return Request Entity for Silky Whisper Shop
 * Tracks customer return requests with RMA numbers and Canadian compliance
 */
@Entity
@Table(name = "return_requests", indexes = {
    @Index(name = "idx_return_request_rma", columnList = "rma_number", unique = true),
    @Index(name = "idx_return_request_order", columnList = "order_id"),
    @Index(name = "idx_return_request_status", columnList = "status"),
    @Index(name = "idx_return_request_created", columnList = "created_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequest extends BaseEntity {

    // RMA (Return Merchandise Authorization) number
    @NotBlank(message = "RMA number is required")
    @Column(name = "rma_number", unique = true, nullable = false, length = 50)
    private String rmaNumber;

    // Associated order
    @NotNull(message = "Order is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // Specific order item (optional - null means entire order return)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id")
    private OrderItem orderItem;

    // Customer information
    @NotBlank(message = "Customer email is required")
    @Column(name = "customer_email", nullable = false, length = 255)
    private String customerEmail;

    @Column(name = "customer_name", length = 255)
    private String customerName;

    @Column(name = "customer_phone", length = 20)
    private String customerPhone;

    // Return details
    @Enumerated(EnumType.STRING)
    @Column(name = "return_reason", length = 50)
    @Builder.Default
    private ReturnReason returnReason = ReturnReason.OTHER;

    @Column(name = "return_description", length = 1000)
    private String returnDescription;

    @Min(value = 1, message = "Return quantity must be at least 1")
    @Column(name = "return_quantity")
    @Builder.Default
    private Integer returnQuantity = 1;

    // Return status tracking
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30)
    @Builder.Default
    private ReturnStatus status = ReturnStatus.REQUESTED;

    @Column(name = "status_updated_at")
    private LocalDateTime statusUpdatedAt;

    @Column(name = "status_notes", length = 500)
    private String statusNotes;

    // Approval/Denial
    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "denial_reason", length = 500)
    private String denialReason;

    // Refund calculation
    @DecimalMin(value = "0.0", message = "Refund amount must be 0 or greater")
    @Column(name = "refund_amount", precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "include_shipping", nullable = false)
    @Builder.Default
    private Boolean includeShipping = false;

    @Column(name = "apply_restocking_fee", nullable = false)
    @Builder.Default
    private Boolean applyRestockingFee = false;

    @DecimalMin(value = "0.0", message = "Restocking fee must be 0 or greater")
    @Column(name = "restocking_fee", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal restockingFee = BigDecimal.ZERO;

    // Shipping information
    @Column(name = "return_shipping_label_url", length = 500)
    private String returnShippingLabelUrl;

    @Column(name = "return_tracking_number", length = 100)
    private String returnTrackingNumber;

    @Column(name = "return_carrier", length = 50)
    private String returnCarrier;

    @Column(name = "shipped_back_at")
    private LocalDateTime shippedBackAt;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    // Quality inspection
    @Enumerated(EnumType.STRING)
    @Column(name = "condition_assessment", length = 20)
    private ConditionAssessment conditionAssessment;

    @Column(name = "inspection_notes", length = 1000)
    private String inspectionNotes;

    @Column(name = "inspected_by", length = 100)
    private String inspectedBy;

    @Column(name = "inspected_at")
    private LocalDateTime inspectedAt;

    // Photos/Evidence
    @ElementCollection
    @CollectionTable(name = "return_request_photos", joinColumns = @JoinColumn(name = "return_request_id"))
    @Column(name = "photo_url", length = 500)
    private List<String> photoUrls;

    // Refund processing
    @Column(name = "refund_processed_at")
    private LocalDateTime refundProcessedAt;

    @Column(name = "refund_transaction_id", length = 100)
    private String refundTransactionId;

    @Column(name = "refund_gateway", length = 50)
    private String refundGateway;

    // Inventory management
    @Column(name = "inventory_restocked", nullable = false)
    @Builder.Default
    private Boolean inventoryRestocked = false;

    @Column(name = "restocked_at")
    private LocalDateTime restockedAt;

    @Column(name = "restocked_by", length = 100)
    private String restockedBy;

    // Canadian compliance
    @Column(name = "return_deadline")
    private LocalDateTime returnDeadline;

    @Column(name = "consumer_rights_acknowledged", nullable = false)
    @Builder.Default
    private Boolean consumerRightsAcknowledged = false;

    // Adult product specific
    @Column(name = "hygiene_compliance_confirmed", nullable = false)
    @Builder.Default
    private Boolean hygieneComplianceConfirmed = false;

    @Column(name = "original_packaging_intact", nullable = false)
    @Builder.Default
    private Boolean originalPackagingIntact = false;

    // Communication tracking
    @Column(name = "customer_notified_at")
    private LocalDateTime customerNotifiedAt;

    @Column(name = "last_communication_at")
    private LocalDateTime lastCommunicationAt;

    // Enums
    public enum ReturnReason {
        DEFECTIVE("Defective or damaged item"),
        WRONG_ITEM("Wrong item received"),
        NOT_AS_DESCRIBED("Not as described"),
        SIZE_ISSUE("Size/fit issue"),
        QUALITY_ISSUE("Quality not as expected"),
        UNWANTED("No longer wanted"),
        DUPLICATE_ORDER("Duplicate order"),
        OTHER("Other reason");

        private final String description;

        ReturnReason(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    public enum ReturnStatus {
        REQUESTED("Return requested"),
        UNDER_REVIEW("Under review"),
        APPROVED("Return approved"),
        DENIED("Return denied"),
        LABEL_SENT("Return label sent"),
        IN_TRANSIT("Package in transit to us"),
        RECEIVED("Package received"),
        INSPECTING("Quality inspection in progress"),
        INSPECTION_COMPLETE("Inspection completed"),
        REFUND_PROCESSING("Processing refund"),
        REFUND_PROCESSED("Refund completed"),
        COMPLETED("Return completed"),
        CANCELLED("Return cancelled");

        private final String description;

        ReturnStatus(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    public enum ConditionAssessment {
        EXCELLENT("Excellent - like new"),
        GOOD("Good condition"),
        FAIR("Fair condition - minor wear"),
        POOR("Poor condition - significant wear"),
        DAMAGED("Damaged/defective"),
        UNSELLABLE("Unsellable condition");

        private final String description;

        ConditionAssessment(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    // Utility methods
    public boolean canBeApproved() {
        return status == ReturnStatus.REQUESTED || status == ReturnStatus.UNDER_REVIEW;
    }

    public boolean canBeDenied() {
        return status == ReturnStatus.REQUESTED || status == ReturnStatus.UNDER_REVIEW;
    }

    public boolean canBeCancelled() {
        return status != ReturnStatus.COMPLETED && 
               status != ReturnStatus.REFUND_PROCESSED && 
               status != ReturnStatus.CANCELLED;
    }

    public boolean isApproved() {
        return status == ReturnStatus.APPROVED || 
               status == ReturnStatus.LABEL_SENT ||
               status == ReturnStatus.IN_TRANSIT ||
               status == ReturnStatus.RECEIVED ||
               status == ReturnStatus.INSPECTING ||
               status == ReturnStatus.INSPECTION_COMPLETE ||
               status == ReturnStatus.REFUND_PROCESSING ||
               status == ReturnStatus.REFUND_PROCESSED ||
               status == ReturnStatus.COMPLETED;
    }

    public boolean isCompleted() {
        return status == ReturnStatus.COMPLETED || status == ReturnStatus.CANCELLED;
    }

    public boolean requiresInspection() {
        return returnReason == ReturnReason.DEFECTIVE || 
               returnReason == ReturnReason.QUALITY_ISSUE ||
               returnReason == ReturnReason.NOT_AS_DESCRIBED;
    }

    public String getDisplayStatus() {
        return status.getDescription();
    }

    public String getDisplayReason() {
        return returnReason.getDescription();
    }

    public int getDaysUntilDeadline() {
        if (returnDeadline == null) return -1;
        return (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now(), returnDeadline);
    }

    public boolean isExpired() {
        return returnDeadline != null && LocalDateTime.now().isAfter(returnDeadline);
    }

    public BigDecimal getEstimatedRefund() {
        if (refundAmount != null) {
            return refundAmount.subtract(restockingFee);
        }
        return BigDecimal.ZERO;
    }

    // Update status with timestamp
    public void updateStatus(ReturnStatus newStatus, String notes) {
        this.status = newStatus;
        this.statusUpdatedAt = LocalDateTime.now();
        this.statusNotes = notes;
    }

    // Generate RMA number
    public static String generateRmaNumber() {
        return "RMA" + System.currentTimeMillis() + String.format("%03d", new java.util.Random().nextInt(1000));
    }

    @PrePersist
    private void prePersist() {
        if (rmaNumber == null || rmaNumber.trim().isEmpty()) {
            rmaNumber = generateRmaNumber();
        }
        if (statusUpdatedAt == null) {
            statusUpdatedAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    private void preUpdate() {
        // Auto-update status timestamp when status changes
        // This would be handled by the service layer in practice
    }
}