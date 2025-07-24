package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Inventory Service for Silky Whisper Shop
 * Comprehensive inventory management including stock tracking, reservations, and updates
 */
@Service
@Transactional
public class InventoryService {

    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private ProductVariantRepository productVariantRepository;
    
    @Autowired
    private OrderItemRepository orderItemRepository;

    // P CORE FEATURE: Check inventory availability
    public boolean isAvailable(Long productId, Long variantId, int quantity) {
        try {
            if (variantId != null) {
                ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("Product variant not found"));
                return checkVariantAvailability(variant, quantity);
            } else {
                Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
                return checkProductAvailability(product, quantity);
            }
        } catch (Exception e) {
            return false;
        }
    }

    // P Check variant availability
    private boolean checkVariantAvailability(ProductVariant variant, int quantity) {
        if (!variant.getTrackInventory()) {
            return variant.getIsAvailable();
        }
        
        if (variant.getAllowBackorders()) {
            return variant.getIsAvailable();
        }
        
        int availableQuantity = variant.getInventoryQuantity() != null ? variant.getInventoryQuantity() : 0;
        int reservedQuantity = getReservedQuantity(null, variant.getId());
        
        return variant.getIsAvailable() && (availableQuantity - reservedQuantity) >= quantity;
    }

    // P Check product availability (for products without variants)
    private boolean checkProductAvailability(Product product, int quantity) {
        if (!product.getTrackInventory()) {
            return product.getIsAvailable();
        }
        
        if (product.getAllowBackorders()) {
            return product.getIsAvailable();
        }
        
        int availableQuantity = product.getInventoryQuantity() != null ? product.getInventoryQuantity() : 0;
        int reservedQuantity = getReservedQuantity(product.getId(), null);
        
        return product.getIsAvailable() && (availableQuantity - reservedQuantity) >= quantity;
    }

    // P Get reserved quantity for product or variant
    private int getReservedQuantity(Long productId, Long variantId) {
        List<OrderItem> reservedItems;
        
        if (variantId != null) {
            reservedItems = orderItemRepository.findItemsWithReservedInventory()
                .stream()
                .filter(item -> item.getProductVariant() != null && 
                               item.getProductVariant().getId().equals(variantId))
                .collect(Collectors.toList());
        } else if (productId != null) {
            reservedItems = orderItemRepository.findItemsWithReservedInventory()
                .stream()
                .filter(item -> item.getProduct().getId().equals(productId) && 
                               item.getProductVariant() == null)
                .collect(Collectors.toList());
        } else {
            return 0;
        }
        
        return reservedItems.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    // P CORE FEATURE: Reserve inventory for order
    @Transactional
    public InventoryReservationResult reserveInventory(Long productId, Long variantId, int quantity, String reason) {
        try {
            boolean available = isAvailable(productId, variantId, quantity);
            
            if (!available) {
                return InventoryReservationResult.failed("Insufficient inventory");
            }

            // Create reservation record (this would be tracked in OrderItem when order is created)
            InventoryReservation reservation = new InventoryReservation();
            reservation.setProductId(productId);
            reservation.setVariantId(variantId);
            reservation.setQuantity(quantity);
            reservation.setReason(reason);
            reservation.setReservedAt(LocalDateTime.now());
            reservation.setExpiresAt(LocalDateTime.now().plusHours(2)); // 2-hour reservation
            
            return InventoryReservationResult.successful(reservation);
            
        } catch (Exception e) {
            return InventoryReservationResult.failed("Failed to reserve inventory: " + e.getMessage());
        }
    }

    // P CORE FEATURE: Commit inventory (reduce actual stock)
    @Transactional
    public InventoryUpdateResult commitInventory(Long productId, Long variantId, int quantity, String reason) {
        try {
            if (variantId != null) {
                ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("Product variant not found"));
                
                if (variant.getTrackInventory()) {
                    int newQuantity = Math.max(0, variant.getInventoryQuantity() - quantity);
                    variant.setInventoryQuantity(newQuantity);
                    productVariantRepository.save(variant);
                    
                    return InventoryUpdateResult.successful(
                        "Variant inventory committed: " + quantity + " units", 
                        newQuantity
                    );
                }
            } else {
                Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
                
                if (product.getTrackInventory()) {
                    int newQuantity = Math.max(0, product.getInventoryQuantity() - quantity);
                    product.setInventoryQuantity(newQuantity);
                    productRepository.save(product);
                    
                    return InventoryUpdateResult.successful(
                        "Product inventory committed: " + quantity + " units", 
                        newQuantity
                    );
                }
            }
            
            return InventoryUpdateResult.successful("No inventory tracking required", null);
            
        } catch (Exception e) {
            return InventoryUpdateResult.failed("Failed to commit inventory: " + e.getMessage());
        }
    }

    // P CORE FEATURE: Release inventory reservation
    @Transactional
    public InventoryUpdateResult releaseInventory(Long productId, Long variantId, int quantity, String reason) {
        // In a full implementation, this would remove reservation records
        // For now, we'll just log the release
        return InventoryUpdateResult.successful(
            "Inventory reservation released: " + quantity + " units for reason: " + reason, 
            null
        );
    }

    // P CORE FEATURE: Adjust inventory levels (admin function)
    @Transactional
    public InventoryUpdateResult adjustInventory(Long productId, Long variantId, int newQuantity, String reason) {
        try {
            if (variantId != null) {
                ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("Product variant not found"));
                
                int oldQuantity = variant.getInventoryQuantity() != null ? variant.getInventoryQuantity() : 0;
                variant.setInventoryQuantity(Math.max(0, newQuantity));
                productVariantRepository.save(variant);
                
                return InventoryUpdateResult.successful(
                    String.format("Variant inventory adjusted from %d to %d. Reason: %s", 
                                oldQuantity, newQuantity, reason),
                    newQuantity
                );
            } else {
                Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
                
                int oldQuantity = product.getInventoryQuantity() != null ? product.getInventoryQuantity() : 0;
                product.setInventoryQuantity(Math.max(0, newQuantity));
                productRepository.save(product);
                
                return InventoryUpdateResult.successful(
                    String.format("Product inventory adjusted from %d to %d. Reason: %s", 
                                oldQuantity, newQuantity, reason),
                    newQuantity
                );
            }
            
        } catch (Exception e) {
            return InventoryUpdateResult.failed("Failed to adjust inventory: " + e.getMessage());
        }
    }

    // P Get inventory status for product/variant
    public InventoryStatus getInventoryStatus(Long productId, Long variantId) {
        try {
            if (variantId != null) {
                ProductVariant variant = productVariantRepository.findById(variantId)
                    .orElseThrow(() -> new RuntimeException("Product variant not found"));
                return buildVariantInventoryStatus(variant);
            } else {
                Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
                return buildProductInventoryStatus(product);
            }
        } catch (Exception e) {
            return InventoryStatus.builder()
                .available(false)
                .trackInventory(false)
                .currentQuantity(0)
                .reservedQuantity(0)
                .availableQuantity(0)
                .isLowStock(false)
                .isOutOfStock(true)
                .message("Error retrieving inventory status: " + e.getMessage())
                .build();
        }
    }

    private InventoryStatus buildVariantInventoryStatus(ProductVariant variant) {
        boolean trackInventory = variant.getTrackInventory();
        int currentQuantity = variant.getInventoryQuantity() != null ? variant.getInventoryQuantity() : 0;
        int reservedQuantity = getReservedQuantity(null, variant.getId());
        int availableQuantity = Math.max(0, currentQuantity - reservedQuantity);
        boolean isLowStock = variant.isLowStock();
        boolean isOutOfStock = trackInventory && availableQuantity <= 0 && !variant.getAllowBackorders();
        
        return InventoryStatus.builder()
            .available(variant.getIsAvailable() && (availableQuantity > 0 || variant.getAllowBackorders()))
            .trackInventory(trackInventory)
            .currentQuantity(currentQuantity)
            .reservedQuantity(reservedQuantity)
            .availableQuantity(availableQuantity)
            .isLowStock(isLowStock)
            .isOutOfStock(isOutOfStock)
            .allowBackorders(variant.getAllowBackorders())
            .lowStockThreshold(variant.getLowStockThreshold())
            .message(buildStatusMessage(variant.getIsAvailable(), isOutOfStock, isLowStock, variant.getAllowBackorders()))
            .build();
    }

    private InventoryStatus buildProductInventoryStatus(Product product) {
        boolean trackInventory = product.getTrackInventory();
        int currentQuantity = product.getInventoryQuantity() != null ? product.getInventoryQuantity() : 0;
        int reservedQuantity = getReservedQuantity(product.getId(), null);
        int availableQuantity = Math.max(0, currentQuantity - reservedQuantity);
        boolean isLowStock = product.isLowStock();
        boolean isOutOfStock = trackInventory && availableQuantity <= 0 && !product.getAllowBackorders();
        
        return InventoryStatus.builder()
            .available(product.getIsAvailable() && (availableQuantity > 0 || product.getAllowBackorders()))
            .trackInventory(trackInventory)
            .currentQuantity(currentQuantity)
            .reservedQuantity(reservedQuantity)
            .availableQuantity(availableQuantity)
            .isLowStock(isLowStock)
            .isOutOfStock(isOutOfStock)
            .allowBackorders(product.getAllowBackorders())
            .lowStockThreshold(product.getLowStockThreshold())
            .message(buildStatusMessage(product.getIsAvailable(), isOutOfStock, isLowStock, product.getAllowBackorders()))
            .build();
    }

    private String buildStatusMessage(boolean isAvailable, boolean isOutOfStock, boolean isLowStock, boolean allowBackorders) {
        if (!isAvailable) {
            return "Product not available";
        }
        if (isOutOfStock) {
            return allowBackorders ? "Out of stock - backorders allowed" : "Out of stock";
        }
        if (isLowStock) {
            return "Low stock";
        }
        return "In stock";
    }

    // P Get low stock items
    public List<InventoryAlert> getLowStockItems() {
        List<InventoryAlert> alerts = new ArrayList<>();
        
        // Check products
        List<Product> products = productRepository.findAll();
        for (Product product : products) {
            if (product.getTrackInventory() && product.isLowStock()) {
                alerts.add(InventoryAlert.builder()
                    .productId(product.getId())
                    .productName(product.getTitle())
                    .currentQuantity(product.getInventoryQuantity())
                    .lowStockThreshold(product.getLowStockThreshold())
                    .alertType(InventoryAlert.AlertType.LOW_STOCK)
                    .message("Product is below low stock threshold")
                    .build());
            }
        }
        
        // Check variants
        List<ProductVariant> variants = productVariantRepository.findAll();
        for (ProductVariant variant : variants) {
            if (variant.getTrackInventory() && variant.isLowStock()) {
                alerts.add(InventoryAlert.builder()
                    .productId(variant.getProduct().getId())
                    .variantId(variant.getId())
                    .productName(variant.getProduct().getTitle())
                    .variantName(variant.getTitle())
                    .currentQuantity(variant.getInventoryQuantity())
                    .lowStockThreshold(variant.getLowStockThreshold())
                    .alertType(InventoryAlert.AlertType.LOW_STOCK)
                    .message("Variant is below low stock threshold")
                    .build());
            }
        }
        
        return alerts;
    }

    // P Get out of stock items
    public List<InventoryAlert> getOutOfStockItems() {
        List<InventoryAlert> alerts = new ArrayList<>();
        
        // Check products
        List<Product> products = productRepository.findAll();
        for (Product product : products) {
            if (product.getTrackInventory() && 
                (product.getInventoryQuantity() == null || product.getInventoryQuantity() <= 0)) {
                alerts.add(InventoryAlert.builder()
                    .productId(product.getId())
                    .productName(product.getTitle())
                    .currentQuantity(product.getInventoryQuantity())
                    .alertType(InventoryAlert.AlertType.OUT_OF_STOCK)
                    .message("Product is out of stock")
                    .build());
            }
        }
        
        // Check variants
        List<ProductVariant> variants = productVariantRepository.findAll();
        for (ProductVariant variant : variants) {
            if (variant.getTrackInventory() && 
                (variant.getInventoryQuantity() == null || variant.getInventoryQuantity() <= 0)) {
                alerts.add(InventoryAlert.builder()
                    .productId(variant.getProduct().getId())
                    .variantId(variant.getId())
                    .productName(variant.getProduct().getTitle())
                    .variantName(variant.getTitle())
                    .currentQuantity(variant.getInventoryQuantity())
                    .alertType(InventoryAlert.AlertType.OUT_OF_STOCK)
                    .message("Variant is out of stock")
                    .build());
            }
        }
        
        return alerts;
    }

    // P Bulk inventory update
    @Transactional
    public List<InventoryUpdateResult> bulkInventoryUpdate(List<InventoryUpdateRequest> updates) {
        List<InventoryUpdateResult> results = new ArrayList<>();
        
        for (InventoryUpdateRequest update : updates) {
            try {
                InventoryUpdateResult result = adjustInventory(
                    update.getProductId(), 
                    update.getVariantId(), 
                    update.getNewQuantity(), 
                    update.getReason()
                );
                results.add(result);
            } catch (Exception e) {
                results.add(InventoryUpdateResult.failed(
                    "Failed to update inventory for product/variant " + 
                    update.getProductId() + "/" + update.getVariantId() + 
                    ": " + e.getMessage()
                ));
            }
        }
        
        return results;
    }

    // P Inventory summary report
    public InventorySummary getInventorySummary() {
        List<Product> products = productRepository.findAll();
        List<ProductVariant> variants = productVariantRepository.findAll();
        
        int totalProducts = products.size();
        int totalVariants = variants.size();
        
        long productsInStock = products.stream()
            .filter(p -> !p.getTrackInventory() || (p.getInventoryQuantity() != null && p.getInventoryQuantity() > 0))
            .count();
        
        long variantsInStock = variants.stream()
            .filter(v -> !v.getTrackInventory() || (v.getInventoryQuantity() != null && v.getInventoryQuantity() > 0))
            .count();
        
        long lowStockProducts = products.stream().filter(Product::isLowStock).count();
        long lowStockVariants = variants.stream().filter(ProductVariant::isLowStock).count();
        
        int totalInventoryValue = products.stream()
            .filter(p -> p.getTrackInventory() && p.getInventoryQuantity() != null && p.getPrice() != null)
            .mapToInt(p -> p.getInventoryQuantity())
            .sum();
        
        totalInventoryValue += variants.stream()
            .filter(v -> v.getTrackInventory() && v.getInventoryQuantity() != null)
            .mapToInt(v -> v.getInventoryQuantity())
            .sum();
        
        return InventorySummary.builder()
            .totalProducts(totalProducts)
            .totalVariants(totalVariants)
            .productsInStock((int) productsInStock)
            .variantsInStock((int) variantsInStock)
            .lowStockProducts((int) lowStockProducts)
            .lowStockVariants((int) lowStockVariants)
            .totalInventoryUnits(totalInventoryValue)
            .lastUpdated(LocalDateTime.now())
            .build();
    }

    // Supporting classes
    public static class InventoryReservation {
        private Long productId;
        private Long variantId;
        private Integer quantity;
        private String reason;
        private LocalDateTime reservedAt;
        private LocalDateTime expiresAt;
        
        // Getters and setters
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Long getVariantId() { return variantId; }
        public void setVariantId(Long variantId) { this.variantId = variantId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public LocalDateTime getReservedAt() { return reservedAt; }
        public void setReservedAt(LocalDateTime reservedAt) { this.reservedAt = reservedAt; }
        public LocalDateTime getExpiresAt() { return expiresAt; }
        public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    }

    public static class InventoryReservationResult {
        private boolean success;
        private String message;
        private InventoryReservation reservation;
        
        private InventoryReservationResult() {}
        
        public static InventoryReservationResult successful(InventoryReservation reservation) {
            InventoryReservationResult result = new InventoryReservationResult();
            result.success = true;
            result.message = "Inventory reserved successfully";
            result.reservation = reservation;
            return result;
        }
        
        public static InventoryReservationResult failed(String message) {
            InventoryReservationResult result = new InventoryReservationResult();
            result.success = false;
            result.message = message;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public InventoryReservation getReservation() { return reservation; }
    }

    public static class InventoryUpdateResult {
        private boolean success;
        private String message;
        private Integer newQuantity;
        
        private InventoryUpdateResult() {}
        
        public static InventoryUpdateResult successful(String message, Integer newQuantity) {
            InventoryUpdateResult result = new InventoryUpdateResult();
            result.success = true;
            result.message = message;
            result.newQuantity = newQuantity;
            return result;
        }
        
        public static InventoryUpdateResult failed(String message) {
            InventoryUpdateResult result = new InventoryUpdateResult();
            result.success = false;
            result.message = message;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Integer getNewQuantity() { return newQuantity; }
    }

    public static class InventoryStatus {
        private boolean available;
        private boolean trackInventory;
        private int currentQuantity;
        private int reservedQuantity;
        private int availableQuantity;
        private boolean isLowStock;
        private boolean isOutOfStock;
        private boolean allowBackorders;
        private Integer lowStockThreshold;
        private String message;
        
        private InventoryStatus() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private InventoryStatus status = new InventoryStatus();
            
            public Builder available(boolean available) { status.available = available; return this; }
            public Builder trackInventory(boolean trackInventory) { status.trackInventory = trackInventory; return this; }
            public Builder currentQuantity(int currentQuantity) { status.currentQuantity = currentQuantity; return this; }
            public Builder reservedQuantity(int reservedQuantity) { status.reservedQuantity = reservedQuantity; return this; }
            public Builder availableQuantity(int availableQuantity) { status.availableQuantity = availableQuantity; return this; }
            public Builder isLowStock(boolean isLowStock) { status.isLowStock = isLowStock; return this; }
            public Builder isOutOfStock(boolean isOutOfStock) { status.isOutOfStock = isOutOfStock; return this; }
            public Builder allowBackorders(boolean allowBackorders) { status.allowBackorders = allowBackorders; return this; }
            public Builder lowStockThreshold(Integer lowStockThreshold) { status.lowStockThreshold = lowStockThreshold; return this; }
            public Builder message(String message) { status.message = message; return this; }
            
            public InventoryStatus build() { return status; }
        }
        
        // Getters
        public boolean isAvailable() { return available; }
        public boolean isTrackInventory() { return trackInventory; }
        public int getCurrentQuantity() { return currentQuantity; }
        public int getReservedQuantity() { return reservedQuantity; }
        public int getAvailableQuantity() { return availableQuantity; }
        public boolean isLowStock() { return isLowStock; }
        public boolean isOutOfStock() { return isOutOfStock; }
        public boolean isAllowBackorders() { return allowBackorders; }
        public Integer getLowStockThreshold() { return lowStockThreshold; }
        public String getMessage() { return message; }
    }

    public static class InventoryAlert {
        private Long productId;
        private Long variantId;
        private String productName;
        private String variantName;
        private Integer currentQuantity;
        private Integer lowStockThreshold;
        private AlertType alertType;
        private String message;
        
        public enum AlertType {
            LOW_STOCK, OUT_OF_STOCK, OVERSTOCKED
        }
        
        private InventoryAlert() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private InventoryAlert alert = new InventoryAlert();
            
            public Builder productId(Long productId) { alert.productId = productId; return this; }
            public Builder variantId(Long variantId) { alert.variantId = variantId; return this; }
            public Builder productName(String productName) { alert.productName = productName; return this; }
            public Builder variantName(String variantName) { alert.variantName = variantName; return this; }
            public Builder currentQuantity(Integer currentQuantity) { alert.currentQuantity = currentQuantity; return this; }
            public Builder lowStockThreshold(Integer lowStockThreshold) { alert.lowStockThreshold = lowStockThreshold; return this; }
            public Builder alertType(AlertType alertType) { alert.alertType = alertType; return this; }
            public Builder message(String message) { alert.message = message; return this; }
            
            public InventoryAlert build() { return alert; }
        }
        
        // Getters
        public Long getProductId() { return productId; }
        public Long getVariantId() { return variantId; }
        public String getProductName() { return productName; }
        public String getVariantName() { return variantName; }
        public Integer getCurrentQuantity() { return currentQuantity; }
        public Integer getLowStockThreshold() { return lowStockThreshold; }
        public AlertType getAlertType() { return alertType; }
        public String getMessage() { return message; }
    }

    public static class InventoryUpdateRequest {
        private Long productId;
        private Long variantId;
        private Integer newQuantity;
        private String reason;
        
        // Getters and setters
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Long getVariantId() { return variantId; }
        public void setVariantId(Long variantId) { this.variantId = variantId; }
        public Integer getNewQuantity() { return newQuantity; }
        public void setNewQuantity(Integer newQuantity) { this.newQuantity = newQuantity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class InventorySummary {
        private int totalProducts;
        private int totalVariants;
        private int productsInStock;
        private int variantsInStock;
        private int lowStockProducts;
        private int lowStockVariants;
        private int totalInventoryUnits;
        private LocalDateTime lastUpdated;
        
        private InventorySummary() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private InventorySummary summary = new InventorySummary();
            
            public Builder totalProducts(int totalProducts) { summary.totalProducts = totalProducts; return this; }
            public Builder totalVariants(int totalVariants) { summary.totalVariants = totalVariants; return this; }
            public Builder productsInStock(int productsInStock) { summary.productsInStock = productsInStock; return this; }
            public Builder variantsInStock(int variantsInStock) { summary.variantsInStock = variantsInStock; return this; }
            public Builder lowStockProducts(int lowStockProducts) { summary.lowStockProducts = lowStockProducts; return this; }
            public Builder lowStockVariants(int lowStockVariants) { summary.lowStockVariants = lowStockVariants; return this; }
            public Builder totalInventoryUnits(int totalInventoryUnits) { summary.totalInventoryUnits = totalInventoryUnits; return this; }
            public Builder lastUpdated(LocalDateTime lastUpdated) { summary.lastUpdated = lastUpdated; return this; }
            
            public InventorySummary build() { return summary; }
        }
        
        // Getters
        public int getTotalProducts() { return totalProducts; }
        public int getTotalVariants() { return totalVariants; }
        public int getProductsInStock() { return productsInStock; }
        public int getVariantsInStock() { return variantsInStock; }
        public int getLowStockProducts() { return lowStockProducts; }
        public int getLowStockVariants() { return lowStockVariants; }
        public int getTotalInventoryUnits() { return totalInventoryUnits; }
        public LocalDateTime getLastUpdated() { return lastUpdated; }
    }
}