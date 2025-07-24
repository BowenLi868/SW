package com.silkywhisper.services;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.OrderItem;
import com.silkywhisper.models.ReturnRequest;
import com.silkywhisper.repositories.ReturnRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Return Service for Silky Whisper Shop
 * Integrates ReturnRequest with RefundService for comprehensive return management
 * Handles Canadian compliance and return policy enforcement
 */
@Service
@Transactional
public class ReturnService {

    @Autowired
    private ReturnRequestRepository returnRequestRepository;
    
    @Autowired
    private RefundService refundService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private NotificationService notificationService;

    /**
     * Process return request and integrate with refund system
     */
    @Transactional
    public ReturnProcessingResult processReturnRequest(ReturnRequest returnRequest) {
        try {
            // Validate return request
            ReturnValidationResult validation = validateReturnRequest(returnRequest);
            if (!validation.isValid()) {
                return ReturnProcessingResult.failed(validation.getErrorMessage());
            }

            // Check eligibility using RefundService
            RefundService.ReturnEligibilityResult eligibility = refundService.checkReturnEligibility(
                returnRequest.getOrder().getId(),
                returnRequest.getOrderItem() != null ? returnRequest.getOrderItem().getId() : null
            );

            if (!eligibility.isEligible()) {
                return ReturnProcessingResult.failed("Return not eligible: " + String.join(", ", eligibility.getIssues()));
            }

            // Save the return request
            returnRequest.setReturnDeadline(eligibility.getReturnDeadline());
            returnRequest = returnRequestRepository.save(returnRequest);

            // Send confirmation email
            sendReturnRequestConfirmation(returnRequest);

            return ReturnProcessingResult.successful(returnRequest, "Return request processed successfully");

        } catch (Exception e) {
            return ReturnProcessingResult.failed("Failed to process return request: " + e.getMessage());
        }
    }

