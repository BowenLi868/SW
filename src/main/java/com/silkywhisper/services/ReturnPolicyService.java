package com.silkywhisper.services;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.OrderItem;
import com.silkywhisper.models.Product;
import com.silkywhisper.models.ReturnRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Return Policy Compliance Service for Silky Whisper Shop
 * Enforces Canadian consumer protection laws and industry-specific regulations
 * Handles adult product hygiene compliance and return eligibility
 */
@Service
public class ReturnPolicyService {

    // Canadian Consumer Protection Act - 14-day cooling-off period for distance sales
    private static final int STANDARD_RETURN_PERIOD_DAYS = 14;
    private static final int EXTENDED_RETURN_PERIOD_DAYS = 30; // For non-intimate items
    private static final BigDecimal RESTOCKING_FEE_PERCENTAGE = new BigDecimal("0.15"); // 15%
    private static final BigDecimal MIN_RESTOCKING_FEE = new BigDecimal("5.00");
    private static final BigDecimal MAX_RESTOCKING_FEE = new BigDecimal("50.00");

    /**
     * Check if an order/item is eligible for return under Canadian law
     */
    public ReturnEligibilityResult checkReturnEligibility(Order order, OrderItem orderItem) {
        List<String> issues = new ArrayList<>();
        boolean isEligible = true;

        // Check order status
        if (!isOrderStatusEligibleForReturn(order)) {
            issues.add("Order status does not allow returns");
            isEligible = false;
        }

        // Check time limits
        ReturnTimeEligibility timeEligibility = checkReturnTimeEligibility(order, orderItem);
        if (!timeEligibility.isEligible()) {
            issues.addAll(timeEligibility.getIssues());
            isEligible = false;
        }

        // Check product-specific restrictions
        if (orderItem != null) {
            ProductReturnEligibility productEligibility = checkProductReturnEligibility(orderItem);
            if (!productEligibility.isEligible()) {
                issues.addAll(productEligibility.getIssues());
                isEligible = false;
            }
        } else {
            // Check all order items
            for (OrderItem item : order.getOrderItems()) {
                ProductReturnEligibility productEligibility = checkProductReturnEligibility(item);
                if (!productEligibility.isEligible()) {
                    issues.add("Item '" + item.getProductName() + "': " + 
                        String.join(", ", productEligibility.getIssues()));
                    isEligible = false;
                }
            }
        }

        // Check hygiene and safety compliance
        HygieneComplianceResult hygieneCheck = checkHygieneCompliance(order, orderItem);
        if (!hygieneCheck.isCompliant()) {
            issues.addAll(hygieneCheck.getIssues());
            if (hygieneCheck.isBlocking()) {
                isEligible = false;
            }
        }

        // Determine return deadline
        LocalDateTime returnDeadline = calculateReturnDeadline(order, orderItem);

        return ReturnEligibilityResult.builder()
            .eligible(isEligible)
            .orderId(order.getId())
            .orderItemId(orderItem != null ? orderItem.getId() : null)
            .issues(issues)
            .returnDeadline(returnDeadline)
            .hygieneRequirements(hygieneCheck.getRequirements())
            .build();
    }

    /**
     * Validate return request against policy requirements
     */
    public ReturnValidationResult validateReturnRequest(ReturnRequest returnRequest) {
        List<String> validationErrors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Basic validation
        if (returnRequest.getReturnReason() == null) {
            validationErrors.add("Return reason is required");
        }

        if (returnRequest.getReturnQuantity() == null || returnRequest.getReturnQuantity() <= 0) {
            validationErrors.add("Valid return quantity is required");
        }

        // Customer acknowledgment validation
        if (returnRequest.getOrderItem() != null && 
            Boolean.TRUE.equals(returnRequest.getOrderItem().getAgeRestricted())) {
            
            if (!Boolean.TRUE.equals(returnRequest.getConsumerRightsAcknowledged())) {
                validationErrors.add("Consumer rights acknowledgment is required for age-restricted items");
            }

            if (!Boolean.TRUE.equals(returnRequest.getHygieneComplianceConfirmed())) {
                validationErrors.add("Hygiene compliance confirmation is required for intimate items");
            }
        }

        // Packaging requirements
        ProductReturnEligibility productEligibility = returnRequest.getOrderItem() != null ? 
            checkProductReturnEligibility(returnRequest.getOrderItem()) : null;
        
        if (productEligibility != null && productEligibility.requiresOriginalPackaging() &&
            !Boolean.TRUE.equals(returnRequest.getOriginalPackagingIntact())) {
            validationErrors.add("Original packaging must be intact for this product type");
        }

        // Photo requirements for certain categories
        if (requiresPhotographicEvidence(returnRequest) && 
            (returnRequest.getPhotoUrls() == null || returnRequest.getPhotoUrls().isEmpty())) {
            warnings.add("Photographic evidence is recommended for faster processing");
        }

        // Check return deadline
        if (returnRequest.getReturnDeadline() != null && 
            LocalDateTime.now().isAfter(returnRequest.getReturnDeadline())) {
            validationErrors.add("Return request is past the deadline");
        }

        return ReturnValidationResult.builder()
            .valid(validationErrors.isEmpty())
            .errors(validationErrors)
            .warnings(warnings)
            .requiresManagerApproval(requiresManagerApproval(returnRequest))
            .build();
    }

