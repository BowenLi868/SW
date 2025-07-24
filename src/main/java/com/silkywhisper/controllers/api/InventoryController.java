package com.silkywhisper.controllers.api;

import com.silkywhisper.services.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inventory REST API Controller for Silky Whisper Shop
 * Handles inventory management, stock updates, and inventory tracking
 */
@RestController
@RequestMapping("/api/inventory")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class InventoryController {

    @Autowired
    private InventoryService inventoryService;

    // P CORE FEATURE: Check inventory availability
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkInventory(
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId,
            @RequestParam(defaultValue = "1") int quantity) {
        
        try {
            boolean available = inventoryService.isAvailable(productId, variantId, quantity);
            InventoryService.InventoryStatus status = inventoryService.getInventoryStatus(productId, variantId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("available", available);
            response.put("status", status);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get detailed inventory status
    @GetMapping("/status")
    public ResponseEntity<InventoryService.InventoryStatus> getInventoryStatus(
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId) {
        
        try {
            InventoryService.InventoryStatus status = inventoryService.getInventoryStatus(productId, variantId);
            return ResponseEntity.ok(status);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // P ADMIN: Reserve inventory
    @PostMapping("/reserve")
    public ResponseEntity<Map<String, Object>> reserveInventory(
            @Valid @RequestBody ReserveInventoryRequest request) {
        
        try {
            InventoryService.InventoryReservationResult result = inventoryService.reserveInventory(
                request.getProductId(), 
                request.getVariantId(), 
                request.getQuantity(), 
                request.getReason()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            if (result.getReservation() != null) {
                response.put("reservation", result.getReservation());
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P ADMIN: Commit inventory (reduce stock)
    @PostMapping("/commit")
    public ResponseEntity<Map<String, Object>> commitInventory(
            @Valid @RequestBody CommitInventoryRequest request) {
        
        try {
            InventoryService.InventoryUpdateResult result = inventoryService.commitInventory(
                request.getProductId(), 
                request.getVariantId(), 
                request.getQuantity(), 
                request.getReason()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("newQuantity", result.getNewQuantity());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P ADMIN: Release inventory reservation
    @PostMapping("/release")
    public ResponseEntity<Map<String, Object>> releaseInventory(
            @Valid @RequestBody ReleaseInventoryRequest request) {
        
        try {
            InventoryService.InventoryUpdateResult result = inventoryService.releaseInventory(
                request.getProductId(), 
                request.getVariantId(), 
                request.getQuantity(), 
                request.getReason()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P ADMIN: Adjust inventory levels
    @PostMapping("/adjust")
    public ResponseEntity<Map<String, Object>> adjustInventory(
            @Valid @RequestBody AdjustInventoryRequest request) {
        
        try {
            InventoryService.InventoryUpdateResult result = inventoryService.adjustInventory(
                request.getProductId(), 
                request.getVariantId(), 
                request.getNewQuantity(), 
                request.getReason()
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("newQuantity", result.getNewQuantity());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P ADMIN: Bulk inventory update
    @PostMapping("/bulk-update")
    public ResponseEntity<Map<String, Object>> bulkInventoryUpdate(
            @Valid @RequestBody BulkInventoryUpdateRequest request) {
        
        try {
            List<InventoryService.InventoryUpdateResult> results = inventoryService.bulkInventoryUpdate(request.getUpdates());
            
            long successCount = results.stream().filter(InventoryService.InventoryUpdateResult::isSuccess).count();
            long failureCount = results.size() - successCount;
            
            Map<String, Object> response = new HashMap<>();
            response.put("totalUpdates", results.size());
            response.put("successCount", successCount);
            response.put("failureCount", failureCount);
            response.put("results", results);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get low stock alerts
    @GetMapping("/alerts/low-stock")
    public ResponseEntity<List<InventoryService.InventoryAlert>> getLowStockAlerts() {
        try {
            List<InventoryService.InventoryAlert> alerts = inventoryService.getLowStockItems();
            return ResponseEntity.ok(alerts);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // P Get out of stock alerts
    @GetMapping("/alerts/out-of-stock")
    public ResponseEntity<List<InventoryService.InventoryAlert>> getOutOfStockAlerts() {
        try {
            List<InventoryService.InventoryAlert> alerts = inventoryService.getOutOfStockItems();
            return ResponseEntity.ok(alerts);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // P Get inventory summary report
    @GetMapping("/summary")
    public ResponseEntity<InventoryService.InventorySummary> getInventorySummary() {
        try {
            InventoryService.InventorySummary summary = inventoryService.getInventorySummary();
            return ResponseEntity.ok(summary);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // P ADMIN: Check multiple items availability (for cart validation)
    @PostMapping("/check-multiple")
    public ResponseEntity<Map<String, Object>> checkMultipleItems(
            @Valid @RequestBody CheckMultipleItemsRequest request) {
        
        try {
            Map<String, Boolean> availabilityMap = new HashMap<>();
            Map<String, InventoryService.InventoryStatus> statusMap = new HashMap<>();
            boolean allAvailable = true;
            
            for (InventoryCheckItem item : request.getItems()) {
                String key = item.getProductId() + "_" + (item.getVariantId() != null ? item.getVariantId() : "0");
                
                boolean available = inventoryService.isAvailable(item.getProductId(), item.getVariantId(), item.getQuantity());
                InventoryService.InventoryStatus status = inventoryService.getInventoryStatus(item.getProductId(), item.getVariantId());
                
                availabilityMap.put(key, available);
                statusMap.put(key, status);
                
                if (!available) {
                    allAvailable = false;
                }
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("allAvailable", allAvailable);
            response.put("availability", availabilityMap);
            response.put("statuses", statusMap);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Request DTOs
    @Data
    public static class ReserveInventoryRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        private Long variantId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        
        private String reason = "Manual reservation";
    }

    @Data
    public static class CommitInventoryRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        private Long variantId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        
        private String reason = "Inventory commit";
    }

    @Data
    public static class ReleaseInventoryRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        private Long variantId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        
        private String reason = "Reservation release";
    }

    @Data
    public static class AdjustInventoryRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        private Long variantId;
        
        @NotNull(message = "New quantity is required")
        @Min(value = 0, message = "New quantity must be 0 or greater")
        private Integer newQuantity;
        
        private String reason = "Manual adjustment";
    }

    @Data
    public static class BulkInventoryUpdateRequest {
        @NotNull(message = "Updates list is required")
        private List<InventoryService.InventoryUpdateRequest> updates;
    }

    @Data
    public static class CheckMultipleItemsRequest {
        @NotNull(message = "Items list is required")
        private List<InventoryCheckItem> items;
    }

    @Data
    public static class InventoryCheckItem {
        @NotNull(message = "Product ID is required")
        private Long productId;
        
        private Long variantId;
        
        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }
}