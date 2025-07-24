package com.silkywhisper.repositories;

import com.silkywhisper.models.ReturnRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Return Request management in Silky Whisper Shop
 * Handles return request queries with Canadian compliance tracking
 */
@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    // Basic queries
    Optional<ReturnRequest> findByRmaNumber(String rmaNumber);
    
    List<ReturnRequest> findByOrderId(Long orderId);
    
    List<ReturnRequest> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);
    
    Page<ReturnRequest> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail, Pageable pageable);

    // Status-based queries
    List<ReturnRequest> findByStatus(ReturnRequest.ReturnStatus status);
    
    Page<ReturnRequest> findByStatusOrderByCreatedAtDesc(ReturnRequest.ReturnStatus status, Pageable pageable);
    
    List<ReturnRequest> findByStatusIn(List<ReturnRequest.ReturnStatus> statuses);

    // Return reason queries
    List<ReturnRequest> findByReturnReason(ReturnRequest.ReturnReason returnReason);
    
    Page<ReturnRequest> findByReturnReasonOrderByCreatedAtDesc(ReturnRequest.ReturnReason returnReason, Pageable pageable);

    // Time-based queries
    List<ReturnRequest> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    Page<ReturnRequest> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    List<ReturnRequest> findByReturnDeadlineBefore(LocalDateTime deadline);
    
    // Urgent return requests (near deadline)
    @Query("SELECT r FROM ReturnRequest r WHERE r.returnDeadline IS NOT NULL AND r.returnDeadline <= :urgentDate AND r.status NOT IN :excludedStatuses")
    List<ReturnRequest> findUrgentReturnRequests(@Param("urgentDate") LocalDateTime urgentDate, 
                                                @Param("excludedStatuses") List<ReturnRequest.ReturnStatus> excludedStatuses);

    // Complex queries for admin dashboard
    @Query("SELECT r FROM ReturnRequest r WHERE " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:returnReason IS NULL OR r.returnReason = :returnReason) AND " +
           "(:customerEmail IS NULL OR LOWER(r.customerEmail) LIKE LOWER(CONCAT('%', :customerEmail, '%'))) AND " +
           "(:startDate IS NULL OR r.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR r.createdAt <= :endDate)")
    Page<ReturnRequest> findReturnRequestsWithFilters(
        @Param("status") ReturnRequest.ReturnStatus status,
        @Param("returnReason") ReturnRequest.ReturnReason returnReason,
        @Param("customerEmail") String customerEmail,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );

    // Search functionality
    @Query("SELECT r FROM ReturnRequest r WHERE " +
           "LOWER(r.rmaNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(r.customerEmail) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(r.customerName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "CAST(r.order.orderNumber AS string) LIKE CONCAT('%', :searchTerm, '%')")
    Page<ReturnRequest> searchReturnRequests(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Statistics queries
    @Query("SELECT COUNT(r) FROM ReturnRequest r WHERE r.status = :status")
    Long countByStatus(@Param("status") ReturnRequest.ReturnStatus status);
    
    @Query("SELECT r.status, COUNT(r) FROM ReturnRequest r GROUP BY r.status")
    List<Object[]> getReturnRequestStatusStats();
    
    @Query("SELECT r.returnReason, COUNT(r) FROM ReturnRequest r GROUP BY r.returnReason")
    List<Object[]> getReturnRequestReasonStats();

    // Analytics queries
    @Query("SELECT COUNT(r) FROM ReturnRequest r WHERE r.createdAt BETWEEN :startDate AND :endDate")
    Long countReturnRequestsInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT SUM(r.refundAmount) FROM ReturnRequest r WHERE r.refundProcessedAt BETWEEN :startDate AND :endDate AND r.refundAmount IS NOT NULL")
    BigDecimal getTotalRefundsInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT AVG(r.refundAmount) FROM ReturnRequest r WHERE r.refundAmount IS NOT NULL AND r.refundAmount > 0")
    BigDecimal getAverageRefundAmount();

    // Pending approval queries
    @Query("SELECT r FROM ReturnRequest r WHERE r.status IN :pendingStatuses ORDER BY r.createdAt ASC")
    List<ReturnRequest> findPendingApprovalRequests(@Param("pendingStatuses") List<ReturnRequest.ReturnStatus> pendingStatuses);
    
    @Query("SELECT COUNT(r) FROM ReturnRequest r WHERE r.status IN :pendingStatuses")
    Long countPendingApprovalRequests(@Param("pendingStatuses") List<ReturnRequest.ReturnStatus> pendingStatuses);

    // Quality inspection queries
    @Query("SELECT r FROM ReturnRequest r WHERE r.status = :status AND r.conditionAssessment IS NULL")
    List<ReturnRequest> findAwaitingInspection(@Param("status") ReturnRequest.ReturnStatus status);
    
    @Query("SELECT r FROM ReturnRequest r WHERE r.conditionAssessment = :condition")
    List<ReturnRequest> findByConditionAssessment(@Param("condition") ReturnRequest.ConditionAssessment condition);

    // Refund processing queries
    @Query("SELECT r FROM ReturnRequest r WHERE r.status = :status AND r.refundProcessedAt IS NULL")
    List<ReturnRequest> findAwaitingRefundProcessing(@Param("status") ReturnRequest.ReturnStatus status);
    
    @Query("SELECT r FROM ReturnRequest r WHERE r.refundProcessedAt BETWEEN :startDate AND :endDate")
    List<ReturnRequest> findRefundsProcessedInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Adult product specific queries
    @Query("SELECT r FROM ReturnRequest r JOIN r.order o WHERE o.requiresAgeVerification = true")
    List<ReturnRequest> findAdultProductReturns();
    
    @Query("SELECT r FROM ReturnRequest r JOIN r.order o WHERE o.requiresAgeVerification = true AND r.hygieneComplianceConfirmed = false AND r.status IN :activeStatuses")
    List<ReturnRequest> findAdultProductReturnsRequiringHygieneConfirmation(@Param("activeStatuses") List<ReturnRequest.ReturnStatus> activeStatuses);

    // Expired returns
    @Query("SELECT r FROM ReturnRequest r WHERE r.returnDeadline < :currentDate AND r.status IN :activeStatuses")
    List<ReturnRequest> findExpiredReturnRequests(@Param("currentDate") LocalDateTime currentDate, 
                                                 @Param("activeStatuses") List<ReturnRequest.ReturnStatus> activeStatuses);

    // Communication tracking
    @Query("SELECT r FROM ReturnRequest r WHERE r.lastCommunicationAt IS NULL OR r.lastCommunicationAt < :cutoffDate")
    List<ReturnRequest> findReturnRequestsNeedingFollowUp(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Inventory management
    @Query("SELECT r FROM ReturnRequest r WHERE r.status = :status AND r.inventoryRestocked = false")
    List<ReturnRequest> findReturnRequestsNeedingInventoryRestock(@Param("status") ReturnRequest.ReturnStatus status);

    // Canadian compliance queries
    @Query("SELECT r FROM ReturnRequest r WHERE r.consumerRightsAcknowledged = false AND r.status IN :activeStatuses")
    List<ReturnRequest> findReturnRequestsNeedingConsumerRightsAcknowledgment(@Param("activeStatuses") List<ReturnRequest.ReturnStatus> activeStatuses);

    // Recent activity
    @Query("SELECT r FROM ReturnRequest r WHERE r.statusUpdatedAt >= :recentDate ORDER BY r.statusUpdatedAt DESC")
    List<ReturnRequest> findRecentlyUpdatedReturnRequests(@Param("recentDate") LocalDateTime recentDate);
    
    // Top-level dashboard query
    @Query("SELECT " +
           "COUNT(CASE WHEN r.status = 'REQUESTED' THEN 1 END) as newRequests, " +
           "COUNT(CASE WHEN r.status = 'UNDER_REVIEW' THEN 1 END) as underReview, " +
           "COUNT(CASE WHEN r.status = 'APPROVED' THEN 1 END) as approved, " +
           "COUNT(CASE WHEN r.status = 'RECEIVED' THEN 1 END) as received, " +
           "COUNT(CASE WHEN r.status = 'INSPECTING' THEN 1 END) as inspecting, " +
           "COUNT(CASE WHEN r.status = 'REFUND_PROCESSING' THEN 1 END) as refundProcessing " +
           "FROM ReturnRequest r WHERE r.createdAt >= :startDate")
    Object[] getReturnRequestDashboardStats(@Param("startDate") LocalDateTime startDate);

    // Performance queries with proper indexing
    @Query("SELECT r FROM ReturnRequest r WHERE r.rmaNumber = :rmaNumber", 
           nativeQuery = false) // Uses idx_return_request_rma index
    Optional<ReturnRequest> findByRmaNumberOptimized(@Param("rmaNumber") String rmaNumber);
    
    @Query("SELECT r FROM ReturnRequest r WHERE r.order.id = :orderId", 
           nativeQuery = false) // Uses idx_return_request_order index
    List<ReturnRequest> findByOrderIdOptimized(@Param("orderId") Long orderId);
}