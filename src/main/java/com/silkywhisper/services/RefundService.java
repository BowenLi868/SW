package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Refund Service for Silky Whisper Shop
 * Comprehensive refund and return management with Canadian consumer protection compliance
 * Handles adult product return restrictions and hygiene requirements
 */
@Service
@Transactional
public class RefundService {

    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private OrderItemRepository orderItemRepository;
    
    @Autowired
    private PaymentService paymentService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private InventoryService inventoryService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private ReturnPolicyService returnPolicyService;

    // Canadian return policy constants
    private static final int STANDARD_RETURN_DAYS = 14;
    private static final int ADULT_PRODUCT_RETURN_DAYS = 7; // Stricter for hygiene reasons
    private static final BigDecimal RESTOCKING_FEE_PERCENTAGE = new BigDecimal("15.00"); // 15%
    private static final BigDecimal MIN_RESTOCKING_FEE = new BigDecimal("5.00");
    
    // Return reasons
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
        APPROVED("Return approved"),
        DENIED("Return denied"),
        SHIPPING_LABEL_SENT("Shipping label sent"),
        IN_TRANSIT("Package in transit"),
        RECEIVED("Package received"),
        INSPECTED("Quality inspection completed"),
        REFUND_PROCESSED("Refund processed"),
        COMPLETED("Return completed"),
        CANCELLED("Return cancelled");
        
        private final String description;
        
        ReturnStatus(String description) {
            this.description = description;
        }
        