    /**
     * Calculate restocking fee according to policy
     */
    public RestockingFeeCalculation calculateRestockingFee(OrderItem orderItem, 
                                                          ReturnRequest.ReturnReason returnReason) {
        BigDecimal feeAmount = BigDecimal.ZERO;
        String reason = null;
        boolean applicable = false;

        // No restocking fee for defective items or merchant errors
        if (isNoRestockingFeeReason(returnReason)) {
            return RestockingFeeCalculation.builder()
                .applicable(false)
                .feeAmount(BigDecimal.ZERO)
                .reason("No restocking fee - " + returnReason.getDescription())
                .build();
        }

        // Calculate restocking fee for customer convenience returns
        if (isRestockingFeeApplicable(orderItem, returnReason)) {
            applicable = true;
            BigDecimal itemSubtotal = orderItem.getUnitPrice().multiply(
                new BigDecimal(orderItem.getQuantity()));
            
            feeAmount = itemSubtotal.multiply(RESTOCKING_FEE_PERCENTAGE);
            
            // Apply min/max limits
            if (feeAmount.compareTo(MIN_RESTOCKING_FEE) < 0) {
                feeAmount = MIN_RESTOCKING_FEE;
            }
            if (feeAmount.compareTo(MAX_RESTOCKING_FEE) > 0) {
                feeAmount = MAX_RESTOCKING_FEE;
            }
            
            reason = String.format("15%% restocking fee for customer convenience return (min $%.2f, max $%.2f)", 
                MIN_RESTOCKING_FEE, MAX_RESTOCKING_FEE);
        }

        return RestockingFeeCalculation.builder()
            .applicable(applicable)
            .feeAmount(feeAmount)
            .reason(reason)
            .build();
    }

    /**
     * Get return policy information for customer display
     */
    public ReturnPolicyInfo getReturnPolicyInfo(Product product) {
        boolean isReturnable = true;
        int returnPeriodDays = STANDARD_RETURN_PERIOD_DAYS;
        List<String> conditions = new ArrayList<>();
        List<String> restrictions = new ArrayList<>();

        // Adult product specific conditions
        if (Boolean.TRUE.equals(product.getAgeRestricted())) {
            conditions.add("Must be unopened and in original packaging");
            conditions.add("Hygiene seal must be intact");
            conditions.add("Customer must acknowledge consumer rights");
            returnPeriodDays = STANDARD_RETURN_PERIOD_DAYS; // Stricter for intimate items
        } else {
            returnPeriodDays = EXTENDED_RETURN_PERIOD_DAYS;
        }

        // Category-specific restrictions
        String productType = product.getProductType();
        if (productType != null) {
            switch (productType.toLowerCase()) {
                case "lingerie":
                    conditions.add("Tags must be attached");
                    conditions.add("Must be unworn and unwashed");
                    break;
                case "toys":
                    conditions.add("Must be unopened");
                    conditions.add("Original packaging required");
                    break;
                case "accessories":
                    // More lenient for non-intimate accessories
                    break;
                default:
                    conditions.add("Must be in sellable condition");
            }
        }

        // General conditions
        conditions.add("Return within " + returnPeriodDays + " days of delivery");
        conditions.add("Proof of purchase required");

        return ReturnPolicyInfo.builder()
            .returnable(isReturnable)
            .returnPeriodDays(returnPeriodDays)
            .conditions(conditions)
            .restrictions(restrictions)
            .restockingFeeApplies(true)
            .build();
    }

