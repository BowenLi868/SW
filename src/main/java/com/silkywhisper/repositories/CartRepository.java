package com.silkywhisper.repositories;

import com.silkywhisper.models.Cart;
import com.silkywhisper.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Cart entity operations
 */
@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    // User cart queries
    Optional<Cart> findByUserAndIsActiveTrue(User user);
    
    Optional<Cart> findByUserId(Long userId);
    
    @Query("SELECT c FROM Cart c WHERE c.user.id = :userId AND c.isActive = true")
    Optional<Cart> findActiveCartByUserId(@Param("userId") Long userId);

    // Session cart queries
    Optional<Cart> findBySessionIdAndIsActiveTrueAndIsGuestCartTrue(String sessionId);
    
    @Query("SELECT c FROM Cart c WHERE c.sessionId = :sessionId AND c.isActive = true")
    Optional<Cart> findActiveCartBySessionId(@Param("sessionId") String sessionId);

    // Abandoned cart queries
    @Query("SELECT c FROM Cart c WHERE c.isActive = true AND c.updatedAt < :cutoffTime AND c.totalItems > 0")
    List<Cart> findAbandonedCarts(@Param("cutoffTime") LocalDateTime cutoffTime);

    @Query("SELECT c FROM Cart c WHERE c.abandonedAt IS NOT NULL AND c.recoveryEmailSent = false")
    List<Cart> findAbandonedCartsNeedingRecovery();

    @Query("SELECT c FROM Cart c WHERE c.abandonedAt IS NOT NULL AND c.convertedToOrderId IS NULL")
    List<Cart> findUnconvertedAbandonedCarts();

    // Expired cart queries
    @Query("SELECT c FROM Cart c WHERE c.expiresAt IS NOT NULL AND c.expiresAt < :now")
    List<Cart> findExpiredCarts(@Param("now") LocalDateTime now);

    @Query("SELECT c FROM Cart c WHERE c.isGuestCart = true AND c.expiresAt < :now")
    List<Cart> findExpiredGuestCarts(@Param("now") LocalDateTime now);

    // Age verification queries
    @Query("SELECT c FROM Cart c WHERE c.ageVerificationRequired = true AND c.ageVerified = false")
    List<Cart> findCartsRequiringAgeVerification();

    // Analytics queries
    @Query("SELECT COUNT(c) FROM Cart c WHERE c.isActive = true")
    Long countActiveCarts();

    @Query("SELECT COUNT(c) FROM Cart c WHERE c.isGuestCart = true AND c.isActive = true")
    Long countActiveGuestCarts();

    @Query("SELECT AVG(c.totalAmount) FROM Cart c WHERE c.totalAmount > 0 AND c.isActive = true")
    java.math.BigDecimal getAverageCartValue();

    @Query("SELECT c FROM Cart c WHERE c.isActive = true ORDER BY c.totalAmount DESC")
    org.springframework.data.domain.Page<Cart> findHighestValueCarts(org.springframework.data.domain.Pageable pageable);

    // Free shipping queries
    @Query("SELECT c FROM Cart c WHERE c.freeShippingThresholdMet = true AND c.isActive = true")
    List<Cart> findCartsWithFreeShipping();

    @Query("SELECT c FROM Cart c WHERE c.amountNeededForFreeShipping IS NOT NULL AND c.amountNeededForFreeShipping > 0")
    List<Cart> findCartsNearFreeShippingThreshold();

    // Tax jurisdiction queries
    @Query("SELECT c.taxJurisdiction, COUNT(c), AVG(c.taxAmount) FROM Cart c " +
           "WHERE c.taxJurisdiction IS NOT NULL AND c.isActive = true " +
           "GROUP BY c.taxJurisdiction")
    List<Object[]> getCartTaxStatsByJurisdiction();

    // Conversion tracking
    @Query("SELECT COUNT(c) FROM Cart c WHERE c.convertedToOrderId IS NOT NULL")
    Long countConvertedCarts();

    @Query("SELECT c FROM Cart c WHERE c.convertedAt >= :startDate AND c.convertedAt <= :endDate")
    List<Cart> findCartsConvertedInPeriod(@Param("startDate") LocalDateTime startDate, 
                                         @Param("endDate") LocalDateTime endDate);

    // Bulk operations
    @Modifying
    @Query("UPDATE Cart c SET c.isActive = false WHERE c.expiresAt < :now")
    int deactivateExpiredCarts(@Param("now") LocalDateTime now);

    @Modifying
    @Query("DELETE FROM Cart c WHERE c.isGuestCart = true AND c.expiresAt < :cutoff")
    int deleteOldGuestCarts(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("UPDATE Cart c SET c.abandonedAt = :now WHERE c.abandonedAt IS NULL AND " +
           "c.isActive = true AND c.updatedAt < :cutoffTime AND c.totalItems > 0")
    int markCartsAsAbandoned(@Param("now") LocalDateTime now, @Param("cutoffTime") LocalDateTime cutoffTime);

    // Recovery and email campaigns
    @Query("SELECT c FROM Cart c WHERE c.user IS NOT NULL AND c.abandonedAt IS NOT NULL AND " +
           "c.recoveryEmailSent = false AND c.user.marketingConsent = true")
    List<Cart> findCartsEligibleForRecoveryEmail();

    @Modifying
    @Query("UPDATE Cart c SET c.recoveryEmailSent = true, c.recoveryEmailSentAt = :now WHERE c.id IN :cartIds")
    int markRecoveryEmailSent(@Param("cartIds") List<Long> cartIds, @Param("now") LocalDateTime now);

    // Time-based analytics
    @Query("SELECT DATE(c.createdAt), COUNT(c) FROM Cart c " +
           "WHERE c.createdAt >= :startDate AND c.createdAt <= :endDate " +
           "GROUP BY DATE(c.createdAt) ORDER BY DATE(c.createdAt)")
    List<Object[]> getCartCreationStats(@Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);

    // Value range queries
    @Query("SELECT c FROM Cart c WHERE c.totalAmount BETWEEN :minAmount AND :maxAmount AND c.isActive = true")
    List<Cart> findCartsByValueRange(@Param("minAmount") java.math.BigDecimal minAmount,
                                    @Param("maxAmount") java.math.BigDecimal maxAmount);
}