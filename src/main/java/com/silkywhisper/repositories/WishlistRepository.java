package com.silkywhisper.repositories;

import com.silkywhisper.models.Wishlist;
import com.silkywhisper.models.User;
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
 * Repository interface for Wishlist entity operations
 */
@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    // User wishlist queries
    List<Wishlist> findByUserAndIsActiveTrue(User user);
    
    @Query("SELECT w FROM Wishlist w WHERE w.user.id = :userId AND w.isActive = true ORDER BY w.isDefault DESC, w.createdAt DESC")
    List<Wishlist> findActiveWishlistsByUserId(@Param("userId") Long userId);

    Optional<Wishlist> findByUserAndIsDefaultTrueAndIsActiveTrue(User user);

    @Query("SELECT w FROM Wishlist w WHERE w.user.id = :userId AND w.isDefault = true AND w.isActive = true")
    Optional<Wishlist> findDefaultWishlistByUserId(@Param("userId") Long userId);

    // Public wishlist queries
    @Query("SELECT w FROM Wishlist w WHERE w.isPublic = true AND w.allowPublicViewing = true AND w.isActive = true")
    Page<Wishlist> findPublicWishlists(Pageable pageable);

    @Query("SELECT w FROM Wishlist w WHERE w.isGiftRegistry = true AND w.isPublic = true AND w.isActive = true")
    Page<Wishlist> findPublicGiftRegistries(Pageable pageable);

    // Share code queries
    @Query("SELECT w FROM Wishlist w WHERE w.shareCode = :shareCode AND w.shareCodeExpiresAt > :now")
    Optional<Wishlist> findByValidShareCode(@Param("shareCode") String shareCode, @Param("now") LocalDateTime now);

    @Query("SELECT w FROM Wishlist w WHERE w.shareCode IS NOT NULL AND w.shareCodeExpiresAt < :now")
    List<Wishlist> findWishlistsWithExpiredShareCodes(@Param("now") LocalDateTime now);

    // Gift registry queries
    @Query("SELECT w FROM Wishlist w WHERE w.isGiftRegistry = true AND w.isActive = true")
    List<Wishlist> findGiftRegistries();

    @Query("SELECT w FROM Wishlist w WHERE w.isGiftRegistry = true AND w.eventDate >= :startDate AND w.eventDate <= :endDate")
    List<Wishlist> findGiftRegistriesByEventDateRange(@Param("startDate") LocalDateTime startDate,
                                                     @Param("endDate") LocalDateTime endDate);

    @Query("SELECT w FROM Wishlist w WHERE w.isGiftRegistry = true AND w.eventDate BETWEEN :today AND :upcomingDate")
    List<Wishlist> findUpcomingGiftRegistries(@Param("today") LocalDateTime today,
                                            @Param("upcomingDate") LocalDateTime upcomingDate);

    // Search queries
    @Query("SELECT w FROM Wishlist w WHERE w.isPublic = true AND w.allowPublicViewing = true AND " +
           "(LOWER(w.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(w.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(w.eventName) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Wishlist> searchPublicWishlists(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Activity queries
    @Query("SELECT w FROM Wishlist w WHERE w.lastItemAddedAt >= :since")
    List<Wishlist> findRecentlyUpdatedWishlists(@Param("since") LocalDateTime since);

    @Query("SELECT w FROM Wishlist w WHERE w.lastViewedAt >= :since")
    List<Wishlist> findRecentlyViewedWishlists(@Param("since") LocalDateTime since);

    // Analytics queries
    @Query("SELECT COUNT(w) FROM Wishlist w WHERE w.isActive = true")
    Long countActiveWishlists();

    @Query("SELECT COUNT(w) FROM Wishlist w WHERE w.isPublic = true AND w.allowPublicViewing = true")
    Long countPublicWishlists();

    @Query("SELECT AVG(w.totalItems) FROM Wishlist w WHERE w.isActive = true AND w.totalItems > 0")
    Double getAverageWishlistSize();

    @Query("SELECT w FROM Wishlist w WHERE w.isActive = true ORDER BY w.totalItems DESC")
    Page<Wishlist> findLargestWishlists(Pageable pageable);

    @Query("SELECT w FROM Wishlist w WHERE w.isActive = true ORDER BY w.viewCount DESC")
    Page<Wishlist> findMostViewedWishlists(Pageable pageable);

    // Time-based analytics
    @Query("SELECT DATE(w.createdAt), COUNT(w) FROM Wishlist w " +
           "WHERE w.createdAt >= :startDate AND w.createdAt <= :endDate " +
           "GROUP BY DATE(w.createdAt) ORDER BY DATE(w.createdAt)")
    List<Object[]> getWishlistCreationStats(@Param("startDate") LocalDateTime startDate,
                                           @Param("endDate") LocalDateTime endDate);

    // Adult content and privacy
    @Query("SELECT w FROM Wishlist w WHERE w.hideAdultContentFromSharing = true")
    List<Wishlist> findWishlistsHidingAdultContent();

    @Query("SELECT w FROM Wishlist w WHERE w.requiresAgeVerificationToView = true")
    List<Wishlist> findWishlistsRequiringAgeVerification();

    @Query("SELECT w FROM Wishlist w WHERE w.discreetModeEnabled = true")
    List<Wishlist> findWishlistsInDiscreetMode();
}