    // Private helper methods

    private boolean isOrderStatusEligibleForReturn(Order order) {
        return order.getOrderStatus() == Order.OrderStatus.DELIVERED ||
               order.getOrderStatus() == Order.OrderStatus.SHIPPED ||
               order.getOrderStatus() == Order.OrderStatus.CONFIRMED;
    }

    private ReturnTimeEligibility checkReturnTimeEligibility(Order order, OrderItem orderItem) {
        LocalDateTime referenceDate = order.getDeliveredAt() != null ? 
            order.getDeliveredAt() : order.getShippedAt();
        
        if (referenceDate == null) {
            return ReturnTimeEligibility.builder()
                .eligible(false)
                .issues(List.of("Order has not been shipped yet"))
                .build();
        }

        LocalDateTime returnDeadline = calculateReturnDeadline(order, orderItem);
        LocalDateTime now = LocalDateTime.now();

        if (now.isAfter(returnDeadline)) {
            long daysOverdue = ChronoUnit.DAYS.between(returnDeadline, now);
            return ReturnTimeEligibility.builder()
                .eligible(false)
                .issues(List.of("Return period expired " + daysOverdue + " days ago"))
                .daysOverdue((int) daysOverdue)
                .build();
        }

        return ReturnTimeEligibility.builder()
            .eligible(true)
            .daysRemaining((int) ChronoUnit.DAYS.between(now, returnDeadline))
            .build();
    }

    private ProductReturnEligibility checkProductReturnEligibility(OrderItem orderItem) {
        List<String> issues = new ArrayList<>();
        boolean eligible = true;
        boolean requiresOriginalPackaging = false;

        Product product = orderItem.getProduct();
        
        // Age-restricted items have stricter requirements
        if (Boolean.TRUE.equals(orderItem.getAgeRestricted())) {
            requiresOriginalPackaging = true;
        }

        // Custom or personalized items are generally non-returnable
        if (orderItem.getCustomProperties() != null && !orderItem.getCustomProperties().isEmpty()) {
            issues.add("Customized items are not returnable");
            eligible = false;
        }

        // Final sale items
        if (product.getTags() != null && product.getTags().contains("final-sale")) {
            issues.add("Final sale items are not returnable");
            eligible = false;
        }

        return ProductReturnEligibility.builder()
            .eligible(eligible)
            .issues(issues)
            .requiresOriginalPackaging(requiresOriginalPackaging)
            .build();
    }

    private HygieneComplianceResult checkHygieneCompliance(Order order, OrderItem orderItem) {
        List<String> issues = new ArrayList<>();
        List<String> requirements = new ArrayList<>();
        boolean isCompliant = true;
        boolean isBlocking = false;

        // Check if order contains intimate items
        boolean hasIntimateItems = (orderItem != null && Boolean.TRUE.equals(orderItem.getAgeRestricted())) ||
            (orderItem == null && order.getOrderItems().stream()
                .anyMatch(item -> Boolean.TRUE.equals(item.getAgeRestricted())));

        if (hasIntimateItems) {
            requirements.add("Items must be unopened and in original packaging");
            requirements.add("Hygiene seal must be intact");
            requirements.add("No intimate contact with product");
            requirements.add("Customer must acknowledge understanding of hygiene requirements");
            
            // These are informational - not blocking at eligibility check
            issues.add("Intimate items subject to strict hygiene requirements");
        }

        return HygieneComplianceResult.builder()
            .compliant(isCompliant)
            .blocking(isBlocking)
            .issues(issues)
            .requirements(requirements)
            .build();
    }

    private LocalDateTime calculateReturnDeadline(Order order, OrderItem orderItem) {
        LocalDateTime referenceDate = order.getDeliveredAt() != null ? 
            order.getDeliveredAt() : order.getShippedAt();
        
        if (referenceDate == null) {
            referenceDate = order.getCreatedAt();
        }

        // Determine return period based on item type
        int returnDays = STANDARD_RETURN_PERIOD_DAYS;
        
        if (orderItem != null) {
            // Age-restricted items have standard 14-day period
            if (Boolean.TRUE.equals(orderItem.getAgeRestricted())) {
                returnDays = STANDARD_RETURN_PERIOD_DAYS;
            } else {
                returnDays = EXTENDED_RETURN_PERIOD_DAYS;
            }
        } else {
            // For full order returns, use most restrictive period
            boolean hasIntimateItems = order.getOrderItems().stream()
                .anyMatch(item -> Boolean.TRUE.equals(item.getAgeRestricted()));
            returnDays = hasIntimateItems ? STANDARD_RETURN_PERIOD_DAYS : EXTENDED_RETURN_PERIOD_DAYS;
        }

        return referenceDate.plusDays(returnDays);
    }

