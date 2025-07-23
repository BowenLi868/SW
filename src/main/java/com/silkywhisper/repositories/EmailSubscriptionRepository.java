package com.silkywhisper.repositories;

import com.silkywhisper.models.EmailSubscription;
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
 * Repository interface for EmailSubscription entity
 */
@Repository
public interface EmailSubscriptionRepository extends JpaRepository<EmailSubscription, Long> {

    // Basic email queries
    Optional<EmailSubscription> findByEmailIgnoreCase(String email);
    
    Optional<EmailSubscription> findByUserId(Long userId);
    
    List<EmailSubscription> findByEmailIn(List<String> emails);
    
    // Subscription status queries
    @Query("SELECT es FROM EmailSubscription es WHERE es.isSubscribed = true AND es.subscriptionStatus = 'ACTIVE'")
    List<EmailSubscription> findActiveSubscribers();
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.isSubscribed = false OR es.subscriptionStatus = 'UNSUBSCRIBED'")
    List<EmailSubscription> findUnsubscribedSubscribers();
    
    List<EmailSubscription> findBySubscriptionStatus(EmailSubscription.SubscriptionStatus status);
    
    List<EmailSubscription> findBySubscriptionType(EmailSubscription.SubscriptionType type);
    
    // Geographic targeting
    List<EmailSubscription> findByProvince(String province);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.province IN :provinces AND es.isSubscribed = true")
    List<EmailSubscription> findActiveSubscribersByProvinces(@Param("provinces") List<String> provinces);
    
    // Customer segmentation
    List<EmailSubscription> findByCustomerSegment(String segment);
    
