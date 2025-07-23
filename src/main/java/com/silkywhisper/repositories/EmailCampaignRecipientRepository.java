package com.silkywhisper.repositories;

import com.silkywhisper.models.EmailCampaignRecipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for EmailCampaignRecipient entity
 */
@Repository
public interface EmailCampaignRecipientRepository extends JpaRepository<EmailCampaignRecipient, Long> {

    // Campaign-specific queries
    List<EmailCampaignRecipient> findByCampaignId(Long campaignId);
    
    Page<EmailCampaignRecipient> findByCampaignId(Long campaignId, Pageable pageable);
    
    Optional<EmailCampaignRecipient> findByCampaignIdAndEmail(Long campaignId, String email);
    
    Optional<EmailCampaignRecipient> findByCampaignIdAndUserId(Long campaignId, Long userId);
    
    // Status-based queries
    List<EmailCampaignRecipient> findByStatus(EmailCampaignRecipient.DeliveryStatus status);
    
    List<EmailCampaignRecipient> findByCampaignIdAndStatus(Long campaignId, EmailCampaignRecipient.DeliveryStatus status);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.status = 'PENDING'")
    List<EmailCampaignRecipient> findPendingRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.status = 'DELIVERED'")
    List<EmailCampaignRecipient> findDeliveredRecipients(@Param("campaignId") Long campaignId);
    
    // Engagement tracking
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.openCount > 0")
    List<EmailCampaignRecipient> findOpenedRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.clickCount > 0")
    List<EmailCampaignRecipient> findClickedRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND (ecr.openCount > 0 OR ecr.clickCount > 0)")
    List<EmailCampaignRecipient> findEngagedRecipients(@Param("campaignId") Long campaignId);
    
    // User-specific queries
    List<EmailCampaignRecipient> findByUserId(Long userId);
    
    List<EmailCampaignRecipient> findByEmail(String email);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.email = :email ORDER BY ecr.sentAt DESC")
    List<EmailCampaignRecipient> findRecentCampaignsForEmail(@Param("email") String email);
    
    // Bounce and failure analysis
    List<EmailCampaignRecipient> findByBounceType(EmailCampaignRecipient.BounceType bounceType);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.status = 'BOUNCED' AND ecr.bounceType = 'HARD_BOUNCE'")
    List<EmailCampaignRecipient> findHardBounces();
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.status = 'FAILED' AND ecr.errorMessage IS NOT NULL")
    List<EmailCampaignRecipient> findFailedDeliveries();
    
