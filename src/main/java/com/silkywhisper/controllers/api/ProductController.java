package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Product;
import com.silkywhisper.models.Category;
import com.silkywhisper.services.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Product REST API Controller for Silky Whisper Shop
 * Handles product catalog, search, and browsing with age verification
 */
@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class ProductController {

    @Autowired
    private ProductService productService;

    // ⭐ CORE FEATURE: Get all products with pagination and filters
    @GetMapping
    public ResponseEntity<Map<String, Object>> getProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String vendor,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean ageRestricted,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) String search) {

        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Product> products;
        
        if (search != null && !search.trim().isEmpty()) {
            products = productService.searchProducts(search, pageable);
        } else {
            products = productService.findProductsWithFilters(
                category, vendor, minPrice, maxPrice, 
                ageRestricted, inStock, pageable
            );
        }

        Map<String, Object> response = new HashMap<>();
        response.put("products", products.getContent());
        response.put("currentPage", products.getNumber());
        response.put("totalItems", products.getTotalElements());
        response.put("totalPages", products.getTotalPages());
        response.put("hasNext", products.hasNext());
        response.put("hasPrevious", products.hasPrevious());

        return ResponseEntity.ok(response);
    }

    // Get single product by ID
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getProduct(@PathVariable Long id) {
        try {
            Product product = productService.findById(id);
            
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("product", product);
            
            // Get related products
            List<Product> relatedProducts = productService.findRelatedProducts(product, 4);
            response.put("relatedProducts", relatedProducts);
            
            // SEO metadata
            Map<String, String> seoData = new HashMap<>();
            seoData.put("title", product.getSeoTitle() != null ? product.getSeoTitle() : product.getName());
            seoData.put("description", product.getSeoDescription() != null ? product.getSeoDescription() : product.getShortDescription());
            seoData.put("keywords", product.getSeoKeywords());
            response.put("seo", seoData);

            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get product by handle/slug
    @GetMapping("/handle/{handle}")
    public ResponseEntity<Map<String, Object>> getProductByHandle(@PathVariable String handle) {
        try {
            Product product = productService.findByHandle(handle);
            
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            return getProduct(product.getId());
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get products by category
    @GetMapping("/category/{categorySlug}")
    public ResponseEntity<Map<String, Object>> getProductsByCategory(
            @PathVariable String categorySlug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Product> products = productService.findByCategory(categorySlug, pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("products", products.getContent());
        response.put("currentPage", products.getNumber());
        response.put("totalItems", products.getTotalElements());
        response.put("totalPages", products.getTotalPages());
        response.put("categorySlug", categorySlug);

        return ResponseEntity.ok(response);
    }

    // Get featured/promoted products
    @GetMapping("/featured")
    public ResponseEntity<List<Product>> getFeaturedProducts(@RequestParam(defaultValue = "8") int limit) {
        List<Product> products = productService.findFeaturedProducts(limit);
        return ResponseEntity.ok(products);
    }

    // Get new arrivals
    @GetMapping("/new-arrivals")
    public ResponseEntity<List<Product>> getNewArrivals(@RequestParam(defaultValue = "12") int limit) {
        List<Product> products = productService.findNewArrivals(limit);
        return ResponseEntity.ok(products);
    }

    // Get bestsellers
    @GetMapping("/bestsellers")
    public ResponseEntity<List<Product>> getBestsellers(@RequestParam(defaultValue = "12") int limit) {
        List<Product> products = productService.findBestsellers(limit);
        return ResponseEntity.ok(products);
    }

    // Get sale/discounted products
    @GetMapping("/sale")
    public ResponseEntity<Map<String, Object>> getSaleProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
            
        Pageable pageable = PageRequest.of(page, size, Sort.by("discountPercentage").descending());
        
        Page<Product> products = productService.findProductsOnSale(pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("products", products.getContent());
        response.put("currentPage", products.getNumber());
        response.put("totalItems", products.getTotalElements());
        response.put("totalPages", products.getTotalPages());

        return ResponseEntity.ok(response);
    }

    // Get all categories
    @GetMapping("/categories")
    public ResponseEntity<List<Category>> getCategories() {
        List<Category> categories = productService.findAllActiveCategories();
        return ResponseEntity.ok(categories);
    }

    // Get category tree/hierarchy
    @GetMapping("/categories/tree")
    public ResponseEntity<List<Category>> getCategoryTree() {
        List<Category> categories = productService.findCategoryTree();
        return ResponseEntity.ok(categories);
    }

    // ⭐ Search products with advanced filters
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchProducts(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "relevance") String sortBy,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean ageRestricted) {

        Pageable pageable = PageRequest.of(page, size);
        
        Page<Product> products = productService.searchProductsAdvanced(
            q, category, minPrice, maxPrice, ageRestricted, pageable
        );

        Map<String, Object> response = new HashMap<>();
        response.put("products", products.getContent());
        response.put("query", q);
        response.put("currentPage", products.getNumber());
        response.put("totalItems", products.getTotalElements());
        response.put("totalPages", products.getTotalPages());
        
        // Add search suggestions if no results
        if (products.getTotalElements() == 0) {
            List<String> suggestions = productService.getSearchSuggestions(q);
            response.put("suggestions", suggestions);
        }

        return ResponseEntity.ok(response);
    }

    // Get product availability
    @GetMapping("/{id}/availability")
    public ResponseEntity<Map<String, Object>> getProductAvailability(@PathVariable Long id) {
        try {
            Product product = productService.findById(id);
            
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> availability = new HashMap<>();
            availability.put("isAvailable", product.isAvailableForPurchase());
            availability.put("isInStock", product.isInStock());
            availability.put("stockQuantity", product.getStockQuantity());
            availability.put("allowBackorders", product.getAllowBackorders());
            availability.put("stockStatus", product.getStockStatus());
            availability.put("estimatedRestockDate", product.getEstimatedRestockDate());

            return ResponseEntity.ok(availability);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get product recommendations
    @GetMapping("/{id}/recommendations")
    public ResponseEntity<List<Product>> getProductRecommendations(
            @PathVariable Long id,
            @RequestParam(defaultValue = "6") int limit) {
        
        try {
            Product product = productService.findById(id);
            if (product == null) {
                return ResponseEntity.notFound().build();
            }

            List<Product> recommendations = productService.findRelatedProducts(product, limit);
            return ResponseEntity.ok(recommendations);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get vendors
    @GetMapping("/vendors")
    public ResponseEntity<List<String>> getVendors() {
        List<String> vendors = productService.findAllVendors();
        return ResponseEntity.ok(vendors);
    }

    // Get price range for filtering
    @GetMapping("/price-range")
    public ResponseEntity<Map<String, BigDecimal>> getPriceRange() {
        Map<String, BigDecimal> priceRange = productService.getPriceRange();
        return ResponseEntity.ok(priceRange);
    }

    // Check if user can view age-restricted products
    @GetMapping("/age-gate-status")
    public ResponseEntity<Map<String, Object>> getAgeGateStatus(
            @RequestParam(required = false) Long userId) {
        
        Map<String, Object> response = new HashMap<>();
        
        if (userId != null) {
            // Check if user is age verified
            boolean isAgeVerified = productService.isUserAgeVerified(userId);
            response.put("isAgeVerified", isAgeVerified);
            response.put("canViewAgeRestrictedProducts", isAgeVerified);
        } else {
            // Guest user - needs age verification
            response.put("isAgeVerified", false);
            response.put("canViewAgeRestrictedProducts", false);
            response.put("requiresAgeVerification", true);
        }
        
        return ResponseEntity.ok(response);
    }
}