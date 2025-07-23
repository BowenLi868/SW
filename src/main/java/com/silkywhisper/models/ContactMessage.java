package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Contact Message Entity for Silky Whisper Shop
 * Manages customer inquiries and support requests with Canadian privacy compliance
 */
@Entity
@Table(name = "contact_messages", indexes = {
    @Index(name = "idx_contact_message_email", columnList = "email"),
    @Index(name = "idx_contact_message_status", columnList = "status"),
    @Index(name = "idx_contact_message_type", columnList = "message_type"),
    @Index(name = "idx_contact_message_priority", columnList = "priority"),
    @Index(name = "idx_contact_message_created", columnList = "created_at"),
    @Index(name = "idx_contact_message_assigned", columnList = "assigned_to_user_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContactMessage extends BaseEntity {

    // Contact Information
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    @Column(name = "email", nullable = false)
    private String email;

    @Size(max = 20, message = "Phone must not exceed 20 characters")
    @Column(name = "phone", length = 20)
    private String phone;

    // Message Details
    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 30)
    @Builder.Default
    private MessageType messageType = MessageType.GENERAL_INQUIRY;

    @NotBlank(message = "Subject is required")
    @Size(max = 255, message = "Subject must not exceed 255 characters")
    @Column(name = "subject", nullable = false)
    private String subject;

    @NotBlank(message = "Message is required")
    @Size(max = 5000, message = "Message must not exceed 5000 characters")
    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    // Priority and Status
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 10)
    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.NEW;

    // Assignment and Handling
    @Column(name = "assigned_to_user_id")
    private Long assignedToUserId;

    @Size(max = 100, message = "Assigned to name must not exceed 100 characters")
    @Column(name = "assigned_to_name", length = 100)
    private String assignedToName;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "first_response_at")
    private LocalDateTime firstResponseAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    // Response and Resolution
    @Column(name = "response", columnDefinition = "TEXT")
    private String response;

    @Column(name = "internal_notes", columnDefinition = "TEXT")
    private String internalNotes;

    @Size(max = 500, message = "Resolution summary must not exceed 500 characters")
    @Column(name = "resolution_summary", length = 500)
    private String resolutionSummary;

    // Customer Information
    @Column(name = "user_id")
    private Long userId; // If message is from registered user

    @Column(name = "is_registered_user", nullable = false)
    @Builder.Default
    private Boolean isRegisteredUser = false;

    @Size(max = 3, message = "Province must not exceed 3 characters")
    @Column(name = "customer_province", length = 3)
    private String customerProvince;

    @Size(max = 50, message = "Customer city must not exceed 50 characters")
    @Column(name = "customer_city", length = 50)
    private String customerCity;

    // Order and Product References
    @Column(name = "order_number", length = 100)
    private String orderNumber;

    @Column(name = "product_id")
    private Long productId;

    @Size(max = 255, message = "Product name must not exceed 255 characters")
    @Column(name = "product_name")
    private String productName;

    // Technical Information
    @Size(max = 50, message = "IP address must not exceed 50 characters")
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Size(max = 500, message = "User agent must not exceed 500 characters")
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Size(max = 500, message = "Referrer URL must not exceed 500 characters")
    @Column(name = "referrer_url", length = 500)
    private String referrerUrl;

    // Privacy and Compliance
    @Column(name = "privacy_consent", nullable = false)
    @Builder.Default
    private Boolean privacyConsent = false;

    @Column(name = "marketing_consent", nullable = false)
    @Builder.Default
    private Boolean marketingConsent = false;

    @Column(name = "data_retention_expires_at")
    private LocalDateTime dataRetentionExpiresAt;

    @Column(name = "contains_sensitive_info", nullable = false)
    @Builder.Default
    private Boolean containsSensitiveInfo = false;

    // Email Tracking
    @Column(name = "email_sent", nullable = false)
    @Builder.Default
    private Boolean emailSent = false;

    @Column(name = "email_sent_at")
    private LocalDateTime emailSentAt;

    @Column(name = "email_opened", nullable = false)
    @Builder.Default
    private Boolean emailOpened = false;

    @Column(name = "email_opened_at")
    private LocalDateTime emailOpenedAt;

    @Column(name = "auto_response_sent", nullable = false)
    @Builder.Default
    private Boolean autoResponseSent = false;

    // Quality and Satisfaction
    @Column(name = "customer_satisfaction_score")
    private Integer customerSatisfactionScore; // 1-5 scale

    @Size(max = 1000, message = "Customer feedback must not exceed 1000 characters")
    @Column(name = "customer_feedback", length = 1000)
    private String customerFeedback;

    @Column(name = "feedback_requested_at")
    private LocalDateTime feedbackRequestedAt;

    @Column(name = "feedback_received_at")
    private LocalDateTime feedbackReceivedAt;

    // Language and Localization
    @Size(max = 5, message = "Language must not exceed 5 characters")
    @Column(name = "preferred_language", length = 5)
    @Builder.Default
    private String preferredLanguage = "en";

    @Column(name = "requires_french_response", nullable = false)
    @Builder.Default
    private Boolean requiresFrenchResponse = false;

    // Spam and Abuse Prevention
    @Column(name = "spam_score", precision = 5, scale = 2)
    @Builder.Default
    private java.math.BigDecimal spamScore = java.math.BigDecimal.ZERO;

    @Column(name = "is_spam", nullable = false)
    @Builder.Default
    private Boolean isSpam = false;

    @Column(name = "abuse_reported", nullable = false)
    @Builder.Default
    private Boolean abuseReported = false;

    // Utility Methods
    public boolean isHighPriority() {
        return priority == Priority.HIGH || priority == Priority.URGENT;
    }

    public boolean isOverdue() {
        if (status == Status.RESOLVED || status == Status.CLOSED) return false;
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = getResponseDeadline();
        
        return deadline != null && now.isAfter(deadline);
    }

    public LocalDateTime getResponseDeadline() {
        LocalDateTime created = getCreatedAt();
        if (created == null) return null;
        
        return switch (priority) {
            case URGENT -> created.plusHours(1);
            case HIGH -> created.plusHours(4);
            case MEDIUM -> created.plusHours(24);
            case LOW -> created.plusHours(72);
        };
    }

    public void assignTo(Long userId, String userName) {
        this.assignedToUserId = userId;
        this.assignedToName = userName;
        this.assignedAt = LocalDateTime.now();
        
        if (status == Status.NEW) {
            this.status = Status.IN_PROGRESS;
        }
    }

    public void markFirstResponse() {
        if (firstResponseAt == null) {
            this.firstResponseAt = LocalDateTime.now();
        }
        
        if (status == Status.NEW) {
            this.status = Status.IN_PROGRESS;
        }
    }

    public void resolve(String resolutionSummary) {
        this.status = Status.RESOLVED;
        this.resolvedAt = LocalDateTime.now();
        this.resolutionSummary = resolutionSummary;
    }

    public void close() {
        this.status = Status.CLOSED;
        this.closedAt = LocalDateTime.now();
    }

    public void markAsSpam() {
        this.isSpam = true;
        this.status = Status.SPAM;
    }

    public boolean needsResponse() {
        return status == Status.NEW || status == Status.IN_PROGRESS;
    }

    public boolean isResolved() {
        return status == Status.RESOLVED || status == Status.CLOSED;
    }

    public String getResponseTimeDisplay() {
        if (firstResponseAt == null) return "No response yet";
        
        java.time.Duration duration = java.time.Duration.between(getCreatedAt(), firstResponseAt);
        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;
        
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        } else {
            return minutes + "m";
        }
    }

    public String getPriorityIcon() {
        return switch (priority) {
            case URGENT -> "🔴";
            case HIGH -> "🟡";
            case MEDIUM -> "🟢";
            case LOW -> "⚪";
        };
    }

    public String getStatusIcon() {
        return switch (status) {
            case NEW -> "📩";
            case IN_PROGRESS -> "⏳";
            case WAITING_FOR_CUSTOMER -> "⏰";
            case RESOLVED -> "✅";
            case CLOSED -> "🔒";
            case SPAM -> "🗑️";
        };
    }

    public void requestFeedback() {
        this.feedbackRequestedAt = LocalDateTime.now();
    }

    public void addCustomerFeedback(int score, String feedback) {
        this.customerSatisfactionScore = score;
        this.customerFeedback = feedback;
        this.feedbackReceivedAt = LocalDateTime.now();
    }

    // Enums
    public enum MessageType {
        GENERAL_INQUIRY("General Inquiry"),
        PRODUCT_QUESTION("Product Question"),
        ORDER_INQUIRY("Order Inquiry"),
        SHIPPING_QUESTION("Shipping Question"),
        RETURN_REQUEST("Return Request"),
        COMPLAINT("Complaint"),
        TECHNICAL_SUPPORT("Technical Support"),
        BILLING_QUESTION("Billing Question"),
        PARTNERSHIP_INQUIRY("Partnership Inquiry"),
        MEDIA_INQUIRY("Media Inquiry"),
        PRIVACY_REQUEST("Privacy Request"),
        AGE_VERIFICATION("Age Verification"),
        BULK_ORDER("Bulk Order"),
        CUSTOM_ORDER("Custom Order");

        private final String displayName;

        MessageType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Priority {
        URGENT("Urgent"),
        HIGH("High"),
        MEDIUM("Medium"),
        LOW("Low");

        private final String displayName;

        Priority(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Status {
        NEW("New"),
        IN_PROGRESS("In Progress"),
        WAITING_FOR_CUSTOMER("Waiting for Customer"),
        RESOLVED("Resolved"),
        CLOSED("Closed"),
        SPAM("Spam");

        private final String displayName;

        Status(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    @PrePersist
    @PreUpdate
    private void processContactMessage() {
        // Set data retention expiry (7 years for Canadian compliance)
        if (dataRetentionExpiresAt == null) {
            dataRetentionExpiresAt = LocalDateTime.now().plusYears(7);
        }
        
        // Auto-detect priority based on message type
        if (messageType == MessageType.COMPLAINT || messageType == MessageType.RETURN_REQUEST) {
            if (priority == Priority.MEDIUM) { // Only auto-set if not manually set
                priority = Priority.HIGH;
            }
        }
        
        // Auto-detect sensitive information
        if (message != null) {
            String lowerMessage = message.toLowerCase();
            if (lowerMessage.contains("credit card") || lowerMessage.contains("password") || 
                lowerMessage.contains("sin") || lowerMessage.contains("social insurance")) {
                containsSensitiveInfo = true;
            }
        }
        
        // Set French response requirement
        if ("fr".equalsIgnoreCase(preferredLanguage)) {
            requiresFrenchResponse = true;
        }
    }
}