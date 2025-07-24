package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Order Entity for Silky Whisper Shop
 * Comprehensive order management with Canadian compliance and adult content handling
 */
@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_order_user", columnList = "user_id"),
    @Index(name = "idx_order_number", columnList = "order_number"),
    @Index(name = "idx_order_status", columnList = "order_status"),
    @Index(name = "idx_order_payment_status", columnList = "payment_status"),
    @Index(name = "idx_order_fulfillment", columnList = "fulfillment_status"),
    @Index(name = "idx_order_created", columnList = "created_at"),
    @Index(name = "idx_order_province", columnList = "shipping_province"),
    @Index(name = "idx_order_age_verified", columnList = "age_verified_at")
})
@Data
@EqualsAndHashCode(callSuper = true, exclude = {"orderItems"})
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order extends BaseEntity {

    // Order Identification
    @NotBlank(message = "Order number is required")
    @Size(max = 50, message = "Order number must not exceed 50 characters")
    @Column(name = "order_number", nullable = false, unique = true, length = 50)
    private String orderNumber;

    // Customer Information
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user; // Can be null for guest orders

    @Size(max = 255, message = "Guest email must not exceed 255 characters")
    @Column(name = "guest_email", length = 255)
    private String guestEmail;

    @Column(name = "is_guest_order", nullable = false)
    @Builder.Default
    private Boolean isGuestOrder = false;

    // Order Status Management
    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment_status", nullable = false, length = 30)
    @Builder.Default
    private FulfillmentStatus fulfillmentStatus = FulfillmentStatus.UNFULFILLED;

    // Financial Details
    @NotNull(message = "Subtotal is required")
    @DecimalMin(value = "0.0", message = "Subtotal must be 0 or greater")
    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @NotNull(message = "Tax amount is required")
    @DecimalMin(value = "0.0", message = "Tax amount must be 0 or greater")
    @Column(name = "tax_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal taxAmount;

    @DecimalMin(value = "0.0", message = "Shipping amount must be 0 or greater")
    @Column(name = "shipping_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    @DecimalMin(value = "0.0", message = "Discount amount must be 0 or greater")
    @Column(name = "discount_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Total amount must be greater than 0")
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Size(max = 10, message = "Currency must not exceed 10 characters")
    @Column(name = "currency", length = 10)
    @Builder.Default
    private String currency = "CAD";

    // Canadian Tax Details
    @Column(name = "gst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(name = "pst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal pstAmount = BigDecimal.ZERO;

    @Column(name = "hst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal hstAmount = BigDecimal.ZERO;

    @Column(name = "qst_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal qstAmount = BigDecimal.ZERO;

    @Size(max = 3, message = "Tax jurisdiction must not exceed 3 characters")
    @Column(name = "tax_jurisdiction", length = 3)
    private String taxJurisdiction; // Canadian province/territory code

    @Column(name = "tax_breakdown", length = 500)
    private String taxBreakdown; // Human-readable tax breakdown

    // Shipping Information
    @Column(name = "shipping_first_name", length = 50)
    private String shippingFirstName;

    @Column(name = "shipping_last_name", length = 50)
    private String shippingLastName;

    @Column(name = "shipping_company", length = 100)
    private String shippingCompany;

    @Column(name = "shipping_address_line1", length = 255)
    private String shippingAddressLine1;

    @Column(name = "shipping_address_line2", length = 255)
    private String shippingAddressLine2;

    @Column(name = "shipping_city", length = 100)
    private String shippingCity;

    @Column(name = "shipping_province", length = 50)
    private String shippingProvince;

    @Column(name = "shipping_postal_code", length = 20)
    private String shippingPostalCode;

    @Column(name = "shipping_country", length = 50)
    @Builder.Default
    private String shippingCountry = "Canada";

    // Billing Information
    @Column(name = "billing_first_name", length = 50)
    private String billingFirstName;

    @Column(name = "billing_last_name", length = 50)
    private String billingLastName;

    @Column(name = "billing_company", length = 100)
    private String billingCompany;

    @Column(name = "billing_address_line1", length = 255)
    private String billingAddressLine1;

    @Column(name = "billing_address_line2", length = 255)
    private String billingAddressLine2;

    @Column(name = "billing_city", length = 100)
    private String billingCity;

    @Column(name = "billing_province", length = 50)
    private String billingProvince;

    @Column(name = "billing_postal_code", length = 20)
    private String billingPostalCode;

    @Column(name = "billing_country", length = 50)
    @Builder.Default
    private String billingCountry = "Canada";

    // Enhanced Shipping Method
    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_method", length = 20)
    @Builder.Default
    private ShippingMethod shippingMethod = ShippingMethod.STANDARD_SHIPPING;

    @Column(name = "is_free_shipping", nullable = false)
    @Builder.Default
    private Boolean isFreeShipping = false;

    @Column(name = "free_shipping_threshold_met", nullable = false)
    @Builder.Default
    private Boolean freeShippingThresholdMet = false;

    @Column(name = "pickup_scheduled_date")
    private LocalDateTime pickupScheduledDate;

    @Column(name = "pickup_instructions", length = 500)
    private String pickupInstructions;

    // Discreet Shipping Options
    @Column(name = "discreet_packaging", nullable = false)
    @Builder.Default
    private Boolean discreetPackaging = true;

    @Column(name = "discreet_billing_name", length = 100)
    @Builder.Default
    private String discreetBillingName = "Online Purchase";

    @Column(name = "no_signature_required", nullable = false)
    @Builder.Default
    private Boolean noSignatureRequired = false;

    // Order Processing
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "customer_notes", columnDefinition = "TEXT")
    private String customerNotes;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    // Tracking Information
    @Column(name = "tracking_number", length = 100)
    private String trackingNumber;

    @Column(name = "carrier", length = 50)
    private String carrier;

    @Column(name = "tracking_url", length = 500)
    private String trackingUrl;

    // Compliance and Legal
    @Column(name = "age_verification_confirmed", nullable = false)
    @Builder.Default
    private Boolean ageVerificationConfirmed = false;

    @Column(name = "terms_accepted", nullable = false)
    @Builder.Default
    private Boolean termsAccepted = false;

    @Column(name = "privacy_policy_accepted", nullable = false)
    @Builder.Default
    private Boolean privacyPolicyAccepted = false;

    @Column(name = "marketing_consent")
    private Boolean marketingConsent;

    // Payment Information
    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Column(name = "payment_processed_at")
    private LocalDateTime paymentProcessedAt;

    // Relationships
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<OrderItem> orderItems = new ArrayList<>();

    // Delivery tracking
    @Column(name = "customer_confirmed_delivery", nullable = false)
    @Builder.Default
    private Boolean customerConfirmedDelivery = false;
    
    @Column(name = "shipping_label_url", length = 500)
    private String shippingLabelUrl;

    // Analytics
    @Column(name = "referrer_source", length = 100)
    private String referrerSource;

    @Column(name = "utm_source", length = 100)
    private String utmSource;

    @Column(name = "utm_medium", length = 100)
    private String utmMedium;

    @Column(name = "utm_campaign", length = 100)
    private String utmCampaign;

    // Utility Methods
    public String getFullShippingAddress() {
        StringBuilder address = new StringBuilder();
        if (shippingAddressLine1 != null) address.append(shippingAddressLine1);
        if (shippingAddressLine2 != null) address.append(", ").append(shippingAddressLine2);
        if (shippingCity != null) address.append(", ").append(shippingCity);
        if (shippingProvince != null) address.append(", ").append(shippingProvince);
        if (shippingPostalCode != null) address.append(" ").append(shippingPostalCode);
        if (shippingCountry != null) address.append(", ").append(shippingCountry);
        return address.toString();
    }

    public String getFullBillingAddress() {
        StringBuilder address = new StringBuilder();
        if (billingAddressLine1 != null) address.append(billingAddressLine1);
        if (billingAddressLine2 != null) address.append(", ").append(billingAddressLine2);
        if (billingCity != null) address.append(", ").append(billingCity);
        if (billingProvince != null) address.append(", ").append(billingProvince);
        if (billingPostalCode != null) address.append(" ").append(billingPostalCode);
        if (billingCountry != null) address.append(", ").append(billingCountry);
        return address.toString();
    }

    public void calculateTotals() {
        // Calculate subtotal from order items
        this.subtotal = orderItems.stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate total
        this.totalAmount = subtotal
                .add(taxAmount != null ? taxAmount : BigDecimal.ZERO)
                .add(shippingAmount != null ? shippingAmount : BigDecimal.ZERO)
                .subtract(discountAmount != null ? discountAmount : BigDecimal.ZERO);
    }

    public void calculateCanadianTax(TaxConfiguration taxConfig) {
        if (taxConfig == null || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            this.taxAmount = BigDecimal.ZERO;
            this.gstAmount = BigDecimal.ZERO;
            this.pstAmount = BigDecimal.ZERO;
            this.hstAmount = BigDecimal.ZERO;
            this.qstAmount = BigDecimal.ZERO;
            this.taxBreakdown = "No tax applicable";
            return;
        }

        this.taxJurisdiction = taxConfig.getProvince();
        
        if (taxConfig.isHstProvince()) {
            // HST provinces (ON, NB, NS, PE, NL)
            this.hstAmount = taxConfig.calculateHstAmount(subtotal);
            this.taxAmount = hstAmount;
            this.gstAmount = BigDecimal.ZERO;
            this.pstAmount = BigDecimal.ZERO;
            this.qstAmount = BigDecimal.ZERO;
        } else if (taxConfig.isQuebec()) {
            // Quebec: GST + QST
            this.gstAmount = taxConfig.calculateGstAmount(subtotal);
            this.qstAmount = taxConfig.calculateQstAmount(subtotal);
            this.taxAmount = gstAmount.add(qstAmount);
            this.pstAmount = BigDecimal.ZERO;
            this.hstAmount = BigDecimal.ZERO;
        } else {
            // Other provinces: GST + PST or GST only
            this.gstAmount = taxConfig.calculateGstAmount(subtotal);
            this.pstAmount = taxConfig.calculatePstAmount(subtotal);
            this.taxAmount = gstAmount.add(pstAmount);
            this.hstAmount = BigDecimal.ZERO;
            this.qstAmount = BigDecimal.ZERO;
        }
        
        this.taxBreakdown = taxConfig.getTaxBreakdown(subtotal);
    }

    public void calculateShipping(ShippingConfiguration shippingConfig) {
        if (shippingConfig == null || subtotal == null) {
            this.shippingAmount = BigDecimal.ZERO;
            this.isFreeShipping = false;
            this.freeShippingThresholdMet = false;
            return;
        }

        // Calculate total weight from order items
        BigDecimal totalWeight = orderItems.stream()
                .map(OrderItem::getTotalWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate shipping cost based on method and configuration
        this.shippingAmount = shippingConfig.calculateShippingCost(subtotal, totalWeight, shippingMethod);
        
        // Set free shipping flags
        this.freeShippingThresholdMet = shippingConfig.qualifiesForFreeShipping(subtotal);
        this.isFreeShipping = (shippingAmount.compareTo(BigDecimal.ZERO) == 0 && 
                              shippingMethod != ShippingMethod.STORE_PICKUP) || 
                             freeShippingThresholdMet;
    }

    public boolean isCompliant() {
        return ageVerificationConfirmed && termsAccepted && privacyPolicyAccepted;
    }

    public boolean canBeCancelled() {
        return status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED;
    }

    public boolean canBeRefunded() {
        return paymentStatus == PaymentStatus.PAID && 
               (status == OrderStatus.FULFILLED || status == OrderStatus.PARTIALLY_FULFILLED);
    }

    public void cancel(String reason) {
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
        this.cancelReason = reason;
    }

    public void confirm() {
        this.status = OrderStatus.CONFIRMED;
        this.processedAt = LocalDateTime.now();
    }

    public void fulfill() {
        this.status = OrderStatus.FULFILLED;
        this.fulfillmentStatus = FulfillmentStatus.FULFILLED;
        this.shippedAt = LocalDateTime.now();
    }

    public void markAsDelivered() {
        this.deliveredAt = LocalDateTime.now();
        this.fulfillmentStatus = FulfillmentStatus.DELIVERED;
    }

    public void addOrderItem(OrderItem orderItem) {
        orderItems.add(orderItem);
        orderItem.setOrder(this);
    }

    public void removeOrderItem(OrderItem orderItem) {
        orderItems.remove(orderItem);
        orderItem.setOrder(null);
    }

    public int getTotalQuantity() {
        return orderItems.stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();
    }

    // Order Status Enums
    public enum OrderStatus {
        PENDING("Pending"),
        CONFIRMED("Confirmed"),
        PROCESSING("Processing"),
        SHIPPED("Shipped"),
        DELIVERED("Delivered"),
        CANCELLED("Cancelled"),
        RETURNED("Returned"),
        REFUNDED("Refunded"),
        ON_HOLD("On Hold"),
        FAILED("Failed");

        private final String displayName;

        OrderStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isActive() {
            return this != CANCELLED && this != RETURNED && this != REFUNDED && this != FAILED;
        }

        public boolean canBeCancelled() {
            return this == PENDING || this == CONFIRMED || this == ON_HOLD;
        }

        public boolean canBeShipped() {
            return this == CONFIRMED || this == PROCESSING;
        }
    }

    public enum PaymentStatus {
        PENDING("Pending"),
        AUTHORIZED("Authorized"),
        PAID("Paid"),
        PARTIALLY_PAID("Partially Paid"),
        REFUNDED("Refunded"),
        PARTIALLY_REFUNDED("Partially Refunded"),
        FAILED("Failed"),
        CANCELLED("Cancelled"),
        EXPIRED("Expired");

        private final String displayName;

        PaymentStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isPaid() {
            return this == PAID || this == PARTIALLY_PAID;
        }

        public boolean canBeRefunded() {
            return this == PAID || this == PARTIALLY_PAID;
        }
    }

    public enum FulfillmentStatus {
        UNFULFILLED("Unfulfilled"),
        PARTIALLY_FULFILLED("Partially Fulfilled"),
        FULFILLED("Fulfilled"),
        SHIPPED("Shipped"),
        DELIVERED("Delivered"),
        RETURNED("Returned"),
        CANCELLED("Cancelled");

        private final String displayName;

        FulfillmentStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isCompleted() {
            return this == FULFILLED || this == DELIVERED;
        }

        public boolean canBeShipped() {
            return this == UNFULFILLED || this == PARTIALLY_FULFILLED;
        }
    }

    public enum ShippingMethod {
        STANDARD_SHIPPING("Standard Shipping", 5, 7),
        EXPEDITED_SHIPPING("Express Shipping", 2, 3),
        OVERNIGHT_SHIPPING("Overnight Shipping", 1, 1),
        STORE_PICKUP("Store Pickup", 0, 0);

        private final String displayName;
        private final int minDays;
        private final int maxDays;

        ShippingMethod(String displayName, int minDays, int maxDays) {
            this.displayName = displayName;
            this.minDays = minDays;
            this.maxDays = maxDays;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getMinDays() {
            return minDays;
        }

        public int getMaxDays() {
            return maxDays;
        }

        public boolean requiresShipping() {
            return this != STORE_PICKUP;
        }
    }

    public enum RiskLevel {
        LOW("Low Risk"),
        MEDIUM("Medium Risk"),
        HIGH("High Risk"),
        BLOCKED("Blocked");

        private final String displayName;

        RiskLevel(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}