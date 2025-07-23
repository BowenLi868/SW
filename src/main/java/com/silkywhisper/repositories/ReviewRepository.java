package com.silkywhisper.repositories;

import com.silkywhisper.models.Review;
import com.silkywhisper.models.Product;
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
 * Repository interface for Review entity operations
 */
@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Product review queries
    List<Review> findByProductAndIsApprovedTrueOrderByCreatedAtDesc(Product product);
    
    @Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.isApproved = true ORDER BY r.createdAt DESC")
    Page<Review> findApprovedReviewsByProductId(@Param("productId") Long productId, Pageable pageable);

    @Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.isApproved = true AND r.rating >= :minRating")
    List<Review> findHighRatedReviewsByProduct(@Param("productId") Long productId, @Param("minRating") Integer minRating);

    // User review queries
    List<Review> findByUserOrderByCreatedAtDesc(User user);
    
    @Query("SELECT r FROM Review r WHERE r.user.id = :userId ORDER BY r.createdAt DESC")
    Page<Review> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId, Pageable pageable);

    // Duplicate review prevention
    @Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.user.id = :userId")
    Optional<Review> findByProductIdAndUserId(@Param("productId") Long productId, @Param("userId") Long userId);

    boolean existsByProductAndUser(Product product, User user);

    // Moderation queries
    @Query("SELECT r FROM Review r WHERE r.moderationStatus = 'PENDING' ORDER BY r.createdAt ASC")
    List<Review> findPendingReviews();

    @Query("SELECT r FROM Review r WHERE r.moderationStatus = :status")
    List<Review> findByModerationStatus(@Param("status") Review.ModerationStatus status);

    @Query("SELECT r FROM Review r WHERE r.isApproved = false AND r.moderationStatus IN ('PENDING', 'FLAGGED')")
    List<Review> findReviewsNeedingModeration();

    @Query("SELECT r FROM Review r WHERE r.reportCount > :threshold")
    List<Review> findReviewsWithManyReports(@Param("threshold") Integer threshold);

    // Age verification queries
    @Query("SELECT r FROM Review r WHERE r.requiresAgeVerificationToView = true AND r.isApproved = true")
    List<Review> findAgeRestrictedReviews();

    @Query("SELECT r FROM Review r WHERE r.reviewerAgeVerified = false AND r.containsAdultContent = true")
    List<Review> findUnverifiedAdultContentReviews();

    // Rating analysis
    @Query("SELECT AVG(CAST(r.rating as double)) FROM Review r WHERE r.product.id = :productId AND r.isApproved = true")
    Double getAverageRatingByProductId(@Param("productId") Long productId);

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.product.id = :productId AND r.isApproved = true GROUP BY r.rating ORDER BY r.rating DESC")
    List<Object[]> getRatingDistributionByProductId(@Param("productId") Long productId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId AND r.isApproved = true")
    Long countApprovedReviewsByProductId(@Param("productId") Long productId);

    // Verified purchase reviews
    @Query("SELECT r FROM Review r WHERE r.isVerifiedPurchase = true AND r.isApproved = true")
    List<Review> findVerifiedPurchaseReviews();

    @Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.isVerifiedPurchase = true AND r.isApproved = true")
    List<Review> findVerifiedReviewsByProductId(@Param("productId") Long productId);

    // Quality and helpfulness
    @Query("SELECT r FROM Review r WHERE r.isApproved = true ORDER BY r.helpfulCount DESC, r.rating DESC")
    Page<Review> findMostHelpfulReviews(Pageable pageable);

    @Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.isApproved = true ORDER BY r.helpfulCount DESC")
    List<Review> findMostHelpfulReviewsByProduct(@Param("productId") Long productId);

    @Query("SELECT r FROM Review r WHERE r.qualityScore >= :minScore AND r.isApproved = true")
    List<Review> findHighQualityReviews(@Param("minScore") BigDecimal minScore);

    // Recent reviews
    @Query("SELECT r FROM Review r WHERE r.isApproved = true AND r.createdAt >= :since ORDER BY r.createdAt DESC")
    List<Review> findRecentApprovedReviews(@Param("since") LocalDateTime since);

    // Spam detection
    @Query("SELECT r FROM Review r WHERE r.spamScore > :threshold AND r.moderationStatus != 'SPAM'")
    List<Review> findPotentialSpamReviews(@Param("threshold") BigDecimal threshold);

    @Query("SELECT r FROM Review r WHERE r.moderationStatus = 'SPAM'")
    List<Review> findSpamReviews();

    // Analytics queries
    @Query("SELECT COUNT(r) FROM Review r WHERE r.isApproved = true")
    Long countApprovedReviews();

    @Query("SELECT COUNT(r) FROM Review r WHERE r.isApproved = true AND r.createdAt >= :startDate")
    Long countApprovedReviewsSince(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT AVG(CAST(r.rating as double)) FROM Review r WHERE r.isApproved = true")
    Double getOverallAverageRating();

    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.isApproved = true GROUP BY r.rating ORDER BY r.rating DESC")
    List<Object[]> getOverallRatingDistribution();

    // Time-based analytics
    @Query("SELECT DATE(r.createdAt), COUNT(r), AVG(CAST(r.rating as double)) FROM Review r " +
           "WHERE r.isApproved = true AND r.createdAt >= :startDate AND r.createdAt <= :endDate " +
           "GROUP BY DATE(r.createdAt) ORDER BY DATE(r.createdAt)")
    List<Object[]> getDailyReviewStats(@Param("startDate") LocalDateTime startDate,
                                      @Param("endDate") LocalDateTime endDate);

    // Business response tracking
    @Query("SELECT r FROM Review r WHERE r.businessResponse IS NOT NULL")
    List<Review> findReviewsWithBusinessResponse();

    @Query("SELECT r FROM Review r WHERE r.businessResponse IS NULL AND r.rating <= :maxRating AND r.isApproved = true")
    List<Review> findLowRatedReviewsNeedingResponse(@Param("maxRating") Integer maxRating);

    // Language detection
    @Query("SELECT r FROM Review r WHERE r.languageDetected = :language AND r.isApproved = true")
    List<Review> findReviewsByLanguage(@Param("language") String language);

    // Search functionality
    @Query("SELECT r FROM Review r WHERE r.isApproved = true AND " +
           "(LOWER(r.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(r.reviewText) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Review> searchApprovedReviews(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Product performance insights
    @Query("SELECT r.product.id, AVG(CAST(r.rating as double)), COUNT(r) FROM Review r " +
           "WHERE r.isApproved = true GROUP BY r.product.id HAVING COUNT(r) >= :minReviews " +
           "ORDER BY AVG(CAST(r.rating as double)) DESC")
    List<Object[]> findTopRatedProductsWithMinReviews(@Param("minReviews") Long minReviews);

    @Query("SELECT r.product.id, AVG(CAST(r.rating as double)), COUNT(r) FROM Review r " +
           "WHERE r.isApproved = true GROUP BY r.product.id HAVING COUNT(r) >= :minReviews " +
           "ORDER BY AVG(CAST(r.rating as double)) ASC")
    List<Object[]> findLowestRatedProductsWithMinReviews(@Param("minReviews") Long minReviews);
}