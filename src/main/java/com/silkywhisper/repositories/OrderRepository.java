package com.silkywhisper.repositories;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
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
 * Repository interface for Order entity operations
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Basic order queries
    Optional<Order> findByOrderNumber(String orderNumber);
    
    boolean existsByOrderNumber(String orderNumber);

    // User order queries
    List<Order> findByUserOrderByCreatedAtDesc(User user);
    
    @Query("SELECT o FROM Order o WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
    Page<Order> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId, Pageable pageable);

    // Status-based queries
    List<Order> findByStatus(Order.OrderStatus status);
    
    @Query("SELECT o FROM Order o WHERE o.status = :status ORDER BY o.createdAt DESC")
    Page<Order> findByStatusOrderByCreatedAtDesc(@Param("status") Order.OrderStatus status, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.status IN ('PENDING', 'PROCESSING', 'SHIPPED') ORDER BY o.createdAt ASC")
    List<Order> findActiveOrders();

    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.createdAt < :cutoffTime")
    List<Order> findPendingOrdersOlderThan(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Payment status queries
    @Query("SELECT o FROM Order o WHERE o.paymentStatus = :paymentStatus")
    List<Order> findByPaymentStatus(@Param("paymentStatus") Order.PaymentStatus paymentStatus);

    @Query("SELECT o FROM Order o WHERE o.paymentStatus = 'PENDING' AND o.createdAt < :cutoffTime")
    List<Order> findUnpaidOrdersOlderThan(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Fulfillment status queries
    @Query("SELECT o FROM Order o WHERE o.fulfillmentStatus = :fulfillmentStatus")
    List<Order> findByFulfillmentStatus(@Param("fulfillmentStatus") Order.FulfillmentStatus fulfillmentStatus);

    @Query("SELECT o FROM Order o WHERE o.fulfillmentStatus = 'PENDING' ORDER BY o.createdAt ASC")
    List<Order> findOrdersAwaitingFulfillment();

    // Date range queries
    @Query("SELECT o FROM Order o WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate")
    List<Order> findOrdersInPeriod(@Param("startDate") LocalDateTime startDate, 
                                  @Param("endDate") LocalDateTime endDate);

    @Query("SELECT o FROM Order o WHERE o.shippedAt >= :startDate AND o.shippedAt <= :endDate")
    List<Order> findOrdersShippedInPeriod(@Param("startDate") LocalDateTime startDate,
                                         @Param("endDate") LocalDateTime endDate);

    // Value-based queries
    @Query("SELECT o FROM Order o WHERE o.totalAmount >= :minAmount ORDER BY o.totalAmount DESC")
    Page<Order> findHighValueOrders(@Param("minAmount") BigDecimal minAmount, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.totalAmount BETWEEN :minAmount AND :maxAmount")
    List<Order> findOrdersByValueRange(@Param("minAmount") BigDecimal minAmount,
                                      @Param("maxAmount") BigDecimal maxAmount);

    // Canadian tax queries
    @Query("SELECT o FROM Order o WHERE o.taxJurisdiction = :province")
    List<Order> findOrdersByProvince(@Param("province") String province);

    @Query("SELECT o.taxJurisdiction, COUNT(o), SUM(o.taxAmount) FROM Order o " +
           "WHERE o.taxJurisdiction IS NOT NULL AND o.createdAt >= :startDate " +
           "GROUP BY o.taxJurisdiction")
    List<Object[]> getTaxStatsByProvince(@Param("startDate") LocalDateTime startDate);

    // Shipping queries
    @Query("SELECT o FROM Order o WHERE o.shippingMethod = :shippingMethod")
    List<Order> findByShippingMethod(@Param("shippingMethod") Order.ShippingMethod shippingMethod);

    @Query("SELECT o FROM Order o WHERE o.isFreeShipping = true")
    List<Order> findOrdersWithFreeShipping();

    @Query("SELECT o FROM Order o WHERE o.requiresAgeVerificationDelivery = true")
    List<Order> findOrdersRequiringAgeVerificationDelivery();

    // Analytics queries
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = 'COMPLETED'")
    Long countCompletedOrders();

    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status = 'COMPLETED' AND o.createdAt >= :startDate")
    BigDecimal getTotalRevenueSince(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT AVG(o.totalAmount) FROM Order o WHERE o.status = 'COMPLETED'")
    BigDecimal getAverageOrderValue();

    @Query("SELECT COUNT(DISTINCT o.user.id) FROM Order o WHERE o.createdAt >= :startDate")
    Long countUniqueCustomersSince(@Param("startDate") LocalDateTime startDate);

    // Daily/monthly stats
    @Query("SELECT DATE(o.createdAt), COUNT(o), SUM(o.totalAmount) FROM Order o " +
           "WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate " +
           "GROUP BY DATE(o.createdAt) ORDER BY DATE(o.createdAt)")
    List<Object[]> getDailyOrderStats(@Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate);

    @Query("SELECT EXTRACT(MONTH FROM o.createdAt), EXTRACT(YEAR FROM o.createdAt), COUNT(o), SUM(o.totalAmount) " +
           "FROM Order o WHERE o.createdAt >= :startDate " +
           "GROUP BY EXTRACT(YEAR FROM o.createdAt), EXTRACT(MONTH FROM o.createdAt) " +
           "ORDER BY EXTRACT(YEAR FROM o.createdAt), EXTRACT(MONTH FROM o.createdAt)")
    List<Object[]> getMonthlyOrderStats(@Param("startDate") LocalDateTime startDate);

    // Customer analysis
    @Query("SELECT o.user.id, COUNT(o), SUM(o.totalAmount), MAX(o.createdAt) FROM Order o " +
           "WHERE o.user IS NOT NULL GROUP BY o.user.id ORDER BY SUM(o.totalAmount) DESC")
    List<Object[]> getTopCustomersByValue();

    @Query("SELECT o.user.id, COUNT(o) FROM Order o " +
           "WHERE o.user IS NOT NULL GROUP BY o.user.id HAVING COUNT(o) = 1")
    List<Object[]> getOneTimeCustomers();

    @Query("SELECT o.user.id, COUNT(o) FROM Order o " +
           "WHERE o.user IS NOT NULL GROUP BY o.user.id HAVING COUNT(o) > 1")
    List<Object[]> getRepeatCustomers();

    // Coupon usage queries
    @Query("SELECT o FROM Order o WHERE o.appliedCouponCode IS NOT NULL")
    List<Order> findOrdersWithCoupons();

    @Query("SELECT o.appliedCouponCode, COUNT(o), SUM(o.couponDiscountAmount) FROM Order o " +
           "WHERE o.appliedCouponCode IS NOT NULL " +
           "GROUP BY o.appliedCouponCode ORDER BY COUNT(o) DESC")
    List<Object[]> getCouponUsageStats();

    // Search functionality
    @Query("SELECT o FROM Order o WHERE " +
           "o.orderNumber LIKE CONCAT('%', :searchTerm, '%') OR " +
           "LOWER(o.customerName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(o.customerEmail) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<Order> searchOrders(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Performance tracking
    @Query("SELECT AVG(EXTRACT(EPOCH FROM (o.shippedAt - o.createdAt))/86400) FROM Order o " +
           "WHERE o.shippedAt IS NOT NULL AND o.createdAt >= :startDate")
    Double getAverageShippingTimeDays(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT AVG(EXTRACT(EPOCH FROM (o.deliveredAt - o.shippedAt))/86400) FROM Order o " +
           "WHERE o.deliveredAt IS NOT NULL AND o.shippedAt IS NOT NULL AND o.shippedAt >= :startDate")
    Double getAverageDeliveryTimeDays(@Param("startDate") LocalDateTime startDate);

    // Returns and refunds
    @Query("SELECT o FROM Order o WHERE o.hasReturns = true")
    List<Order> findOrdersWithReturns();

    @Query("SELECT o FROM Order o WHERE o.refundAmount > 0")
    List<Order> findOrdersWithRefunds();

    @Query("SELECT COUNT(o) * 100.0 / (SELECT COUNT(o2) FROM Order o2 WHERE o2.status = 'COMPLETED') " +
           "FROM Order o WHERE o.hasReturns = true AND o.status = 'COMPLETED'")
    Double getReturnRate();
}