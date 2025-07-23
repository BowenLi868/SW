package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Payment Entity for Silky Whisper Shop
 * Manages payment transactions with Canadian payment methods and compliance
 */
@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_payment_order", columnList = "order_id"),
    @Index(name = "idx_payment_user", columnList = "user_id"),
    @Index(name = "idx_payment_status", columnList = "status"),
    @Index(name = "idx_payment_method", columnList = "payment_method"),
    @Index(name = "idx_payment_transaction_id", columnList = "transaction_id"),
    @Index(name = "idx_payment_gateway", columnList = "payment_gateway"),
    @Index(name = "idx_payment_created", columnList = "created_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment extends BaseEntity {

    // Relationships
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // Payment Identification
    @Size(max = 100, message = "Transaction ID must not exceed 100 characters")
    @Column(name = "transaction_id", length = 100)
    private String transactionId;

    @Size(max = 100, message = "Gateway transaction ID must not exceed 100 characters")
    @Column(name = "gateway_transaction_id", length = 100)
    private String gatewayTransactionId;

    @Size(max = 100, message = "Reference number must not exceed 100 characters")
    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    // Payment Details
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be greater than 0")
    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Size(max = 3, message = "Currency must not exceed 3 characters")
    @Column(name = "currency", length = 3)
    @Builder.Default
    private String currency = "CAD";

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    @Builder.Default
    private PaymentMethod paymentMethod = PaymentMethod.CREDIT_CARD;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_gateway", nullable = false, length = 20)
    @Builder.Default
    private PaymentGateway paymentGateway = PaymentGateway.STRIPE;

    // Payment Status
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "failed_at")
    private LocalDateTime failedAt;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    // Card/Payment Method Details (anonymized for PCI compliance)
    @Size(max = 4, message = "Card last 4 digits must not exceed 4 characters")
    @Column(name = "card_last_four", length = 4)
    private String cardLastFour;

    @Size(max = 20, message = "Card brand must not exceed 20 characters")
    @Column(name = "card_brand", length = 20)
    private String cardBrand; // "Visa", "Mastercard", "Amex", etc.

    @Size(max = 20, message = "Card type must not exceed 20 characters")
    @Column(name = "card_type", length = 20)
    private String cardType; // "credit", "debit", "prepaid"

    @Size(max = 2, message = "Card expiry month must not exceed 2 characters")
    @Column(name = "card_expiry_month", length = 2)
    private String cardExpiryMonth;

    @Size(max = 4, message = "Card expiry year must not exceed 4 characters")
    @Column(name = "card_expiry_year", length = 4)
    private String cardExpiryYear;

    @Size(max = 3, message = "Card country must not exceed 3 characters")
    @Column(name = "card_country", length = 3)
    private String cardCountry;

    // Canadian Payment Methods
    @Size(max = 50, message = "Interac reference must not exceed 50 characters")
    @Column(name = "interac_reference", length = 50)
    private String interacReference;

    @Size(max = 100, message = "E-transfer details must not exceed 100 characters")
    @Column(name = "etransfer_details", length = 100)
    private String etransferDetails;

    @Size(max = 50, message = "PayPal transaction ID must not exceed 50 characters")
    @Column(name = "paypal_transaction_id", length = 50)
    private String paypalTransactionId;

    // Billing Address (for payment processing)
    @Size(max = 255, message = "Billing address must not exceed 255 characters")
    @Column(name = "billing_address", length = 255)
    private String billingAddress;

    @Size(max = 100, message = "Billing city must not exceed 100 characters")
    @Column(name = "billing_city", length = 100)
    private String billingCity;

    @Size(max = 3, message = "Billing province must not exceed 3 characters")
    @Column(name = "billing_province", length = 3)
    private String billingProvince;

    @Size(max = 10, message = "Billing postal code must not exceed 10 characters")
    @Column(name = "billing_postal_code", length = 10)
    private String billingPostalCode;

    @Size(max = 50, message = "Billing country must not exceed 50 characters")
    @Column(name = "billing_country", length = 50)
    @Builder.Default
    private String billingCountry = "Canada";

    // Fraud Detection and Security
    @Column(name = "fraud_score", precision = 5, scale = 2)
    private BigDecimal fraudScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", length = 10)
    @Builder.Default
    private RiskLevel riskLevel = RiskLevel.LOW;

    @Column(name = "cvv_verified", nullable = false)
    @Builder.Default
    private Boolean cvvVerified = false;

    @Column(name = "address_verified", nullable = false)
    @Builder.Default
    private Boolean addressVerified = false;

    @Column(name = "three_d_secure_verified", nullable = false)
    @Builder.Default
    private Boolean threeDSecureVerified = false;

    @Size(max = 50, message = "IP address must not exceed 50 characters")
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Size(max = 500, message = "User agent must not exceed 500 characters")
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    // Error Handling
    @Size(max = 10, message = "Error code must not exceed 10 characters")
    @Column(name = "error_code", length = 10)
    private String errorCode;

    @Size(max = 500, message = "Error message must not exceed 500 characters")
    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "last_retry_at")
    private LocalDateTime lastRetryAt;

    // Refund Information
    @Column(name = "refund_amount", precision = 12, scale = 2)
    private BigDecimal refundAmount;

    @Size(max = 500, message = "Refund reason must not exceed 500 characters")
    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Size(max = 100, message = "Refund transaction ID must not exceed 100 characters")
    @Column(name = "refund_transaction_id", length = 100)
    private String refundTransactionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", length = 20)
    private RefundStatus refundStatus;

    // Canadian Tax and Compliance
    @Column(name = "gst_amount", precision = 10, scale = 2)
    private BigDecimal gstAmount;

    @Column(name = "pst_amount", precision = 10, scale = 2)
    private BigDecimal pstAmount;

    @Column(name = "hst_amount", precision = 10, scale = 2)
    private BigDecimal hstAmount;

    @Column(name = "qst_amount", precision = 10, scale = 2)
    private BigDecimal qstAmount;

    @Size(max = 3, message = "Tax jurisdiction must not exceed 3 characters")
    @Column(name = "tax_jurisdiction", length = 3)
    private String taxJurisdiction;

    // Processing Fees
    @Column(name = "processing_fee", precision = 10, scale = 4)
    private BigDecimal processingFee;

    @Column(name = "gateway_fee", precision = 10, scale = 4)
    private BigDecimal gatewayFee;

    @Column(name = "net_amount", precision = 12, scale = 2)
    private BigDecimal netAmount;

    // Metadata
    @Column(name = "gateway_response", columnDefinition = "TEXT")
    private String gatewayResponse; // JSON response from payment gateway

    @Column(name = "additional_data", columnDefinition = "TEXT")
    private String additionalData; // JSON for additional payment data

    @Size(max = 100, message = "Processor name must not exceed 100 characters")
    @Column(name = "processor_name", length = 100)
    private String processorName;

    @Column(name = "processing_time_ms")
    private Integer processingTimeMs;

    // Utility Methods
    public boolean isSuccessful() {
        return status == PaymentStatus.COMPLETED || status == PaymentStatus.CONFIRMED;
    }

    public boolean isPending() {
        return status == PaymentStatus.PENDING || status == PaymentStatus.PROCESSING;
    }

    public boolean isFailed() {
        return status == PaymentStatus.FAILED || status == PaymentStatus.DECLINED;
    }

    public boolean canBeRefunded() {
        return isSuccessful() && refundStatus == null && 
               (refundAmount == null || refundAmount.compareTo(amount) < 0);
    }

    public boolean isFullyRefunded() {
        return refundAmount != null && refundAmount.compareTo(amount) >= 0;
    }

    public boolean isPartiallyRefunded() {
        return refundAmount != null && refundAmount.compareTo(BigDecimal.ZERO) > 0 && 
               refundAmount.compareTo(amount) < 0;
    }

    public BigDecimal getRemainingRefundableAmount() {
        if (!canBeRefunded()) return BigDecimal.ZERO;
        
        BigDecimal alreadyRefunded = refundAmount != null ? refundAmount : BigDecimal.ZERO;
        return amount.subtract(alreadyRefunded);
    }

    public void markAsCompleted(String gatewayTransactionId) {
        this.status = PaymentStatus.COMPLETED;
        this.gatewayTransactionId = gatewayTransactionId;
        this.processedAt = LocalDateTime.now();
        this.confirmedAt = LocalDateTime.now();
    }

    public void markAsFailed(String errorCode, String errorMessage) {
        this.status = PaymentStatus.FAILED;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.failedAt = LocalDateTime.now();
    }

    public void markAsRefunded(BigDecimal refundAmount, String reason, String refundTransactionId) {
        this.refundAmount = refundAmount;
        this.refundReason = reason;
        this.refundTransactionId = refundTransactionId;
        this.refundStatus = RefundStatus.COMPLETED;
        this.refundedAt = LocalDateTime.now();
        
        if (refundAmount.compareTo(amount) >= 0) {
            this.status = PaymentStatus.REFUNDED;
        }
    }

    public void incrementRetryCount() {
        this.retryCount = (this.retryCount != null ? this.retryCount : 0) + 1;
        this.lastRetryAt = LocalDateTime.now();
    }

    public boolean hasExceededRetryLimit(int maxRetries) {
        return retryCount != null && retryCount >= maxRetries;
    }

    public String getMaskedCardNumber() {
        if (cardLastFour == null) return null;
        return "**** **** **** " + cardLastFour;
    }

    public String getPaymentMethodDisplay() {
        StringBuilder display = new StringBuilder();
        
        if (paymentMethod == PaymentMethod.CREDIT_CARD || paymentMethod == PaymentMethod.DEBIT_CARD) {
            if (cardBrand != null) {
                display.append(cardBrand);
            }
            if (cardLastFour != null) {
                display.append(" ending in ").append(cardLastFour);
            }
        } else {
            display.append(paymentMethod.getDisplayName());
        }
        
        return display.toString();
    }

    public boolean isHighRisk() {
        return riskLevel == RiskLevel.HIGH || 
               (fraudScore != null && fraudScore.compareTo(new BigDecimal("70")) > 0);
    }

    public boolean requiresManualReview() {
        return isHighRisk() || !cvvVerified || !addressVerified;
    }

    public void calculateNetAmount() {
        BigDecimal fees = BigDecimal.ZERO;
        
        if (processingFee != null) {
            fees = fees.add(processingFee);
        }
        
        if (gatewayFee != null) {
            fees = fees.add(gatewayFee);
        }
        
        this.netAmount = amount.subtract(fees);
    }

    public String getCanadianTaxBreakdown() {
        StringBuilder breakdown = new StringBuilder();
        
        if (gstAmount != null && gstAmount.compareTo(BigDecimal.ZERO) > 0) {
            breakdown.append("GST: $").append(gstAmount).append(" ");
        }
        
        if (pstAmount != null && pstAmount.compareTo(BigDecimal.ZERO) > 0) {
            breakdown.append("PST: $").append(pstAmount).append(" ");
        }
        
        if (hstAmount != null && hstAmount.compareTo(BigDecimal.ZERO) > 0) {
            breakdown.append("HST: $").append(hstAmount).append(" ");
        }
        
        if (qstAmount != null && qstAmount.compareTo(BigDecimal.ZERO) > 0) {
            breakdown.append("QST: $").append(qstAmount).append(" ");
        }
        
        return breakdown.toString().trim();
    }

    // Enums
    public enum PaymentMethod {
        CREDIT_CARD("Credit Card"),
        DEBIT_CARD("Debit Card"),
        INTERAC_ONLINE("Interac Online"),
        INTERAC_E_TRANSFER("Interac e-Transfer"),
        PAYPAL("PayPal"),
        APPLE_PAY("Apple Pay"),
        GOOGLE_PAY("Google Pay"),
        SHOP_PAY("Shop Pay"),
        KLARNA("Klarna"),
        AFTERPAY("Afterpay"),
        BANK_TRANSFER("Bank Transfer"),
        CASH_ON_DELIVERY("Cash on Delivery");

        private final String displayName;

        PaymentMethod(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum PaymentGateway {
        STRIPE("Stripe"),
        PAYPAL("PayPal"),
        MONERIS("Moneris"),
        NUVEI("Nuvei"),
        BAMBORA("Bambora"),
        SQUARE("Square"),
        ADYEN("Adyen");

        private final String displayName;

        PaymentGateway(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum PaymentStatus {
        PENDING("Pending"),
        PROCESSING("Processing"),
        COMPLETED("Completed"),
        CONFIRMED("Confirmed"),
        FAILED("Failed"),
        DECLINED("Declined"),
        CANCELLED("Cancelled"),
        REFUNDED("Refunded"),
        PARTIALLY_REFUNDED("Partially Refunded"),
        DISPUTED("Disputed"),
        CHARGEBACK("Chargeback");

        private final String displayName;

        PaymentStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum RefundStatus {
        PENDING("Pending"),
        PROCESSING("Processing"),
        COMPLETED("Completed"),
        FAILED("Failed"),
        CANCELLED("Cancelled");

        private final String displayName;

        RefundStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum RiskLevel {
        LOW("Low Risk"),
        MEDIUM("Medium Risk"),
        HIGH("High Risk");

        private final String displayName;

        RiskLevel(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processPayment() {
        // Generate transaction ID if not provided
        if (transactionId == null) {
            transactionId = "TXN-" + System.currentTimeMillis() + "-" + 
                           java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        
        // Calculate net amount
        calculateNetAmount();
        
        // Set processing time if completed
        if (status == PaymentStatus.COMPLETED && processedAt == null) {
            processedAt = LocalDateTime.now();
        }
        
        // Ensure Canadian currency
        if (currency == null) {
            currency = "CAD";
        }
        
        // Set default billing country to Canada
        if (billingCountry == null) {
            billingCountry = "Canada";
        }
    }
}