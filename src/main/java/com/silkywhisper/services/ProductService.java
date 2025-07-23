package com.silkywhisper.services;

import com.silkywhisper.models.Product;
import com.silkywhisper.models.Category;
import com.silkywhisper.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service class for Product entity operations with SEO and Canadian compliance
 */
@Service
@Transactional
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    // Basic product operations
    public Product createProduct(Product product) {
        // Generate SEO handle if not provided
        if (product.getSeoHandle() == null || product.getSeoHandle().isEmpty()) {
            product.setSeoHandle(generateSeoHandle(product.getName()));
        }
        
        // Set default values for adult products
        if (product.getAgeRestricted() == null) {
            product.setAgeRestricted(true); // Default for adult shop
        }
        
        return productRepository.save(product);
    }

    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    public Optional<Product> findBySku(String sku) {
        return productRepository.findBySku(sku);
    }

    public Optional<Product> findByPublishedSeoHandle(String handle) {
        return productRepository.findByPublishedSeoHandle(handle);
    }

    // Published product queries
    public List<Product> findPublishedProducts() {
        return productRepository.findPublishedProducts();
    }

    public Page<Product> findPublishedProducts(Pageable pageable) {
        return productRepository.findPublishedProducts(pageable);
    }

    public Page<Product> findByCategoryAndPublished(Long categoryId, Pageable pageable) {
        return productRepository.findByCategoryIdAndPublished(categoryId, pageable);
    }

    // Product publishing
    public Product publishProduct(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.publish();
        return productRepository.save(product);
    }

    public Product unpublishProduct(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.unpublish();
        return productRepository.save(product);
    }

    // Inventory management
    public void updateInventory(Long productId, int quantityChange) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.updateInventory(quantityChange);
        productRepository.save(product);
    }

    public List<Product> findLowStockProducts() {
        return productRepository.findLowStockProducts();
    }

    public List<Product> findOutOfStockProducts() {
        return productRepository.findOutOfStockProducts();
    }

    // Search and filtering
    public Page<Product> searchProducts(String searchTerm, Pageable pageable) {
        return productRepository.searchPublishedProducts(searchTerm, pageable);
    }

    public Page<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        return productRepository.findByPriceRange(minPrice, maxPrice, pageable);
    }

    public Page<Product> findWithFilters(Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, 
                                       String brand, Boolean inStock, Pageable pageable) {
        return productRepository.findWithFilters(categoryId, minPrice, maxPrice, brand, inStock, pageable);
    }

    // Featured and promotional products
    public List<Product> findFeaturedProducts() {
        return productRepository.findByIsFeaturedTrueAndIsPublishedTrue();
    }

    public Page<Product> findOnSaleProducts(Pageable pageable) {
        return productRepository.findOnSaleProducts(pageable);
    }

    public Page<Product> findPopularProducts(Pageable pageable) {
        return productRepository.findPopularProducts(pageable);
    }

    public Page<Product> findTopRatedProducts(Pageable pageable) {
        return productRepository.findTopRatedProducts(pageable);
    }

    // Age-restricted content
    public Page<Product> findAgeRestrictedProducts(Pageable pageable) {
        return productRepository.findAgeRestrictedProducts(pageable);
    }

    public Page<Product> findNonAgeRestrictedProducts(Pageable pageable) {
        return productRepository.findNonAgeRestrictedProducts(pageable);
    }

    // Brand management
    public List<String> getAllBrands() {
        return productRepository.findAllBrands();
    }

    public List<String> getAllVendors() {
        return productRepository.findAllVendors();
    }

    public List<Product> findByBrand(String brand) {
        return productRepository.findByBrandAndIsPublishedTrue(brand);
    }

    // Analytics and tracking
    public void incrementViewCount(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.incrementViewCount();
        productRepository.save(product);
    }

    public void incrementPurchaseCount(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.incrementPurchaseCount();
        productRepository.save(product);
    }

    public void incrementWishlistCount(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.incrementWishlistCount();
        productRepository.save(product);
    }

    // Rating updates
    public void updateProductRating(Long productId, BigDecimal newRating, int reviewCount) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.updateRating(newRating, reviewCount);
        productRepository.save(product);
    }

    // Collection management
    public Page<Product> findByCollectionId(Long collectionId, Pageable pageable) {
        return productRepository.findByCollectionId(collectionId, pageable);
    }

    // SEO optimization
    public Product updateSeoProperties(Long productId, String seoTitle, String seoDescription, String seoKeywords) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.setSeoTitle(seoTitle);
        product.setSeoDescription(seoDescription);
        product.setSeoKeywords(seoKeywords);
        
        return productRepository.save(product);
    }

    public List<Product> findProductsNeedingSeoOptimization() {
        return productRepository.findProductsNeedingSeoOptimization();
    }

    // Admin analytics
    public Long countPublishedProducts() {
        return productRepository.countPublishedProducts();
    }

    public Long countDraftProducts() {
        return productRepository.countDraftProducts();
    }

    public List<Object[]> countProductsByCategory() {
        return productRepository.countProductsByCategory();
    }

    public List<Object[]> getProductPublishingStats(LocalDateTime startDate, LocalDateTime endDate) {
        return productRepository.getProductPublishingStats(startDate, endDate);
    }

    // Recently added products
    public List<Product> findRecentlyPublished(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return productRepository.findRecentlyPublished(since);
    }

    // Utility methods
    private String generateSeoHandle(String productName) {
        if (productName == null || productName.isEmpty()) {
            return "";
        }
        
        return productName.toLowerCase()
                         .replaceAll("[^a-z0-9\\s]", "")
                         .replaceAll("\\s+", "-")
                         .replaceAll("-+", "-")
                         .replaceAll("^-|-$", "");
    }

    public boolean isProductAvailableForUser(Product product, boolean userAgeVerified) {
        if (!product.isAvailableForPurchase()) {
            return false;
        }
        
        if (product.requiresAgeVerificationForViewing()) {
            return userAgeVerified;
        }
        
        return true;
    }

    // Batch operations for admin
    public void updateMultipleProductStatus(List<Long> productIds, Product.ProductStatus status) {
        for (Long productId : productIds) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                product.setStatus(status);
                productRepository.save(product);
            }
        }
    }

    public void bulkUpdatePrices(List<Long> productIds, BigDecimal priceAdjustment, boolean isPercentage) {
        for (Long productId : productIds) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                BigDecimal currentPrice = product.getPrice();
                BigDecimal newPrice;
                
                if (isPercentage) {
                    BigDecimal multiplier = BigDecimal.ONE.add(priceAdjustment.divide(new BigDecimal("100")));
                    newPrice = currentPrice.multiply(multiplier);
                } else {
                    newPrice = currentPrice.add(priceAdjustment);
                }
                
                product.setPrice(newPrice);
                productRepository.save(product);
            }
        }
    }

    // Product validation
    public boolean isValidForPublication(Product product) {
        return product.getName() != null && !product.getName().isEmpty() &&
               product.getPrice() != null && product.getPrice().compareTo(BigDecimal.ZERO) > 0 &&
               product.getSku() != null && !product.getSku().isEmpty() &&
               product.getShortDescription() != null && !product.getShortDescription().isEmpty();
    }

    // Canadian compliance helpers
    public boolean requiresAgeVerification(Product product) {
        return Boolean.TRUE.equals(product.getAgeRestricted());
    }

    public String getComplianceStatus(Product product) {
        if (!requiresAgeVerification(product)) {
            return "General Audience";
        }
        
        if (product.getLegalDisclaimers() != null && !product.getLegalDisclaimers().isEmpty()) {
            return "Adult Content - Compliant";
        }
        
        return "Adult Content - Needs Review";
    }
}