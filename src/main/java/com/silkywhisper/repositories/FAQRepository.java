package com.silkywhisper.repositories;

import com.silkywhisper.models.FAQ;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for FAQ entity operations
 */
@Repository
public interface FAQRepository extends JpaRepository<FAQ, Long> {

    // Basic FAQ queries
    List<FAQ> findByIsActiveTrueOrderByDisplayOrderAsc();
    
    List<FAQ> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(FAQ.FAQCategory category);
    
    Page<FAQ> findByIsActiveTrueOrderByDisplayOrderAsc(Pageable pageable);
    
    Page<FAQ> findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(FAQ.FAQCategory category, Pageable pageable);

    // Featured FAQs
    List<FAQ> findByIsFeaturedTrueAndIsActiveTrueOrderByDisplayOrderAsc();
    
    @Query("SELECT f FROM FAQ f WHERE f.isFeatured = true AND f.isActive = true " +
           "ORDER BY f.displayOrder ASC")
    List<FAQ> findFeaturedFAQs(@Param("limit") int limit);

    // Popular and helpful FAQs
    @Query("SELECT f FROM FAQ f WHERE f.isActive = true " +
           "ORDER BY f.viewCount DESC")
    List<FAQ> findMostViewedFAQs(Pageable pageable);
    
    @Query("SELECT f FROM FAQ f WHERE f.isActive = true AND " +
           "(f.helpfulCount + f.notHelpfulCount) > 0 " +
           "ORDER BY (CAST(f.helpfulCount AS double) / (f.helpfulCount + f.notHelpfulCount)) DESC")
    List<FAQ> findMostHelpfulFAQs(Pageable pageable);

    // Search functionality
    @Query("SELECT f FROM FAQ f WHERE " +
           "(LOWER(f.question) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.questionFr) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.answer) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.answerFr) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.keywords) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(f.tags) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) " +
           "AND f.isActive = true ORDER BY f.viewCount DESC, f.displayOrder ASC")
    Page<FAQ> searchFAQs(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Category-based queries
    @Query("SELECT DISTINCT f.category FROM FAQ f WHERE f.isActive = true " +
           "ORDER BY f.category ASC")
    List<FAQ.FAQCategory> findActiveCategories();
    
    @Query("SELECT f.category, COUNT(f) FROM FAQ f WHERE f.isActive = true " +
           "GROUP BY f.category ORDER BY COUNT(f) DESC")
    List<Object[]> getFAQCountByCategory();

    // Province-specific FAQs
    @Query("SELECT f FROM FAQ f WHERE f.isActive = true AND " +
           "(f.applicableProvinces IS NULL OR f.applicableProvinces = '' OR " +
           "f.applicableProvinces LIKE CONCAT('%', :province, '%')) " +
           "ORDER BY f.displayOrder ASC")
    List<FAQ> findFAQsApplicableToProvince(@Param("province") String province);

    // Age-restricted content
    @Query("SELECT f FROM FAQ f WHERE f.ageRestricted = :ageRestricted AND f.isActive = true " +
           "ORDER BY f.displayOrder ASC")
    List<FAQ> findByAgeRestricted(@Param("ageRestricted") Boolean ageRestricted);

    // Related FAQs
    @Query("SELECT f FROM FAQ f WHERE f.id IN :faqIds AND f.isActive = true " +
           "ORDER BY f.displayOrder ASC")
    List<FAQ> findRelatedFAQs(@Param("faqIds") List<Long> faqIds);

    // Analytics and engagement
    @Modifying
    @Query("UPDATE FAQ f SET f.viewCount = f.viewCount + 1 WHERE f.id = :faqId")
    void incrementViewCount(@Param("faqId") Long faqId);
    
    @Modifying
    @Query("UPDATE FAQ f SET f.helpfulCount = f.helpfulCount + 1 WHERE f.id = :faqId")
    void incrementHelpfulCount(@Param("faqId") Long faqId);
    
    @Modifying
    @Query("UPDATE FAQ f SET f.notHelpfulCount = f.notHelpfulCount + 1 WHERE f.id = :faqId")
    void incrementNotHelpfulCount(@Param("faqId") Long faqId);

    // Content management
    @Query("SELECT f FROM FAQ f WHERE f.answer IS NULL OR f.answer = '' " +
           "AND f.isActive = true")
    List<FAQ> findFAQsWithoutAnswer();
    
    @Query("SELECT f FROM FAQ f WHERE (f.answerFr IS NULL OR f.answerFr = '') " +
           "AND f.isActive = true")
    List<FAQ> findFAQsWithoutFrenchAnswer();

    // Recent activity
    @Query("SELECT f FROM FAQ f WHERE f.updatedAt >= :since AND f.isActive = true " +
           "ORDER BY f.updatedAt DESC")
    List<FAQ> findRecentlyUpdated(@Param("since") java.time.LocalDateTime since);

    // Admin queries
    List<FAQ> findAllByOrderByCategoryAscDisplayOrderAsc();
    
    @Query("SELECT f FROM FAQ f WHERE f.isActive = :active " +
           "ORDER BY f.category ASC, f.displayOrder ASC")
    List<FAQ> findByActiveStatus(@Param("active") Boolean active);

    // Statistics
    @Query("SELECT COUNT(f) FROM FAQ f WHERE f.isActive = true")
    Long countActiveFAQs();
    
    @Query("SELECT AVG(f.viewCount) FROM FAQ f WHERE f.isActive = true")
    Double getAverageViewCount();
    
    @Query("SELECT AVG(CAST(f.helpfulCount AS double) / NULLIF(f.helpfulCount + f.notHelpfulCount, 0)) " +
           "FROM FAQ f WHERE f.isActive = true AND (f.helpfulCount + f.notHelpfulCount) > 0")
    Double getAverageHelpfulnessRatio();

    // Tag-based queries
    @Query("SELECT f FROM FAQ f WHERE f.tags LIKE CONCAT('%', :tag, '%') " +
           "AND f.isActive = true ORDER BY f.displayOrder ASC")
    List<FAQ> findByTag(@Param("tag") String tag);
    
    @Query("SELECT DISTINCT TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(f.tags, ',', numbers.n), ',', -1)) as tag " +
           "FROM FAQ f " +
           "CROSS JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) numbers " +
           "WHERE f.tags IS NOT NULL AND f.isActive = true AND " +
           "CHAR_LENGTH(f.tags) - CHAR_LENGTH(REPLACE(f.tags, ',', '')) >= numbers.n - 1 " +
           "ORDER BY tag")
    List<String> findAllTags();

    // Batch operations
    @Modifying
    @Query("UPDATE FAQ f SET f.isActive = :active WHERE f.id IN :faqIds")
    void updateActiveStatus(@Param("faqIds") List<Long> faqIds, @Param("active") Boolean active);
    
    @Modifying
    @Query("UPDATE FAQ f SET f.category = :category WHERE f.id IN :faqIds")
    void updateCategory(@Param("faqIds") List<Long> faqIds, @Param("category") FAQ.FAQCategory category);
}