        public String getDescription() { return description; }
    }

    // P CORE FEATURE: Check return eligibility
    public ReturnEligibilityResult checkReturnEligibility(Long orderId, Long orderItemId) {
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            OrderItem orderItem = null;
            if (orderItemId != null) {
                orderItem = orderItemRepository.findById(orderItemId)
                    .orElseThrow(() -> new RuntimeException("Order item not found"));
                
                if (!orderItem.getOrder().getId().equals(orderId)) {
                    throw new RuntimeException("Order item does not belong to this order");
                }
            }
            
            List<String> eligibilityIssues = new ArrayList<>();
            
            // Check order status
            if (order.getOrderStatus() != Order.OrderStatus.DELIVERED) {
                eligibilityIssues.add("Order must be delivered before return can be processed");
            }
            
            // Check time limits
            if (order.getDeliveredAt() == null) {
                eligibilityIssues.add("Delivery date not confirmed");
            } else {
                long daysEllapsed = ChronoUnit.DAYS.between(order.getDeliveredAt().toLocalDate(), LocalDateTime.now().toLocalDate());
                int returnDaysLimit = order.getRequiresAgeVerification() ? ADULT_PRODUCT_RETURN_DAYS : STANDARD_RETURN_DAYS;
                
                if (daysEllapsed > returnDaysLimit) {
                    eligibilityIssues.add(String.format("Return period expired (%d days limit)", returnDaysLimit));
                }
            }
            
            // Check if already refunded
            if (order.getPaymentStatus() == Order.PaymentStatus.REFUNDED) {
                eligibilityIssues.add("Order has already been fully refunded");
            }
            
            // Check specific item eligibility
            if (orderItem != null) {
                if (orderItem.getReturnedQuantity() >= orderItem.getQuantity()) {
                    eligibilityIssues.add("Item has already been fully returned");
                }
                
                // Special restrictions for adult products
                if (orderItem.getAgeRestricted()) {
                    eligibilityIssues.add("Adult products have special return restrictions due to hygiene requirements");
                }
            }
            
            boolean isEligible = eligibilityIssues.isEmpty();
            
            return ReturnEligibilityResult.builder()
                .eligible(isEligible)
                .orderId(orderId)
                .orderItemId(orderItemId)
                .issues(eligibilityIssues)
                .returnDeadline(calculateReturnDeadline(order))
                .message(isEligible ? "Item is eligible for return" : "Item is not eligible for return")
                .build();
                
        } catch (Exception e) {
            return ReturnEligibilityResult.builder()
                .eligible(false)
                .orderId(orderId)
                .orderItemId(orderItemId)
                .issues(List.of("Error checking eligibility: " + e.getMessage()))
                .message("Unable to determine return eligibility")
                .build();
        }
    }

    // P CORE FEATURE: Process full order refund
    @Transactional
    public RefundResult processFullRefund(Long orderId, String reason, boolean includeShipping) {
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            if (!order.canBeRefunded()) {
                return RefundResult.failed("Order cannot be refunded in current status");
            }
            
            BigDecimal refundAmount = calculateFullRefundAmount(order, includeShipping);
            
            // Process refund with payment gateway
            PaymentService.RefundRequest refundRequest = new PaymentService.RefundRequest();
            refundRequest.setOriginalTransactionId(order.getPaymentTransactionId());
            refundRequest.setOriginalPaymentGateway(order.getPaymentGateway());
            refundRequest.setRefundAmount(refundAmount);
            refundRequest.setReason(reason);
            
            PaymentService.RefundResult paymentResult = paymentService.processRefund(refundRequest);
            
            if (paymentResult.isSuccess()) {
                // Update order status
                order.setRefundAmount(refundAmount);
                order.setRefundedAt(LocalDateTime.now());
                order.setRefundTransactionId(paymentResult.getRefundId());
                order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
                order.setOrderStatus(Order.OrderStatus.REFUNDED);
                
                orderRepository.save(order);
                
                // Release inventory for all items
                for (OrderItem item : order.getOrderItems()) {
                    inventoryService.releaseInventory(
                        item.getProduct().getId(),
                        item.getProductVariant() != null ? item.getProductVariant().getId() : null,
                        item.getQuantity(),
                        "Full order refund: " + reason
                    );
                }
                
                // Send refund notification
                Map<String, Object> templateData = new HashMap<>();
                templateData.put("orderNumber", order.getOrderNumber());
                templateData.put("refundAmount", refundAmount);
                templateData.put("refundReason", reason);
                
                emailService.sendRefundProcessedEmail(order.getCustomerEmail(), templateData);
                
                return RefundResult.successful(refundAmount, paymentResult.getRefundId(), 
                    "Full refund processed successfully");
                    
            } else {
                return RefundResult.failed("Payment gateway refund failed: " + paymentResult.getErrorMessage());
            }
            
        } catch (Exception e) {
            return RefundResult.failed("Failed to process refund: " + e.getMessage());
        }
    }

    // P CORE FEATURE: Process partial refund
    @Transactional
    public RefundResult processPartialRefund(Long orderId, List<RefundItemRequest> itemRefunds, String reason) {
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            if (!order.canBeRefunded()) {
                return RefundResult.failed("Order cannot be refunded in current status");
            }
            
            BigDecimal totalRefundAmount = BigDecimal.ZERO;
            List<String> processedItems = new ArrayList<>();
            
            for (RefundItemRequest itemRefund : itemRefunds) {
                OrderItem orderItem = orderItemRepository.findById(itemRefund.getOrderItemId())
                    .orElseThrow(() -> new RuntimeException("Order item not found"));
                
                if (!orderItem.getOrder().getId().equals(orderId)) {
                    throw new RuntimeException("Order item does not belong to this order");
                }
                
                BigDecimal itemRefundAmount = calculateItemRefundAmount(orderItem, itemRefund);
                totalRefundAmount = totalRefundAmount.add(itemRefundAmount);
                
                // Update order item refund tracking
                orderItem.setRefundedQuantity(orderItem.getRefundedQuantity() + itemRefund.getQuantity());
                orderItem.setRefundedAmount(orderItem.getRefundedAmount().add(itemRefundAmount));
                orderItem.setReturnReason(reason);
                
                orderItemRepository.save(orderItem);
                
                // Release inventory
                inventoryService.releaseInventory(
                    orderItem.getProduct().getId(),
                    orderItem.getProductVariant() != null ? orderItem.getProductVariant().getId() : null,
                    itemRefund.getQuantity(),
                    "Partial refund: " + reason
                );
                
                processedItems.add(orderItem.getProductName() + " (x" + itemRefund.getQuantity() + ")");
            }
            
            // Apply restocking fee if applicable
            if (shouldApplyRestockingFee(reason)) {
                BigDecimal restockingFee = calculateRestockingFee(totalRefundAmount);
                totalRefundAmount = totalRefundAmount.subtract(restockingFee);
            }
            
            // Process refund with payment gateway
            PaymentService.RefundRequest refundRequest = new PaymentService.RefundRequest();
            refundRequest.setOriginalTransactionId(order.getPaymentTransactionId());
            refundRequest.setOriginalPaymentGateway(order.getPaymentGateway());
            refundRequest.setRefundAmount(totalRefundAmount);
            refundRequest.setReason(reason + " - Items: " + String.join(", ", processedItems));
            
            PaymentService.RefundResult paymentResult = paymentService.processRefund(refundRequest);
            
            if (paymentResult.isSuccess()) {
                // Update order refund totals
                BigDecimal currentRefundAmount = order.getRefundAmount() != null ? order.getRefundAmount() : BigDecimal.ZERO;
                order.setRefundAmount(currentRefundAmount.add(totalRefundAmount));
                order.setRefundedAt(LocalDateTime.now());
                order.setRefundTransactionId(paymentResult.getRefundId());
                
                // Update payment status
                if (order.getRefundAmount().compareTo(order.getTotalAmount()) >= 0) {
                    order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
                    order.setOrderStatus(Order.OrderStatus.REFUNDED);
                } else {
                    order.setPaymentStatus(Order.PaymentStatus.PARTIALLY_REFUNDED);
                }
                
                orderRepository.save(order);
                
                // Send refund notification
                Map<String, Object> templateData = new HashMap<>();
                templateData.put("orderNumber", order.getOrderNumber());
                templateData.put("refundAmount", totalRefundAmount);
                templateData.put("refundReason", reason);
                templateData.put("refundedItems", processedItems);
                
                emailService.sendRefundProcessedEmail(order.getCustomerEmail(), templateData);
                
                return RefundResult.successful(totalRefundAmount, paymentResult.getRefundId(), 
                    "Partial refund processed for " + processedItems.size() + " items");
                    
            } else {
                return RefundResult.failed("Payment gateway refund failed: " + paymentResult.getErrorMessage());
            }
            
        } catch (Exception e) {
            return RefundResult.failed("Failed to process partial refund: " + e.getMessage());
        }
    }

    // P Calculate refund amounts with Canadian tax compliance
    public RefundCalculation calculateRefundAmount(Long orderId, List<RefundItemRequest> itemRefunds, 
                                                  boolean includeShipping, boolean applyRestockingFee) {
        try {
            Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            BigDecimal subtotalRefund = BigDecimal.ZERO;
            BigDecimal taxRefund = BigDecimal.ZERO;
            BigDecimal shippingRefund = BigDecimal.ZERO;
            BigDecimal restockingFee = BigDecimal.ZERO;
            
            // Calculate item refunds
            if (itemRefunds != null && !itemRefunds.isEmpty()) {
                for (RefundItemRequest itemRefund : itemRefunds) {
                    OrderItem orderItem = orderItemRepository.findById(itemRefund.getOrderItemId())
                        .orElseThrow(() -> new RuntimeException("Order item not found"));
                    
                    BigDecimal itemSubtotal = orderItem.getUnitPrice().multiply(BigDecimal.valueOf(itemRefund.getQuantity()));
                    subtotalRefund = subtotalRefund.add(itemSubtotal);
                }
            } else {
                // Full refund
                subtotalRefund = order.getSubtotal();
            }
            
            // Calculate proportional tax refund (Canadian tax compliance)
            if (order.getTaxAmount() != null && order.getTaxAmount().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal taxRate = order.getTaxAmount().divide(order.getSubtotal(), 4, RoundingMode.HALF_UP);
                taxRefund = subtotalRefund.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
            }
            
            // Calculate shipping refund
            if (includeShipping && order.getShippingAmount() != null) {
                if (itemRefunds == null || itemRefunds.isEmpty()) {
                    // Full refund includes full shipping
                    shippingRefund = order.getShippingAmount();
                } else {
                    // Proportional shipping refund for partial returns
                    BigDecimal refundRatio = subtotalRefund.divide(order.getSubtotal(), 4, RoundingMode.HALF_UP);
                    shippingRefund = order.getShippingAmount().multiply(refundRatio).setScale(2, RoundingMode.HALF_UP);
                }
            }
            
            // Calculate restocking fee
            if (applyRestockingFee) {
                BigDecimal feeableAmount = subtotalRefund.add(taxRefund);
                restockingFee = calculateRestockingFee(feeableAmount);
            }
            
            BigDecimal totalRefund = subtotalRefund.add(taxRefund).add(shippingRefund).subtract(restockingFee);
            
            return RefundCalculation.builder()
                .subtotalRefund(subtotalRefund)
                .taxRefund(taxRefund)
                .shippingRefund(shippingRefund)
                .restockingFee(restockingFee)
                .totalRefund(totalRefund)
                .gstRefund(calculateProportionalTax(order.getGstAmount(), subtotalRefund, order.getSubtotal()))
                .pstRefund(calculateProportionalTax(order.getPstAmount(), subtotalRefund, order.getSubtotal()))
                .hstRefund(calculateProportionalTax(order.getHstAmount(), subtotalRefund, order.getSubtotal()))
                .qstRefund(calculateProportionalTax(order.getQstAmount(), subtotalRefund, order.getSubtotal()))
                .build();
                
        } catch (Exception e) {
            return RefundCalculation.builder()
                .totalRefund(BigDecimal.ZERO)
                .errorMessage("Failed to calculate refund: " + e.getMessage())
                .build();
        }
    }

    // P Get refund history for order
    public List<RefundHistoryItem> getRefundHistory(Long orderId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found"));
        
        List<RefundHistoryItem> history = new ArrayList<>();
        
        // Add order-level refunds
        if (order.getRefundAmount() != null && order.getRefundAmount().compareTo(BigDecimal.ZERO) > 0) {
            history.add(RefundHistoryItem.builder()
                .refundDate(order.getRefundedAt())
                .refundAmount(order.getRefundAmount())
                .refundType("Order Refund")
                .status("Completed")
                .transactionId(order.getRefundTransactionId())
                .build());
        }
        
        // Add item-level refunds
        for (OrderItem item : order.getOrderItems()) {
            if (item.getRefundedAmount() != null && item.getRefundedAmount().compareTo(BigDecimal.ZERO) > 0) {
                history.add(RefundHistoryItem.builder()
                    .refundDate(order.getRefundedAt()) // Would be item refund date in full implementation
                    .refundAmount(item.getRefundedAmount())
                    .refundType("Item Refund - " + item.getProductName())
                    .status("Completed")
                    .quantity(item.getRefundedQuantity())
                    .reason(item.getReturnReason())
                    .build());
            }
        }
        
        return history.stream()
            .sorted((a, b) -> b.getRefundDate().compareTo(a.getRefundDate()))
            .toList();
    }

    // Helper methods
    private BigDecimal calculateFullRefundAmount(Order order, boolean includeShipping) {
        BigDecimal refundAmount = order.getSubtotal().add(order.getTaxAmount());
        
        if (includeShipping && order.getShippingAmount() != null) {
            refundAmount = refundAmount.add(order.getShippingAmount());
        }
        
        return refundAmount;
    }
    
    private BigDecimal calculateItemRefundAmount(OrderItem orderItem, RefundItemRequest refundRequest) {
        BigDecimal itemSubtotal = orderItem.getUnitPrice().multiply(BigDecimal.valueOf(refundRequest.getQuantity()));
        
        // Add proportional tax
        if (orderItem.getOrder().getTaxAmount() != null) {
            BigDecimal taxRate = orderItem.getOrder().getTaxAmount()
                .divide(orderItem.getOrder().getSubtotal(), 4, RoundingMode.HALF_UP);
            BigDecimal itemTax = itemSubtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
            itemSubtotal = itemSubtotal.add(itemTax);
        }
        
        return itemSubtotal;
    }
    
    private boolean shouldApplyRestockingFee(String reason) {
        // Apply restocking fee for non-defective returns
        return !reason.toLowerCase().contains("defective") && 
               !reason.toLowerCase().contains("damaged") &&
               !reason.toLowerCase().contains("wrong");
    }
    
    private BigDecimal calculateRestockingFee(BigDecimal refundAmount) {
        BigDecimal fee = refundAmount.multiply(RESTOCKING_FEE_PERCENTAGE.divide(BigDecimal.valueOf(100)));
        return fee.max(MIN_RESTOCKING_FEE).setScale(2, RoundingMode.HALF_UP);
    }
    
    private LocalDateTime calculateReturnDeadline(Order order) {
        if (order.getDeliveredAt() == null) {
            return null;
        }
        
        int returnDays = order.getRequiresAgeVerification() ? ADULT_PRODUCT_RETURN_DAYS : STANDARD_RETURN_DAYS;
        return order.getDeliveredAt().plusDays(returnDays);
    }
    
    private BigDecimal calculateProportionalTax(BigDecimal originalTax, BigDecimal refundSubtotal, BigDecimal originalSubtotal) {
        if (originalTax == null || originalTax.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal proportion = refundSubtotal.divide(originalSubtotal, 4, RoundingMode.HALF_UP);
        return originalTax.multiply(proportion).setScale(2, RoundingMode.HALF_UP);
    }

    // Supporting classes
    public static class RefundItemRequest {
        private Long orderItemId;
        private Integer quantity;
        private String reason;
        
        // Getters and setters
        public Long getOrderItemId() { return orderItemId; }
        public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class RefundResult {
        private boolean success;
        private BigDecimal refundAmount;
        private String transactionId;
        private String message;
        private LocalDateTime processedAt;
        
        private RefundResult() {
            this.processedAt = LocalDateTime.now();
        }
        
        public static RefundResult successful(BigDecimal refundAmount, String transactionId, String message) {
            RefundResult result = new RefundResult();
            result.success = true;
            result.refundAmount = refundAmount;
            result.transactionId = transactionId;
            result.message = message;
            return result;
        }
        
        public static RefundResult failed(String message) {
            RefundResult result = new RefundResult();
            result.success = false;
            result.message = message;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public BigDecimal getRefundAmount() { return refundAmount; }
        public String getTransactionId() { return transactionId; }
        public String getMessage() { return message; }
        public LocalDateTime getProcessedAt() { return processedAt; }
    }

    public static class ReturnEligibilityResult {
        private boolean eligible;
        private Long orderId;
        private Long orderItemId;
        private List<String> issues;
        private LocalDateTime returnDeadline;
        private String message;
        
        private ReturnEligibilityResult() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private ReturnEligibilityResult result = new ReturnEligibilityResult();
            
            public Builder eligible(boolean eligible) { result.eligible = eligible; return this; }
            public Builder orderId(Long orderId) { result.orderId = orderId; return this; }
            public Builder orderItemId(Long orderItemId) { result.orderItemId = orderItemId; return this; }
            public Builder issues(List<String> issues) { result.issues = issues; return this; }
            public Builder returnDeadline(LocalDateTime returnDeadline) { result.returnDeadline = returnDeadline; return this; }
            public Builder message(String message) { result.message = message; return this; }
            
            public ReturnEligibilityResult build() { return result; }
        }
        
        // Getters
        public boolean isEligible() { return eligible; }
        public Long getOrderId() { return orderId; }
        public Long getOrderItemId() { return orderItemId; }
        public List<String> getIssues() { return issues; }
        public LocalDateTime getReturnDeadline() { return returnDeadline; }
        public String getMessage() { return message; }
    }

    public static class RefundCalculation {
        private BigDecimal subtotalRefund;
        private BigDecimal taxRefund;
        private BigDecimal shippingRefund;
        private BigDecimal restockingFee;
        private BigDecimal totalRefund;
        private BigDecimal gstRefund;
        private BigDecimal pstRefund;
        private BigDecimal hstRefund;
        private BigDecimal qstRefund;
        private String errorMessage;
        
        private RefundCalculation() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private RefundCalculation calc = new RefundCalculation();
            
            public Builder subtotalRefund(BigDecimal subtotalRefund) { calc.subtotalRefund = subtotalRefund; return this; }
            public Builder taxRefund(BigDecimal taxRefund) { calc.taxRefund = taxRefund; return this; }
            public Builder shippingRefund(BigDecimal shippingRefund) { calc.shippingRefund = shippingRefund; return this; }
            public Builder restockingFee(BigDecimal restockingFee) { calc.restockingFee = restockingFee; return this; }
            public Builder totalRefund(BigDecimal totalRefund) { calc.totalRefund = totalRefund; return this; }
            public Builder gstRefund(BigDecimal gstRefund) { calc.gstRefund = gstRefund; return this; }
            public Builder pstRefund(BigDecimal pstRefund) { calc.pstRefund = pstRefund; return this; }
            public Builder hstRefund(BigDecimal hstRefund) { calc.hstRefund = hstRefund; return this; }
            public Builder qstRefund(BigDecimal qstRefund) { calc.qstRefund = qstRefund; return this; }
            public Builder errorMessage(String errorMessage) { calc.errorMessage = errorMessage; return this; }
            
            public RefundCalculation build() { return calc; }
        }
        
        // Getters
        public BigDecimal getSubtotalRefund() { return subtotalRefund; }
        public BigDecimal getTaxRefund() { return taxRefund; }
        public BigDecimal getShippingRefund() { return shippingRefund; }
        public BigDecimal getRestockingFee() { return restockingFee; }
        public BigDecimal getTotalRefund() { return totalRefund; }
        public BigDecimal getGstRefund() { return gstRefund; }
        public BigDecimal getPstRefund() { return pstRefund; }
        public BigDecimal getHstRefund() { return hstRefund; }
        public BigDecimal getQstRefund() { return qstRefund; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class RefundHistoryItem {
        private LocalDateTime refundDate;
        private BigDecimal refundAmount;
        private String refundType;
        private String status;
        private String transactionId;
        private Integer quantity;
        private String reason;
        
        private RefundHistoryItem() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private RefundHistoryItem item = new RefundHistoryItem();
            
            public Builder refundDate(LocalDateTime refundDate) { item.refundDate = refundDate; return this; }
            public Builder refundAmount(BigDecimal refundAmount) { item.refundAmount = refundAmount; return this; }
            public Builder refundType(String refundType) { item.refundType = refundType; return this; }
            public Builder status(String status) { item.status = status; return this; }
            public Builder transactionId(String transactionId) { item.transactionId = transactionId; return this; }
            public Builder quantity(Integer quantity) { item.quantity = quantity; return this; }
            public Builder reason(String reason) { item.reason = reason; return this; }
            
            public RefundHistoryItem build() { return item; }
        }
        
        // Getters
        public LocalDateTime getRefundDate() { return refundDate; }
        public BigDecimal getRefundAmount() { return refundAmount; }
        public String getRefundType() { return refundType; }
        public String getStatus() { return status; }
        public String getTransactionId() { return transactionId; }
        public Integer getQuantity() { return quantity; }
        public String getReason() { return reason; }
    }
}