package com.silkywhisper.controllers.admin;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.OrderItem;
import com.silkywhisper.models.OrderEvent;
import com.silkywhisper.services.OrderService;
import com.silkywhisper.services.RefundService;
import com.silkywhisper.services.EmailTemplateService;
import com.silkywhisper.core.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin Order Management Controller for Silky Whisper Shop
 * Comprehensive order administration with Canadian compliance and audit trails
 */
@RestController
@RequestMapping("/api/admin/orders")
@CrossOrigin(origins = {"http://localhost:3000", "https://admin.silkywhisper.ca"})
@PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
public class AdminOrderController {

    @Autowired
    private OrderService orderService;
    
    @Autowired
    private RefundService refundService;
    
    @Autowired
    private EmailTemplateService emailTemplateService;

    // ⭐ ORDER LISTING AND SEARCH

    /**
     * Get all orders with advanced filtering and search
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Order.OrderStatus orderStatus,
            @RequestParam(required = false) Order.PaymentStatus paymentStatus,
            @RequestParam(required = false) Order.FulfillmentStatus fulfillmentStatus,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(required = false) Boolean requiresAgeVerification,
            @RequestParam(required = false) Boolean isGuestOrder) {
        
        try {
            Sort sort = Sort.by(sortDir.equalsIgnoreCase("desc") ? 
                Sort.Direction.DESC : Sort.Direction.ASC, sortBy);
            Pageable pageable = PageRequest.of(page, size, sort);
            
            Page<Order> orders;
            
            if (search != null && !search.trim().isEmpty()) {
                orders = orderService.searchOrders(search, pageable);
            } else {
                orders = orderService.findOrdersWithFilters(
                    orderStatus, paymentStatus, fulfillmentStatus, province,
                    minAmount, maxAmount, startDate, endDate, pageable
                );
            }
            
            // Build response with additional metadata
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("orders", orders.getContent());
            response.put("totalElements", orders.getTotalElements());
            response.put("totalPages", orders.getTotalPages());
            response.put("currentPage", page);
            response.put("pageSize", size);
            response.put("hasNext", orders.hasNext());
            response.put("hasPrevious", orders.hasPrevious());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to retrieve orders: " + e.getMessage()));
        }
    }

    /**
     * Get order details with full information
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderDetails(@PathVariable Long orderId) {
        try {
            Order order = orderService.findById(orderId);
            List<OrderEvent> orderEvents = orderService.getOrderEventHistory(orderId);
            
            // Calculate additional metrics
            Map<String, Object> orderMetrics = calculateOrderMetrics(order);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "order", order,
                "orderItems", order.getOrderItems(),
                "orderEvents", orderEvents,
                "metrics", orderMetrics,
                "canRefund", order.canBeRefunded(),
                "canCancel", order.canBeCancelled(),
                "canFulfill", order.getOrderStatus().canBeShipped()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get order details: " + e.getMessage()));
        }
    }

    // ⭐ ORDER STATUS MANAGEMENT

    /**
     * Update order status with admin notes
     */
    @PutMapping("/{orderId}/status")
    public ResponseEntity<Map<String, Object>> updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            Order order = orderService.findById(orderId);
            
            Order.OrderStatus previousStatus = order.getOrderStatus();
            order.setOrderStatus(request.getNewStatus());
            
            String eventDescription = String.format("Order status updated from %s to %s by admin%s", 
                previousStatus, request.getNewStatus(),
                request.getAdminNotes() != null ? ": " + request.getAdminNotes() : "");
            
            Order savedOrder = orderService.saveWithStatusTracking(order, 
                userPrincipal.getUsername(), eventDescription);
            
