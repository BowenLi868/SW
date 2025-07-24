package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Notification Service for Silky Whisper Shop
 * Centralized notification management for emails, SMS, and push notifications
 * Handles order status updates, delivery notifications, and customer communications
 */
@Service
@Transactional
public class NotificationService {

    @Autowired
    private EmailService emailService;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ShippingService shippingService;
    
    // Notification types
    public enum NotificationType {
        ORDER_CONFIRMATION,
        ORDER_SHIPPED,
        ORDER_DELIVERED,
        ORDER_CANCELLED,
        ORDER_REFUNDED,
        PAYMENT_FAILED,
        SHIPPING_DELAYED,
        INVENTORY_LOW,
        CART_ABANDONED,
        REVIEW_REQUEST
    }
    
    public enum NotificationChannel {
        EMAIL,
        SMS,
        PUSH,
        IN_APP
    }

    // P CORE FEATURE: Send order status notification
    @Async
    public CompletableFuture<NotificationResult> sendOrderStatusNotification(
            Long orderId, NotificationType type, Map<String, Object> additionalData) {
        
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            Map<String, Object> templateData = buildOrderTemplateData(order, additionalData);
            String recipientEmail = order.getCustomerEmail();
            
            switch (type) {
                case ORDER_CONFIRMATION -> {
                    emailService.sendOrderConfirmationEmail(recipientEmail, templateData);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Order confirmation sent", type));
                }
                case ORDER_SHIPPED -> {
                    emailService.sendShippingNotificationEmail(recipientEmail, templateData);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Shipping notification sent", type));
                }
                case ORDER_DELIVERED -> {
                    emailService.sendOrderDeliveredEmail(recipientEmail, templateData);
                    // Schedule review request for 3 days later
                    scheduleReviewRequest(orderId, 3);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Delivery notification sent", type));
                }
                case ORDER_CANCELLED -> {
                    emailService.sendOrderCancelledEmail(recipientEmail, templateData);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Cancellation notification sent", type));
                }
                case ORDER_REFUNDED -> {
                    emailService.sendRefundProcessedEmail(recipientEmail, templateData);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Refund notification sent", type));
                }
                default -> {
                    emailService.sendOrderStatusUpdateEmail(recipientEmail, templateData);
                    return CompletableFuture.completedFuture(
                        NotificationResult.success("Status update sent", type));
                }
            }
            
        } catch (Exception e) {
            return CompletableFuture.completedFuture(
                NotificationResult.failure("Failed to send notification: " + e.getMessage(), type));
        }
    }

    // P CORE FEATURE: Check and notify order status updates
    @Async
    public CompletableFuture<List<NotificationResult>> checkAndNotifyOrderUpdates() {
        List<NotificationResult> results = new ArrayList<>();
        
        try {
            // Check for orders needing confirmation emails
            List<Order> ordersNeedingConfirmation = orderRepository.findOrdersNeedingConfirmationEmail();
            for (Order order : ordersNeedingConfirmation) {
                NotificationResult result = sendOrderStatusNotification(
                    order.getId(), NotificationType.ORDER_CONFIRMATION, null
                ).get();
                results.add(result);
            }
            
            // Check for orders needing shipping emails
            List<Order> ordersNeedingShipping = orderRepository.findOrdersNeedingShippingEmail();
            for (Order order : ordersNeedingShipping) {
                NotificationResult result = sendOrderStatusNotification(
                    order.getId(), NotificationType.ORDER_SHIPPED, null
                ).get();
                results.add(result);
            }
            
            // Check for delivered orders (via tracking)
            List<Order> shippedOrders = orderRepository.findShippedOrdersAwaitingDelivery();
            for (Order order : shippedOrders) {
                if (order.getTrackingNumber() != null) {
                    // Check delivery status with shipping service
                    ShippingService.ShippingTrackingResult trackingResult = 
                        shippingService.trackShipment(order.getTrackingNumber(), order.getShippingCarrier());
                    
                    if (trackingResult.isSuccess() && 
                        "DELIVERED".equalsIgnoreCase(trackingResult.getTracking().getStatus())) {
                        
                        // Update order status
                        order.setOrderStatus(Order.OrderStatus.DELIVERED);
                        order.setDeliveredAt(LocalDateTime.now());
                        orderRepository.save(order);
                        
                        // Send delivery notification
                        NotificationResult result = sendOrderStatusNotification(
                            order.getId(), NotificationType.ORDER_DELIVERED, null
                        ).get();
                        results.add(result);
                    }
                }
            }
            
        } catch (Exception e) {
            results.add(NotificationResult.failure("Failed to check order updates: " + e.getMessage(), null));
        }
        
        return CompletableFuture.completedFuture(results);
    }

    // P Schedule review request email
    public void scheduleReviewRequest(Long orderId, int daysDelay) {
        // In a production system, this would use a job scheduler like Quartz
        // For now, we'll simulate the scheduling
        try {
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order != null) {
                Map<String, Object> templateData = buildOrderTemplateData(order, null);
                templateData.put("reviewDeadline", LocalDateTime.now().plusDays(daysDelay + 7));
                
                // This would be implemented with actual job scheduling
                System.out.println("Review request scheduled for order " + order.getOrderNumber() + 
                    " in " + daysDelay + " days");
            }
        } catch (Exception e) {
            System.err.println("Failed to schedule review request: " + e.getMessage());
        }
    }

    // P Send cart abandonment notification
    @Async
    public CompletableFuture<NotificationResult> sendCartAbandonmentNotification(
            String email, String customerName, Map<String, Object> cartDetails) {
        
        try {
            String recoveryUrl = "https://silkywhisper.com/cart/recover?email=" + 
                Base64.getEncoder().encodeToString(email.getBytes());
            
            emailService.sendAbandonedCartEmail(email, customerName, cartDetails, recoveryUrl);
            
            return CompletableFuture.completedFuture(
                NotificationResult.success("Cart abandonment notification sent", NotificationType.CART_ABANDONED));
                
        } catch (Exception e) {
            return CompletableFuture.completedFuture(
                NotificationResult.failure("Failed to send cart abandonment notification: " + e.getMessage(), 
                    NotificationType.CART_ABANDONED));
        }
    }

    // P Send shipping delay notification
    @Async
    public CompletableFuture<NotificationResult> sendShippingDelayNotification(
            Long orderId, String reason, LocalDateTime newEstimatedDelivery) {
        
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            Map<String, Object> templateData = buildOrderTemplateData(order, null);
            templateData.put("delayReason", reason);
            templateData.put("newEstimatedDelivery", newEstimatedDelivery);
            templateData.put("delayNotice", "We apologize for the delay in your shipment.");
            
            emailService.sendOrderStatusUpdateEmail(order.getCustomerEmail(), templateData);
            
            // Update order with new delivery date
            order.setEstimatedDeliveryDate(newEstimatedDelivery);
            orderRepository.save(order);
            
            return CompletableFuture.completedFuture(
                NotificationResult.success("Shipping delay notification sent", NotificationType.SHIPPING_DELAYED));
                
        } catch (Exception e) {
            return CompletableFuture.completedFuture(
                NotificationResult.failure("Failed to send delay notification: " + e.getMessage(), 
                    NotificationType.SHIPPING_DELAYED));
        }
    }

    // P Bulk notification sending
    @Async
    public CompletableFuture<BulkNotificationResult> sendBulkNotifications(
            List<NotificationRequest> requests) {
        
        List<NotificationResult> results = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;
        
        for (NotificationRequest request : requests) {
            try {
                NotificationResult result = sendOrderStatusNotification(
                    request.getOrderId(), 
                    request.getType(), 
                    request.getAdditionalData()
                ).get();
                
                results.add(result);
                if (result.isSuccess()) {
                    successCount++;
                } else {
                    failureCount++;
                }
                
            } catch (Exception e) {
                results.add(NotificationResult.failure("Failed to send notification: " + e.getMessage(), request.getType()));
                failureCount++;
            }
        }
        
        return CompletableFuture.completedFuture(
            new BulkNotificationResult(results, successCount, failureCount));
    }

    // P Get notification preferences for user
    public NotificationPreferences getNotificationPreferences(Long userId) {
        // In a full implementation, this would check user preferences from database
        return NotificationPreferences.builder()
            .userId(userId)
            .emailNotifications(true)
            .smsNotifications(false)
            .pushNotifications(true)
            .orderUpdates(true)
            .promotionalEmails(true)
            .reviewRequests(true)
            .build();
    }

    // P Update notification preferences
    public void updateNotificationPreferences(Long userId, NotificationPreferences preferences) {
        // In a full implementation, this would save to database
        System.out.println("Updated notification preferences for user " + userId);
    }

    // Helper methods
    private Map<String, Object> buildOrderTemplateData(Order order, Map<String, Object> additionalData) {
        Map<String, Object> templateData = new HashMap<>();
        
        templateData.put("order", order);
        templateData.put("orderNumber", order.getOrderNumber());
        templateData.put("customerName", order.getCustomerName());
        templateData.put("customerEmail", order.getCustomerEmail());
        templateData.put("orderTotal", order.getTotalAmount());
        templateData.put("orderDate", order.getCreatedAt());
        templateData.put("orderStatus", order.getOrderStatus().getDisplayName());
        templateData.put("orderItems", order.getOrderItems());
        templateData.put("trackingNumber", order.getTrackingNumber());
        templateData.put("shippingCarrier", order.getShippingCarrier());
        templateData.put("estimatedDelivery", order.getEstimatedDeliveryDate());
        templateData.put("shippingAddress", formatAddress(order));
        
        // Add any additional data
        if (additionalData != null) {
            templateData.putAll(additionalData);
        }
        
        return templateData;
    }

    private String formatAddress(Order order) {
        StringBuilder address = new StringBuilder();
        if (order.getShippingName() != null) {
            address.append(order.getShippingName()).append("\n");
        }
        if (order.getShippingAddress() != null) {
            address.append(order.getShippingAddress()).append("\n");
        }
        if (order.getShippingCity() != null && order.getShippingProvince() != null) {
            address.append(order.getShippingCity()).append(", ")
                   .append(order.getShippingProvince()).append(" ");
        }
        if (order.getShippingPostalCode() != null) {
            address.append(order.getShippingPostalCode());
        }
        return address.toString().trim();
    }

    // Supporting classes
    public static class NotificationResult {
        private boolean success;
        private String message;
        private NotificationType type;
        private LocalDateTime sentAt;
        
        private NotificationResult() {
            this.sentAt = LocalDateTime.now();
        }
        
        public static NotificationResult success(String message, NotificationType type) {
            NotificationResult result = new NotificationResult();
            result.success = true;
            result.message = message;
            result.type = type;
            return result;
        }
        
        public static NotificationResult failure(String message, NotificationType type) {
            NotificationResult result = new NotificationResult();
            result.success = false;
            result.message = message;
            result.type = type;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public NotificationType getType() { return type; }
        public LocalDateTime getSentAt() { return sentAt; }
    }
    
    public static class NotificationRequest {
        private Long orderId;
        private NotificationType type;
        private Map<String, Object> additionalData;
        
        // Getters and setters
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public NotificationType getType() { return type; }
        public void setType(NotificationType type) { this.type = type; }
        public Map<String, Object> getAdditionalData() { return additionalData; }
        public void setAdditionalData(Map<String, Object> additionalData) { this.additionalData = additionalData; }
    }
    
    public static class BulkNotificationResult {
        private List<NotificationResult> results;
        private int successCount;
        private int failureCount;
        private LocalDateTime processedAt;
        
        public BulkNotificationResult(List<NotificationResult> results, int successCount, int failureCount) {
            this.results = results;
            this.successCount = successCount;
            this.failureCount = failureCount;
            this.processedAt = LocalDateTime.now();
        }
        
        // Getters
        public List<NotificationResult> getResults() { return results; }
        public int getSuccessCount() { return successCount; }
        public int getFailureCount() { return failureCount; }
        public int getTotalCount() { return successCount + failureCount; }
        public LocalDateTime getProcessedAt() { return processedAt; }
    }
    
    public static class NotificationPreferences {
        private Long userId;
        private boolean emailNotifications;
        private boolean smsNotifications;
        private boolean pushNotifications;
        private boolean orderUpdates;
        private boolean promotionalEmails;
        private boolean reviewRequests;
        
        private NotificationPreferences() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private NotificationPreferences preferences = new NotificationPreferences();
            
            public Builder userId(Long userId) { preferences.userId = userId; return this; }
            public Builder emailNotifications(boolean emailNotifications) { preferences.emailNotifications = emailNotifications; return this; }
            public Builder smsNotifications(boolean smsNotifications) { preferences.smsNotifications = smsNotifications; return this; }
            public Builder pushNotifications(boolean pushNotifications) { preferences.pushNotifications = pushNotifications; return this; }
            public Builder orderUpdates(boolean orderUpdates) { preferences.orderUpdates = orderUpdates; return this; }
            public Builder promotionalEmails(boolean promotionalEmails) { preferences.promotionalEmails = promotionalEmails; return this; }
            public Builder reviewRequests(boolean reviewRequests) { preferences.reviewRequests = reviewRequests; return this; }
            
            public NotificationPreferences build() { return preferences; }
        }
        
        // Getters
        public Long getUserId() { return userId; }
        public boolean isEmailNotifications() { return emailNotifications; }
        public boolean isSmsNotifications() { return smsNotifications; }
        public boolean isPushNotifications() { return pushNotifications; }
        public boolean isOrderUpdates() { return orderUpdates; }
        public boolean isPromotionalEmails() { return promotionalEmails; }
        public boolean isReviewRequests() { return reviewRequests; }
    }
}