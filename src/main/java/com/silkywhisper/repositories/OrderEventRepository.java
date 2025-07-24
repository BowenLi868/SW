package com.silkywhisper.repositories;

import com.silkywhisper.models.OrderEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for Order Event management in Silky Whisper Shop
 * Handles order audit trail and event tracking queries
 */
@Repository
public interface OrderEventRepository extends JpaRepository<OrderEvent, Long> {

    // Basic queries
    List<OrderEvent> findByOrderIdOrderByEventTimestampDesc(Long orderId);
    
    Page<OrderEvent> findByOrderIdOrderByEventTimestampDesc(Long orderId, Pageable pageable);

    // Event type queries
    List<OrderEvent> findByEventType(OrderEvent.EventType eventType);
    
    List<OrderEvent> findByEventTypeIn(List<OrderEvent.EventType> eventTypes);
    
    Page<OrderEvent> findByEventTypeOrderByEventTimestampDesc(OrderEvent.EventType eventType, Pageable pageable);

    // Time-based queries
    List<OrderEvent> findByEventTimestampBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    Page<OrderEvent> findByEventTimestampBetweenOrderByEventTimestampDesc(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    List<OrderEvent> findByEventTimestampAfter(LocalDateTime timestamp);

    // User tracking queries
    List<OrderEvent> findByTriggeredBy(String triggeredBy);
    
    List<OrderEvent> findByTriggeredByType(String triggeredByType);
    
    Page<OrderEvent> findByTriggeredByOrderByEventTimestampDesc(String triggeredBy, Pageable pageable);

    // Severity and error tracking
    List<OrderEvent> findBySeverity(OrderEvent.EventSeverity severity);
    
    List<OrderEvent> findBySeverityIn(List<OrderEvent.EventSeverity> severities);
    
    @Query("SELECT e FROM OrderEvent e WHERE e.severity IN ('ERROR', 'CRITICAL') ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findErrorEvents();
    
    @Query("SELECT e FROM OrderEvent e WHERE e.severity IN ('ERROR', 'CRITICAL') AND e.eventTimestamp >= :since ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findRecentErrorEvents(@Param("since") LocalDateTime since);

    // Compliance tracking
    List<OrderEvent> findByComplianceRelatedTrue();
    
    List<OrderEvent> findByPrivacyImpactTrue();
    
    @Query("SELECT e FROM OrderEvent e WHERE e.complianceRelated = true OR e.privacyImpact = true ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findComplianceEvents();

    // Customer notification tracking
    List<OrderEvent> findByCustomerNotifiedTrue();
    
    @Query("SELECT e FROM OrderEvent e WHERE e.customerNotified = true AND e.notificationSentAt IS NULL")
    List<OrderEvent> findPendingCustomerNotifications();

    // External system integration tracking
    List<OrderEvent> findByExternalSystem(String externalSystem);
    
    List<OrderEvent> findByExternalReference(String externalReference);
    
    @Query("SELECT e FROM OrderEvent e WHERE e.externalSystem IS NOT NULL ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findExternalSystemEvents();

    // Complex filtering queries
    @Query("SELECT e FROM OrderEvent e WHERE " +
           "(:orderId IS NULL OR e.order.id = :orderId) AND " +
           "(:eventType IS NULL OR e.eventType = :eventType) AND " +
           "(:severity IS NULL OR e.severity = :severity) AND " +
           "(:triggeredBy IS NULL OR LOWER(e.triggeredBy) LIKE LOWER(CONCAT('%', :triggeredBy, '%'))) AND " +
           "(:startDate IS NULL OR e.eventTimestamp >= :startDate) AND " +
           "(:endDate IS NULL OR e.eventTimestamp <= :endDate) AND " +
           "(:complianceOnly IS NULL OR :complianceOnly = false OR e.complianceRelated = true) " +
           "ORDER BY e.eventTimestamp DESC")
    Page<OrderEvent> findEventsWithFilters(
        @Param("orderId") Long orderId,
        @Param("eventType") OrderEvent.EventType eventType,
        @Param("severity") OrderEvent.EventSeverity severity,
        @Param("triggeredBy") String triggeredBy,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("complianceOnly") Boolean complianceOnly,
        Pageable pageable
    );

    // Search functionality
    @Query("SELECT e FROM OrderEvent e WHERE " +
           "LOWER(e.eventDescription) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(e.triggeredBy) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(e.externalReference) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "CAST(e.order.orderNumber AS string) LIKE CONCAT('%', :searchTerm, '%')")
    Page<OrderEvent> searchEvents(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Analytics and statistics queries
    @Query("SELECT COUNT(e) FROM OrderEvent e WHERE e.eventTimestamp BETWEEN :startDate AND :endDate")
    Long countEventsInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT e.eventType, COUNT(e) FROM OrderEvent e WHERE e.eventTimestamp >= :since GROUP BY e.eventType ORDER BY COUNT(e) DESC")
    List<Object[]> getEventTypeStats(@Param("since") LocalDateTime since);
    
    @Query("SELECT e.severity, COUNT(e) FROM OrderEvent e WHERE e.eventTimestamp >= :since GROUP BY e.severity")
    List<Object[]> getSeverityStats(@Param("since") LocalDateTime since);
    
    @Query("SELECT e.triggeredByType, COUNT(e) FROM OrderEvent e WHERE e.eventTimestamp >= :since GROUP BY e.triggeredByType")
    List<Object[]> getTriggeredByTypeStats(@Param("since") LocalDateTime since);
    
    @Query("SELECT e.externalSystem, COUNT(e) FROM OrderEvent e WHERE e.externalSystem IS NOT NULL AND e.eventTimestamp >= :since GROUP BY e.externalSystem")
    List<Object[]> getExternalSystemStats(@Param("since") LocalDateTime since);

    // Order lifecycle tracking
    @Query("SELECT e FROM OrderEvent e WHERE e.order.id = :orderId AND e.eventType IN :statusEvents ORDER BY e.eventTimestamp ASC")
    List<OrderEvent> getOrderLifecycleEvents(@Param("orderId") Long orderId, 
                                           @Param("statusEvents") List<OrderEvent.EventType> statusEvents);
    
    @Query("SELECT e FROM OrderEvent e WHERE e.order.id = :orderId AND " +
           "(e.newOrderStatus IS NOT NULL OR e.newPaymentStatus IS NOT NULL OR e.newFulfillmentStatus IS NOT NULL) " +
           "ORDER BY e.eventTimestamp ASC")
    List<OrderEvent> getOrderStatusChangeHistory(@Param("orderId") Long orderId);

    // Performance monitoring
    @Query("SELECT e FROM OrderEvent e WHERE e.eventType IN :errorTypes AND e.eventTimestamp >= :since ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findSystemErrors(@Param("errorTypes") List<OrderEvent.EventType> errorTypes, 
                                    @Param("since") LocalDateTime since);
    
    @Query("SELECT DATE(e.eventTimestamp) as eventDate, COUNT(e) as eventCount " +
           "FROM OrderEvent e WHERE e.eventTimestamp BETWEEN :startDate AND :endDate " +
           "GROUP BY DATE(e.eventTimestamp) ORDER BY eventDate")
    List<Object[]> getDailyEventCounts(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Recent activity for dashboard
    @Query("SELECT e FROM OrderEvent e WHERE e.eventTimestamp >= :recentDate ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> findRecentEvents(@Param("recentDate") LocalDateTime recentDate);
    
    @Query(value = "SELECT e.* FROM order_events e " +
           "INNER JOIN (SELECT order_id, MAX(event_timestamp) as latest FROM order_events GROUP BY order_id) latest " +
           "ON e.order_id = latest.order_id AND e.event_timestamp = latest.latest " +
           "ORDER BY e.event_timestamp DESC", nativeQuery = true)
    List<OrderEvent> findLatestEventPerOrder();

    // Audit trail for specific order
    @Query("SELECT e FROM OrderEvent e WHERE e.order.id = :orderId AND " +
           "(e.complianceRelated = true OR e.privacyImpact = true OR e.severity IN ('WARN', 'ERROR', 'CRITICAL')) " +
           "ORDER BY e.eventTimestamp DESC")
    List<OrderEvent> getOrderAuditTrail(@Param("orderId") Long orderId);

    // Customer-facing events for order history
    @Query("SELECT e FROM OrderEvent e WHERE e.order.id = :orderId AND e.customerNotified = true ORDER BY e.eventTimestamp ASC")
    List<OrderEvent> getCustomerVisibleEvents(@Param("orderId") Long orderId);

    // Integration health monitoring
    @Query("SELECT e.externalSystem, e.eventType, COUNT(e) as errorCount " +
           "FROM OrderEvent e WHERE e.severity IN ('ERROR', 'CRITICAL') AND e.eventTimestamp >= :since " +
           "GROUP BY e.externalSystem, e.eventType ORDER BY errorCount DESC")
    List<Object[]> getIntegrationErrorStats(@Param("since") LocalDateTime since);

    // Top-level dashboard query for admin
    @Query("SELECT " +
           "COUNT(CASE WHEN e.eventTimestamp >= :todayStart THEN 1 END) as todayEvents, " +
           "COUNT(CASE WHEN e.severity IN ('ERROR', 'CRITICAL') AND e.eventTimestamp >= :todayStart THEN 1 END) as todayErrors, " +
           "COUNT(CASE WHEN e.customerNotified = true AND e.eventTimestamp >= :todayStart THEN 1 END) as todayNotifications, " +
           "COUNT(CASE WHEN e.complianceRelated = true AND e.eventTimestamp >= :todayStart THEN 1 END) as todayCompliance " +
           "FROM OrderEvent e")
    Object[] getDashboardStats(@Param("todayStart") LocalDateTime todayStart);

    // Bulk operations for cleanup
    @Query("DELETE FROM OrderEvent e WHERE e.eventTimestamp < :cutoffDate AND e.complianceRelated = false AND e.privacyImpact = false")
    void deleteOldNonComplianceEvents(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    @Query("SELECT COUNT(e) FROM OrderEvent e WHERE e.eventTimestamp < :cutoffDate AND e.complianceRelated = false AND e.privacyImpact = false")
    Long countOldNonComplianceEvents(@Param("cutoffDate") LocalDateTime cutoffDate);
}