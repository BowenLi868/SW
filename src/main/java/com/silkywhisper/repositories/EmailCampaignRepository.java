package com.silkywhisper.repositories;

import com.silkywhisper.models.EmailCampaign;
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
 * Repository interface for EmailCampaign entity
 */
@Repository
public interface EmailCampaignRepository extends JpaRepository<EmailCampaign, Long> {

    // Status-based queries
    List<EmailCampaign> findByStatus(EmailCampaign.CampaignStatus status);
    
    List<EmailCampaign> findByIsActiveTrue();
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status = 'DRAFT' ORDER BY ec.createdAt DESC")
    List<EmailCampaign> findDraftCampaigns();
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status = 'SCHEDULED' AND ec.scheduledAt <= :now")
    List<EmailCampaign> findCampaignsReadyToSend(@Param("now") LocalDateTime now);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status IN ('SENT', 'COMPLETED') ORDER BY ec.sentAt DESC")
    List<EmailCampaign> findSentCampaigns();
    
    // Campaign type queries
    List<EmailCampaign> findByCampaignType(EmailCampaign.CampaignType campaignType);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.campaignType = 'PROMOTIONAL' AND ec.isActive = true ORDER BY ec.createdAt DESC")
    List<EmailCampaign> findPromotionalCampaigns();
    
    // User/creator queries
    List<EmailCampaign> findByCreatedByUserId(Long userId);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.createdByUserId = :userId ORDER BY ec.createdAt DESC")
    Page<EmailCampaign> findCampaignsByCreator(@Param("userId") Long userId, Pageable pageable);
    
    // Recent campaigns for admin dashboard
    @Query("SELECT ec FROM EmailCampaign ec ORDER BY ec.createdAt DESC")
    Page<EmailCampaign> findRecentCampaigns(Pageable pageable);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.createdAt >= :startDate ORDER BY ec.createdAt DESC")
    List<EmailCampaign> findCampaignsCreatedSince(@Param("startDate") LocalDateTime startDate);
    
    // Template-based queries
    List<EmailCampaign> findByEmailTemplateId(Long templateId);
    
