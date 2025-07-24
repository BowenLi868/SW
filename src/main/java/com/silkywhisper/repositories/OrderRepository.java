package com.silkywhisper.repositories;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Order entity operations
 * Comprehensive queries for Canadian e-commerce order management
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Basic order queries
    Optional<Order> findByOrderNumber(String orderNumber);
    
    List<Order> findByUserOrderByCreatedAtDesc(User user);
    
    Page<Order> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    
    List<Order> findByGuestEmailOrderByCreatedAtDesc(String guestEmail);

    // Order status queries
    List<Order> findByOrderStatusOrderByCreatedAtDesc(Order.OrderStatus orderStatus);
    
    Page<Order> findByOrderStatusOrderByCreatedAtDesc(Order.OrderStatus orderStatus, Pageable pageable);
    
    List<Order> findByPaymentStatusOrderByCreatedAtDesc(Order.PaymentStatus paymentStatus);
    
    List<Order> findByFulfillmentStatusOrderByCreatedAtDesc(Order.FulfillmentStatus fulfillmentStatus);

    // Multi-status queries
    @Query("SELECT o FROM Order o WHERE o.orderStatus IN :statuses ORDER BY o.createdAt DESC")
    List<Order> findByOrderStatusIn(@Param("statuses") List<Order.OrderStatus> statuses);
    
    @Query("SELECT o FROM Order o WHERE o.paymentStatus IN :statuses ORDER BY o.createdAt DESC")
    List<Order> findByPaymentStatusIn(@Param("statuses") List<Order.PaymentStatus> statuses);

    // Active orders needing attention
    @Query("SELECT o FROM Order o WHERE o.orderStatus IN ('PENDING', 'CONFIRMED', 'PROCESSING') ORDER BY o.createdAt ASC")
    List<Order> findActiveOrders();

    // Age verification queries
    @Query("SELECT o FROM Order o WHERE o.requiresAgeVerification = true AND o.ageVerifiedAt IS NULL")
    List<Order> findOrdersRequiringAgeVerification();
    
    @Query("SELECT o FROM Order o WHERE o.requiresAgeVerification = true AND o.ageVerifiedAt IS NOT NULL")
    List<Order> findAgeVerifiedOrders();

    // Risk assessment queries
    @Query("SELECT o FROM Order o WHERE o.riskLevel = :riskLevel ORDER BY o.createdAt DESC")
    List<Order> findOrdersByRiskLevel(@Param("riskLevel") Order.RiskLevel riskLevel);
    
    @Query("SELECT o FROM Order o WHERE o.riskLevel IN ('HIGH', 'BLOCKED') ORDER BY o.riskScore DESC")
    List<Order> findHighRiskOrders();

    // Fulfillment and shipping queries
    @Query("SELECT o FROM Order o WHERE o.fulfillmentStatus IN ('UNFULFILLED', 'PARTIALLY_FULFILLED') " +
           "AND o.orderStatus NOT IN ('CANCELLED', 'REFUNDED') ORDER BY o.createdAt ASC")
    List<Order> findOrdersAwaitingFulfillment();
    
    @Query("SELECT o FROM Order o WHERE o.fulfillmentStatus = 'SHIPPED' AND o.deliveredAt IS NULL " +
           "ORDER BY o.shippedAt ASC")
    List<Order> findShippedOrdersAwaitingDelivery();

    // Canadian province-based queries
    @Query("SELECT o FROM Order o WHERE o.shippingProvince = :province ORDER BY o.createdAt DESC")
    List<Order> findOrdersByProvince(@Param("province") String province);
    
    @Query("SELECT o.shippingProvince, COUNT(o), SUM(o.totalAmount) FROM Order o " +
           "WHERE o.shippingProvince IS NOT NULL " +
           "GROUP BY o.shippingProvince ORDER BY COUNT(o) DESC")
    List<Object[]> getOrderStatsByProvince();

    // Date range queries
    @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :startDate AND :endDate ORDER BY o.createdAt DESC")
    List<Order> findOrdersInDateRange(@Param("startDate") LocalDateTime startDate, 
                                     @Param("endDate") LocalDateTime endDate);

    // Amount-based queries
    @Query("SELECT o FROM Order o WHERE o.totalAmount BETWEEN :minAmount AND :maxAmount ORDER BY o.totalAmount DESC")
    List<Order> findOrdersByAmountRange(@Param("minAmount") BigDecimal minAmount, 
                                       @Param("maxAmount") BigDecimal maxAmount);

    // Canadian Tax Reporting (Compliance)
    @Query("SELECT SUM(o.gstAmount), SUM(o.pstAmount), SUM(o.hstAmount), SUM(o.qstAmount) FROM Order o " +
           "WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate AND o.paymentStatus = 'PAID'")
    List<Object[]> getTaxCollectedInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT o.taxJurisdiction, SUM(o.taxAmount), COUNT(o) FROM Order o " +
           "WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate AND o.paymentStatus = 'PAID' " +
           "GROUP BY o.taxJurisdiction ORDER BY SUM(o.taxAmount) DESC")
    List<Object[]> getTaxByJurisdiction(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Analytics and reporting queries
    @Query("SELECT COUNT(o) FROM Order o WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate")
    Long countOrdersInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate " +
           "AND o.paymentStatus = 'PAID'")
    BigDecimal getTotalRevenueInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT AVG(o.totalAmount) FROM Order o WHERE o.paymentStatus = 'PAID'")
    BigDecimal getAverageOrderValue();
    
    @Query("SELECT o.orderStatus, COUNT(o) FROM Order o GROUP BY o.orderStatus ORDER BY COUNT(o) DESC")
    List<Object[]> getOrderStatusStats();

    // Guest order analytics
    @Query("SELECT o FROM Order o WHERE o.isGuestOrder = true ORDER BY o.createdAt DESC")
    List<Order> findGuestOrders();
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.isGuestOrder = true")
    Long countGuestOrders();
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.user IS NOT NULL")
    Long countUserOrders();

    // Email notification tracking
    @Query("SELECT o FROM Order o WHERE o.confirmationEmailSent = false AND o.orderStatus != 'PENDING'")
    List<Order> findOrdersNeedingConfirmationEmail();
    
    @Query("SELECT o FROM Order o WHERE o.shippingEmailSent = false AND o.fulfillmentStatus = 'SHIPPED'")
    List<Order> findOrdersNeedingShippingEmail();

    // Search functionality
    @Query("SELECT o FROM Order o WHERE " +
           "LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(o.guestEmail) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(o.shippingName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(o.trackingNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%')) " +
           "ORDER BY o.createdAt DESC")
    Page<Order> searchOrders(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Bulk update operations for email notifications
    @Modifying
    @Query("UPDATE Order o SET o.confirmationEmailSent = true WHERE o.id IN :orderIds")
    int markConfirmationEmailSent(@Param("orderIds") List<Long> orderIds);
    
    @Modifying
    @Query("UPDATE Order o SET o.shippingEmailSent = true WHERE o.id IN :orderIds")
    int markShippingEmailSent(@Param("orderIds") List<Long> orderIds);

    // Advanced filtering for admin dashboard
    @Query("SELECT o FROM Order o WHERE " +
           "(:orderStatus IS NULL OR o.orderStatus = :orderStatus) AND " +
           "(:paymentStatus IS NULL OR o.paymentStatus = :paymentStatus) AND " +
           "(:fulfillmentStatus IS NULL OR o.fulfillmentStatus = :fulfillmentStatus) AND " +
           "(:province IS NULL OR o.shippingProvince = :province) AND " +
           "(:minAmount IS NULL OR o.totalAmount >= :minAmount) AND " +
           "(:maxAmount IS NULL OR o.totalAmount <= :maxAmount) AND " +
           "(:startDate IS NULL OR o.createdAt >= :startDate) AND " +
           "(:endDate IS NULL OR o.createdAt <= :endDate) " +
           "ORDER BY o.createdAt DESC")
    Page<Order> findOrdersWithFilters(
        @Param("orderStatus") Order.OrderStatus orderStatus,
        @Param("paymentStatus") Order.PaymentStatus paymentStatus,
        @Param("fulfillmentStatus") Order.FulfillmentStatus fulfillmentStatus,
        @Param("province") String province,
        @Param("minAmount") BigDecimal minAmount,
        @Param("maxAmount") BigDecimal maxAmount,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );
}