    /**
     * Approve return request and calculate refund
     */
    @Transactional
    public ReturnApprovalResult approveReturn(Long returnRequestId, String approvedBy, 
                                            boolean includeShipping, boolean applyRestockingFee, 
                                            String approvalNotes) {
        try {
            ReturnRequest returnRequest = returnRequestRepository.findById(returnRequestId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));

            if (!returnRequest.canBeApproved()) {
                return ReturnApprovalResult.failed("Return request cannot be approved in current status");
            }

            // Calculate refund amount using RefundService
            RefundService.RefundCalculation calculation = refundService.calculateRefundAmount(
                returnRequest.getOrder().getId(),
                null, // TODO: Convert to RefundItemRequest if needed
                includeShipping,
                applyRestockingFee
            );

            // Update return request
            returnRequest.updateStatus(ReturnRequest.ReturnStatus.APPROVED, approvalNotes);
            returnRequest.setApprovedBy(approvedBy);
            returnRequest.setApprovedAt(LocalDateTime.now());
            returnRequest.setRefundAmount(calculation.getTotalRefund());
            returnRequest.setIncludeShipping(includeShipping);
            returnRequest.setApplyRestockingFee(applyRestockingFee);
            returnRequest.setRestockingFee(calculation.getRestockingFee());

            returnRequestRepository.save(returnRequest);

            // Send approval email
            sendReturnApprovalEmail(returnRequest);

            return ReturnApprovalResult.successful(returnRequest, calculation, "Return approved successfully");

        } catch (Exception e) {
            return ReturnApprovalResult.failed("Failed to approve return: " + e.getMessage());
        }
    }

    /**
     * Process actual refund for approved return
     */
    @Transactional
    public ReturnRefundResult processReturnRefund(Long returnRequestId) {
        try {
            ReturnRequest returnRequest = returnRequestRepository.findById(returnRequestId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));

            if (returnRequest.getStatus() != ReturnRequest.ReturnStatus.INSPECTION_COMPLETE &&
                returnRequest.getStatus() != ReturnRequest.ReturnStatus.REFUND_PROCESSING) {
                return ReturnRefundResult.failed("Return is not ready for refund processing");
            }

            // Process refund using RefundService
            RefundService.RefundResult refundResult = refundService.processFullRefund(
                returnRequest.getOrder().getId(),
                "Return refund - RMA: " + returnRequest.getRmaNumber(),
                returnRequest.getIncludeShipping()
            );

            if (refundResult.isSuccess()) {
                // Update return request
                returnRequest.updateStatus(ReturnRequest.ReturnStatus.REFUND_PROCESSED, "Refund completed");
                returnRequest.setRefundProcessedAt(LocalDateTime.now());
                returnRequest.setRefundTransactionId(refundResult.getTransactionId());
                returnRequest.setRefundGateway("PAYMENT_GATEWAY");

                returnRequestRepository.save(returnRequest);

                // Send refund confirmation email
                sendRefundProcessedEmail(returnRequest);

                return ReturnRefundResult.successful(returnRequest, refundResult, "Refund processed successfully");
            } else {
                return ReturnRefundResult.failed("Refund processing failed: " + refundResult.getMessage());
            }

        } catch (Exception e) {
            return ReturnRefundResult.failed("Failed to process refund: " + e.getMessage());
        }
    }

    /**
     * Update return status with notifications
     */
    @Transactional
    public ReturnStatusUpdateResult updateReturnStatus(Long returnRequestId, 
                                                      ReturnRequest.ReturnStatus newStatus, 
                                                      String statusNotes) {
        try {
            ReturnRequest returnRequest = returnRequestRepository.findById(returnRequestId)
                .orElseThrow(() -> new RuntimeException("Return request not found"));

            ReturnRequest.ReturnStatus oldStatus = returnRequest.getStatus();
            returnRequest.updateStatus(newStatus, statusNotes);

            // Handle specific status transitions
            switch (newStatus) {
                case RECEIVED:
                    returnRequest.setReceivedAt(LocalDateTime.now());
                    break;
                case INSPECTION_COMPLETE:
                    returnRequest.setInspectedAt(LocalDateTime.now());
                    break;
                case REFUND_PROCESSING:
                    // Trigger refund processing
                    processReturnRefund(returnRequestId);
                    break;
                case COMPLETED:
                    returnRequest.setInventoryRestocked(true);
                    returnRequest.setRestockedAt(LocalDateTime.now());
                    break;
            }

            returnRequestRepository.save(returnRequest);

            // Send status update notification
            sendStatusUpdateNotification(returnRequest, oldStatus);

            return ReturnStatusUpdateResult.successful(returnRequest, "Status updated successfully");

        } catch (Exception e) {
            return ReturnStatusUpdateResult.failed("Failed to update status: " + e.getMessage());
        }
    }

    /**
     * Get return dashboard statistics
     */
    public ReturnDashboardStats getReturnDashboardStats() {
        try {
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
            
            // Get basic counts
            Long totalReturns = returnRequestRepository.countReturnRequestsInPeriod(
                thirtyDaysAgo, LocalDateTime.now()
            );
            BigDecimal totalRefunds = returnRequestRepository.getTotalRefundsInPeriod(
                thirtyDaysAgo, LocalDateTime.now()
            );
            BigDecimal averageRefund = returnRequestRepository.getAverageRefundAmount();

            // Get status breakdown
            List<Object[]> statusStats = returnRequestRepository.getReturnRequestStatusStats();
            List<Object[]> reasonStats = returnRequestRepository.getReturnRequestReasonStats();

            // Get pending counts
            List<ReturnRequest.ReturnStatus> pendingStatuses = List.of(
                ReturnRequest.ReturnStatus.REQUESTED,
                ReturnRequest.ReturnStatus.UNDER_REVIEW
            );
            Long pendingCount = returnRequestRepository.countPendingApprovalRequests(pendingStatuses);

            return ReturnDashboardStats.builder()
                .totalReturns(totalReturns != null ? totalReturns : 0L)
                .totalRefunds(totalRefunds != null ? totalRefunds : BigDecimal.ZERO)
                .averageRefund(averageRefund != null ? averageRefund : BigDecimal.ZERO)
                .pendingApprovals(pendingCount != null ? pendingCount : 0L)
                .statusBreakdown(statusStats)
                .reasonBreakdown(reasonStats)
                .periodDays(30)
                .build();

        } catch (Exception e) {
            return ReturnDashboardStats.builder()
                .errorMessage("Failed to get dashboard stats: " + e.getMessage())
                .build();
        }
    }

    // Private helper methods
    private ReturnValidationResult validateReturnRequest(ReturnRequest returnRequest) {
        if (returnRequest.getOrder() == null) {
            return ReturnValidationResult.invalid("Order is required");
        }

        if (returnRequest.getCustomerEmail() == null || returnRequest.getCustomerEmail().trim().isEmpty()) {
            return ReturnValidationResult.invalid("Customer email is required");
        }

        if (returnRequest.getReturnReason() == null) {
            return ReturnValidationResult.invalid("Return reason is required");
        }

        if (returnRequest.getReturnQuantity() == null || returnRequest.getReturnQuantity() <= 0) {
            return ReturnValidationResult.invalid("Valid return quantity is required");
        }

        return ReturnValidationResult.valid();
    }

    private void sendReturnRequestConfirmation(ReturnRequest returnRequest) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("rmaNumber", returnRequest.getRmaNumber());
            templateData.put("orderNumber", returnRequest.getOrder().getOrderNumber());
            templateData.put("returnReason", returnRequest.getDisplayReason());
            templateData.put("customerName", returnRequest.getCustomerName());
            templateData.put("submissionDate", returnRequest.getCreatedAt());
            templateData.put("returnDeadline", returnRequest.getReturnDeadline());

            emailService.sendTemplate(
                returnRequest.getCustomerEmail(),
                "return-request-confirmation",
                "Return Request Confirmation - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send return confirmation email: " + e.getMessage());
        }
    }

    private void sendReturnApprovalEmail(ReturnRequest returnRequest) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("rmaNumber", returnRequest.getRmaNumber());
            templateData.put("orderNumber", returnRequest.getOrder().getOrderNumber());
            templateData.put("customerName", returnRequest.getCustomerName());
            templateData.put("refundAmount", returnRequest.getRefundAmount());
            templateData.put("approvalDate", returnRequest.getApprovedAt());

            emailService.sendTemplate(
                returnRequest.getCustomerEmail(),
                "return-approved",
                "Return Request Approved - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send return approval email: " + e.getMessage());
        }
    }

    private void sendRefundProcessedEmail(ReturnRequest returnRequest) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("rmaNumber", returnRequest.getRmaNumber());
            templateData.put("orderNumber", returnRequest.getOrder().getOrderNumber());
            templateData.put("customerName", returnRequest.getCustomerName());
            templateData.put("refundAmount", returnRequest.getRefundAmount());
            templateData.put("refundDate", returnRequest.getRefundProcessedAt());
            templateData.put("transactionId", returnRequest.getRefundTransactionId());

            emailService.sendTemplate(
                returnRequest.getCustomerEmail(),
                "refund-processed",
                "Refund Processed - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send refund processed email: " + e.getMessage());
        }
    }

    private void sendStatusUpdateNotification(ReturnRequest returnRequest, ReturnRequest.ReturnStatus oldStatus) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("rmaNumber", returnRequest.getRmaNumber());
            templateData.put("orderNumber", returnRequest.getOrder().getOrderNumber());
            templateData.put("customerName", returnRequest.getCustomerName());
            templateData.put("oldStatus", oldStatus.getDescription());
            templateData.put("newStatus", returnRequest.getDisplayStatus());
            templateData.put("statusNotes", returnRequest.getStatusNotes());
            templateData.put("updateDate", returnRequest.getStatusUpdatedAt());

            emailService.sendTemplate(
                returnRequest.getCustomerEmail(),
                "return-status-update",
                "Return Status Update - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send status update email: " + e.getMessage());
        }
    }

    // Result classes
    public static class ReturnProcessingResult {
        private boolean success;
        private ReturnRequest returnRequest;
        private String message;

        private ReturnProcessingResult(boolean success, ReturnRequest returnRequest, String message) {
            this.success = success;
            this.returnRequest = returnRequest;
            this.message = message;
        }

        public static ReturnProcessingResult successful(ReturnRequest returnRequest, String message) {
            return new ReturnProcessingResult(true, returnRequest, message);
        }

        public static ReturnProcessingResult failed(String message) {
            return new ReturnProcessingResult(false, null, message);
        }

        public boolean isSuccess() { return success; }
        public ReturnRequest getReturnRequest() { return returnRequest; }
        public String getMessage() { return message; }
    }

    public static class ReturnApprovalResult {
        private boolean success;
        private ReturnRequest returnRequest;
        private RefundService.RefundCalculation calculation;
        private String message;

        private ReturnApprovalResult(boolean success, ReturnRequest returnRequest, 
                                   RefundService.RefundCalculation calculation, String message) {
            this.success = success;
            this.returnRequest = returnRequest;
            this.calculation = calculation;
            this.message = message;
        }

        public static ReturnApprovalResult successful(ReturnRequest returnRequest, 
                                                    RefundService.RefundCalculation calculation, String message) {
            return new ReturnApprovalResult(true, returnRequest, calculation, message);
        }

        public static ReturnApprovalResult failed(String message) {
            return new ReturnApprovalResult(false, null, null, message);
        }

        public boolean isSuccess() { return success; }
        public ReturnRequest getReturnRequest() { return returnRequest; }
        public RefundService.RefundCalculation getCalculation() { return calculation; }
        public String getMessage() { return message; }
    }

    public static class ReturnRefundResult {
        private boolean success;
        private ReturnRequest returnRequest;
        private RefundService.RefundResult refundResult;
        private String message;

        private ReturnRefundResult(boolean success, ReturnRequest returnRequest, 
                                 RefundService.RefundResult refundResult, String message) {
            this.success = success;
            this.returnRequest = returnRequest;
            this.refundResult = refundResult;
            this.message = message;
        }

        public static ReturnRefundResult successful(ReturnRequest returnRequest, 
                                                  RefundService.RefundResult refundResult, String message) {
            return new ReturnRefundResult(true, returnRequest, refundResult, message);
        }

        public static ReturnRefundResult failed(String message) {
            return new ReturnRefundResult(false, null, null, message);
        }

        public boolean isSuccess() { return success; }
        public ReturnRequest getReturnRequest() { return returnRequest; }
        public RefundService.RefundResult getRefundResult() { return refundResult; }
        public String getMessage() { return message; }
    }

    public static class ReturnStatusUpdateResult {
        private boolean success;
        private ReturnRequest returnRequest;
        private String message;

        private ReturnStatusUpdateResult(boolean success, ReturnRequest returnRequest, String message) {
            this.success = success;
            this.returnRequest = returnRequest;
            this.message = message;
        }

        public static ReturnStatusUpdateResult successful(ReturnRequest returnRequest, String message) {
            return new ReturnStatusUpdateResult(true, returnRequest, message);
        }

        public static ReturnStatusUpdateResult failed(String message) {
            return new ReturnStatusUpdateResult(false, null, message);
        }

        public boolean isSuccess() { return success; }
        public ReturnRequest getReturnRequest() { return returnRequest; }
        public String getMessage() { return message; }
    }

    public static class ReturnValidationResult {
        private boolean valid;
        private String errorMessage;

        private ReturnValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ReturnValidationResult valid() {
            return new ReturnValidationResult(true, null);
        }

        public static ReturnValidationResult invalid(String errorMessage) {
            return new ReturnValidationResult(false, errorMessage);
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class ReturnDashboardStats {
        private Long totalReturns;
        private BigDecimal totalRefunds;
        private BigDecimal averageRefund;
        private Long pendingApprovals;
        private List<Object[]> statusBreakdown;
        private List<Object[]> reasonBreakdown;
        private int periodDays;
        private String errorMessage;

        private ReturnDashboardStats() {}

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private ReturnDashboardStats stats = new ReturnDashboardStats();

            public Builder totalReturns(Long totalReturns) { stats.totalReturns = totalReturns; return this; }
            public Builder totalRefunds(BigDecimal totalRefunds) { stats.totalRefunds = totalRefunds; return this; }
            public Builder averageRefund(BigDecimal averageRefund) { stats.averageRefund = averageRefund; return this; }
            public Builder pendingApprovals(Long pendingApprovals) { stats.pendingApprovals = pendingApprovals; return this; }
            public Builder statusBreakdown(List<Object[]> statusBreakdown) { stats.statusBreakdown = statusBreakdown; return this; }
            public Builder reasonBreakdown(List<Object[]> reasonBreakdown) { stats.reasonBreakdown = reasonBreakdown; return this; }
            public Builder periodDays(int periodDays) { stats.periodDays = periodDays; return this; }
            public Builder errorMessage(String errorMessage) { stats.errorMessage = errorMessage; return this; }

            public ReturnDashboardStats build() { return stats; }
        }

        // Getters
        public Long getTotalReturns() { return totalReturns; }
        public BigDecimal getTotalRefunds() { return totalRefunds; }
        public BigDecimal getAverageRefund() { return averageRefund; }
        public Long getPendingApprovals() { return pendingApprovals; }
        public List<Object[]> getStatusBreakdown() { return statusBreakdown; }
        public List<Object[]> getReasonBreakdown() { return reasonBreakdown; }
        public int getPeriodDays() { return periodDays; }
        public String getErrorMessage() { return errorMessage; }
    }
}