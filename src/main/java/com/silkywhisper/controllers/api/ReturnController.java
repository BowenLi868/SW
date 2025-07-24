package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.OrderItem;
import com.silkywhisper.models.ReturnRequest;
import com.silkywhisper.models.User;
import com.silkywhisper.repositories.OrderRepository;
import com.silkywhisper.repositories.OrderItemRepository;
import com.silkywhisper.repositories.ReturnRequestRepository;
import com.silkywhisper.services.RefundService;
import com.silkywhisper.services.ReturnService;
import com.silkywhisper.services.UserService;
import com.silkywhisper.core.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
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
import java.util.Optional;

/**
 * Return Management REST API Controller for Silky Whisper Shop
 * Handles customer return requests, admin approval workflow, and Canadian compliance
 */
@RestController
@RequestMapping("/api/returns")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class ReturnController {

    @Autowired
    private ReturnRequestRepository returnRequestRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private OrderItemRepository orderItemRepository;
    
    @Autowired
    private RefundService refundService;
    
    @Autowired
    private ReturnService returnService;
    
    @Autowired
    private UserService userService;

    // ⭐ CUSTOMER ENDPOINTS

    /**
     * Submit a return request for an order
     */
    @PostMapping("/request")
    public ResponseEntity<Map<String, Object>> submitReturnRequest(
            @Valid @RequestBody SubmitReturnRequest request,
            Authentication authentication) {
        
        try {
            // Check return eligibility first
            RefundService.ReturnEligibilityResult eligibility = 
                refundService.checkReturnEligibility(request.getOrderId(), request.getOrderItemId());
            
            if (!eligibility.isEligible()) {
                return ResponseEntity.badRequest()
                    .body(Map.of(
                        "error", "Return not eligible", 
                        "issues", eligibility.getIssues(),
                        "message", eligibility.getMessage()
                    ));
            }

            // Get order and order item for return request
            Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new RuntimeException("Order not found"));
            
            OrderItem orderItem = null;
            if (request.getOrderItemId() != null) {
                orderItem = orderItemRepository.findById(request.getOrderItemId())
                    .orElseThrow(() -> new RuntimeException("Order item not found"));
            }

            // Create return request
            ReturnRequest returnRequest = ReturnRequest.builder()
                .order(order)
                .orderItem(orderItem)
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .customerPhone(request.getCustomerPhone())
                .returnReason(request.getReturnReason())
                .returnDescription(request.getReturnDescription())
                .returnQuantity(request.getReturnQuantity())
                .returnDeadline(eligibility.getReturnDeadline())
                .consumerRightsAcknowledged(request.getConsumerRightsAcknowledged())
                .hygieneComplianceConfirmed(request.getHygieneComplianceConfirmed())
                .originalPackagingIntact(request.getOriginalPackagingIntact())
                .photoUrls(request.getPhotoUrls())
                .build();

            // Process return request using ReturnService
            ReturnService.ReturnProcessingResult result = returnService.processReturnRequest(returnRequest);
            
            if (!result.isSuccess()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
            returnRequest = result.getReturnRequest();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Return request submitted successfully",
                "rmaNumber", returnRequest.getRmaNumber(),
                "returnRequestId", returnRequest.getId(),
                "estimatedProcessingTime", "2-3 business days"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to submit return request: " + e.getMessage()));
        }
    }

    /**
     * Check return eligibility for an order/item
     */
    @GetMapping("/eligibility")
    public ResponseEntity<Map<String, Object>> checkReturnEligibility(
            @RequestParam Long orderId,
            @RequestParam(required = false) Long orderItemId) {
        
        try {
            RefundService.ReturnEligibilityResult result = 
                refundService.checkReturnEligibility(orderId, orderItemId);
            
            return ResponseEntity.ok(Map.of(
                "eligible", result.isEligible(),
                "orderId", result.getOrderId(),
                "orderItemId", result.getOrderItemId(),
                "issues", result.getIssues(),
                "returnDeadline", result.getReturnDeadline(),
                "message", result.getMessage()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to check eligibility: " + e.getMessage()));
        }
    }

    /**
     * Track return request by RMA number
     */
    @GetMapping("/track/{rmaNumber}")
    public ResponseEntity<Map<String, Object>> trackReturn(
            @PathVariable String rmaNumber,
            @RequestParam String email) {
        
        try {
            Optional<ReturnRequest> returnRequestOpt = returnRequestRepository.findByRmaNumber(rmaNumber);
            
            if (!returnRequestOpt.isPresent()) {
                return ResponseEntity.notFound().build();
            }

            ReturnRequest returnRequest = returnRequestOpt.get();
            
            // Verify email matches for security
            if (!returnRequest.getCustomerEmail().equalsIgnoreCase(email)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Email does not match return request"));
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "returnRequest", buildReturnTrackingInfo(returnRequest)
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to track return: " + e.getMessage()));
        }
    }

    /**
     * Get customer's return history
     */
    @GetMapping("/my-returns")
    public ResponseEntity<Map<String, Object>> getMyReturns(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            String email = userPrincipal.getEmail();

            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            Page<ReturnRequest> returns = returnRequestRepository
                .findByCustomerEmailOrderByCreatedAtDesc(email, pageable);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "returns", returns.getContent(),
                "totalElements", returns.getTotalElements(),
                "totalPages", returns.getTotalPages(),
                "currentPage", page
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get return history: " + e.getMessage()));
        }
    }

    // ⭐ ADMIN ENDPOINTS

    /**
     * Get all return requests with filtering (Admin only)
     */
    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> getAllReturns(
            @RequestParam(required = false) ReturnRequest.ReturnStatus status,
            @RequestParam(required = false) ReturnRequest.ReturnReason returnReason,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            Page<ReturnRequest> returns = returnRequestRepository.findReturnRequestsWithFilters(
                status, returnReason, customerEmail, startDate, endDate, pageable
            );

            return ResponseEntity.ok(Map.of(
                "success", true,
                "returns", returns.getContent(),
                "totalElements", returns.getTotalElements(),
                "totalPages", returns.getTotalPages(),
                "currentPage", page
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get returns: " + e.getMessage()));
        }
    }

    /**
     * Get pending return requests (Admin only)
     */
    @GetMapping("/admin/pending")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> getPendingReturns() {
        try {
            List<ReturnRequest.ReturnStatus> pendingStatuses = List.of(
                ReturnRequest.ReturnStatus.REQUESTED,
                ReturnRequest.ReturnStatus.UNDER_REVIEW
            );

            List<ReturnRequest> pendingReturns = returnRequestRepository
                .findPendingApprovalRequests(pendingStatuses);

            Long pendingCount = returnRequestRepository
                .countPendingApprovalRequests(pendingStatuses);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "pendingReturns", pendingReturns,
                "pendingCount", pendingCount
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get pending returns: " + e.getMessage()));
        }
    }

    /**
     * Approve return request (Admin only)
     */
    @PostMapping("/admin/{returnId}/approve")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> approveReturn(
            @PathVariable Long returnId,
            @Valid @RequestBody ApproveReturnRequest request,
            Authentication authentication) {
        
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            // Use ReturnService for approval
            ReturnService.ReturnApprovalResult result = returnService.approveReturn(
                returnId,
                userPrincipal.getUsername(),
                request.getIncludeShipping(),
                request.getApplyRestockingFee(),
                request.getApprovalNotes()
            );

            if (!result.isSuccess()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }

            // Generate return shipping label if needed
            if (request.getGenerateShippingLabel()) {
                generateReturnShippingLabel(result.getReturnRequest());
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", result.getMessage(),
                "refundAmount", result.getCalculation().getTotalRefund(),
                "status", result.getReturnRequest().getStatus()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to approve return: " + e.getMessage()));
        }
    }

    /**
     * Deny return request (Admin only)
     */
    @PostMapping("/admin/{returnId}/deny")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> denyReturn(
            @PathVariable Long returnId,
            @Valid @RequestBody DenyReturnRequest request,
            Authentication authentication) {
        
        try {
            ReturnRequest returnRequest = returnRequestRepository.findById(returnId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));

            if (!returnRequest.canBeDenied()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Return request cannot be denied in current status"));
            }

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            // Update return request
            returnRequest.updateStatus(ReturnRequest.ReturnStatus.DENIED, request.getDenialNotes());
            returnRequest.setDenialReason(request.getDenialReason());

            returnRequestRepository.save(returnRequest);

            // Send denial email to customer
            sendReturnDenialEmail(returnRequest);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Return request denied",
                "denialReason", request.getDenialReason()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to deny return: " + e.getMessage()));
        }
    }

    /**
     * Update return status (Admin only)
     */
    @PutMapping("/admin/{returnId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> updateReturnStatus(
            @PathVariable Long returnId,
            @Valid @RequestBody UpdateReturnStatusRequest request) {
        
        try {
            ReturnRequest returnRequest = returnRequestRepository.findById(returnId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));

            // Update status and tracking information
            returnRequest.updateStatus(request.getStatus(), request.getStatusNotes());
            
            if (request.getTrackingNumber() != null) {
                returnRequest.setReturnTrackingNumber(request.getTrackingNumber());
            }
            
            if (request.getCarrier() != null) {
                returnRequest.setReturnCarrier(request.getCarrier());
            }

            // Handle specific status updates
            switch (request.getStatus()) {
                case RECEIVED:
                    returnRequest.setReceivedAt(LocalDateTime.now());
                    break;
                case INSPECTING:
                    // Start quality inspection process
                    break;
                case INSPECTION_COMPLETE:
                    if (request.getConditionAssessment() != null) {
                        returnRequest.setConditionAssessment(request.getConditionAssessment());
                        returnRequest.setInspectionNotes(request.getInspectionNotes());
                        returnRequest.setInspectedAt(LocalDateTime.now());
                    }
                    break;
                case REFUND_PROCESSING:
                    // Process the actual refund
                    processReturnRefund(returnRequest);
                    break;
            }

            returnRequestRepository.save(returnRequest);

            // Send status update email to customer
            sendStatusUpdateEmail(returnRequest);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Return status updated successfully",
                "newStatus", returnRequest.getStatus(),
                "statusDescription", returnRequest.getDisplayStatus()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to update return status: " + e.getMessage()));
        }
    }

    /**
     * Get return dashboard statistics (Admin only)
     */
    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MANAGER')")
    public ResponseEntity<Map<String, Object>> getReturnDashboard() {
        try {
            ReturnService.ReturnDashboardStats stats = returnService.getReturnDashboardStats();
            
            if (stats.getErrorMessage() != null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", stats.getErrorMessage()));
            }

            return ResponseEntity.ok(Map.of(
                "success", true,
                "totalReturns", stats.getTotalReturns(),
                "totalRefunds", stats.getTotalRefunds(),
                "averageRefund", stats.getAverageRefund(),
                "pendingApprovals", stats.getPendingApprovals(),
                "statusBreakdown", stats.getStatusBreakdown(),
                "reasonBreakdown", stats.getReasonBreakdown(),
                "periodDays", stats.getPeriodDays()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get dashboard stats: " + e.getMessage()));
        }
    }

    // Helper Methods
    private Map<String, Object> buildReturnTrackingInfo(ReturnRequest returnRequest) {
        Map<String, Object> trackingInfo = new HashMap<>();
        
        trackingInfo.put("rmaNumber", returnRequest.getRmaNumber());
        trackingInfo.put("status", returnRequest.getStatus());
        trackingInfo.put("statusDescription", returnRequest.getDisplayStatus());
        trackingInfo.put("returnReason", returnRequest.getDisplayReason());
        trackingInfo.put("submittedDate", returnRequest.getCreatedAt());
        trackingInfo.put("lastUpdated", returnRequest.getStatusUpdatedAt());
        trackingInfo.put("returnDeadline", returnRequest.getReturnDeadline());
        trackingInfo.put("daysUntilDeadline", returnRequest.getDaysUntilDeadline());
        trackingInfo.put("isExpired", returnRequest.isExpired());
        trackingInfo.put("estimatedRefund", returnRequest.getEstimatedRefund());
        trackingInfo.put("trackingNumber", returnRequest.getReturnTrackingNumber());
        trackingInfo.put("carrier", returnRequest.getReturnCarrier());
        trackingInfo.put("orderNumber", returnRequest.getOrder().getOrderNumber());
        
        return trackingInfo;
    }

    private void sendReturnDenialEmail(ReturnRequest returnRequest) {
        // TODO: Implement email sending for denial
        // emailService.sendReturnDenialEmail(returnRequest);
    }

    private void generateReturnShippingLabel(ReturnRequest returnRequest) {
        // TODO: Integrate with shipping service to generate return label
        // shippingService.generateReturnLabel(returnRequest);
    }

    private void processReturnRefund(ReturnRequest returnRequest) {
        // Use ReturnService for refund processing
        ReturnService.ReturnRefundResult result = returnService.processReturnRefund(returnRequest.getId());
        if (!result.isSuccess()) {
            System.err.println("Failed to process refund: " + result.getMessage());
        }
    }

    // Request DTOs
    @Data
    public static class SubmitReturnRequest {
        @NotNull(message = "Order ID is required")
        private Long orderId;
        
        private Long orderItemId; // Optional - null means entire order return
        
        @NotBlank(message = "Customer email is required")
        @Email(message = "Valid email is required")
        private String customerEmail;
        
        private String customerName;
        private String customerPhone;
        
        @NotNull(message = "Return reason is required")
        private ReturnRequest.ReturnReason returnReason;
        
        private String returnDescription;
        
        @Min(value = 1, message = "Return quantity must be at least 1")
        private Integer returnQuantity = 1;
        
        private Boolean consumerRightsAcknowledged = false;
        private Boolean hygieneComplianceConfirmed = false;
        private Boolean originalPackagingIntact = false;
        
        private List<String> photoUrls;
    }

    @Data
    public static class ApproveReturnRequest {
        private String approvalNotes;
        private Boolean includeShipping = false;
        private Boolean applyRestockingFee = false;
        private Boolean generateShippingLabel = true;
    }

    @Data
    public static class DenyReturnRequest {
        @NotBlank(message = "Denial reason is required")
        private String denialReason;
        
        private String denialNotes;
    }

    @Data
    public static class UpdateReturnStatusRequest {
        @NotNull(message = "Status is required")
        private ReturnRequest.ReturnStatus status;
        
        private String statusNotes;
        private String trackingNumber;
        private String carrier;
        private ReturnRequest.ConditionAssessment conditionAssessment;
        private String inspectionNotes;
    }
}