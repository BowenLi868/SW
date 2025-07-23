package com.silkywhisper.repositories;

import com.silkywhisper.models.Product;
import com.silkywhisper.models.Category;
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
 * Repository interface for Product entity operations
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Basic product queries
    Optional<Product> findBySku(String sku);
    
    boolean existsBySku(String sku);

    // Published and active products
    @Query("SELECT p FROM Product p WHERE p.isPublished = true AND p.status = 'ACTIVE'")
    List<Product> findPublishedProducts();

    @Query("SELECT p FROM Product p WHERE p.isPublished = true AND p.status = 'ACTIVE'")
    Page<Product> findPublishedProducts(Pageable pageable);

    // Category-based queries
    List<Product> findByCategoryAndIsPublishedTrue(Category category);
    
    @Query("SELECT p FROM Product p WHERE p.category.id = :categoryId AND p.isPublished = true")
    Page<Product> findByCategoryIdAndPublished(@Param("categoryId") Long categoryId, Pageable pageable);

    // Price-based queries
    @Query("SELECT p FROM Product p WHERE p.price BETWEEN :minPrice AND :maxPrice AND p.isPublished = true")
    Page<Product> findByPriceRange(@Param("minPrice") BigDecimal minPrice, 
                                   @Param("maxPrice") BigDecimal maxPrice, 
                                   Pageable pageable);

    // Sale products
    @Query("SELECT p FROM Product p WHERE p.compareAtPrice IS NOT NULL AND p.price < p.compareAtPrice AND p.isPublished = true")
    List<Product> findOnSaleProducts();

    @Query("SELECT p FROM Product p WHERE p.compareAtPrice IS NOT NULL AND p.price < p.compareAtPrice AND p.isPublished = true")
    Page<Product> findOnSaleProducts(Pageable pageable);

    // Featured products
    List<Product> findByIsFeaturedTrueAndIsPublishedTrue();

    // Inventory queries
    @Query("SELECT p FROM Product p WHERE p.trackInventory = true AND p.inventoryQuantity <= p.lowStockThreshold")
    List<Product> findLowStockProducts();

    @Query("SELECT p FROM Product p WHERE p.trackInventory = true AND p.inventoryQuantity = 0")
    List<Product> findOutOfStockProducts();

    @Query("SELECT p FROM Product p WHERE p.trackInventory = false OR p.inventoryQuantity > 0 OR p.allowBackorders = true")
    List<Product> findAvailableProducts();

    // Search queries
    @Query("SELECT p FROM Product p WHERE " +
           "LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.shortDescription) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.longDescription) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.tags) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.brand) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.vendor) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<Product> searchProducts(@Param("searchTerm") String searchTerm, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE " +
           "p.isPublished = true AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.shortDescription) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.tags) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Product> searchPublishedProducts(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Age restriction queries
    @Query("SELECT p FROM Product p WHERE p.ageRestricted = true AND p.isPublished = true")
    Page<Product> findAgeRestrictedProducts(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.ageRestricted = false AND p.isPublished = true")
    Page<Product> findNonAgeRestrictedProducts(Pageable pageable);

    // Brand and vendor queries
    List<Product> findByBrandAndIsPublishedTrue(String brand);
    
    List<Product> findByVendorAndIsPublishedTrue(String vendor);

    @Query("SELECT DISTINCT p.brand FROM Product p WHERE p.brand IS NOT NULL AND p.isPublished = true ORDER BY p.brand")
    List<String> findAllBrands();

    @Query("SELECT DISTINCT p.vendor FROM Product p WHERE p.vendor IS NOT NULL AND p.isPublished = true ORDER BY p.vendor")
    List<String> findAllVendors();

    // Recently added products
    @Query("SELECT p FROM Product p WHERE p.isPublished = true AND p.publishedAt >= :since ORDER BY p.publishedAt DESC")
    List<Product> findRecentlyPublished(@Param("since") LocalDateTime since);

    // Popular products
    @Query("SELECT p FROM Product p WHERE p.isPublished = true ORDER BY p.purchaseCount DESC, p.viewCount DESC")
    Page<Product> findPopularProducts(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isPublished = true ORDER BY p.averageRating DESC, p.reviewCount DESC")
    Page<Product> findTopRatedProducts(Pageable pageable);

    // Analytics queries
    @Query("SELECT COUNT(p) FROM Product p WHERE p.isPublished = true")
    Long countPublishedProducts();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.status = 'DRAFT'")
    Long countDraftProducts();

    @Query("SELECT p.category.name, COUNT(p) FROM Product p WHERE p.isPublished = true GROUP BY p.category.name")
    List<Object[]> countProductsByCategory();

    @Query("SELECT DATE(p.publishedAt), COUNT(p) FROM Product p " +
           "WHERE p.publishedAt >= :startDate AND p.publishedAt <= :endDate " +
           "GROUP BY DATE(p.publishedAt) ORDER BY DATE(p.publishedAt)")
    List<Object[]> getProductPublishingStats(@Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    // Collection-related queries
    @Query("SELECT p FROM Product p JOIN p.collections c WHERE c.id = :collectionId AND p.isPublished = true")
    Page<Product> findByCollectionId(@Param("collectionId") Long collectionId, Pageable pageable);

    // Advanced filtering
    @Query("SELECT p FROM Product p WHERE " +
           "(:categoryId IS NULL OR p.category.id = :categoryId) AND " +
           "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR p.price <= :maxPrice) AND " +
           "(:brand IS NULL OR p.brand = :brand) AND " +
           "(:inStock IS NULL OR :inStock = false OR (p.trackInventory = false OR p.inventoryQuantity > 0)) AND " +
           "p.isPublished = true")
    Page<Product> findWithFilters(@Param("categoryId") Long categoryId,
                                 @Param("minPrice") BigDecimal minPrice,
                                 @Param("maxPrice") BigDecimal maxPrice,
                                 @Param("brand") String brand,
                                 @Param("inStock") Boolean inStock,
                                 Pageable pageable);

    // SEO queries
    @Query("SELECT p FROM Product p WHERE p.seoHandle = :handle AND p.isPublished = true")
    Optional<Product> findByPublishedSeoHandle(@Param("handle") String handle);

    @Query("SELECT p FROM Product p WHERE p.seoTitle IS NULL OR p.seoDescription IS NULL")
    List<Product> findProductsNeedingSeoOptimization();
}