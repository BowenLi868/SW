package com.silkywhisper.repositories;

import com.silkywhisper.models.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for CartItem entity operations
 */
@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // Cart-specific queries
    List<CartItem> findByCartId(Long cartId);
    
    List<CartItem> findByCartIdOrderByCreatedAtAsc(Long cartId);
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.cart.id = :cartId AND ci.cart.isActive = true")
    List<CartItem> findByActiveCartId(@Param("cartId") Long cartId);

    // Product-specific queries
    List<CartItem> findByProductId(Long productId);
    
    Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.cart.id = :cartId AND ci.product.id = :productId " +
           "AND (:variantId IS NULL OR ci.productVariant.id = :variantId)")
    Optional<CartItem> findByCartIdAndProductIdAndVariantId(@Param("cartId") Long cartId,
                                                           @Param("productId") Long productId,
                                                           @Param("variantId") Long variantId);

    // Availability and stock queries
    @Query("SELECT ci FROM CartItem ci WHERE ci.isAvailable = false")
    List<CartItem> findUnavailableItems();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.outOfStock = true")
    List<CartItem> findOutOfStockItems();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.availabilityCheckedAt IS NULL OR " +
           "ci.availabilityCheckedAt < :cutoffTime")
    List<CartItem> findItemsNeedingAvailabilityCheck(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Age-restricted items
    @Query("SELECT ci FROM CartItem ci WHERE ci.ageRestricted = true")
    List<CartItem> findAgeRestrictedItems();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.cart.id = :cartId AND ci.ageRestricted = true")
    List<CartItem> findAgeRestrictedItemsByCartId(@Param("cartId") Long cartId);

    // Gift and special items
    @Query("SELECT ci FROM CartItem ci WHERE ci.isGift = true")
    List<CartItem> findGiftItems();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.giftMessage IS NOT NULL")
    List<CartItem> findItemsWithGiftMessages();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.specialInstructions IS NOT NULL")
    List<CartItem> findItemsWithSpecialInstructions();

    // Pricing and discount queries
    @Query("SELECT ci FROM CartItem ci WHERE ci.compareAtPrice IS NOT NULL AND " +
           "ci.unitPrice < ci.compareAtPrice")
    List<CartItem> findItemsOnSale();
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.lineDiscount > 0")
    List<CartItem> findItemsWithDiscounts();

    // Analytics queries
    @Query("SELECT ci.productId, COUNT(ci), SUM(ci.quantity) FROM CartItem ci " +
           "WHERE ci.cart.isActive = true " +
           "GROUP BY ci.productId ORDER BY COUNT(ci) DESC")
    List<Object[]> getPopularProductsInCarts();
    
    @Query("SELECT ci.categoryName, COUNT(ci), SUM(ci.lineTotal) FROM CartItem ci " +
           "WHERE ci.cart.isActive = true AND ci.categoryName IS NOT NULL " +
           "GROUP BY ci.categoryName ORDER BY SUM(ci.lineTotal) DESC")
    List<Object[]> getCategoryStatsInCarts();
    
    @Query("SELECT ci.vendor, COUNT(ci), SUM(ci.lineTotal) FROM CartItem ci " +
           "WHERE ci.cart.isActive = true AND ci.vendor IS NOT NULL " +
           "GROUP BY ci.vendor ORDER BY SUM(ci.lineTotal) DESC")
    List<Object[]> getVendorStatsInCarts();

    // Total calculations
    @Query("SELECT SUM(ci.lineTotal) FROM CartItem ci WHERE ci.cart.id = :cartId")
    java.math.BigDecimal getTotalValueByCartId(@Param("cartId") Long cartId);
    
    @Query("SELECT SUM(ci.quantity) FROM CartItem ci WHERE ci.cart.id = :cartId")
    Integer getTotalQuantityByCartId(@Param("cartId") Long cartId);
    
    @Query("SELECT SUM(ci.getTotalWeight()) FROM CartItem ci WHERE ci.cart.id = :cartId")
    java.math.BigDecimal getTotalWeightByCartId(@Param("cartId") Long cartId);

    // Cleanup operations
    void deleteByCartId(Long cartId);
    
    @Query("DELETE FROM CartItem ci WHERE ci.cart.id IN " +
           "(SELECT c.id FROM Cart c WHERE c.isActive = false AND c.updatedAt < :cutoffDate)")
    void deleteItemsFromInactiveCarts(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Inventory impact analysis
    @Query("SELECT ci.productId, ci.productVariant.id, SUM(ci.quantity) FROM CartItem ci " +
           "WHERE ci.cart.isActive = true " +
           "GROUP BY ci.productId, ci.productVariant.id")
    List<Object[]> getInventoryReservationNeeds();

    // Price change tracking
    @Query("SELECT ci FROM CartItem ci JOIN ci.product p WHERE " +
           "ci.unitPrice != p.price OR " +
           "(ci.productVariant IS NOT NULL AND ci.unitPrice != ci.productVariant.price)")
    List<CartItem> findItemsWithPriceChanges();

    // Shipping requirements
    @Query("SELECT ci FROM CartItem ci WHERE ci.requiresShipping = true AND ci.cart.id = :cartId")
    List<CartItem> findShippableItemsByCartId(@Param("cartId") Long cartId);
    
    @Query("SELECT ci FROM CartItem ci WHERE ci.requiresShipping = false AND ci.cart.id = :cartId")
    List<CartItem> findNonShippableItemsByCartId(@Param("cartId") Long cartId);

    // Tax calculations
    @Query("SELECT ci FROM CartItem ci WHERE ci.isTaxable = true AND ci.cart.id = :cartId")
    List<CartItem> findTaxableItemsByCartId(@Param("cartId") Long cartId);
    
    @Query("SELECT SUM(ci.lineTotal) FROM CartItem ci WHERE ci.isTaxable = true AND ci.cart.id = :cartId")
    java.math.BigDecimal getTaxableAmountByCartId(@Param("cartId") Long cartId);

    // User behavior analysis
    @Query("SELECT ci.productId, AVG(ci.quantity) FROM CartItem ci " +
           "WHERE ci.cart.isActive = true " +
           "GROUP BY ci.productId")
    List<Object[]> getAverageQuantityByProduct();

    // Recently added items
    @Query("SELECT ci FROM CartItem ci WHERE ci.createdAt >= :since ORDER BY ci.createdAt DESC")
    List<CartItem> findRecentlyAddedItems(@Param("since") LocalDateTime since);

    // Custom search
    @Query("SELECT ci FROM CartItem ci WHERE " +
           "LOWER(ci.productName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ci.productSku) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(ci.variantName) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    List<CartItem> searchItems(@Param("searchTerm") String searchTerm);
}