            // Send customer notification if requested
            if (request.getNotifyCustomer()) {
                sendStatusUpdateNotification(savedOrder, previousStatus, request.getNewStatus());
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Order status updated successfully",
                "order", savedOrder,
                "previousStatus", previousStatus,
                "newStatus", request.getNewStatus()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to update order status: " + e.getMessage()));
        }
    }

    /**
     * Cancel order with reason
     */
    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody CancelOrderRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            Order cancelledOrder = orderService.cancelOrder(orderId, request.getCancellationReason());
            
            // Create admin event
            orderService.createOrderEvent(cancelledOrder, OrderEvent.EventType.ORDER_CANCELLED,
                "Order cancelled by admin: " + request.getCancellationReason(),
                userPrincipal.getUsername(), true);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Order cancelled successfully",
                "order", cancelledOrder,
                "refundAmount", cancelledOrder.getRefundAmount()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to cancel order: " + e.getMessage()));
        }
    }

    // ⭐ FULFILLMENT MANAGEMENT

    /**
     * Mark order as fulfilled with shipping information
     */
    @PostMapping("/{orderId}/fulfill")
    public ResponseEntity<Map<String, Object>> fulfillOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody FulfillOrderRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            // Create fulfillment request
            OrderService.FulfillmentRequest fulfillmentRequest = new OrderService.FulfillmentRequest();
            fulfillmentRequest.setTrackingNumber(request.getTrackingNumber());
            fulfillmentRequest.setCarrier(request.getCarrier());
            fulfillmentRequest.setItems(request.getItems().stream()
                .map(item -> {
                    OrderService.FulfillmentRequest.ItemFulfillment itemFulfillment = 
                        new OrderService.FulfillmentRequest.ItemFulfillment();
                    itemFulfillment.setOrderItemId(item.getOrderItemId());
                    itemFulfillment.setQuantityToFulfill(item.getQuantityToFulfill());
                    return itemFulfillment;
                })
                .toList());
            
            Order fulfilledOrder = orderService.fulfillOrder(orderId, fulfillmentRequest);
            
            // Create admin event
            orderService.createOrderEvent(fulfilledOrder, OrderEvent.EventType.ORDER_SHIPPED,
                String.format("Order fulfilled by admin via %s (Tracking: %s)", 
                    request.getCarrier(), request.getTrackingNumber()),
                userPrincipal.getUsername(), true);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Order fulfilled successfully",
                "order", fulfilledOrder,
                "trackingNumber", request.getTrackingNumber(),
                "carrier", request.getCarrier()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to fulfill order: " + e.getMessage()));
        }
    }

    // ⭐ REFUND MANAGEMENT

    /**
     * Process refund with admin override
     */
    @PostMapping("/{orderId}/refund")
    public ResponseEntity<Map<String, Object>> processRefund(
            @PathVariable Long orderId,
            @Valid @RequestBody ProcessRefundRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            RefundService.RefundResult refundResult;
            
            if (request.getRefundItems() != null && !request.getRefundItems().isEmpty()) {
                // Partial refund
                List<RefundService.RefundItemRequest> itemRefunds = request.getRefundItems().stream()
                    .map(item -> {
                        RefundService.RefundItemRequest itemRequest = new RefundService.RefundItemRequest();
                        itemRequest.setOrderItemId(item.getOrderItemId());
                        itemRequest.setQuantity(item.getQuantity());
                        itemRequest.setReason(request.getReason());
                        return itemRequest;
                    })
                    .toList();
                
                refundResult = refundService.processPartialRefund(orderId, itemRefunds, request.getReason());
            } else {
                // Full refund
                refundResult = refundService.processFullRefund(orderId, request.getReason(), 
                    request.getIncludeShipping());
            }
            
            if (refundResult.isSuccess()) {
                Order order = orderService.findById(orderId);
                
                // Create admin event
                orderService.createOrderEvent(order, OrderEvent.EventType.PAYMENT_REFUNDED,
                    String.format("Refund processed by admin: $%.2f - %s", 
                        refundResult.getRefundAmount(), request.getReason()),
                    userPrincipal.getUsername(), true);
                
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", refundResult.getMessage(),
                    "refundAmount", refundResult.getRefundAmount(),
                    "transactionId", refundResult.getTransactionId()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", refundResult.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to process refund: " + e.getMessage()));
        }
    }

    // ⭐ ANALYTICS AND REPORTING

    /**
     * Get order analytics dashboard
     */
    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getOrderAnalytics(
            @RequestParam(defaultValue = "30") int days) {
        
        try {
            LocalDateTime startDate = LocalDateTime.now().minusDays(days);
            LocalDateTime endDate = LocalDateTime.now();
            
            Map<String, Object> analytics = orderService.getOrderAnalytics(startDate, endDate);
            Map<String, Object> taxReport = orderService.getCanadianTaxReport(startDate, endDate);
            
            // Add additional metrics
            analytics.put("taxReport", taxReport);
            analytics.put("periodDays", days);
            analytics.put("reportGenerated", LocalDateTime.now());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "analytics", analytics
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get analytics: " + e.getMessage()));
        }
    }

    /**
     * Export orders to CSV
     */
    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> exportOrders(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(required = false) Order.OrderStatus status,
            @RequestParam(defaultValue = "csv") String format) {
        
        try {
            // In a full implementation, this would generate and return a CSV file
            // For now, return export information
            
            Map<String, Object> exportInfo = Map.of(
                "success", true,
                "message", "Export functionality would be implemented here",
                "format", format,
                "filters", Map.of(
                    "startDate", startDate,
                    "endDate", endDate,
                    "status", status
                ),
                "exportUrl", "/api/admin/orders/download/export_" + System.currentTimeMillis() + "." + format
            );
            
            return ResponseEntity.ok(exportInfo);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to export orders: " + e.getMessage()));
        }
    }

    // ⭐ BULK OPERATIONS

    /**
     * Bulk update order status
     */
    @PostMapping("/bulk/status")
    public ResponseEntity<Map<String, Object>> bulkUpdateStatus(
            @Valid @RequestBody BulkStatusUpdateRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            int updatedCount = 0;
            int failedCount = 0;
            
            for (Long orderId : request.getOrderIds()) {
                try {
                    Order order = orderService.findById(orderId);
                    order.setOrderStatus(request.getNewStatus());
                    
                    orderService.saveWithStatusTracking(order, userPrincipal.getUsername(),
                        "Bulk status update to " + request.getNewStatus());
                    
                    updatedCount++;
                } catch (Exception e) {
                    failedCount++;
                }
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", String.format("Updated %d orders, %d failed", updatedCount, failedCount),
                "updatedCount", updatedCount,
                "failedCount", failedCount
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to bulk update: " + e.getMessage()));
        }
    }

    // Helper Methods

    private Map<String, Object> calculateOrderMetrics(Order order) {
        Map<String, Object> metrics = new HashMap<>();
        
        // Calculate days since order
        long daysSinceOrder = java.time.temporal.ChronoUnit.DAYS.between(
            order.getCreatedAt().toLocalDate(), LocalDateTime.now().toLocalDate());
        
        // Calculate fulfillment metrics
        boolean isOverdue = false;
        if (order.getEstimatedDeliveryDate() != null) {
            isOverdue = LocalDateTime.now().isAfter(order.getEstimatedDeliveryDate()) &&
                       order.getOrderStatus() != Order.OrderStatus.DELIVERED;
        }
        
        // Risk assessment
        String riskLevel = order.getRiskLevel() != null ? order.getRiskLevel().name() : "LOW";
        
        metrics.put("daysSinceOrder", daysSinceOrder);
        metrics.put("isOverdue", isOverdue);
        metrics.put("riskLevel", riskLevel);
        metrics.put("itemCount", order.getOrderItems().size());
        metrics.put("requiresAgeVerification", order.getRequiresAgeVerification());
        metrics.put("isGuestOrder", order.getIsGuestOrder());
        metrics.put("hasRefunds", order.getRefundAmount() != null && order.getRefundAmount().compareTo(BigDecimal.ZERO) > 0);
        
        return metrics;
    }

    private void sendStatusUpdateNotification(Order order, Order.OrderStatus previousStatus, 
                                            Order.OrderStatus newStatus) {
        try {
            Map<String, Object> templateData = Map.of(
                "order", order,
                "orderNumber", order.getOrderNumber(),
                "customerName", order.getCustomerName(),
                "previousStatus", previousStatus.name(),
                "newStatus", newStatus.name(),
                "updateDate", LocalDateTime.now()
            );
            
            emailTemplateService.sendReturnStatusUpdateEmail(order.getCustomerEmail(), templateData);
        } catch (Exception e) {
            System.err.println("Failed to send status update notification: " + e.getMessage());
        }
    }

    // Request DTOs

    @Data
    public static class UpdateOrderStatusRequest {
        @NotNull(message = "Order status is required")
        private Order.OrderStatus newStatus;
        
        private String adminNotes;
        private Boolean notifyCustomer = false;
    }

    @Data
    public static class CancelOrderRequest {
        @NotBlank(message = "Cancellation reason is required")
        private String cancellationReason;
    }

    @Data
    public static class FulfillOrderRequest {
        private String trackingNumber;
        private String carrier;
        
        @NotNull(message = "Items to fulfill are required")
        private List<FulfillmentItem> items;
        
        @Data
        public static class FulfillmentItem {
            @NotNull(message = "Order item ID is required")
            private Long orderItemId;
            
            @NotNull(message = "Quantity to fulfill is required")
            private Integer quantityToFulfill;
        }
    }

    @Data
    public static class ProcessRefundRequest {
        @NotBlank(message = "Refund reason is required")
        private String reason;
        
        private Boolean includeShipping = false;
        private List<RefundItem> refundItems; // If null, full refund
        
        @Data
        public static class RefundItem {
            @NotNull(message = "Order item ID is required")
            private Long orderItemId;
            
            @NotNull(message = "Quantity is required")
            private Integer quantity;
        }
    }

    @Data
    public static class BulkStatusUpdateRequest {
        @NotNull(message = "Order IDs are required")
        private List<Long> orderIds;
        
        @NotNull(message = "New status is required")
        private Order.OrderStatus newStatus;
    }
}