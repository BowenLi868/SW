package com.silkywhisper.repositories;

import com.silkywhisper.models.Collection;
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
 * Repository interface for Collection entity operations
 */
@Repository
public interface CollectionRepository extends JpaRepository<Collection, Long> {

    // Basic collection queries
    Optional<Collection> findByHandle(String handle);
    
    boolean existsByHandle(String handle);

    // Published collections
    @Query("SELECT c FROM Collection c WHERE c.isPublished = true AND c.isVisible = true ORDER BY c.sortOrder ASC, c.name ASC")
    List<Collection> findPublishedCollections();

    @Query("SELECT c FROM Collection c WHERE c.isPublished = true AND c.isVisible = true ORDER BY c.sortOrder ASC")
    Page<Collection> findPublishedCollections(Pageable pageable);

    // Featured collections
    @Query("SELECT c FROM Collection c WHERE c.isFeatured = true AND c.isPublished = true ORDER BY c.sortOrder ASC")
    List<Collection> findFeaturedCollections();

    // Menu collections
    @Query("SELECT c FROM Collection c WHERE c.showInMainMenu = true AND c.isPublished = true ORDER BY c.menuPosition ASC, c.name ASC")
    List<Collection> findMenuCollections();

    // Collection type queries
    @Query("SELECT c FROM Collection c WHERE c.collectionType = :type AND c.isPublished = true")
    List<Collection> findByCollectionType(@Param("type") Collection.CollectionType type);

    @Query("SELECT c FROM Collection c WHERE c.collectionCategory = :category AND c.isPublished = true")
    List<Collection> findByCollectionCategory(@Param("category") Collection.CollectionCategory category);

    // Age verification queries
    @Query("SELECT c FROM Collection c WHERE c.requiresAgeVerification = true AND c.isPublished = true")
    List<Collection> findAgeRestrictedCollections();

    @Query("SELECT c FROM Collection c WHERE c.containsAdultContent = false AND c.isPublished = true")
    List<Collection> findNonAdultCollections();

    // Promotional collections
    @Query("SELECT c FROM Collection c WHERE c.isPromotional = true AND c.isPublished = true AND " +
           "(c.promotionStartDate IS NULL OR c.promotionStartDate <= :now) AND " +
           "(c.promotionEndDate IS NULL OR c.promotionEndDate >= :now)")
    List<Collection> findActivePromotionalCollections(@Param("now") LocalDateTime now);

    @Query("SELECT c FROM Collection c WHERE c.isPromotional = true AND c.promotionEndDate IS NOT NULL AND c.promotionEndDate < :now")
    List<Collection> findExpiredPromotionalCollections(@Param("now") LocalDateTime now);

    // Search functionality
    @Query("SELECT c FROM Collection c WHERE c.isPublished = true AND c.isVisible = true AND " +
           "(LOWER(c.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(c.seoKeywords) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Collection> searchPublishedCollections(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Localization queries
    @Query("SELECT c FROM Collection c WHERE " +
           "(:language = 'en' OR (c.nameFr IS NOT NULL AND c.descriptionFr IS NOT NULL)) AND " +
           "c.isPublished = true ORDER BY c.sortOrder ASC")
    List<Collection> findCollectionsByLanguage(@Param("language") String language);

    // Analytics queries
    @Query("SELECT COUNT(c) FROM Collection c WHERE c.isPublished = true")
    Long countPublishedCollections();

    @Query("SELECT c FROM Collection c WHERE c.isPublished = true ORDER BY c.viewCount DESC")
    Page<Collection> findMostViewedCollections(Pageable pageable);

    @Query("SELECT c FROM Collection c WHERE c.isPublished = true AND c.productCount > 0 ORDER BY c.productCount DESC")
    Page<Collection> findCollectionsWithMostProducts(Pageable pageable);

    @Query("SELECT AVG(c.viewCount) FROM Collection c WHERE c.isPublished = true")
    Double getAverageViewCount();

    // Performance queries
    @Query("SELECT c FROM Collection c WHERE c.conversionRate IS NOT NULL ORDER BY c.conversionRate DESC")
    Page<Collection> findBestPerformingCollections(Pageable pageable);

    @Query("SELECT c FROM Collection c WHERE c.averageOrderValue IS NOT NULL ORDER BY c.averageOrderValue DESC")
    Page<Collection> findHighestValueCollections(Pageable pageable);

    // Time-based queries
    @Query("SELECT c FROM Collection c WHERE c.createdAt >= :startDate AND c.createdAt <= :endDate")
    List<Collection> findCollectionsCreatedInPeriod(@Param("startDate") LocalDateTime startDate,
                                                   @Param("endDate") LocalDateTime endDate);

    @Query("SELECT c FROM Collection c WHERE c.publishedAt >= :since ORDER BY c.publishedAt DESC")
    List<Collection> findRecentlyPublishedCollections(@Param("since") LocalDateTime since);

    // Empty collections
    @Query("SELECT c FROM Collection c WHERE c.productCount = 0 OR c.productCount IS NULL")
    List<Collection> findEmptyCollections();

    // SEO queries
    @Query("SELECT c FROM Collection c WHERE c.seoTitle IS NULL OR c.seoDescription IS NULL")
    List<Collection> findCollectionsNeedingSeoOptimization();

    @Query("SELECT c FROM Collection c WHERE c.canonicalUrl IS NOT NULL")
    List<Collection> findCollectionsWithCanonicalUrls();

    // Admin queries
    @Query("SELECT c.collectionCategory, COUNT(c) FROM Collection c " +
           "WHERE c.isPublished = true GROUP BY c.collectionCategory ORDER BY COUNT(c) DESC")
    List<Object[]> countCollectionsByCategory();

    @Query("SELECT c.collectionType, COUNT(c) FROM Collection c " +
           "GROUP BY c.collectionType")
    List<Object[]> countCollectionsByType();

    // Maintenance queries
    @Query("SELECT c FROM Collection c WHERE c.collectionType = 'AUTOMATIC' AND c.automaticRules IS NOT NULL")
    List<Collection> findAutomaticCollections();

    @Query("SELECT c FROM Collection c WHERE c.isPublished = false ORDER BY c.updatedAt DESC")
    List<Collection> findDraftCollections();
}