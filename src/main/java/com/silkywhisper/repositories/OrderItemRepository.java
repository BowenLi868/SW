package com.silkywhisper.repositories;

import com.silkywhisper.models.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for OrderItem entity operations
 * Comprehensive queries for order item management and fulfillment
 */
@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // Basic order item queries
    List<OrderItem> findByOrderId(Long orderId);
    
    List<OrderItem> findByOrderIdOrderByCreatedAtAsc(Long orderId);
    
    List<OrderItem> findByProductId(Long productId);
    
    List<OrderItem> findByProductVariantId(Long variantId);

    // Fulfillment status queries
    List<OrderItem> findByFulfillmentStatus(OrderItem.FulfillmentStatus fulfillmentStatus);
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.fulfillmentStatus IN ('UNFULFILLED', 'PARTIALLY_FULFILLED') " +
           "ORDER BY oi.createdAt ASC")
    List<OrderItem> findItemsAwaitingFulfillment();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.fulfillmentStatus = 'SHIPPED' AND oi.deliveredAt IS NULL " +
           "ORDER BY oi.shippedAt ASC")
    List<OrderItem> findShippedItemsAwaitingDelivery();

    // Inventory management queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.reservedInventory = true")
    List<OrderItem> findItemsWithReservedInventory();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.reservedInventory = true AND oi.inventoryReservedAt < :cutoffTime")
    List<OrderItem> findStaleInventoryReservations(@Param("cutoffTime") LocalDateTime cutoffTime);
    
    @Query("SELECT oi.productId, oi.productVariant.id, SUM(oi.quantity) FROM OrderItem oi " +
           "WHERE oi.reservedInventory = true " +
           "GROUP BY oi.productId, oi.productVariant.id")
    List<Object[]> getInventoryReservationSummary();

    // Age verification queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.ageRestricted = true")
    List<OrderItem> findAgeRestrictedItems();
    
    @Query("SELECT oi FROM OrderItem oi JOIN oi.order o WHERE oi.ageRestricted = true " +
           "AND o.ageVerifiedAt IS NULL")
    List<OrderItem> findAgeRestrictedItemsAwaitingVerification();

    // Return and refund queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.returnedQuantity > 0")
    List<OrderItem> findItemsWithReturns();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.refundedQuantity > 0")
    List<OrderItem> findItemsWithRefunds();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.fulfillmentStatus = 'DELIVERED' " +
           "AND oi.returnedQuantity < oi.quantity")
    List<OrderItem> findItemsEligibleForReturn();

    // Product analytics
    @Query("SELECT oi.productId, oi.productName, COUNT(oi), SUM(oi.quantity), SUM(oi.lineTotal) FROM OrderItem oi " +
           "JOIN oi.order o WHERE o.paymentStatus = 'PAID' " +
           "GROUP BY oi.productId, oi.productName ORDER BY COUNT(oi) DESC")
    List<Object[]> getPopularProductStats();
    
    @Query("SELECT oi.categoryName, COUNT(oi), SUM(oi.lineTotal) FROM OrderItem oi " +
           "JOIN oi.order o WHERE o.paymentStatus = 'PAID' AND oi.categoryName IS NOT NULL " +
           "GROUP BY oi.categoryName ORDER BY SUM(oi.lineTotal) DESC")
    List<Object[]> getCategoryRevenueStats();
    
    @Query("SELECT oi.vendor, COUNT(oi), SUM(oi.lineTotal) FROM OrderItem oi " +
           "JOIN oi.order o WHERE o.paymentStatus = 'PAID' AND oi.vendor IS NOT NULL " +
           "GROUP BY oi.vendor ORDER BY SUM(oi.lineTotal) DESC")
    List<Object[]> getVendorRevenueStats();

    // Revenue calculations
    @Query("SELECT SUM(oi.lineTotal) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND o.createdAt >= :startDate AND o.createdAt <= :endDate")
    BigDecimal getTotalRevenueInPeriod(@Param("startDate") LocalDateTime startDate, 
                                      @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT SUM(oi.lineTotal) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND oi.productId = :productId")
    BigDecimal getTotalRevenueByProduct(@Param("productId") Long productId);

    // Quantity sold analytics
    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND oi.productId = :productId")
    Long getTotalQuantitySoldByProduct(@Param("productId") Long productId);
    
    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND o.createdAt >= :startDate AND o.createdAt <= :endDate")
    Long getTotalQuantitySoldInPeriod(@Param("startDate") LocalDateTime startDate, 
                                     @Param("endDate") LocalDateTime endDate);

    // Discount and savings analytics
    @Query("SELECT SUM(oi.lineDiscount) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND o.createdAt >= :startDate AND o.createdAt <= :endDate")
    BigDecimal getTotalDiscountsInPeriod(@Param("startDate") LocalDateTime startDate, 
                                        @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.compareAtPrice IS NOT NULL " +
           "AND oi.unitPrice < oi.compareAtPrice")
    List<OrderItem> findItemsOnSale();

    // Gift order analytics
    @Query("SELECT oi FROM OrderItem oi WHERE oi.isGift = true")
    List<OrderItem> findGiftItems();
    
    @Query("SELECT COUNT(oi) FROM OrderItem oi WHERE oi.isGift = true")
    Long countGiftItems();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.giftMessage IS NOT NULL")
    List<OrderItem> findItemsWithGiftMessages();

    // Fulfillment performance
    @Query("SELECT AVG(EXTRACT(EPOCH FROM (oi.shippedAt - oi.createdAt))/86400) FROM OrderItem oi " +
           "WHERE oi.shippedAt IS NOT NULL AND oi.createdAt >= :startDate")
    Double getAverageFulfillmentTimeDays(@Param("startDate") LocalDateTime startDate);
    
    @Query("SELECT AVG(EXTRACT(EPOCH FROM (oi.deliveredAt - oi.shippedAt))/86400) FROM OrderItem oi " +
           "WHERE oi.deliveredAt IS NOT NULL AND oi.shippedAt IS not NULL AND oi.shippedAt >= :startDate")
    Double getAverageDeliveryTimeDays(@Param("startDate") LocalDateTime startDate);

    // Weight and shipping analytics
    @Query("SELECT SUM(oi.productWeight * oi.quantity) FROM OrderItem oi JOIN oi.order o " +
           "WHERE o.paymentStatus = 'PAID' AND oi.productWeight IS NOT NULL")
    BigDecimal getTotalWeightShipped();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.requiresShipping = false")
    List<OrderItem> findDigitalOrPickupItems();

    // Tracking queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.trackingNumber IS NOT NULL ORDER BY oi.shippedAt DESC")
    List<OrderItem> findItemsWithTracking();
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.trackingNumber = :trackingNumber")
    List<OrderItem> findItemsByTrackingNumber(@Param("trackingNumber") String trackingNumber);

    // Date-based analytics
    @Query("SELECT DATE(oi.createdAt), COUNT(oi), SUM(oi.lineTotal) FROM OrderItem oi " +
           "JOIN oi.order o WHERE o.paymentStatus = 'PAID' " +
           "AND oi.createdAt >= :startDate AND oi.createdAt <= :endDate " +
           "GROUP BY DATE(oi.createdAt) ORDER BY DATE(oi.createdAt)")
    List<Object[]> getDailyItemStats(@Param("startDate") LocalDateTime startDate, 
                                    @Param("endDate") LocalDateTime endDate);

    // SKU-based queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.productSku = :sku OR oi.variantSku = :sku")
    List<OrderItem> findItemsBySku(@Param("sku") String sku);
    
    @Query("SELECT oi.productSku, oi.variantSku, COUNT(oi), SUM(oi.quantity) FROM OrderItem oi " +
           "JOIN oi.order o WHERE o.paymentStatus = 'PAID' " +
           "GROUP BY oi.productSku, oi.variantSku ORDER BY COUNT(oi) DESC")
    List<Object[]> getSkuPerformanceStats();

    // Custom properties queries
    @Query("SELECT oi FROM OrderItem oi WHERE oi.customProperties IS NOT NULL")
    List<OrderItem> findItemsWithCustomProperties();

    // Recently added items
    @Query("SELECT oi FROM OrderItem oi WHERE oi.createdAt >= :since ORDER BY oi.createdAt DESC")
    List<OrderItem> findRecentItems(@Param("since") LocalDateTime since);

    // Batch operations for fulfillment
    @Query("SELECT oi FROM OrderItem oi WHERE oi.order.id IN :orderIds ORDER BY oi.order.id, oi.id")
    List<OrderItem> findItemsByOrderIds(@Param("orderIds") List<Long> orderIds);
}