    private boolean requiresPhotographicEvidence(ReturnRequest returnRequest) {
        return returnRequest.getReturnReason() == ReturnRequest.ReturnReason.DEFECTIVE ||
               returnRequest.getReturnReason() == ReturnRequest.ReturnReason.DAMAGED ||
               returnRequest.getReturnReason() == ReturnRequest.ReturnReason.WRONG_ITEM;
    }

    private boolean requiresManagerApproval(ReturnRequest returnRequest) {
        // High-value returns or specific reasons require manager approval
        if (returnRequest.getOrder().getTotalAmount().compareTo(new BigDecimal("200")) > 0) {
            return true;
        }
        
        return returnRequest.getReturnReason() == ReturnRequest.ReturnReason.OTHER ||
               returnRequest.getReturnReason() == ReturnRequest.ReturnReason.DEFECTIVE;
    }

    private boolean isNoRestockingFeeReason(ReturnRequest.ReturnReason reason) {
        return reason == ReturnRequest.ReturnReason.DEFECTIVE ||
               reason == ReturnRequest.ReturnReason.DAMAGED ||
               reason == ReturnRequest.ReturnReason.WRONG_ITEM ||
               reason == ReturnRequest.ReturnReason.MISSING_PARTS;
    }

    private boolean isRestockingFeeApplicable(OrderItem orderItem, ReturnRequest.ReturnReason reason) {
        // No restocking fee for merchant errors or defective items
        if (isNoRestockingFeeReason(reason)) {
            return false;
        }

        // Apply restocking fee for customer convenience returns
        return reason == ReturnRequest.ReturnReason.CHANGED_MIND ||
               reason == ReturnRequest.ReturnReason.FOUND_BETTER_PRICE ||
               reason == ReturnRequest.ReturnReason.NO_LONGER_NEEDED;
    }

    // Result classes
    public static class ReturnEligibilityResult {
        private boolean eligible;
        private Long orderId;
        private Long orderItemId;
        private List<String> issues;
        private LocalDateTime returnDeadline;
        private List<String> hygieneRequirements;

        private ReturnEligibilityResult() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private ReturnEligibilityResult result = new ReturnEligibilityResult();
            public Builder eligible(boolean eligible) { result.eligible = eligible; return this; }
            public Builder orderId(Long orderId) { result.orderId = orderId; return this; }
            public Builder orderItemId(Long orderItemId) { result.orderItemId = orderItemId; return this; }
            public Builder issues(List<String> issues) { result.issues = issues; return this; }
            public Builder returnDeadline(LocalDateTime returnDeadline) { result.returnDeadline = returnDeadline; return this; }
            public Builder hygieneRequirements(List<String> hygieneRequirements) { result.hygieneRequirements = hygieneRequirements; return this; }
            public ReturnEligibilityResult build() { return result; }
        }