    List<EmailSubscription> findByVipCustomerTrue();
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.totalOrders >= :minOrders AND es.isSubscribed = true")
    List<EmailSubscription> findSubscribersByMinOrders(@Param("minOrders") Integer minOrders);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.totalSpent >= :minAmount AND es.isSubscribed = true")
    List<EmailSubscription> findSubscribersByMinSpent(@Param("minAmount") java.math.BigDecimal minAmount);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.lastPurchaseAt >= :sinceDate AND es.isSubscribed = true")
    List<EmailSubscription> findRecentBuyers(@Param("sinceDate") LocalDateTime sinceDate);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.lastPurchaseAt < :cutoffDate AND es.isSubscribed = true")
    List<EmailSubscription> findInactiveCustomers(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // Email preferences
    List<EmailSubscription> findByPromotionalEmailsTrue();
    
    List<EmailSubscription> findByNewsletterEmailsTrue();
    
    List<EmailSubscription> findByLanguagePreference(String language);
    
    List<EmailSubscription> findByEmailFrequency(EmailSubscription.EmailFrequency frequency);
    
    // Engagement-based queries
    @Query("SELECT es FROM EmailSubscription es WHERE es.engagementScore >= :threshold AND es.isSubscribed = true")
    List<EmailSubscription> findEngagedSubscribers(@Param("threshold") java.math.BigDecimal threshold);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.openRate >= :threshold AND es.isSubscribed = true")
    List<EmailSubscription> findHighOpenRateSubscribers(@Param("threshold") java.math.BigDecimal threshold);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.lastEmailOpenedAt >= :sinceDate AND es.isSubscribed = true")
    List<EmailSubscription> findRecentlyEngagedSubscribers(@Param("sinceDate") LocalDateTime sinceDate);
    
    @Query("SELECT es FROM EmailSubscription es WHERE " +
           "(es.lastEmailOpenedAt IS NULL OR es.lastEmailOpenedAt < :cutoffDate) AND " +
           "es.isSubscribed = true AND es.totalEmailsSent > 0")
    List<EmailSubscription> findDisengagedSubscribers(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // Double opt-in management
    List<EmailSubscription> findByDoubleOptInConfirmedFalse();
    
    Optional<EmailSubscription> findByDoubleOptInToken(String token);
    
    // Search functionality
    @Query("SELECT es FROM EmailSubscription es WHERE " +
           "LOWER(es.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(es.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(es.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<EmailSubscription> searchSubscribers(@Param("searchTerm") String searchTerm, Pageable pageable);
    
    // Unsubscribe analysis
    List<EmailSubscription> findByUnsubscribeReason(EmailSubscription.UnsubscribeReason reason);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.optedOutAt BETWEEN :startDate AND :endDate")
    List<EmailSubscription> findUnsubscribedBetween(@Param("startDate") LocalDateTime startDate, 
                                                   @Param("endDate") LocalDateTime endDate);
    
    // Statistics and analytics
    @Query("SELECT COUNT(es) FROM EmailSubscription es WHERE es.isSubscribed = true AND es.subscriptionStatus = 'ACTIVE'")
    Long countActiveSubscribers();
    
    @Query("SELECT COUNT(es) FROM EmailSubscription es WHERE es.isSubscribed = false")
    Long countUnsubscribedSubscribers();
    
    @Query("SELECT COUNT(es) FROM EmailSubscription es WHERE es.engagementScore >= 20")
    Long countEngagedSubscribers();
    
    @Query("SELECT COUNT(es) FROM EmailSubscription es WHERE es.optedInAt >= :startOfMonth")
    Long countNewSubscribersThisMonth(@Param("startOfMonth") LocalDateTime startOfMonth);
    
    @Query("SELECT COUNT(es) FROM EmailSubscription es WHERE " +
           "es.optedInAt >= CURRENT_DATE - INTERVAL 30 DAY")
    Long countNewSubscribersThisMonth();
    
    // Geographic distribution
    @Query("SELECT es.province, COUNT(es) FROM EmailSubscription es WHERE es.isSubscribed = true GROUP BY es.province")
    List<Object[]> getSubscribersByProvince();
    
    // Subscription source analysis
    @Query("SELECT es.signupSource, COUNT(es) FROM EmailSubscription es GROUP BY es.signupSource")
    List<Object[]> getSubscribersBySource();
    
    @Query("SELECT es.consentMethod, COUNT(es) FROM EmailSubscription es GROUP BY es.consentMethod")
    List<Object[]> getSubscribersByConsentMethod();
    
    // Engagement metrics
    @Query("SELECT AVG(es.openRate) FROM EmailSubscription es WHERE es.openRate IS NOT NULL")
    Double getAverageOpenRate();
    
    @Query("SELECT AVG(es.clickRate) FROM EmailSubscription es WHERE es.clickRate IS NOT NULL")
    Double getAverageClickRate();
    
    @Query("SELECT AVG(es.engagementScore) FROM EmailSubscription es WHERE es.engagementScore IS NOT NULL")
    Double getAverageEngagementScore();
    
    // Customer value analysis
    @Query("SELECT es.customerSegment, COUNT(es), AVG(es.totalSpent) FROM EmailSubscription es " +
           "WHERE es.customerSegment IS NOT NULL GROUP BY es.customerSegment")
    List<Object[]> getSubscriberValueBySegment();
    
    // Preference analysis
    @Query("SELECT es.emailFrequency, COUNT(es) FROM EmailSubscription es GROUP BY es.emailFrequency")
    List<Object[]> getSubscribersByFrequencyPreference();
    
    @Query("SELECT es.languagePreference, COUNT(es) FROM EmailSubscription es GROUP BY es.languagePreference")
    List<Object[]> getSubscribersByLanguage();
    
    // Monthly cohort analysis
    @Query("SELECT YEAR(es.optedInAt), MONTH(es.optedInAt), COUNT(es) FROM EmailSubscription es " +
           "WHERE es.optedInAt >= :startDate GROUP BY YEAR(es.optedInAt), MONTH(es.optedInAt) " +
           "ORDER BY YEAR(es.optedInAt) DESC, MONTH(es.optedInAt) DESC")
    List<Object[]> getMonthlySubscriptionStats(@Param("startDate") LocalDateTime startDate);
    
    // Unsubscribe analysis
    @Query("SELECT es.unsubscribeReason, COUNT(es) FROM EmailSubscription es " +
           "WHERE es.unsubscribeReason IS NOT NULL GROUP BY es.unsubscribeReason")
    List<Object[]> getUnsubscribeReasonStats();
    
    @Query("SELECT DATE(es.optedOutAt), COUNT(es) FROM EmailSubscription es " +
           "WHERE es.optedOutAt >= :startDate GROUP BY DATE(es.optedOutAt) " +
           "ORDER BY DATE(es.optedOutAt)")
    List<Object[]> getDailyUnsubscribeStats(@Param("startDate") LocalDateTime startDate);
    
    // Age verification for adult content
    List<EmailSubscription> findByAgeVerifiedTrue();
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.ageVerified = true AND es.isSubscribed = true")
    List<EmailSubscription> findActiveAgeVerifiedSubscribers();
    
    // Data retention and compliance
    @Query("SELECT es FROM EmailSubscription es WHERE es.dataRetentionExpiresAt <= :now")
    List<EmailSubscription> findSubscriptionsWithExpiredRetention(@Param("now") LocalDateTime now);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.marketingConsentGiven = false")
    List<EmailSubscription> findSubscribersWithoutMarketingConsent();
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.lastConsentUpdate < :cutoffDate")
    List<EmailSubscription> findSubscribersNeedingConsentUpdate(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // Campaign targeting helpers
    @Query("SELECT es FROM EmailSubscription es WHERE " +
           "es.isSubscribed = true AND " +
           "es.subscriptionStatus = 'ACTIVE' AND " +
           "(:language IS NULL OR es.languagePreference = :language) AND " +
           "(:province IS NULL OR es.province = :province) AND " +
           "(:minOrders IS NULL OR es.totalOrders >= :minOrders) AND " +
           "(:minSpent IS NULL OR es.totalSpent >= :minSpent)")
    List<EmailSubscription> findTargetedSubscribers(@Param("language") String language,
                                                   @Param("province") String province,
                                                   @Param("minOrders") Integer minOrders,
                                                   @Param("minSpent") java.math.BigDecimal minSpent);
    
    // Recent activity
    @Query("SELECT es FROM EmailSubscription es WHERE es.optedInAt >= :recentDate ORDER BY es.optedInAt DESC")
    List<EmailSubscription> findRecentSubscribers(@Param("recentDate") LocalDateTime recentDate);
    
    @Query("SELECT es FROM EmailSubscription es WHERE es.lastEmailOpenedAt >= :recentDate ORDER BY es.lastEmailOpenedAt DESC")
    List<EmailSubscription> findRecentlyActiveSubscribers(@Param("recentDate") LocalDateTime recentDate);
    
    // Bulk operations
    @Query("UPDATE EmailSubscription es SET es.isSubscribed = false, es.subscriptionStatus = 'UNSUBSCRIBED', " +
           "es.optedOutAt = :now WHERE es.id IN :ids")
    int bulkUnsubscribe(@Param("ids") List<Long> ids, @Param("now") LocalDateTime now);
    
    // Health monitoring
    @Query("SELECT es FROM EmailSubscription es WHERE " +
           "es.totalEmailsSent > 10 AND " +
           "es.totalEmailsOpened = 0 AND " +
           "es.optedInAt < :cutoffDate")
    List<EmailSubscription> findNeverEngagedSubscribers(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    // VIP and high-value customer identification
    @Query("SELECT es FROM EmailSubscription es WHERE " +
           "es.totalSpent >= :vipThreshold OR " +
           "es.vipCustomer = true " +
           "ORDER BY es.totalSpent DESC")
    List<EmailSubscription> findVipSubscribers(@Param("vipThreshold") java.math.BigDecimal vipThreshold);
}