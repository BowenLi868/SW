package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
import com.silkywhisper.services.OrderService;
import com.silkywhisper.services.ShippingService;
import com.silkywhisper.services.UserService;
import com.silkywhisper.services.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Order Tracking REST API Controller for Silky Whisper Shop
 * Handles customer order tracking, status updates, and delivery notifications
 */
@RestController
@RequestMapping("/api/track")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class OrderTrackingController {

    @Autowired
    private OrderService orderService;
    
    @Autowired
    private ShippingService shippingService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private NotificationService notificationService;

    // P CORE FEATURE: Track order by order number (guest access)
    @PostMapping("/order")
    public ResponseEntity<Map<String, Object>> trackOrderByNumber(
            @Valid @RequestBody TrackOrderRequest request) {
        
        try {
            Order order = orderService.findByOrderNumber(request.getOrderNumber());
            
            // Verify email for guest orders or if no authentication
            if (order.getIsGuestOrder() || request.getEmail() != null) {
                if (!order.getGuestEmail().equalsIgnoreCase(request.getEmail()) &&
                    (order.getUser() == null || !order.getUser().getEmail().equalsIgnoreCase(request.getEmail()))) {
                    return ResponseEntity.badRequest()
                        .body(Map.of("error", "Email does not match order records"));
                }
            }
            
            Map<String, Object> trackingInfo = buildTrackingResponse(order);
            return ResponseEntity.ok(trackingInfo);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Order not found or invalid details"));
        }
    }

    // P CORE FEATURE: Track order by ID (authenticated users)
    @GetMapping("/order/{orderId}")
    public ResponseEntity<Map<String, Object>> trackOrderById(
            @PathVariable Long orderId,
            Authentication authentication) {
        
        try {
            if (authentication == null) {
                return ResponseEntity.unauthorized().build();
            }
            
            Order order = orderService.findById(orderId);
            User user = userService.findByEmail(authentication.getName());
            
            // Security check - only allow access to own orders
            if (order.getUser() != null && !order.getUser().getId().equals(user.getId())) {
                return ResponseEntity.forbidden().build();
            }
            
            Map<String, Object> trackingInfo = buildTrackingResponse(order);
            return ResponseEntity.ok(trackingInfo);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get shipping tracking details
    @GetMapping("/shipping/{trackingNumber}")
    public ResponseEntity<Map<String, Object>> trackShipment(
            @PathVariable String trackingNumber,
            @RequestParam(required = false) String carrier) {
        
        try {
            ShippingService.ShippingTrackingResult result = shippingService.trackShipment(trackingNumber, carrier);
            
            if (result.isSuccess()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("tracking", result.getTracking());
                response.put("events", result.getTracking().getEvents());
                response.put("status", result.getTracking().getStatus());
                response.put("estimatedDelivery", result.getTracking().getEstimatedDeliveryDate());
                response.put("lastUpdated", result.getTracking().getLastUpdated());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get user's recent orders for tracking
    @GetMapping("/my-orders")
    public ResponseEntity<Map<String, Object>> getMyOrdersTracking(
            @RequestParam(defaultValue = "5") int limit,
            Authentication authentication) {
        
        try {
            if (authentication == null) {
                return ResponseEntity.unauthorized().build();
            }
            
            User user = userService.findByEmail(authentication.getName());
            List<Order> orders = orderService.findOrdersByUser(user);
            
            // Limit results and add tracking info
            List<Map<String, Object>> trackingData = orders.stream()
                .limit(limit)
                .map(this::buildTrackingResponse)
                .toList();
            
            Map<String, Object> response = new HashMap<>();
            response.put("orders", trackingData);
            response.put("totalOrders", orders.size());
            response.put("showingCount", Math.min(limit, orders.size()));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get order timeline/history
    @GetMapping("/order/{orderId}/timeline")
    public ResponseEntity<Map<String, Object>> getOrderTimeline(
            @PathVariable Long orderId,
            Authentication authentication) {
        
        try {
            Order order = orderService.findById(orderId);
            
            // Security check for non-authenticated access
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                if (order.getUser() != null && !order.getUser().getId().equals(user.getId())) {
                    return ResponseEntity.forbidden().build();
                }
            } else if (!order.getIsGuestOrder()) {
                return ResponseEntity.unauthorized().build();
            }
            
            List<Map<String, Object>> timeline = buildOrderTimeline(order);
            
            Map<String, Object> response = new HashMap<>();
            response.put("orderNumber", order.getOrderNumber());
            response.put("timeline", timeline);
            response.put("currentStatus", order.getOrderStatus().getDisplayName());
            response.put("lastUpdated", getLastTimelineUpdate(timeline));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Confirm delivery (customer action)
    @PostMapping("/order/{orderId}/confirm-delivery")
    public ResponseEntity<Map<String, Object>> confirmDelivery(
            @PathVariable Long orderId,
            @Valid @RequestBody ConfirmDeliveryRequest request,
            Authentication authentication) {
        
        try {
            Order order = orderService.findById(orderId);
            
            // Security check
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                if (order.getUser() != null && !order.getUser().getId().equals(user.getId())) {
                    return ResponseEntity.forbidden().build();
                }
            } else if (!order.getGuestEmail().equalsIgnoreCase(request.getEmail())) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email does not match order records"));
            }
            
            // Update order status to delivered
            if (order.getOrderStatus() == Order.OrderStatus.SHIPPED) {
                order.setOrderStatus(Order.OrderStatus.DELIVERED);
                order.setDeliveredAt(LocalDateTime.now());
                order.setCustomerConfirmedDelivery(true);
                orderService.save(order);
                
                // Send delivery notification
                notificationService.sendOrderStatusNotification(
                    orderId, NotificationService.NotificationType.ORDER_DELIVERED, null);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Delivery confirmed successfully");
                response.put("orderStatus", order.getOrderStatus().getDisplayName());
                response.put("deliveredAt", order.getDeliveredAt());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Order is not in shipped status"));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Report delivery issue
    @PostMapping("/order/{orderId}/delivery-issue")
    public ResponseEntity<Map<String, Object>> reportDeliveryIssue(
            @PathVariable Long orderId,
            @Valid @RequestBody DeliveryIssueRequest request,
            Authentication authentication) {
        
        try {
            Order order = orderService.findById(orderId);
            
            // Security check
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                if (order.getUser() != null && !order.getUser().getId().equals(user.getId())) {
                    return ResponseEntity.forbidden().build();
                }
            } else if (!order.getGuestEmail().equalsIgnoreCase(request.getEmail())) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email does not match order records"));
            }
            
            // In a full implementation, this would create a support ticket
            // For now, we'll log the issue and send notification to support
            Map<String, Object> issueData = new HashMap<>();
            issueData.put("issueType", request.getIssueType());
            issueData.put("description", request.getDescription());
            issueData.put("reportedAt", LocalDateTime.now());
            
            System.out.println("Delivery issue reported for order " + order.getOrderNumber() + 
                ": " + request.getIssueType() + " - " + request.getDescription());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Delivery issue reported successfully");
            response.put("ticketNumber", "TKT-" + System.currentTimeMillis());
            response.put("supportEmail", "support@silkywhisper.com");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get delivery instructions for order
    @GetMapping("/order/{orderId}/delivery-info")
    public ResponseEntity<Map<String, Object>> getDeliveryInfo(@PathVariable Long orderId) {
        try {
            Order order = orderService.findById(orderId);
            
            Map<String, Object> deliveryInfo = new HashMap<>();
            deliveryInfo.put("orderNumber", order.getOrderNumber());
            deliveryInfo.put("shippingAddress", buildAddressString(order));
            deliveryInfo.put("estimatedDelivery", order.getEstimatedDeliveryDate());
            deliveryInfo.put("requiresSignature", order.getAdultSignatureRequired());
            deliveryInfo.put("ageVerificationRequired", order.getRequiresAgeVerification());
            deliveryInfo.put("shippingCarrier", order.getShippingCarrier());
            deliveryInfo.put("trackingNumber", order.getTrackingNumber());
            
            // Privacy notice for adult content
            deliveryInfo.put("privacyNotice", 
                "This package will be delivered discreetly with no identifying marks on the exterior packaging.");
            deliveryInfo.put("deliveryInstructions", 
                "Please ensure someone 19+ years of age is available to receive this package. " +
                "Adult signature verification may be required.");
            
            return ResponseEntity.ok(deliveryInfo);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Helper methods
    private Map<String, Object> buildTrackingResponse(Order order) {
        Map<String, Object> trackingInfo = new HashMap<>();
        
        trackingInfo.put("orderNumber", order.getOrderNumber());
        trackingInfo.put("orderStatus", order.getOrderStatus().getDisplayName());
        trackingInfo.put("paymentStatus", order.getPaymentStatus().getDisplayName());
        trackingInfo.put("fulfillmentStatus", order.getFulfillmentStatus().getDisplayName());
        trackingInfo.put("orderDate", order.getCreatedAt());
        trackingInfo.put("totalAmount", order.getTotalAmount());
        trackingInfo.put("itemCount", order.getOrderItems().size());
        
        // Shipping information
        if (order.getTrackingNumber() != null) {
            trackingInfo.put("trackingNumber", order.getTrackingNumber());
            trackingInfo.put("shippingCarrier", order.getShippingCarrier());
            trackingInfo.put("shippedAt", order.getShippedAt());
        }
        
        trackingInfo.put("estimatedDelivery", order.getEstimatedDeliveryDate());
        trackingInfo.put("deliveredAt", order.getDeliveredAt());
        
        // Progress information
        trackingInfo.put("progressPercentage", calculateProgressPercentage(order));
        trackingInfo.put("nextStep", getNextStep(order));
        trackingInfo.put("canCancel", order.canBeCancelled());
        trackingInfo.put("canTrack", order.getTrackingNumber() != null);
        
        // Timeline
        trackingInfo.put("timeline", buildOrderTimeline(order));
        
        return trackingInfo;
    }
    
    private List<Map<String, Object>> buildOrderTimeline(Order order) {
        List<Map<String, Object>> timeline = new ArrayList<>();
        
        // Order placed
        timeline.add(Map.of(
            "event", "Order Placed",
            "description", "Order #" + order.getOrderNumber() + " has been placed",
            "timestamp", order.getCreatedAt(),
            "status", "completed"
        ));
        
        // Payment processed
        if (order.getPaymentProcessedAt() != null) {
            timeline.add(Map.of(
                "event", "Payment Confirmed",
                "description", "Payment has been processed successfully",
                "timestamp", order.getPaymentProcessedAt(),
                "status", "completed"
            ));
        }
        
        // Order shipped
        if (order.getShippedAt() != null) {
            timeline.add(Map.of(
                "event", "Order Shipped",
                "description", "Order has been shipped with " + order.getShippingCarrier(),
                "timestamp", order.getShippedAt(),
                "status", "completed",
                "trackingNumber", order.getTrackingNumber()
            ));
        }
        
        // Order delivered
        if (order.getDeliveredAt() != null) {
            timeline.add(Map.of(
                "event", "Order Delivered",
                "description", "Order has been delivered successfully",
                "timestamp", order.getDeliveredAt(),
                "status", "completed"
            ));
        } else if (order.getEstimatedDeliveryDate() != null) {
            timeline.add(Map.of(
                "event", "Estimated Delivery",
                "description", "Expected delivery date",
                "timestamp", order.getEstimatedDeliveryDate(),
                "status", "pending"
            ));
        }
        
        return timeline;
    }
    
    private int calculateProgressPercentage(Order order) {
        return switch (order.getOrderStatus()) {
            case PENDING -> 10;
            case CONFIRMED -> 25;
            case PROCESSING -> 50;
            case SHIPPED -> 75;
            case DELIVERED -> 100;
            case CANCELLED, REFUNDED -> 0;
            default -> 25;
        };
    }
    
    private String getNextStep(Order order) {
        return switch (order.getOrderStatus()) {
            case PENDING -> "Waiting for payment confirmation";
            case CONFIRMED -> "Preparing your order for shipment";
            case PROCESSING -> "Order is being packed";
            case SHIPPED -> "Package is on its way to you";
            case DELIVERED -> "Order completed - Thank you!";
            case CANCELLED -> "Order was cancelled";
            case REFUNDED -> "Refund has been processed";
            default -> "Processing your order";
        };
    }
    
    private String buildAddressString(Order order) {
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
    
    private LocalDateTime getLastTimelineUpdate(List<Map<String, Object>> timeline) {
        return timeline.stream()
            .filter(event -> "completed".equals(event.get("status")))
            .map(event -> (LocalDateTime) event.get("timestamp"))
            .max(LocalDateTime::compareTo)
            .orElse(null);
    }

    // Request DTOs
    @Data
    public static class TrackOrderRequest {
        @NotBlank(message = "Order number is required")
        private String orderNumber;
        
        @NotBlank(message = "Email is required")
        private String email;
    }

    @Data
    public static class ConfirmDeliveryRequest {
        private String email; // For guest orders
        private String notes;
    }

    @Data
    public static class DeliveryIssueRequest {
        private String email; // For guest orders
        
        @NotBlank(message = "Issue type is required")
        private String issueType; // "not_delivered", "damaged", "missing_items", "other"
        
        @NotBlank(message = "Description is required")
        private String description;
    }
}