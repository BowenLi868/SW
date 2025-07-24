package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
import com.silkywhisper.services.OrderService;
import com.silkywhisper.services.PaymentService;
import com.silkywhisper.services.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Order REST API Controller for Silky Whisper Shop
 * Handles order management, checkout, and fulfillment with Canadian compliance
 */
@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class OrderController {

    @Autowired
    private OrderService orderService;
    
    @Autowired
    private PaymentService paymentService;
    
    @Autowired
    private UserService userService;

    // ⭐ CORE FEATURE: Create order from cart (checkout)
    @PostMapping("/checkout")
    public ResponseEntity<Map<String, Object>> checkout(
            @Valid @RequestBody CheckoutRequest request,
            Authentication authentication) {
        
        try {
            Long userId = null;
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                userId = user.getId();
            }
            
            OrderService.CheckoutRequest checkoutRequest = new OrderService.CheckoutRequest();
            checkoutRequest.setEmail(request.getEmail());
            checkoutRequest.setShippingAddress(request.getShippingAddress());
            checkoutRequest.setBillingAddress(request.getBillingAddress());
            checkoutRequest.setOrderNotes(request.getOrderNotes());
            checkoutRequest.setAgeVerified(request.getAgeVerified());
            
            Order order = orderService.createOrderFromCart(userId, checkoutRequest);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order created successfully");
            response.put("order", order);
            response.put("orderNumber", order.getOrderNumber());
            response.put("requiresPayment", true);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ CORE FEATURE: Process payment for order
    @PostMapping("/{orderId}/payment")
    public ResponseEntity<Map<String, Object>> processPayment(
            @PathVariable Long orderId,
            @Valid @RequestBody PaymentRequest request) {
        
        try {
            // Create payment request
            PaymentService.PaymentRequest paymentServiceRequest = new PaymentService.PaymentRequest();
            paymentServiceRequest.setAmount(request.getAmount());
            paymentServiceRequest.setCurrency(request.getCurrency());
            paymentServiceRequest.setPaymentMethod(request.getPaymentMethod());
            paymentServiceRequest.setPaymentMethodToken(request.getPaymentMethodToken());
            paymentServiceRequest.setCustomerEmail(request.getCustomerEmail());
            
            // Process payment
            PaymentService.PaymentResult paymentResult = paymentService.processPayment(paymentServiceRequest);
            
            if (paymentResult.isSuccess()) {
                // Update order with payment info
                OrderService.PaymentRequest orderPaymentRequest = new OrderService.PaymentRequest();
                orderPaymentRequest.setPaymentMethod(request.getPaymentMethod());
                orderPaymentRequest.setTransactionId(paymentResult.getTransactionId());
                orderPaymentRequest.setGateway(paymentResult.getGateway());
                
                Order order = orderService.processPayment(orderId, orderPaymentRequest);
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Payment processed successfully");
                response.put("order", order);
                response.put("transactionId", paymentResult.getTransactionId());
                response.put("paymentGateway", paymentResult.getGateway());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", paymentResult.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get order by ID
    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrder(@PathVariable Long orderId, Authentication authentication) {
        try {
            Order order = orderService.findById(orderId);
            
            // Security check - only allow access to own orders (or admin)
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                if (order.getUser() != null && !order.getUser().getId().equals(user.getId())) {
                    return ResponseEntity.forbidden().build();
                }
            } else if (!order.getIsGuestOrder()) {
                return ResponseEntity.forbidden().build();
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("order", order);
            response.put("orderItems", order.getOrderItems());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get order by order number
    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<Map<String, Object>> getOrderByNumber(@PathVariable String orderNumber) {
        try {
            Order order = orderService.findByOrderNumber(orderNumber);
            
            Map<String, Object> response = new HashMap<>();
            response.put("order", order);
            response.put("orderItems", order.getOrderItems());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Get user's orders
    @GetMapping("/my-orders")
    public ResponseEntity<Map<String, Object>> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        
        try {
            if (authentication == null) {
                return ResponseEntity.unauthorized().build();
            }
            
            User user = userService.findByEmail(authentication.getName());
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            
            Page<Order> orders = orderService.findOrdersByUser(user, pageable);
            
            Map<String, Object> response = new HashMap<>();
            response.put("orders", orders.getContent());
            response.put("currentPage", orders.getNumber());
            response.put("totalItems", orders.getTotalElements());
            response.put("totalPages", orders.getTotalPages());
            response.put("hasNext", orders.hasNext());
            response.put("hasPrevious", orders.hasPrevious());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get guest orders by email
    @GetMapping("/guest")
    public ResponseEntity<List<Order>> getGuestOrders(@RequestParam String email) {
        try {
            List<Order> orders = orderService.findGuestOrdersByEmail(email);
            return ResponseEntity.ok(orders);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ⭐ Cancel order
    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody CancelOrderRequest request,
            Authentication authentication) {
        
        try {
            // Security check
            Order existingOrder = orderService.findById(orderId);
            if (authentication != null) {
                User user = userService.findByEmail(authentication.getName());
                if (existingOrder.getUser() != null && !existingOrder.getUser().getId().equals(user.getId())) {
                    return ResponseEntity.forbidden().build();
                }
            }
            
            Order order = orderService.cancelOrder(orderId, request.getReason());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order cancelled successfully");
            response.put("order", order);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Admin: Fulfill order
    @PostMapping("/{orderId}/fulfill")
    public ResponseEntity<Map<String, Object>> fulfillOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody FulfillOrderRequest request) {
        
        try {
            OrderService.FulfillmentRequest fulfillmentRequest = new OrderService.FulfillmentRequest();
            fulfillmentRequest.setTrackingNumber(request.getTrackingNumber());
            fulfillmentRequest.setCarrier(request.getCarrier());
            fulfillmentRequest.setItems(request.getItems());
            
            Order order = orderService.fulfillOrder(orderId, fulfillmentRequest);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order fulfilled successfully");
            response.put("order", order);
            response.put("trackingNumber", order.getTrackingNumber());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Process refund
    @PostMapping("/{orderId}/refund")
    public ResponseEntity<Map<String, Object>> processRefund(
            @PathVariable Long orderId,
            @Valid @RequestBody RefundRequest request) {
        
        try {
            Order order = orderService.findById(orderId);
            Order refundedOrder = orderService.processRefund(order, request.getRefundAmount(), request.getReason());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Refund processed successfully");
            response.put("order", refundedOrder);
            response.put("refundAmount", request.getRefundAmount());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Admin: Search and filter orders
    @GetMapping("/admin/search")
    public ResponseEntity<Map<String, Object>> searchOrders(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String fulfillmentStatus,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            
            Page<Order> orders;
            
            if (q != null && !q.trim().isEmpty()) {
                orders = orderService.searchOrders(q, pageable);
            } else {
                Order.OrderStatus orderStatusEnum = orderStatus != null ? Order.OrderStatus.valueOf(orderStatus) : null;
                Order.PaymentStatus paymentStatusEnum = paymentStatus != null ? Order.PaymentStatus.valueOf(paymentStatus) : null;
                Order.FulfillmentStatus fulfillmentStatusEnum = fulfillmentStatus != null ? Order.FulfillmentStatus.valueOf(fulfillmentStatus) : null;
                
                orders = orderService.findOrdersWithFilters(
                    orderStatusEnum, paymentStatusEnum, fulfillmentStatusEnum,
                    province, minAmount, maxAmount, startDate, endDate, pageable
                );
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("orders", orders.getContent());
            response.put("currentPage", orders.getNumber());
            response.put("totalItems", orders.getTotalElements());
            response.put("totalPages", orders.getTotalPages());
            response.put("hasNext", orders.hasNext());
            response.put("hasPrevious", orders.hasPrevious());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get order analytics
    @GetMapping("/admin/analytics")
    public ResponseEntity<Map<String, Object>> getOrderAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        try {
            if (startDate == null) {
                startDate = LocalDateTime.now().minusDays(30); // Default to last 30 days
            }
            if (endDate == null) {
                endDate = LocalDateTime.now();
            }
            
            Map<String, Object> analytics = orderService.getOrderAnalytics(startDate, endDate);
            return ResponseEntity.ok(analytics);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get Canadian tax report
    @GetMapping("/admin/tax-report")
    public ResponseEntity<Map<String, Object>> getTaxReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        try {
            Map<String, Object> taxReport = orderService.getCanadianTaxReport(startDate, endDate);
            return ResponseEntity.ok(taxReport);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Request DTOs
    @Data
    public static class CheckoutRequest {
        private String email;
        private com.silkywhisper.models.Address shippingAddress;
        private com.silkywhisper.models.Address billingAddress;
        private String orderNotes;
        private Boolean ageVerified;
    }

    @Data
    public static class PaymentRequest {
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;
        
        @NotBlank(message = "Currency is required")
        private String currency = "CAD";
        
        @NotBlank(message = "Payment method is required")
        private String paymentMethod;
        
        @NotBlank(message = "Payment method token is required")
        private String paymentMethodToken;
        
        private String customerEmail;
    }

    @Data
    public static class CancelOrderRequest {
        @NotBlank(message = "Cancellation reason is required")
        private String reason;
    }

    @Data
    public static class FulfillOrderRequest {
        private String trackingNumber;
        private String carrier;
        private List<OrderService.FulfillmentRequest.ItemFulfillment> items;
    }

    @Data
    public static class RefundRequest {
        @NotNull(message = "Refund amount is required")
        @DecimalMin(value = "0.01", message = "Refund amount must be greater than 0")
        private BigDecimal refundAmount;
        
        @NotBlank(message = "Refund reason is required")
        private String reason;
    }
}