        // Getters
        public boolean isEligible() { return eligible; }
        public Long getOrderId() { return orderId; }
        public Long getOrderItemId() { return orderItemId; }
        public List<String> getIssues() { return issues; }
        public LocalDateTime getReturnDeadline() { return returnDeadline; }
        public List<String> getHygieneRequirements() { return hygieneRequirements; }
    }

    public static class ReturnValidationResult {
        private boolean valid;
        private List<String> errors;
        private List<String> warnings;
        private boolean requiresManagerApproval;

        private ReturnValidationResult() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private ReturnValidationResult result = new ReturnValidationResult();
            public Builder valid(boolean valid) { result.valid = valid; return this; }
            public Builder errors(List<String> errors) { result.errors = errors; return this; }
            public Builder warnings(List<String> warnings) { result.warnings = warnings; return this; }
            public Builder requiresManagerApproval(boolean requiresManagerApproval) { result.requiresManagerApproval = requiresManagerApproval; return this; }
            public ReturnValidationResult build() { return result; }
        }

        // Getters
        public boolean isValid() { return valid; }
        public List<String> getErrors() { return errors; }
        public List<String> getWarnings() { return warnings; }
        public boolean requiresManagerApproval() { return requiresManagerApproval; }
    }

    public static class RestockingFeeCalculation {
        private boolean applicable;
        private BigDecimal feeAmount;
        private String reason;

        private RestockingFeeCalculation() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private RestockingFeeCalculation calc = new RestockingFeeCalculation();
            public Builder applicable(boolean applicable) { calc.applicable = applicable; return this; }
            public Builder feeAmount(BigDecimal feeAmount) { calc.feeAmount = feeAmount; return this; }
            public Builder reason(String reason) { calc.reason = reason; return this; }
            public RestockingFeeCalculation build() { return calc; }
        }

        // Getters
        public boolean isApplicable() { return applicable; }
        public BigDecimal getFeeAmount() { return feeAmount; }
        public String getReason() { return reason; }
    }

    public static class ReturnPolicyInfo {
        private boolean returnable;
        private int returnPeriodDays;
        private List<String> conditions;
        private List<String> restrictions;
        private boolean restockingFeeApplies;

        private ReturnPolicyInfo() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private ReturnPolicyInfo info = new ReturnPolicyInfo();
            public Builder returnable(boolean returnable) { info.returnable = returnable; return this; }
            public Builder returnPeriodDays(int returnPeriodDays) { info.returnPeriodDays = returnPeriodDays; return this; }
            public Builder conditions(List<String> conditions) { info.conditions = conditions; return this; }
            public Builder restrictions(List<String> restrictions) { info.restrictions = restrictions; return this; }
            public Builder restockingFeeApplies(boolean restockingFeeApplies) { info.restockingFeeApplies = restockingFeeApplies; return this; }
            public ReturnPolicyInfo build() { return info; }
        }

        // Getters
        public boolean isReturnable() { return returnable; }
        public int getReturnPeriodDays() { return returnPeriodDays; }
        public List<String> getConditions() { return conditions; }
        public List<String> getRestrictions() { return restrictions; }
        public boolean isRestockingFeeApplies() { return restockingFeeApplies; }
    }

    // Helper result classes
    private static class ReturnTimeEligibility {
        private boolean eligible;
        private List<String> issues;
        private int daysRemaining;
        private int daysOverdue;

        private ReturnTimeEligibility() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private ReturnTimeEligibility result = new ReturnTimeEligibility();
            public Builder eligible(boolean eligible) { result.eligible = eligible; return this; }
            public Builder issues(List<String> issues) { result.issues = issues; return this; }
            public Builder daysRemaining(int daysRemaining) { result.daysRemaining = daysRemaining; return this; }
            public Builder daysOverdue(int daysOverdue) { result.daysOverdue = daysOverdue; return this; }
            public ReturnTimeEligibility build() { return result; }
        }

        public boolean isEligible() { return eligible; }
        public List<String> getIssues() { return issues; }
    }

    private static class ProductReturnEligibility {
        private boolean eligible;
        private List<String> issues;
        private boolean requiresOriginalPackaging;

        private ProductReturnEligibility() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private ProductReturnEligibility result = new ProductReturnEligibility();
            public Builder eligible(boolean eligible) { result.eligible = eligible; return this; }
            public Builder issues(List<String> issues) { result.issues = issues; return this; }
            public Builder requiresOriginalPackaging(boolean requiresOriginalPackaging) { result.requiresOriginalPackaging = requiresOriginalPackaging; return this; }
            public ProductReturnEligibility build() { return result; }
        }

        public boolean isEligible() { return eligible; }
        public List<String> getIssues() { return issues; }
        public boolean requiresOriginalPackaging() { return requiresOriginalPackaging; }
    }

    private static class HygieneComplianceResult {
        private boolean compliant;
        private boolean blocking;
        private List<String> issues;
        private List<String> requirements;

        private HygieneComplianceResult() {}

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private HygieneComplianceResult result = new HygieneComplianceResult();
            public Builder compliant(boolean compliant) { result.compliant = compliant; return this; }
            public Builder blocking(boolean blocking) { result.blocking = blocking; return this; }
            public Builder issues(List<String> issues) { result.issues = issues; return this; }
            public Builder requirements(List<String> requirements) { result.requirements = requirements; return this; }
            public HygieneComplianceResult build() { return result; }
        }

        public boolean isCompliant() { return compliant; }
        public boolean isBlocking() { return blocking; }
        public List<String> getIssues() { return issues; }
        public List<String> getRequirements() { return requirements; }
    }
}