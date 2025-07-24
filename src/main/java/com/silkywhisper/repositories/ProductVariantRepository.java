package com.silkywhisper.repositories;

import com.silkywhisper.models.ProductVariant;
import com.silkywhisper.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for ProductVariant entity operations
 * Comprehensive queries for product variant management and inventory tracking
 */
@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    // Basic variant queries
    List<ProductVariant> findByProductId(Long productId);
    
    List<ProductVariant> findByProductOrderByPositionAsc(Product product);
    
    Optional<ProductVariant> findBySku(String sku);
    
    List<ProductVariant> findBySkuIn(List<String> skus);
    
    Optional<ProductVariant> findByProductIdAndIsDefaultTrue(Long productId);

    // Availability queries
    List<ProductVariant> findByIsAvailableTrue();
    
    List<ProductVariant> findByIsAvailableFalse();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.product.id = :productId AND pv.isAvailable = true ORDER BY pv.position ASC")
    List<ProductVariant> findAvailableVariantsByProduct(@Param("productId") Long productId);

    // Inventory queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity <= pv.lowStockThreshold ORDER BY pv.inventoryQuantity ASC")
    List<ProductVariant> findLowStockVariants();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND (pv.inventoryQuantity = 0 OR pv.inventoryQuantity IS NULL) ORDER BY pv.product.title ASC")
    List<ProductVariant> findOutOfStockVariants();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity > 0 ORDER BY pv.inventoryQuantity DESC")
    List<ProductVariant> findInStockVariants();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity >= :minQuantity ORDER BY pv.inventoryQuantity DESC")
    List<ProductVariant> findVariantsWithMinQuantity(@Param("minQuantity") Integer minQuantity);

    // Price queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.price BETWEEN :minPrice AND :maxPrice ORDER BY pv.price ASC")
    List<ProductVariant> findVariantsByPriceRange(@Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.compareAtPrice IS NOT NULL AND pv.price < pv.compareAtPrice ORDER BY ((pv.compareAtPrice - pv.price) / pv.compareAtPrice) DESC")
    List<ProductVariant> findVariantsOnSale();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.product.id = :productId ORDER BY pv.price ASC")
    List<ProductVariant> findVariantsByProductOrderByPrice(@Param("productId") Long productId);

    // Option-based queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.option1Value = :optionValue OR pv.option2Value = :optionValue OR pv.option3Value = :optionValue")
    List<ProductVariant> findVariantsByOptionValue(@Param("optionValue") String optionValue);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.product.id = :productId AND pv.option1Value = :option1 ORDER BY pv.position ASC")
    List<ProductVariant> findVariantsByProductAndOption1(@Param("productId") Long productId, @Param("option1") String option1);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.product.id = :productId AND pv.option1Value = :option1 AND pv.option2Value = :option2 ORDER BY pv.position ASC")
    List<ProductVariant> findVariantsByProductAndOptions(@Param("productId") Long productId, @Param("option1") String option1, @Param("option2") String option2);

    // Search queries
    @Query("SELECT pv FROM ProductVariant pv WHERE " +
           "LOWER(pv.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(pv.sku) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(pv.option1Value) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(pv.option2Value) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(pv.option3Value) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<ProductVariant> searchVariants(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Analytics queries
    @Query("SELECT pv.option1Name, pv.option1Value, COUNT(pv) FROM ProductVariant pv WHERE pv.option1Name IS NOT NULL GROUP BY pv.option1Name, pv.option1Value ORDER BY COUNT(pv) DESC")
    List<Object[]> getOption1Stats();
    
    @Query("SELECT pv.option2Name, pv.option2Value, COUNT(pv) FROM ProductVariant pv WHERE pv.option2Name IS NOT NULL GROUP BY pv.option2Name, pv.option2Value ORDER BY COUNT(pv) DESC")
    List<Object[]> getOption2Stats();
    
    @Query("SELECT COUNT(pv) FROM ProductVariant pv WHERE pv.trackInventory = true")
    Long countVariantsWithInventoryTracking();
    
    @Query("SELECT SUM(pv.inventoryQuantity) FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity IS NOT NULL")
    Long getTotalInventoryQuantity();

    // Weight and dimensions queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.weight IS NOT NULL ORDER BY pv.weight DESC")
    List<ProductVariant> findVariantsOrderByWeight();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.weight BETWEEN :minWeight AND :maxWeight ORDER BY pv.weight ASC")
    List<ProductVariant> findVariantsByWeightRange(@Param("minWeight") BigDecimal minWeight, @Param("maxWeight") BigDecimal maxWeight);

    // Age restriction queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.ageRestricted = true")
    List<ProductVariant> findAgeRestrictedVariants();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.ageRestricted = false")
    List<ProductVariant> findNonAgeRestrictedVariants();

    // Shipping queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.requiresShipping = true")
    List<ProductVariant> findVariantsRequiringShipping();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.requiresShipping = false")
    List<ProductVariant> findDigitalVariants();

    // Tax queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.isTaxable = true")
    List<ProductVariant> findTaxableVariants();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.taxCode = :taxCode")
    List<ProductVariant> findVariantsByTaxCode(@Param("taxCode") String taxCode);

    // Barcode queries
    Optional<ProductVariant> findByBarcode(String barcode);
    
    List<ProductVariant> findByBarcodeIn(List<String> barcodes);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.barcode IS NOT NULL")
    List<ProductVariant> findVariantsWithBarcode();

    // External ID queries
    Optional<ProductVariant> findByExternalId(String externalId);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.externalId IS NOT NULL")
    List<ProductVariant> findVariantsWithExternalId();

    // Bulk operations
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.id IN :variantIds")
    List<ProductVariant> findVariantsByIds(@Param("variantIds") List<Long> variantIds);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.product.id IN :productIds ORDER BY pv.product.id, pv.position ASC")
    List<ProductVariant> findVariantsByProductIds(@Param("productIds") List<Long> productIds);

    // Default variant queries
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.isDefault = true")
    List<ProductVariant> findDefaultVariants();
    
    @Query("SELECT p.id, pv FROM Product p LEFT JOIN ProductVariant pv ON p.id = pv.product.id AND pv.isDefault = true WHERE p.id IN :productIds")
    List<Object[]> findDefaultVariantsForProducts(@Param("productIds") List<Long> productIds);

    // Inventory alerts
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.allowBackorders = false AND (pv.inventoryQuantity <= 0 OR pv.inventoryQuantity IS NULL)")
    List<ProductVariant> findVariantsNeedingRestock();
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity > (pv.lowStockThreshold * 3)")
    List<ProductVariant> findOverstockedVariants();

    // Recent variants
    @Query("SELECT pv FROM ProductVariant pv ORDER BY pv.createdAt DESC")
    Page<ProductVariant> findRecentVariants(Pageable pageable);
    
    @Query("SELECT pv FROM ProductVariant pv WHERE pv.createdAt >= :since ORDER BY pv.createdAt DESC")
    List<ProductVariant> findVariantsCreatedSince(@Param("since") java.time.LocalDateTime since);

    // Count queries
    @Query("SELECT COUNT(pv) FROM ProductVariant pv WHERE pv.product.id = :productId")
    Long countVariantsByProduct(@Param("productId") Long productId);
    
    @Query("SELECT COUNT(pv) FROM ProductVariant pv WHERE pv.isAvailable = true")
    Long countAvailableVariants();
    
    @Query("SELECT COUNT(pv) FROM ProductVariant pv WHERE pv.trackInventory = true AND pv.inventoryQuantity <= pv.lowStockThreshold")
    Long countLowStockVariants();
}