    // Time-based queries
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.sentAt BETWEEN :startDate AND :endDate")
    List<EmailCampaignRecipient> findSentBetween(@Param("startDate") LocalDateTime startDate, 
                                                @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.openedAt >= :sinceDate")
    List<EmailCampaignRecipient> findOpenedSince(@Param("sinceDate") LocalDateTime sinceDate);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.clickedAt >= :sinceDate")
    List<EmailCampaignRecipient> findClickedSince(@Param("sinceDate") LocalDateTime sinceDate);
    
    // Campaign performance statistics
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId")
    Long countTotalRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.status = 'DELIVERED'")
    Long countDeliveredRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.openCount > 0")
    Long countOpenedRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.clickCount > 0")
    Long countClickedRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.status = 'BOUNCED'")
    Long countBouncedRecipients(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.unsubscribedAt IS NOT NULL")
    Long countUnsubscribedRecipients(@Param("campaignId") Long campaignId);
    
    // Revenue attribution
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.attributedRevenue IS NOT NULL AND ecr.attributedRevenue > 0")
    List<EmailCampaignRecipient> findRevenueGeneratingRecipients();
    
    @Query("SELECT SUM(ecr.attributedRevenue) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId")
    java.math.BigDecimal getTotalAttributedRevenue(@Param("campaignId") Long campaignId);
    
    @Query("SELECT COUNT(ecr) FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.attributedOrderId IS NOT NULL")
    Long countAttributedOrders(@Param("campaignId") Long campaignId);
    
    // A/B Testing analysis
    List<EmailCampaignRecipient> findByAbTestVariant(String variant);
    
    @Query("SELECT ecr.abTestVariant, COUNT(ecr), " +
           "SUM(CASE WHEN ecr.openCount > 0 THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN ecr.clickCount > 0 THEN 1 ELSE 0 END) " +
           "FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.abTestVariant IS NOT NULL " +
           "GROUP BY ecr.abTestVariant")
    List<Object[]> getAbTestResults(@Param("campaignId") Long campaignId);
    
    // Geographic analysis
    @Query("SELECT ecr.province, COUNT(ecr), " +
           "SUM(CASE WHEN ecr.openCount > 0 THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN ecr.clickCount > 0 THEN 1 ELSE 0 END) " +
           "FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.province IS NOT NULL " +
           "GROUP BY ecr.province")
    List<Object[]> getPerformanceByProvince(@Param("campaignId") Long campaignId);
    
    // Customer segment analysis
    @Query("SELECT ecr.customerSegment, COUNT(ecr), AVG(ecr.openCount), AVG(ecr.clickCount) " +
           "FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.customerSegment IS NOT NULL " +
           "GROUP BY ecr.customerSegment")
    List<Object[]> getPerformanceBySegment(@Param("campaignId") Long campaignId);
    
    // Language analysis
    @Query("SELECT ecr.languageSent, COUNT(ecr), " +
           "SUM(CASE WHEN ecr.openCount > 0 THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN ecr.clickCount > 0 THEN 1 ELSE 0 END) " +
           "FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId " +
           "GROUP BY ecr.languageSent")
    List<Object[]> getPerformanceByLanguage(@Param("campaignId") Long campaignId);
    
    // Top performers
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId ORDER BY ecr.openCount DESC")
    List<EmailCampaignRecipient> findTopOpeners(@Param("campaignId") Long campaignId, Pageable pageable);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId ORDER BY ecr.clickCount DESC")
    List<EmailCampaignRecipient> findTopClickers(@Param("campaignId") Long campaignId, Pageable pageable);
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.attributedRevenue IS NOT NULL ORDER BY ecr.attributedRevenue DESC")
    List<EmailCampaignRecipient> findTopRevenueGenerators(Pageable pageable);
    
    // Timing analysis
    @Query("SELECT HOUR(ecr.openedAt), COUNT(ecr) FROM EmailCampaignRecipient ecr " +
           "WHERE ecr.campaignId = :campaignId AND ecr.openedAt IS NOT NULL " +
           "GROUP BY HOUR(ecr.openedAt) ORDER BY HOUR(ecr.openedAt)")
    List<Object[]> getOpensByHour(@Param("campaignId") Long campaignId);
    
    @Query("SELECT DATE(ecr.openedAt), COUNT(ecr) FROM EmailCampaignRecipient ecr " +
           "WHERE ecr.campaignId = :campaignId AND ecr.openedAt IS NOT NULL " +
           "GROUP BY DATE(ecr.openedAt) ORDER BY DATE(ecr.openedAt)")
    List<Object[]> getOpensByDay(@Param("campaignId") Long campaignId);
    
    // Repeat engagement
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.openCount > 1 ORDER BY ecr.openCount DESC")
    List<EmailCampaignRecipient> findMultipleOpeners();
    
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.clickCount > 1 ORDER BY ecr.clickCount DESC")
    List<EmailCampaignRecipient> findMultipleClickers();
    
    // Email client analysis (if tracked)
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.campaignId = :campaignId AND ecr.firstOpenedAt IS NOT NULL ORDER BY ecr.firstOpenedAt ASC")
    List<EmailCampaignRecipient> findFirstOpeners(@Param("campaignId") Long campaignId);
    
    // Bulk operations
    @Query("UPDATE EmailCampaignRecipient ecr SET ecr.status = :newStatus WHERE ecr.campaignId = :campaignId AND ecr.status = :currentStatus")
    int bulkUpdateStatus(@Param("campaignId") Long campaignId, 
                        @Param("currentStatus") EmailCampaignRecipient.DeliveryStatus currentStatus,
                        @Param("newStatus") EmailCampaignRecipient.DeliveryStatus newStatus);
    
    // Cleanup and maintenance
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE ecr.sentAt < :cutoffDate AND ecr.status = 'PENDING'")
    List<EmailCampaignRecipient> findStuckPendingRecipients(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // Cross-campaign analysis for individual recipients
    @Query("SELECT ecr.email, COUNT(DISTINCT ecr.campaignId), " +
           "SUM(ecr.openCount), SUM(ecr.clickCount), SUM(ecr.attributedRevenue) " +
           "FROM EmailCampaignRecipient ecr " +
           "GROUP BY ecr.email " +
           "HAVING COUNT(DISTINCT ecr.campaignId) > 1 " +
           "ORDER BY SUM(ecr.attributedRevenue) DESC")
    List<Object[]> findCrosssCampaignPerformance();
    
    // Search functionality
    @Query("SELECT ecr FROM EmailCampaignRecipient ecr WHERE " +
           "ecr.campaignId = :campaignId AND (" +
           "LOWER(ecr.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ecr.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ecr.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<EmailCampaignRecipient> searchRecipients(@Param("campaignId") Long campaignId, 
                                                 @Param("searchTerm") String searchTerm, 
                                                 Pageable pageable);
}