package com.silkywhisper.repositories;

import com.silkywhisper.models.ContactMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for ContactMessage entity operations
 */
@Repository
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    // Status-based queries
    List<ContactMessage> findByStatus(ContactMessage.Status status);
    
    @Query("SELECT c FROM ContactMessage c WHERE c.status = 'NEW' ORDER BY c.priority DESC, c.createdAt ASC")
    List<ContactMessage> findNewMessagesOrderedByPriority();

    @Query("SELECT c FROM ContactMessage c WHERE c.status IN ('NEW', 'IN_PROGRESS') ORDER BY c.priority DESC, c.createdAt ASC")
    List<ContactMessage> findActiveMessages();

    // Priority-based queries
    @Query("SELECT c FROM ContactMessage c WHERE c.priority IN ('HIGH', 'URGENT') AND c.status IN ('NEW', 'IN_PROGRESS')")
    List<ContactMessage> findHighPriorityActiveMessages();

    @Query("SELECT c FROM ContactMessage c WHERE c.priority = :priority")
    Page<ContactMessage> findByPriority(@Param("priority") ContactMessage.Priority priority, Pageable pageable);

    // Assignment queries
    @Query("SELECT c FROM ContactMessage c WHERE c.assignedToUserId = :userId AND c.status IN ('NEW', 'IN_PROGRESS')")
    List<ContactMessage> findActiveMessagesByAssignee(@Param("userId") Long userId);

    @Query("SELECT c FROM ContactMessage c WHERE c.assignedToUserId IS NULL AND c.status = 'NEW'")
    List<ContactMessage> findUnassignedMessages();

    // Message type queries
    List<ContactMessage> findByMessageType(ContactMessage.MessageType messageType);

    @Query("SELECT c FROM ContactMessage c WHERE c.messageType IN ('COMPLAINT', 'RETURN_REQUEST') AND c.status IN ('NEW', 'IN_PROGRESS')")
    List<ContactMessage> findComplaintsAndReturns();

    // Customer queries
    List<ContactMessage> findByEmail(String email);
    
    List<ContactMessage> findByUserId(Long userId);

    @Query("SELECT c FROM ContactMessage c WHERE c.email = :email ORDER BY c.createdAt DESC")
    Page<ContactMessage> findByEmailOrderByCreatedAtDesc(@Param("email") String email, Pageable pageable);

    // Search functionality
    @Query("SELECT c FROM ContactMessage c WHERE " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.subject) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.message) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.orderNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<ContactMessage> searchMessages(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Time-based queries
    @Query("SELECT c FROM ContactMessage c WHERE c.createdAt >= :startDate AND c.createdAt <= :endDate")
    List<ContactMessage> findMessagesInPeriod(@Param("startDate") LocalDateTime startDate, 
                                            @Param("endDate") LocalDateTime endDate);

    @Query("SELECT c FROM ContactMessage c WHERE c.createdAt >= :since")
    List<ContactMessage> findRecentMessages(@Param("since") LocalDateTime since);

    // Overdue messages
    @Query("SELECT c FROM ContactMessage c WHERE c.status IN ('NEW', 'IN_PROGRESS') AND " +
           "((c.priority = 'URGENT' AND c.createdAt < :urgentDeadline) OR " +
           "(c.priority = 'HIGH' AND c.createdAt < :highDeadline) OR " +
           "(c.priority = 'MEDIUM' AND c.createdAt < :mediumDeadline) OR " +
           "(c.priority = 'LOW' AND c.createdAt < :lowDeadline))")
    List<ContactMessage> findOverdueMessages(@Param("urgentDeadline") LocalDateTime urgentDeadline,
                                           @Param("highDeadline") LocalDateTime highDeadline,
                                           @Param("mediumDeadline") LocalDateTime mediumDeadline,
                                           @Param("lowDeadline") LocalDateTime lowDeadline);

    // Response time analytics
    @Query("SELECT c FROM ContactMessage c WHERE c.firstResponseAt IS NOT NULL")
    List<ContactMessage> findMessagesWithResponse();

    @Query("SELECT AVG(EXTRACT(EPOCH FROM (c.firstResponseAt - c.createdAt))/3600) FROM ContactMessage c " +
           "WHERE c.firstResponseAt IS NOT NULL AND c.createdAt >= :startDate")
    Double getAverageResponseTimeHours(@Param("startDate") LocalDateTime startDate);

    // Language and localization
    @Query("SELECT c FROM ContactMessage c WHERE c.requiresFrenchResponse = true AND c.status IN ('NEW', 'IN_PROGRESS')")
    List<ContactMessage> findMessagesRequiringFrenchResponse();

    @Query("SELECT c FROM ContactMessage c WHERE c.preferredLanguage = :language")
    List<ContactMessage> findByPreferredLanguage(@Param("language") String language);

    // Spam and abuse
    @Query("SELECT c FROM ContactMessage c WHERE c.isSpam = true")
    List<ContactMessage> findSpamMessages();

    @Query("SELECT c FROM ContactMessage c WHERE c.spamScore > :threshold AND c.isSpam = false")
    List<ContactMessage> findPotentialSpamMessages(@Param("threshold") java.math.BigDecimal threshold);

    // Customer satisfaction
    @Query("SELECT c FROM ContactMessage c WHERE c.customerSatisfactionScore IS NOT NULL")
    List<ContactMessage> findMessagesWithSatisfactionScores();

    @Query("SELECT AVG(CAST(c.customerSatisfactionScore as double)) FROM ContactMessage c " +
           "WHERE c.customerSatisfactionScore IS NOT NULL AND c.resolvedAt >= :startDate")
    Double getAverageSatisfactionScore(@Param("startDate") LocalDateTime startDate);

    // Geographic queries
    @Query("SELECT c FROM ContactMessage c WHERE c.customerProvince = :province")
    List<ContactMessage> findByProvince(@Param("province") String province);

    @Query("SELECT c.customerProvince, COUNT(c) FROM ContactMessage c " +
           "WHERE c.customerProvince IS NOT NULL " +
           "GROUP BY c.customerProvince ORDER BY COUNT(c) DESC")
    List<Object[]> countMessagesByProvince();

    // Analytics and reporting
    @Query("SELECT COUNT(c) FROM ContactMessage c WHERE c.status = :status")
    Long countByStatus(@Param("status") ContactMessage.Status status);

    @Query("SELECT c.messageType, COUNT(c) FROM ContactMessage c " +
           "WHERE c.createdAt >= :startDate GROUP BY c.messageType ORDER BY COUNT(c) DESC")
    List<Object[]> getMessageTypeStats(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT c.status, COUNT(c) FROM ContactMessage c " +
           "WHERE c.createdAt >= :startDate GROUP BY c.status")
    List<Object[]> getStatusStats(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT DATE(c.createdAt), COUNT(c) FROM ContactMessage c " +
           "WHERE c.createdAt >= :startDate AND c.createdAt <= :endDate " +
           "GROUP BY DATE(c.createdAt) ORDER BY DATE(c.createdAt)")
    List<Object[]> getDailyMessageStats(@Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);

    // Email tracking
    @Query("SELECT c FROM ContactMessage c WHERE c.emailSent = true AND c.emailOpened = false")
    List<ContactMessage> findEmailsSentButNotOpened();

    @Query("SELECT c FROM ContactMessage c WHERE c.autoResponseSent = false AND c.status = 'NEW'")
    List<ContactMessage> findMessagesNeedingAutoResponse();

    // Order and product related
    @Query("SELECT c FROM ContactMessage c WHERE c.orderNumber IS NOT NULL")
    List<ContactMessage> findOrderRelatedMessages();

    @Query("SELECT c FROM ContactMessage c WHERE c.productId IS NOT NULL")
    List<ContactMessage> findProductRelatedMessages();

    @Query("SELECT c FROM ContactMessage c WHERE c.orderNumber = :orderNumber")
    List<ContactMessage> findByOrderNumber(@Param("orderNumber") String orderNumber);

    @Query("SELECT c FROM ContactMessage c WHERE c.productId = :productId")
    List<ContactMessage> findByProductId(@Param("productId") Long productId);

    // Privacy and compliance
    @Query("SELECT c FROM ContactMessage c WHERE c.dataRetentionExpiresAt IS NOT NULL AND c.dataRetentionExpiresAt < :now")
    List<ContactMessage> findMessagesWithExpiredRetention(@Param("now") LocalDateTime now);

    @Query("SELECT c FROM ContactMessage c WHERE c.containsSensitiveInfo = true")
    List<ContactMessage> findMessagesWithSensitiveInfo();

    // Performance metrics
    @Query("SELECT c.assignedToUserId, COUNT(c), AVG(EXTRACT(EPOCH FROM (c.firstResponseAt - c.createdAt))/3600) " +
           "FROM ContactMessage c WHERE c.assignedToUserId IS NOT NULL AND c.firstResponseAt IS NOT NULL " +
           "AND c.createdAt >= :startDate GROUP BY c.assignedToUserId")
    List<Object[]> getAgentPerformanceStats(@Param("startDate") LocalDateTime startDate);
}