package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Product;
import com.silkywhisper.models.ReturnRequest;
import com.silkywhisper.repositories.ProductRepository;
import com.silkywhisper.services.ReturnPolicyService;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Return Policy API Controller for Silky Whisper Shop
 * Provides Canadian consumer protection compliance information and policy details
 */
@RestController
@RequestMapping("/api/return-policy")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class ReturnPolicyController {

    @Autowired
    private ReturnPolicyService returnPolicyService;
    
    @Autowired
    private ProductRepository productRepository;

    /**
     * Get return policy information for a specific product
     */
    @GetMapping("/product/{productId}")
    public ResponseEntity<Map<String, Object>> getProductReturnPolicy(@PathVariable Long productId) {
        try {
            Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

            ReturnPolicyService.ReturnPolicyInfo policyInfo = 
                returnPolicyService.getReturnPolicyInfo(product);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "productId", productId,
                "productName", product.getTitle(),
                "returnable", policyInfo.isReturnable(),
                "returnPeriodDays", policyInfo.getReturnPeriodDays(),
                "conditions", policyInfo.getConditions(),
                "restrictions", policyInfo.getRestrictions(),
                "restockingFeeApplies", policyInfo.isRestockingFeeApplies(),
                "isAgeRestricted", product.getAgeRestricted()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get return policy: " + e.getMessage()));
        }
    }

    /**
     * Validate a return request against policy requirements
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateReturnRequest(
            @RequestBody ValidateReturnPolicyRequest request) {
        
        try {
            // Create a mock ReturnRequest for validation
            ReturnRequest returnRequest = ReturnRequest.builder()
                .returnReason(request.getReturnReason())
                .returnQuantity(request.getReturnQuantity())
                .consumerRightsAcknowledged(request.getConsumerRightsAcknowledged())
                .hygieneComplianceConfirmed(request.getHygieneComplianceConfirmed())
                .originalPackagingIntact(request.getOriginalPackagingIntact())
                .photoUrls(request.getPhotoUrls())
                .build();

            ReturnPolicyService.ReturnValidationResult validation = 
                returnPolicyService.validateReturnRequest(returnRequest);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "valid", validation.isValid(),
                "errors", validation.getErrors(),
                "warnings", validation.getWarnings(),
                "requiresManagerApproval", validation.requiresManagerApproval()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to validate return request: " + e.getMessage()));
        }
    }

    /**
     * Calculate restocking fee for a specific scenario
     */
    @PostMapping("/restocking-fee")
    public ResponseEntity<Map<String, Object>> calculateRestockingFee(
            @RequestBody RestockingFeeRequest request) {
        
        try {
            // This would need to be enhanced to get the actual OrderItem
            // For now, return policy information
            Map<String, Object> response = Map.of(
                "success", true,
                "returnReason", request.getReturnReason(),
                "message", "Restocking fee calculation requires specific order item details. " +
                          "Please use the return eligibility endpoint with order information."
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to calculate restocking fee: " + e.getMessage()));
        }
    }

    /**
     * Get general return policy information
     */
    @GetMapping("/general")
    public ResponseEntity<Map<String, Object>> getGeneralReturnPolicy() {
        try {
            return ResponseEntity.ok(Map.of(
                "success", true,
                "policy", Map.of(
                    "standardReturnPeriod", 14,
                    "extendedReturnPeriod", 30,
                    "adultProductReturnPeriod", 14,
                    "restockingFeePercentage", 15,
                    "minimumRestockingFee", 5.00,
                    "maximumRestockingFee", 50.00
                ),
                "canadianCompliance", Map.of(
                    "consumerProtectionAct", true,
                    "distanceSalesProtection", true,
                    "coolingOffPeriod", "14 days from delivery",
                    "hygieneRequirements", "Adult products must be unopened and in original packaging"
                ),
                "generalConditions", List.of(
                    "Items must be in original condition",
                    "Proof of purchase required",
                    "Return within specified period from delivery",
                    "Some items may have special restrictions"
                ),
                "noReturnItems", List.of(
                    "Opened intimate products",
                    "Custom or personalized items", 
                    "Final sale items",
                    "Items damaged by customer"
                )
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get return policy: " + e.getMessage()));
        }
    }

    /**
     * Get return policy FAQ
     */
    @GetMapping("/faq")
    public ResponseEntity<Map<String, Object>> getReturnPolicyFAQ() {
        try {
            List<Map<String, Object>> faqItems = List.of(
                Map.of(
                    "question", "How long do I have to return an item?",
                    "answer", "You have 14 days from delivery for most items, or 30 days for non-intimate accessories. Adult products have a 14-day return period due to hygiene requirements."
                ),
                Map.of(
                    "question", "Can I return opened adult products?",
                    "answer", "For hygiene and safety reasons, intimate products must be unopened and in original packaging. Items with broken seals cannot be returned."
                ),
                Map.of(
                    "question", "Is there a restocking fee?",
                    "answer", "A 15% restocking fee may apply to customer convenience returns (changed mind, found better price). No fee for defective or wrong items."
                ),
                Map.of(
                    "question", "What if I received a defective item?",
                    "answer", "Defective or damaged items can be returned at no cost. We may request photos for faster processing. Full refund including shipping costs."
                ),
                Map.of(
                    "question", "How do I start a return?", 
                    "answer", "Use your order confirmation email or account to request a return. You'll receive an RMA number and instructions for shipping."
                ),
                Map.of(
                    "question", "When will I receive my refund?",
                    "answer", "Refunds are processed within 2-3 business days after we receive and inspect your return. It may take 5-10 business days to appear on your payment method."
                ),
                Map.of(
                    "question", "What about custom or personalized items?",
                    "answer", "Custom, personalized, or made-to-order items cannot be returned unless defective. This is clearly indicated during checkout."
                )
            );

            return ResponseEntity.ok(Map.of(
                "success", true,
                "faq", faqItems,
                "contactInfo", Map.of(
                    "email", "returns@silkywhisper.ca",
                    "phone", "1-800-WHISPER",
                    "hours", "Monday-Friday 9AM-5PM EST"
                )
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get FAQ: " + e.getMessage()));
        }
    }

    /**
     * Check compliance requirements for a specific return scenario
     */
    @PostMapping("/compliance-check")
    public ResponseEntity<Map<String, Object>> checkComplianceRequirements(
            @RequestBody ComplianceCheckRequest request) {
        
        try {
            List<String> requirements = List.of();
            List<String> warnings = List.of();
            boolean requiresAcknowledgment = false;

            // Age-restricted items have special requirements
            if (request.getIsAgeRestricted()) {
                requirements = List.of(
                    "Must be unopened and in original packaging",
                    "Hygiene seal must be intact", 
                    "Customer must acknowledge consumer rights",
                    "Photo evidence may be required"
                );
                requiresAcknowledgment = true;
            }

            // Return reason specific requirements
            if (request.getReturnReason() == ReturnRequest.ReturnReason.DEFECTIVE ||
                request.getReturnReason() == ReturnRequest.ReturnReason.DAMAGED) {
                requirements = List.of(
                    "Photo evidence of defect/damage required",
                    "Original packaging helpful but not required",
                    "No restocking fee applies"
                );
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "requirements", requirements,
                "warnings", warnings,
                "requiresAcknowledgment", requiresAcknowledgment,
                "estimatedProcessingTime", "2-3 business days",
                "canadianConsumerRights", Map.of(
                    "coolingOffPeriod", "14 days for distance sales",
                    "defectiveItemRights", "Full refund for defective items",
                    "privacyProtection", "Personal information handled per PIPEDA"
                )
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to check compliance: " + e.getMessage()));
        }
    }

    // Request DTOs
    @Data
    public static class ValidateReturnPolicyRequest {
        @NotNull
        private ReturnRequest.ReturnReason returnReason;
        private Integer returnQuantity = 1;
        private Boolean consumerRightsAcknowledged = false;
        private Boolean hygieneComplianceConfirmed = false;
        private Boolean originalPackagingIntact = false;
        private List<String> photoUrls;
    }

    @Data
    public static class RestockingFeeRequest {
        @NotNull
        private ReturnRequest.ReturnReason returnReason;
        private String productType;
        private Boolean isAgeRestricted = false;
    }

    @Data
    public static class ComplianceCheckRequest {
        @NotNull
        private ReturnRequest.ReturnReason returnReason;
        private Boolean isAgeRestricted = false;
        private String productType;
        private String province = "ON"; // Default to Ontario
    }
}