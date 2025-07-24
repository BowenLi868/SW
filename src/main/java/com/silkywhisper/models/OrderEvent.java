package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Order Event Entity for Silky Whisper Shop
 * Tracks all order status changes and events for audit trail
 * Provides comprehensive order lifecycle tracking with Canadian compliance
 */
@Entity
@Table(name = "order_events", indexes = {
    @Index(name = "idx_order_event_order", columnList = "order_id"),
    @Index(name = "idx_order_event_type", columnList = "event_type"),
    @Index(name = "idx_order_event_timestamp", columnList = "event_timestamp"),
    @Index(name = "idx_order_event_order_timestamp", columnList = "order_id, event_timestamp")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEvent extends BaseEntity {

    // Associated order
    @NotNull(message = "Order is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // Event details
    @NotNull(message = "Event type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private EventType eventType;

    @NotNull(message = "Event timestamp is required")
    @Column(name = "event_timestamp", nullable = false)
    @Builder.Default
    private LocalDateTime eventTimestamp = LocalDateTime.now();

    @Column(name = "event_description", length = 500)
    private String eventDescription;

    @Column(name = "event_data", columnDefinition = "TEXT")
    private String eventData; // JSON string for additional event data

    // User who triggered the event
    @Column(name = "triggered_by", length = 100)
    private String triggeredBy;

    @Column(name = "triggered_by_type", length = 20)
    @Builder.Default
    private String triggeredByType = "SYSTEM"; // CUSTOMER, ADMIN, SYSTEM, API

    // Order state tracking
    @Column(name = "previous_order_status", length = 30)
    private String previousOrderStatus;

    @Column(name = "new_order_status", length = 30)
    private String newOrderStatus;

    @Column(name = "previous_payment_status", length = 30)
    private String previousPaymentStatus;

    @Column(name = "new_payment_status", length = 30)
    private String newPaymentStatus;

    @Column(name = "previous_fulfillment_status", length = 30)
    private String previousFulfillmentStatus;

    @Column(name = "new_fulfillment_status", length = 30)
    private String newFulfillmentStatus;

    // Integration tracking
    @Column(name = "external_system", length = 50)
    private String externalSystem; // PAYMENT_GATEWAY, SHIPPING_PROVIDER, etc.

    @Column(name = "external_reference", length = 100)
    private String externalReference; // Transaction ID, tracking number, etc.

    // IP address and user agent for security tracking
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    // Canadian compliance tracking
    @Column(name = "compliance_related", nullable = false)
    @Builder.Default
    private Boolean complianceRelated = false;

    @Column(name = "privacy_impact", nullable = false)
    @Builder.Default
    private Boolean privacyImpact = false;

    @Column(name = "customer_notified", nullable = false)
    @Builder.Default
    private Boolean customerNotified = false;

    @Column(name = "notification_sent_at")
    private LocalDateTime notificationSentAt;

    // Event severity for monitoring
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", length = 20)
    @Builder.Default
    private EventSeverity severity = EventSeverity.INFO;

    // Enums
    public enum EventType {
        // Order lifecycle events
        ORDER_CREATED("Order created"),
        ORDER_UPDATED("Order updated"),
        ORDER_CANCELLED("Order cancelled"),
        ORDER_CONFIRMED("Order confirmed"),
        ORDER_SHIPPED("Order shipped"),
        ORDER_DELIVERED("Order delivered"),
        ORDER_RETURNED("Order returned"),
        ORDER_REFUNDED("Order refunded"),

        // Payment events
        PAYMENT_INITIATED("Payment initiated"),
        PAYMENT_COMPLETED("Payment completed"),
        PAYMENT_FAILED("Payment failed"),
        PAYMENT_REFUNDED("Payment refunded"),
        PAYMENT_PARTIALLY_REFUNDED("Payment partially refunded"),

        // Fulfillment events
        FULFILLMENT_STARTED("Fulfillment started"),
        FULFILLMENT_COMPLETED("Fulfillment completed"),
        FULFILLMENT_CANCELLED("Fulfillment cancelled"),
        INVENTORY_RESERVED("Inventory reserved"),
        INVENTORY_COMMITTED("Inventory committed"),
        INVENTORY_RELEASED("Inventory released"),

        // Shipping events
        SHIPPING_LABEL_CREATED("Shipping label created"),
        PACKAGE_PICKED_UP("Package picked up"),
        PACKAGE_IN_TRANSIT("Package in transit"),
        PACKAGE_OUT_FOR_DELIVERY("Package out for delivery"),
        PACKAGE_DELIVERED("Package delivered"),
        DELIVERY_ATTEMPTED("Delivery attempted"),
        DELIVERY_FAILED("Delivery failed"),

        // Customer communication
        EMAIL_SENT("Email sent"),
        SMS_SENT("SMS sent"),
        NOTIFICATION_SENT("Notification sent"),

        // Return/refund events
        RETURN_REQUESTED("Return requested"),
        RETURN_APPROVED("Return approved"),
        RETURN_DENIED("Return denied"),
        RETURN_RECEIVED("Return received"),
        RETURN_PROCESSED("Return processed"),

        // Compliance events
        AGE_VERIFICATION_COMPLETED("Age verification completed"),
        PRIVACY_CONSENT_GIVEN("Privacy consent given"),
        MARKETING_CONSENT_UPDATED("Marketing consent updated"),

        // Error/exception events
        ERROR_OCCURRED("Error occurred"),
        SYSTEM_ERROR("System error"),
        INTEGRATION_ERROR("Integration error"),

        // Admin actions
        ADMIN_NOTE_ADDED("Admin note added"),
        STATUS_MANUALLY_UPDATED("Status manually updated"),
        FRAUD_FLAG_ADDED("Fraud flag added"),
        FRAUD_FLAG_REMOVED("Fraud flag removed"),

        // Other events
        CUSTOM_EVENT("Custom event");

        private final String description;

        EventType(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    public enum EventSeverity {
        DEBUG("Debug"),
        INFO("Information"),
        WARN("Warning"),
        ERROR("Error"),
        CRITICAL("Critical");

        private final String description;

        EventSeverity(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    // Utility methods
    public boolean isStatusChange() {
        return newOrderStatus != null || newPaymentStatus != null || newFulfillmentStatus != null;
    }

    public boolean isPaymentEvent() {
        return eventType.name().startsWith("PAYMENT_");
    }

    public boolean isShippingEvent() {
        return eventType.name().startsWith("PACKAGE_") || eventType.name().startsWith("SHIPPING_");
    }

    public boolean isReturnEvent() {
        return eventType.name().startsWith("RETURN_");
    }

    public boolean isComplianceEvent() {
        return complianceRelated || eventType.name().contains("VERIFICATION") || eventType.name().contains("CONSENT");
    }

    public boolean isErrorEvent() {
        return severity == EventSeverity.ERROR || severity == EventSeverity.CRITICAL;
    }

    public boolean isCustomerFacing() {
        return customerNotified || isShippingEvent() || isPaymentEvent();
    }

    public String getFormattedTimestamp() {
        return eventTimestamp.toString();
    }

    public String getEventSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append(eventType.getDescription());
        
        if (eventDescription != null && !eventDescription.trim().isEmpty()) {
            summary.append(": ").append(eventDescription);
        }
        
        return summary.toString();
    }

    // Builder helper methods
    public static OrderEvent createOrderStatusChange(Order order, Order.OrderStatus previousStatus, 
                                                   Order.OrderStatus newStatus, String triggeredBy) {
        return OrderEvent.builder()
            .order(order)
            .eventType(EventType.ORDER_UPDATED)
            .eventDescription("Order status changed from " + previousStatus + " to " + newStatus)
            .previousOrderStatus(previousStatus != null ? previousStatus.name() : null)
            .newOrderStatus(newStatus.name())
            .triggeredBy(triggeredBy)
            .build();
    }

    public static OrderEvent createPaymentEvent(Order order, EventType eventType, String description, 
                                              String externalReference, String triggeredBy) {
        return OrderEvent.builder()
            .order(order)
            .eventType(eventType)
            .eventDescription(description)
            .externalReference(externalReference)
            .externalSystem("PAYMENT_GATEWAY")
            .triggeredBy(triggeredBy)
            .build();
    }

    public static OrderEvent createShippingEvent(Order order, EventType eventType, String trackingNumber, 
                                               String carrier, String description) {
        return OrderEvent.builder()
            .order(order)
            .eventType(eventType)
            .eventDescription(description)
            .externalReference(trackingNumber)
            .externalSystem(carrier)
            .triggeredBy("SHIPPING_PROVIDER")
            .triggeredByType("SYSTEM")
            .build();
    }

    public static OrderEvent createReturnEvent(Order order, EventType eventType, String rmaNumber, 
                                             String description, String triggeredBy) {
        return OrderEvent.builder()
            .order(order)
            .eventType(eventType)
            .eventDescription(description)
            .externalReference(rmaNumber)
            .triggeredBy(triggeredBy)
            .build();
    }

    public static OrderEvent createComplianceEvent(Order order, EventType eventType, String description, 
                                                 String triggeredBy) {
        return OrderEvent.builder()
            .order(order)
            .eventType(eventType)
            .eventDescription(description)
            .complianceRelated(true)
            .privacyImpact(true)
            .triggeredBy(triggeredBy)
            .severity(EventSeverity.INFO)
            .build();
    }

    public static OrderEvent createErrorEvent(Order order, String errorDescription, String externalSystem, 
                                            EventSeverity severity) {
        return OrderEvent.builder()
            .order(order)
            .eventType(EventType.ERROR_OCCURRED)
            .eventDescription(errorDescription)
            .externalSystem(externalSystem)
            .severity(severity)
            .triggeredBy("SYSTEM")
            .triggeredByType("SYSTEM")
            .build();
    }

    @PrePersist
    private void prePersist() {
        if (eventTimestamp == null) {
            eventTimestamp = LocalDateTime.now();
        }
        if (triggeredByType == null) {
            triggeredByType = "SYSTEM";
        }
    }
}