    // Search functionality
    @Query("SELECT ec FROM EmailCampaign ec WHERE " +
           "LOWER(ec.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ec.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ec.subjectLine) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<EmailCampaign> searchCampaigns(@Param("searchTerm") String searchTerm, Pageable pageable);
    
    // Performance and analytics
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.totalRecipients > 0 ORDER BY ec.openRate DESC NULLS LAST")
    List<EmailCampaign> findBestPerformingCampaigns(Pageable pageable);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.attributedRevenue IS NOT NULL AND ec.attributedRevenue > 0 ORDER BY ec.attributedRevenue DESC")
    List<EmailCampaign> findHighestRevenueCampaigns();
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.sentAt IS NOT NULL ORDER BY ec.sentAt DESC")
    List<EmailCampaign> findRecentlySentCampaigns(Pageable pageable);
    
    // A/B Testing
    List<EmailCampaign> findByParentCampaignId(Long parentCampaignId);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.isAbTest = true AND ec.parentCampaignId IS NULL")
    List<EmailCampaign> findAbTestParentCampaigns();
    
    // Targeting queries
    List<EmailCampaign> findByTargetAudience(EmailCampaign.TargetAudience targetAudience);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.includeProvinces LIKE %:province%")
    List<EmailCampaign> findCampaignsTargetingProvince(@Param("province") String province);
    
    // Language and localization
    List<EmailCampaign> findByPrimaryLanguage(String language);
    
    List<EmailCampaign> findByBilingualCampaignTrue();
    
    // Compliance queries
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.caslCompliant = false")
    List<EmailCampaign> findNonCompliantCampaigns();
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.adultContentCampaign = true AND ec.requiresAgeVerification = false")
    List<EmailCampaign> findAdultCampaignsWithoutAgeVerification();
    
    // Statistics and reporting
    @Query("SELECT COUNT(ec) FROM EmailCampaign ec WHERE ec.status = :status")
    Long countByStatus(@Param("status") EmailCampaign.CampaignStatus status);
    
    @Query("SELECT ec.campaignType, COUNT(ec) FROM EmailCampaign ec GROUP BY ec.campaignType")
    List<Object[]> getCampaignTypeStats();
    
    @Query("SELECT ec.status, COUNT(ec) FROM EmailCampaign ec GROUP BY ec.status")
    List<Object[]> getStatusStats();
    
    @Query("SELECT DATE(ec.createdAt), COUNT(ec) FROM EmailCampaign ec WHERE ec.createdAt >= :startDate GROUP BY DATE(ec.createdAt) ORDER BY DATE(ec.createdAt)")
    List<Object[]> getDailyCampaignStats(@Param("startDate") LocalDateTime startDate);
    
    // Performance metrics
    @Query("SELECT AVG(ec.openRate) FROM EmailCampaign ec WHERE ec.openRate IS NOT NULL")
    Double getAverageOpenRate();
    
    @Query("SELECT AVG(ec.clickRate) FROM EmailCampaign ec WHERE ec.clickRate IS NOT NULL")
    Double getAverageClickRate();
    
    @Query("SELECT SUM(ec.attributedRevenue) FROM EmailCampaign ec WHERE ec.attributedRevenue IS NOT NULL")
    java.math.BigDecimal getTotalAttributedRevenue();
    
    @Query("SELECT SUM(ec.totalRecipients) FROM EmailCampaign ec WHERE ec.status IN ('SENT', 'COMPLETED')")
    Long getTotalEmailsSent();
    
    // Scheduled campaigns management
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status = 'SCHEDULED' ORDER BY ec.scheduledAt ASC")
    List<EmailCampaign> findUpcomingScheduledCampaigns();
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status = 'SCHEDULED' AND ec.scheduledAt BETWEEN :start AND :end")
    List<EmailCampaign> findCampaignsScheduledBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    // Campaign health and monitoring
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.status = 'SENDING' AND ec.sentAt < :cutoffTime")
    List<EmailCampaign> findStuckSendingCampaigns(@Param("cutoffTime") LocalDateTime cutoffTime);
    
    @Query("SELECT ec FROM EmailCampaign ec WHERE ec.deliveryRate < :threshold AND ec.totalRecipients > :minRecipients")
    List<EmailCampaign> findCampaignsWithPoorDelivery(@Param("threshold") java.math.BigDecimal threshold, @Param("minRecipients") Integer minRecipients);
    
    // Advanced analytics
    @Query("SELECT ec.targetAudience, COUNT(ec), AVG(ec.openRate), AVG(ec.clickRate) " +
           "FROM EmailCampaign ec WHERE ec.openRate IS NOT NULL AND ec.clickRate IS NOT NULL " +
           "GROUP BY ec.targetAudience")
    List<Object[]> getPerformanceByTargetAudience();
    
    @Query("SELECT ec.campaignType, AVG(ec.attributedRevenue) " +
           "FROM EmailCampaign ec WHERE ec.attributedRevenue IS NOT NULL " +
           "GROUP BY ec.campaignType")
    List<Object[]> getRevenueByType();
    
    // Template usage analytics
    @Query("SELECT ec.emailTemplateId, COUNT(ec), AVG(ec.openRate) " +
           "FROM EmailCampaign ec WHERE ec.emailTemplateId IS NOT NULL " +
           "GROUP BY ec.emailTemplateId " +
           "ORDER BY COUNT(ec) DESC")
    List<Object[]> getTemplateUsageStats();
    
    // Monthly/weekly reporting
    @Query("SELECT YEAR(ec.createdAt), MONTH(ec.createdAt), COUNT(ec), SUM(ec.totalRecipients), AVG(ec.openRate) " +
           "FROM EmailCampaign ec WHERE ec.createdAt >= :startDate " +
           "GROUP BY YEAR(ec.createdAt), MONTH(ec.createdAt) " +
           "ORDER BY YEAR(ec.createdAt) DESC, MONTH(ec.createdAt) DESC")
    List<Object[]> getMonthlyStats(@Param("startDate") LocalDateTime startDate);
    
    // Campaign success identification
    @Query("SELECT ec FROM EmailCampaign ec WHERE " +
           "ec.openRate > :openThreshold AND " +
           "ec.clickRate > :clickThreshold AND " +
           "ec.totalRecipients > :minRecipients " +
           "ORDER BY ec.openRate DESC, ec.clickRate DESC")
    List<EmailCampaign> findSuccessfulCampaigns(@Param("openThreshold") java.math.BigDecimal openThreshold,
                                               @Param("clickThreshold") java.math.BigDecimal clickThreshold,
                                               @Param("minRecipients") Integer minRecipients);
    
    // Duplicate/similar campaign detection
    @Query("SELECT ec FROM EmailCampaign ec WHERE " +
           "LOWER(ec.subjectLine) = LOWER(:subject) AND " +
           "ec.targetAudience = :audience AND " +
           "ec.createdAt >= :recentDate")
    List<EmailCampaign> findSimilarRecentCampaigns(@Param("subject") String subject,
                                                  @Param("audience") EmailCampaign.TargetAudience audience,
                                                  @Param("recentDate") LocalDateTime recentDate);
}