package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Address;
import com.silkywhisper.services.ShippingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shipping REST API Controller for Silky Whisper Shop
 * Handles shipping rate calculation, label creation, and tracking with Canada Post integration
 */
@RestController
@RequestMapping("/api/shipping")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class ShippingController {

    @Autowired
    private ShippingService shippingService;

    // P CORE FEATURE: Calculate shipping rates
    @PostMapping("/rates")
    public ResponseEntity<Map<String, Object>> calculateShippingRates(
            @Valid @RequestBody ShippingRateCalculationRequest request) {
        
        try {
            ShippingService.ShippingRateRequest serviceRequest = new ShippingService.ShippingRateRequest();
            serviceRequest.setOriginAddress(request.getOriginAddress());
            serviceRequest.setDestinationAddress(request.getDestinationAddress());
            serviceRequest.setItems(convertToShippingItems(request.getItems()));
            serviceRequest.setRequiresAdultSignature(request.isRequiresAdultSignature());
            serviceRequest.setPreferredDeliveryDate(request.getPreferredDeliveryDate());
            
            ShippingService.ShippingRatesResult result = shippingService.calculateShippingRates(serviceRequest);
            
            if (result.isSuccess()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("rates", result.getRates());
                response.put("rateCount", result.getRates().size());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P ADMIN: Create shipping label
    @PostMapping("/labels")
    public ResponseEntity<Map<String, Object>> createShippingLabel(
            @Valid @RequestBody ShippingLabelCreationRequest request) {
        
        try {
            ShippingService.ShippingLabelRequest serviceRequest = new ShippingService.ShippingLabelRequest();
            serviceRequest.setFromAddress(request.getFromAddress());
            serviceRequest.setToAddress(request.getToAddress());
            serviceRequest.setSelectedRate(request.getSelectedRate());
            serviceRequest.setPackageItems(convertToShippingItems(request.getPackageItems()));
            serviceRequest.setOrderNumber(request.getOrderNumber());
            serviceRequest.setCustomsDescription(request.getCustomsDescription());
            
            ShippingService.ShippingLabelResult result = shippingService.createShippingLabel(serviceRequest);
            
            if (result.isSuccess()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("label", result.getLabel());
                response.put("trackingNumber", result.getLabel().getTrackingNumber());
                response.put("labelUrl", result.getLabel().getLabelUrl());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P CORE FEATURE: Track shipment
    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<Map<String, Object>> trackShipment(
            @PathVariable String trackingNumber,
            @RequestParam(required = false) String carrierId) {
        
        try {
            ShippingService.ShippingTrackingResult result = shippingService.trackShipment(trackingNumber, carrierId);
            
            if (result.isSuccess()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("tracking", result.getTracking());
                response.put("status", result.getTracking().getStatus());
                response.put("events", result.getTracking().getEvents());
                response.put("estimatedDelivery", result.getTracking().getEstimatedDeliveryDate());
                
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Validate Canadian address
    @PostMapping("/validate-address")
    public ResponseEntity<Map<String, Object>> validateAddress(
            @Valid @RequestBody AddressValidationRequest request) {
        
        try {
            ShippingService.AddressValidationResult result = shippingService.validateAddress(request.getAddress());
            
            Map<String, Object> response = new HashMap<>();
            response.put("valid", result.isValid());
            
            if (result.isValid()) {
                response.put("validatedAddress", result.getValidatedAddress());
                response.put("message", "Address is valid");
            } else {
                response.put("errors", result.getErrors());
                response.put("message", "Address validation failed");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get shipping rate for specific service (for checkout)
    @PostMapping("/rate")
    public ResponseEntity<Map<String, Object>> getSingleShippingRate(
            @Valid @RequestBody SingleRateRequest request) {
        
        try {
            ShippingService.ShippingRateRequest serviceRequest = new ShippingService.ShippingRateRequest();
            serviceRequest.setOriginAddress(request.getOriginAddress());
            serviceRequest.setDestinationAddress(request.getDestinationAddress());
            serviceRequest.setItems(convertToShippingItems(request.getItems()));
            serviceRequest.setRequiresAdultSignature(request.isRequiresAdultSignature());
            
            ShippingService.ShippingRatesResult result = shippingService.calculateShippingRates(serviceRequest);
            
            if (result.isSuccess()) {
                // Find the requested service
                ShippingService.ShippingRate selectedRate = result.getRates().stream()
                    .filter(rate -> rate.getCarrierId().equals(request.getCarrierId()) && 
                                   rate.getServiceId().equals(request.getServiceId()))
                    .findFirst()
                    .orElse(null);
                
                if (selectedRate != null) {
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", true);
                    response.put("rate", selectedRate);
                    
                    return ResponseEntity.ok(response);
                } else {
                    return ResponseEntity.badRequest()
                        .body(Map.of("error", "Requested shipping service not available"));
                }
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getErrorMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // P Get available carriers and services
    @GetMapping("/carriers")
    public ResponseEntity<Map<String, Object>> getAvailableCarriers() {
        Map<String, Object> carriers = new HashMap<>();
        
        Map<String, Object> canadaPost = new HashMap<>();
        canadaPost.put("name", "Canada Post");
        canadaPost.put("services", List.of(
            Map.of("id", "regular_parcel", "name", "Regular Parcel", "description", "Standard ground delivery"),
            Map.of("id", "expedited_parcel", "name", "Expedited Parcel", "description", "Faster delivery with insurance"),
            Map.of("id", "priority", "name", "Priority", "description", "Fastest delivery with signature")
        ));
        
        Map<String, Object> ups = new HashMap<>();
        ups.put("name", "UPS");
        ups.put("services", List.of(
            Map.of("id", "ground", "name", "UPS Ground", "description", "Ground delivery with tracking")
        ));
        
        Map<String, Object> purolator = new HashMap<>();
        purolator.put("name", "Purolator");
        purolator.put("services", List.of(
            Map.of("id", "ground", "name", "Purolator Ground", "description", "Ground delivery with tracking")
        ));
        
        carriers.put("canada_post", canadaPost);
        carriers.put("ups", ups);
        carriers.put("purolator", purolator);
        
        Map<String, Object> response = new HashMap<>();
        response.put("carriers", carriers);
        response.put("defaultCarrier", "canada_post");
        
        return ResponseEntity.ok(response);
    }

    // P Get Canadian provinces/territories
    @GetMapping("/provinces")
    public ResponseEntity<Map<String, Object>> getCanadianProvinces() {
        Map<String, String> provinces = new HashMap<>();
        provinces.put("AB", "Alberta");
        provinces.put("BC", "British Columbia");
        provinces.put("MB", "Manitoba");
        provinces.put("NB", "New Brunswick");
        provinces.put("NL", "Newfoundland and Labrador");
        provinces.put("NT", "Northwest Territories");
        provinces.put("NS", "Nova Scotia");
        provinces.put("NU", "Nunavut");
        provinces.put("ON", "Ontario");
        provinces.put("PE", "Prince Edward Island");
        provinces.put("QC", "Quebec");
        provinces.put("SK", "Saskatchewan");
        provinces.put("YT", "Yukon");
        
        return ResponseEntity.ok(Map.of("provinces", provinces));
    }

    // Helper method to convert request items to shipping items
    private List<ShippingService.ShippingItem> convertToShippingItems(List<ShippingItemRequest> requestItems) {
        return requestItems.stream().map(item -> {
            ShippingService.ShippingItem shippingItem = new ShippingService.ShippingItem();
            shippingItem.setName(item.getName());
            shippingItem.setSku(item.getSku());
            shippingItem.setQuantity(item.getQuantity());
            shippingItem.setWeight(item.getWeight());
            shippingItem.setPrice(item.getPrice());
            shippingItem.setRequiresAdultSignature(item.isRequiresAdultSignature());
            return shippingItem;
        }).toList();
    }

    // Request DTOs
    @Data
    public static class ShippingRateCalculationRequest {
        private Address originAddress;
        
        @NotNull(message = "Destination address is required")
        private Address destinationAddress;
        
        @NotNull(message = "Items are required")
        private List<ShippingItemRequest> items;
        
        private boolean requiresAdultSignature = false;
        private String preferredDeliveryDate;
    }

    @Data
    public static class ShippingLabelCreationRequest {
        @NotNull(message = "From address is required")
        private Address fromAddress;
        
        @NotNull(message = "To address is required")
        private Address toAddress;
        
        @NotNull(message = "Selected rate is required")
        private ShippingService.ShippingRate selectedRate;
        
        @NotNull(message = "Package items are required")
        private List<ShippingItemRequest> packageItems;
        
        private String orderNumber;
        private String customsDescription;
    }

    @Data
    public static class ShippingItemRequest {
        @NotBlank(message = "Item name is required")
        private String name;
        
        private String sku;
        
        @NotNull(message = "Quantity is required")
        private Integer quantity;
        
        @NotNull(message = "Weight is required")
        private java.math.BigDecimal weight;
        
        @NotNull(message = "Price is required")
        private java.math.BigDecimal price;
        
        private boolean requiresAdultSignature = false;
    }

    @Data
    public static class AddressValidationRequest {
        @NotNull(message = "Address is required")
        private Address address;
    }

    @Data
    public static class SingleRateRequest {
        private Address originAddress;
        
        @NotNull(message = "Destination address is required")
        private Address destinationAddress;
        
        @NotNull(message = "Items are required")
        private List<ShippingItemRequest> items;
        
        @NotBlank(message = "Carrier ID is required")
        private String carrierId;
        
        @NotBlank(message = "Service ID is required")
        private String serviceId;
        
        private boolean requiresAdultSignature = false;
    }
}