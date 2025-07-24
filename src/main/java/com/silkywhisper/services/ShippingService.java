package com.silkywhisper.services;

import com.silkywhisper.models.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Shipping Service for Silky Whisper Shop
 * Comprehensive shipping integration with Canada Post and other Canadian carriers
 * Includes rate calculation, tracking, and delivery management
 */
@Service
@Transactional
public class ShippingService {

    // Canada Post API configuration (would be in application.properties)
    private static final String CANADA_POST_API_URL = "https://ct.soa-gw.canadapost.ca";
    private static final String CANADA_POST_API_VERSION = "v3";
    
    // Canadian provinces/territories for shipping calculations
    private static final Map<String, String> PROVINCE_CODES = Map.ofEntries(
        Map.entry("ALBERTA", "AB"), Map.entry("BRITISH_COLUMBIA", "BC"),
        Map.entry("MANITOBA", "MB"), Map.entry("NEW_BRUNSWICK", "NB"),
        Map.entry("NEWFOUNDLAND_AND_LABRADOR", "NL"), Map.entry("NORTHWEST_TERRITORIES", "NT"),
        Map.entry("NOVA_SCOTIA", "NS"), Map.entry("NUNAVUT", "NU"),
        Map.entry("ONTARIO", "ON"), Map.entry("PRINCE_EDWARD_ISLAND", "PE"),
        Map.entry("QUEBEC", "QC"), Map.entry("SASKATCHEWAN", "SK"),
        Map.entry("YUKON", "YT")
    );

    // P CORE FEATURE: Calculate shipping rates for Canadian addresses
    public ShippingRatesResult calculateShippingRates(ShippingRateRequest request) {
        try {
            validateShippingAddress(request.getDestinationAddress());
            
            List<ShippingRate> rates = new ArrayList<>();
            
            // Canada Post services
            rates.addAll(calculateCanadaPostRates(request));
            
            // Additional carriers (UPS, FedEx, Purolator)
            rates.addAll(calculateAlternativeCarrierRates(request));
            
            // Sort by price (cheapest first)
            rates.sort(Comparator.comparing(ShippingRate::getPrice));
            
            return ShippingRatesResult.successful(rates);
            
        } catch (Exception e) {
            return ShippingRatesResult.failed("Failed to calculate shipping rates: " + e.getMessage());
        }
    }

    // P Calculate Canada Post shipping rates
    private List<ShippingRate> calculateCanadaPostRates(ShippingRateRequest request) {
        List<ShippingRate> rates = new ArrayList<>();
        
        try {
            // In a real implementation, this would call Canada Post API
            // For now, we'll simulate with realistic Canadian shipping rates
            
            String destinationProvince = request.getDestinationAddress().getProvince();
            BigDecimal totalWeight = calculateTotalWeight(request.getItems());
            BigDecimal packageValue = calculatePackageValue(request.getItems());
            
            // Regular Parcel
            rates.add(ShippingRate.builder()
                .carrierId("canada_post")
                .carrierName("Canada Post")
                .serviceId("regular_parcel")
                .serviceName("Regular Parcel")
                .price(calculateRegularParcelRate(destinationProvince, totalWeight))
                .estimatedDays(getEstimatedDeliveryDays(destinationProvince, "regular"))
                .trackingIncluded(true)
                .signatureRequired(false)
                .insuranceIncluded(packageValue.compareTo(new BigDecimal("100")) <= 0)
                .maxInsuranceValue(new BigDecimal("5000"))
                .description("Standard ground delivery with tracking")
                .build());
            
            // Expedited Parcel
            rates.add(ShippingRate.builder()
                .carrierId("canada_post")
                .carrierName("Canada Post")
                .serviceId("expedited_parcel")
                .serviceName("Expedited Parcel")
                .price(calculateExpeditedParcelRate(destinationProvince, totalWeight))
                .estimatedDays(getEstimatedDeliveryDays(destinationProvince, "expedited"))
                .trackingIncluded(true)
                .signatureRequired(false)
                .insuranceIncluded(true)
                .maxInsuranceValue(new BigDecimal("5000"))
                .description("Faster delivery with tracking and insurance")
                .build());
            
            // Priority (for adult content with signature)
            if (request.isRequiresAdultSignature()) {
                rates.add(ShippingRate.builder()
                    .carrierId("canada_post")
                    .carrierName("Canada Post")
                    .serviceId("priority")
                    .serviceName("Priority with Adult Signature")
                    .price(calculatePriorityRate(destinationProvince, totalWeight).add(new BigDecimal("5.00")))
                    .estimatedDays(getEstimatedDeliveryDays(destinationProvince, "priority"))
                    .trackingIncluded(true)
                    .signatureRequired(true)
                    .adultSignatureRequired(true)
                    .insuranceIncluded(true)
                    .maxInsuranceValue(new BigDecimal("5000"))
                    .description("Priority delivery with adult signature verification")
                    .build());
            }
            
        } catch (Exception e) {
            System.err.println("Error calculating Canada Post rates: " + e.getMessage());
        }
        
        return rates;
    }

    // P Calculate alternative carrier rates
    private List<ShippingRate> calculateAlternativeCarrierRates(ShippingRateRequest request) {
        List<ShippingRate> rates = new ArrayList<>();
        
        try {
            String destinationProvince = request.getDestinationAddress().getProvince();
            BigDecimal totalWeight = calculateTotalWeight(request.getItems());
            
            // UPS Ground
            rates.add(ShippingRate.builder()
                .carrierId("ups")
                .carrierName("UPS")
                .serviceId("ground")
                .serviceName("UPS Ground")
                .price(calculateUPSGroundRate(destinationProvince, totalWeight))
                .estimatedDays(getEstimatedDeliveryDays(destinationProvince, "ups_ground"))
                .trackingIncluded(true)
                .signatureRequired(false)
                .insuranceIncluded(false)
                .description("UPS ground delivery with tracking")
                .build());
            
            // Purolator Ground
            rates.add(ShippingRate.builder()
                .carrierId("purolator")
                .carrierName("Purolator")
                .serviceId("ground")
                .serviceName("Purolator Ground")
                .price(calculatePurolatorGroundRate(destinationProvince, totalWeight))
                .estimatedDays(getEstimatedDeliveryDays(destinationProvince, "purolator_ground"))
                .trackingIncluded(true)
                .signatureRequired(false)
                .insuranceIncluded(false)
                .description("Purolator ground delivery with tracking")
                .build());
            
        } catch (Exception e) {
            System.err.println("Error calculating alternative carrier rates: " + e.getMessage());
        }
        
        return rates;
    }

    // P CORE FEATURE: Create shipping label
    public ShippingLabelResult createShippingLabel(ShippingLabelRequest request) {
        try {
            validateShippingLabelRequest(request);
            
            // In real implementation, would call carrier API to create label
            ShippingLabel label = simulateShippingLabelCreation(request);
            
            return ShippingLabelResult.successful(label);
            
        } catch (Exception e) {
            return ShippingLabelResult.failed("Failed to create shipping label: " + e.getMessage());
        }
    }

    // P CORE FEATURE: Track shipment
    public ShippingTrackingResult trackShipment(String trackingNumber, String carrierId) {
        try {
            // In real implementation, would call carrier tracking API
            ShippingTracking tracking = simulateShipmentTracking(trackingNumber, carrierId);
            
            return ShippingTrackingResult.successful(tracking);
            
        } catch (Exception e) {
            return ShippingTrackingResult.failed("Failed to track shipment: " + e.getMessage());
        }
    }

    // P Validate Canadian shipping address
    public AddressValidationResult validateAddress(Address address) {
        try {
            List<String> errors = new ArrayList<>();
            
            // Validate required fields
            if (address.getStreetAddress() == null || address.getStreetAddress().trim().isEmpty()) {
                errors.add("Street address is required");
            }
            
            if (address.getCity() == null || address.getCity().trim().isEmpty()) {
                errors.add("City is required");
            }
            
            if (address.getProvince() == null || address.getProvince().trim().isEmpty()) {
                errors.add("Province is required");
            } else if (!PROVINCE_CODES.containsKey(address.getProvince().toUpperCase()) && 
                       !PROVINCE_CODES.containsValue(address.getProvince().toUpperCase())) {
                errors.add("Invalid Canadian province/territory");
            }
            
            if (address.getPostalCode() == null || address.getPostalCode().trim().isEmpty()) {
                errors.add("Postal code is required");
            } else if (!isValidCanadianPostalCode(address.getPostalCode())) {
                errors.add("Invalid Canadian postal code format");
            }
            
            if (address.getCountry() == null || !address.getCountry().equalsIgnoreCase("Canada")) {
                errors.add("Only Canadian addresses are supported");
            }
            
            if (errors.isEmpty()) {
                // In real implementation, would validate against Canada Post address database
                Address validatedAddress = normalizeCanadianAddress(address);
                return AddressValidationResult.successful(validatedAddress);
            } else {
                return AddressValidationResult.failed(errors);
            }
            
        } catch (Exception e) {
            return AddressValidationResult.failed(List.of("Address validation failed: " + e.getMessage()));
        }
    }

    // Helper methods for rate calculations
    private BigDecimal calculateRegularParcelRate(String province, BigDecimal weight) {
        BigDecimal baseRate = new BigDecimal("15.99");
        BigDecimal weightRate = weight.multiply(new BigDecimal("2.50"));
        BigDecimal provinceMultiplier = getProvinceMultiplier(province);
        
        return baseRate.add(weightRate).multiply(provinceMultiplier);
    }

    private BigDecimal calculateExpeditedParcelRate(String province, BigDecimal weight) {
        return calculateRegularParcelRate(province, weight).multiply(new BigDecimal("1.3"));
    }

    private BigDecimal calculatePriorityRate(String province, BigDecimal weight) {
        return calculateRegularParcelRate(province, weight).multiply(new BigDecimal("1.8"));
    }

    private BigDecimal calculateUPSGroundRate(String province, BigDecimal weight) {
        return calculateRegularParcelRate(province, weight).multiply(new BigDecimal("1.1"));
    }

    private BigDecimal calculatePurolatorGroundRate(String province, BigDecimal weight) {
        return calculateRegularParcelRate(province, weight).multiply(new BigDecimal("1.05"));
    }

    private BigDecimal getProvinceMultiplier(String province) {
        return switch (province.toUpperCase()) {
            case "ON" -> new BigDecimal("1.0"); // Base rate for Ontario
            case "QC", "BC", "AB" -> new BigDecimal("1.1");
            case "MB", "SK", "NS", "NB", "PE", "NL" -> new BigDecimal("1.2");
            case "YT", "NT", "NU" -> new BigDecimal("1.5"); // Northern territories
            default -> new BigDecimal("1.1");
        };
    }

    private int getEstimatedDeliveryDays(String province, String serviceType) {
        int baseDays = switch (province.toUpperCase()) {
            case "ON" -> 1; // Same province
            case "QC", "BC", "AB" -> 2;
            case "MB", "SK", "NS", "NB", "PE", "NL" -> 3;
            case "YT", "NT", "NU" -> 5; // Northern territories
            default -> 3;
        };
        
        return switch (serviceType.toLowerCase()) {
            case "priority" -> Math.max(1, baseDays - 1);
            case "expedited" -> baseDays;
            case "regular" -> baseDays + 1;
            case "ups_ground", "purolator_ground" -> baseDays + 1;
            default -> baseDays;
        };
    }

    private BigDecimal calculateTotalWeight(List<ShippingItem> items) {
        return items.stream()
            .map(item -> item.getWeight().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculatePackageValue(List<ShippingItem> items) {
        return items.stream()
            .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean isValidCanadianPostalCode(String postalCode) {
        String pattern = "^[A-Za-z]\\d[A-Za-z][ -]?\\d[A-Za-z]\\d$";
        return postalCode.matches(pattern);
    }

    private Address normalizeCanadianAddress(Address address) {
        Address normalized = new Address();
        normalized.setFirstName(address.getFirstName());
        normalized.setLastName(address.getLastName());
        normalized.setCompany(address.getCompany());
        normalized.setStreetAddress(address.getStreetAddress().trim());
        normalized.setStreetAddress2(address.getStreetAddress2() != null ? address.getStreetAddress2().trim() : null);
        normalized.setCity(address.getCity().trim().toUpperCase());
        
        // Normalize province
        String province = address.getProvince().toUpperCase();
        if (PROVINCE_CODES.containsKey(province)) {
            normalized.setProvince(PROVINCE_CODES.get(province));
        } else {
            normalized.setProvince(province);
        }
        
        // Normalize postal code
        String postalCode = address.getPostalCode().replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        if (postalCode.length() == 6) {
            normalized.setPostalCode(postalCode.substring(0, 3) + " " + postalCode.substring(3));
        } else {
            normalized.setPostalCode(address.getPostalCode());
        }
        
        normalized.setCountry("Canada");
        normalized.setPhone(address.getPhone());
        
        return normalized;
    }

    private void validateShippingAddress(Address address) {
        AddressValidationResult result = validateAddress(address);
        if (!result.isValid()) {
            throw new RuntimeException("Invalid shipping address: " + String.join(", ", result.getErrors()));
        }
    }

    private void validateShippingLabelRequest(ShippingLabelRequest request) {
        if (request.getFromAddress() == null) {
            throw new RuntimeException("From address is required");
        }
        if (request.getToAddress() == null) {
            throw new RuntimeException("To address is required");
        }
        if (request.getSelectedRate() == null) {
            throw new RuntimeException("Selected shipping rate is required");
        }
        if (request.getPackageItems() == null || request.getPackageItems().isEmpty()) {
            throw new RuntimeException("Package items are required");
        }
    }

    // Simulation methods (replace with real API calls in production)
    private ShippingLabel simulateShippingLabelCreation(ShippingLabelRequest request) {
        String trackingNumber = generateTrackingNumber(request.getSelectedRate().getCarrierId());
        
        return ShippingLabel.builder()
            .trackingNumber(trackingNumber)
            .carrierId(request.getSelectedRate().getCarrierId())
            .carrierName(request.getSelectedRate().getCarrierName())
            .serviceId(request.getSelectedRate().getServiceId())
            .serviceName(request.getSelectedRate().getServiceName())
            .labelUrl("https://api.silkywhisper.ca/shipping/labels/" + trackingNumber + ".pdf")
            .shippingCost(request.getSelectedRate().getPrice())
            .estimatedDeliveryDate(LocalDateTime.now().plusDays(request.getSelectedRate().getEstimatedDays()))
            .createdAt(LocalDateTime.now())
            .build();
    }

    private ShippingTracking simulateShipmentTracking(String trackingNumber, String carrierId) {
        List<TrackingEvent> events = new ArrayList<>();
        
        // Simulate tracking events
        events.add(TrackingEvent.builder()
            .eventTime(LocalDateTime.now().minusDays(2))
            .eventType("LABEL_CREATED")
            .eventDescription("Shipping label created")
            .location("Mississauga, ON")
            .build());
            
        events.add(TrackingEvent.builder()
            .eventTime(LocalDateTime.now().minusDays(1))
            .eventType("IN_TRANSIT")
            .eventDescription("Package in transit")
            .location("Toronto, ON")
            .build());
            
        events.add(TrackingEvent.builder()
            .eventTime(LocalDateTime.now().minusHours(6))
            .eventType("OUT_FOR_DELIVERY")
            .eventDescription("Out for delivery")
            .location("Local Facility")
            .build());
        
        return ShippingTracking.builder()
            .trackingNumber(trackingNumber)
            .carrierId(carrierId)
            .status("IN_TRANSIT")
            .estimatedDeliveryDate(LocalDateTime.now().plusDays(1))
            .events(events)
            .lastUpdated(LocalDateTime.now())
            .build();
    }

    private String generateTrackingNumber(String carrierId) {
        String prefix = switch (carrierId.toLowerCase()) {
            case "canada_post" -> "CP";
            case "ups" -> "1Z";
            case "purolator" -> "PU";
            default -> "SH";
        };
        
        return prefix + System.currentTimeMillis() + String.format("%04d", new Random().nextInt(10000));
    }

    // Supporting classes and DTOs

    public static class ShippingRateRequest {
        private Address originAddress;
        private Address destinationAddress;
        private List<ShippingItem> items;
        private boolean requiresAdultSignature;
        private String preferredDeliveryDate;
        
        // Getters and setters
        public Address getOriginAddress() { return originAddress; }
        public void setOriginAddress(Address originAddress) { this.originAddress = originAddress; }
        public Address getDestinationAddress() { return destinationAddress; }
        public void setDestinationAddress(Address destinationAddress) { this.destinationAddress = destinationAddress; }
        public List<ShippingItem> getItems() { return items; }
        public void setItems(List<ShippingItem> items) { this.items = items; }
        public boolean isRequiresAdultSignature() { return requiresAdultSignature; }
        public void setRequiresAdultSignature(boolean requiresAdultSignature) { this.requiresAdultSignature = requiresAdultSignature; }
        public String getPreferredDeliveryDate() { return preferredDeliveryDate; }
        public void setPreferredDeliveryDate(String preferredDeliveryDate) { this.preferredDeliveryDate = preferredDeliveryDate; }
    }

    public static class ShippingItem {
        private String name;
        private String sku;
        private int quantity;
        private BigDecimal weight;
        private BigDecimal price;
        private boolean requiresAdultSignature;
        
        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSku() { return sku; }
        public void setSku(String sku) { this.sku = sku; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public BigDecimal getWeight() { return weight; }
        public void setWeight(BigDecimal weight) { this.weight = weight; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public boolean isRequiresAdultSignature() { return requiresAdultSignature; }
        public void setRequiresAdultSignature(boolean requiresAdultSignature) { this.requiresAdultSignature = requiresAdultSignature; }
    }

    public static class ShippingRate {
        private String carrierId;
        private String carrierName;
        private String serviceId;
        private String serviceName;
        private BigDecimal price;
        private int estimatedDays;
        private boolean trackingIncluded;
        private boolean signatureRequired;
        private boolean adultSignatureRequired;
        private boolean insuranceIncluded;
        private BigDecimal maxInsuranceValue;
        private String description;
        
        private ShippingRate() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private ShippingRate rate = new ShippingRate();
            
            public Builder carrierId(String carrierId) { rate.carrierId = carrierId; return this; }
            public Builder carrierName(String carrierName) { rate.carrierName = carrierName; return this; }
            public Builder serviceId(String serviceId) { rate.serviceId = serviceId; return this; }
            public Builder serviceName(String serviceName) { rate.serviceName = serviceName; return this; }
            public Builder price(BigDecimal price) { rate.price = price; return this; }
            public Builder estimatedDays(int estimatedDays) { rate.estimatedDays = estimatedDays; return this; }
            public Builder trackingIncluded(boolean trackingIncluded) { rate.trackingIncluded = trackingIncluded; return this; }
            public Builder signatureRequired(boolean signatureRequired) { rate.signatureRequired = signatureRequired; return this; }
            public Builder adultSignatureRequired(boolean adultSignatureRequired) { rate.adultSignatureRequired = adultSignatureRequired; return this; }
            public Builder insuranceIncluded(boolean insuranceIncluded) { rate.insuranceIncluded = insuranceIncluded; return this; }
            public Builder maxInsuranceValue(BigDecimal maxInsuranceValue) { rate.maxInsuranceValue = maxInsuranceValue; return this; }
            public Builder description(String description) { rate.description = description; return this; }
            
            public ShippingRate build() { return rate; }
        }
        
        // Getters
        public String getCarrierId() { return carrierId; }
        public String getCarrierName() { return carrierName; }
        public String getServiceId() { return serviceId; }
        public String getServiceName() { return serviceName; }
        public BigDecimal getPrice() { return price; }
        public int getEstimatedDays() { return estimatedDays; }
        public boolean isTrackingIncluded() { return trackingIncluded; }
        public boolean isSignatureRequired() { return signatureRequired; }
        public boolean isAdultSignatureRequired() { return adultSignatureRequired; }
        public boolean isInsuranceIncluded() { return insuranceIncluded; }
        public BigDecimal getMaxInsuranceValue() { return maxInsuranceValue; }
        public String getDescription() { return description; }
    }

    public static class ShippingRatesResult {
        private boolean success;
        private List<ShippingRate> rates;
        private String errorMessage;
        
        private ShippingRatesResult() {}
        
        public static ShippingRatesResult successful(List<ShippingRate> rates) {
            ShippingRatesResult result = new ShippingRatesResult();
            result.success = true;
            result.rates = rates;
            return result;
        }
        
        public static ShippingRatesResult failed(String errorMessage) {
            ShippingRatesResult result = new ShippingRatesResult();
            result.success = false;
            result.errorMessage = errorMessage;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public List<ShippingRate> getRates() { return rates; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class ShippingLabelRequest {
        private Address fromAddress;
        private Address toAddress;
        private ShippingRate selectedRate;
        private List<ShippingItem> packageItems;
        private String orderNumber;
        private String customsDescription;
        
        // Getters and setters
        public Address getFromAddress() { return fromAddress; }
        public void setFromAddress(Address fromAddress) { this.fromAddress = fromAddress; }
        public Address getToAddress() { return toAddress; }
        public void setToAddress(Address toAddress) { this.toAddress = toAddress; }
        public ShippingRate getSelectedRate() { return selectedRate; }
        public void setSelectedRate(ShippingRate selectedRate) { this.selectedRate = selectedRate; }
        public List<ShippingItem> getPackageItems() { return packageItems; }
        public void setPackageItems(List<ShippingItem> packageItems) { this.packageItems = packageItems; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public String getCustomsDescription() { return customsDescription; }
        public void setCustomsDescription(String customsDescription) { this.customsDescription = customsDescription; }
    }

    public static class ShippingLabel {
        private String trackingNumber;
        private String carrierId;
        private String carrierName;
        private String serviceId;
        private String serviceName;
        private String labelUrl;
        private BigDecimal shippingCost;
        private LocalDateTime estimatedDeliveryDate;
        private LocalDateTime createdAt;
        
        private ShippingLabel() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private ShippingLabel label = new ShippingLabel();
            
            public Builder trackingNumber(String trackingNumber) { label.trackingNumber = trackingNumber; return this; }
            public Builder carrierId(String carrierId) { label.carrierId = carrierId; return this; }
            public Builder carrierName(String carrierName) { label.carrierName = carrierName; return this; }
            public Builder serviceId(String serviceId) { label.serviceId = serviceId; return this; }
            public Builder serviceName(String serviceName) { label.serviceName = serviceName; return this; }
            public Builder labelUrl(String labelUrl) { label.labelUrl = labelUrl; return this; }
            public Builder shippingCost(BigDecimal shippingCost) { label.shippingCost = shippingCost; return this; }
            public Builder estimatedDeliveryDate(LocalDateTime estimatedDeliveryDate) { label.estimatedDeliveryDate = estimatedDeliveryDate; return this; }
            public Builder createdAt(LocalDateTime createdAt) { label.createdAt = createdAt; return this; }
            
            public ShippingLabel build() { return label; }
        }
        
        // Getters
        public String getTrackingNumber() { return trackingNumber; }
        public String getCarrierId() { return carrierId; }
        public String getCarrierName() { return carrierName; }
        public String getServiceId() { return serviceId; }
        public String getServiceName() { return serviceName; }
        public String getLabelUrl() { return labelUrl; }
        public BigDecimal getShippingCost() { return shippingCost; }
        public LocalDateTime getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }

    public static class ShippingLabelResult {
        private boolean success;
        private ShippingLabel label;
        private String errorMessage;
        
        private ShippingLabelResult() {}
        
        public static ShippingLabelResult successful(ShippingLabel label) {
            ShippingLabelResult result = new ShippingLabelResult();
            result.success = true;
            result.label = label;
            return result;
        }
        
        public static ShippingLabelResult failed(String errorMessage) {
            ShippingLabelResult result = new ShippingLabelResult();
            result.success = false;
            result.errorMessage = errorMessage;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public ShippingLabel getLabel() { return label; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class ShippingTracking {
        private String trackingNumber;
        private String carrierId;
        private String status;
        private LocalDateTime estimatedDeliveryDate;
        private List<TrackingEvent> events;
        private LocalDateTime lastUpdated;
        
        private ShippingTracking() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private ShippingTracking tracking = new ShippingTracking();
            
            public Builder trackingNumber(String trackingNumber) { tracking.trackingNumber = trackingNumber; return this; }
            public Builder carrierId(String carrierId) { tracking.carrierId = carrierId; return this; }
            public Builder status(String status) { tracking.status = status; return this; }
            public Builder estimatedDeliveryDate(LocalDateTime estimatedDeliveryDate) { tracking.estimatedDeliveryDate = estimatedDeliveryDate; return this; }
            public Builder events(List<TrackingEvent> events) { tracking.events = events; return this; }
            public Builder lastUpdated(LocalDateTime lastUpdated) { tracking.lastUpdated = lastUpdated; return this; }
            
            public ShippingTracking build() { return tracking; }
        }
        
        // Getters
        public String getTrackingNumber() { return trackingNumber; }
        public String getCarrierId() { return carrierId; }
        public String getStatus() { return status; }
        public LocalDateTime getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
        public List<TrackingEvent> getEvents() { return events; }
        public LocalDateTime getLastUpdated() { return lastUpdated; }
    }

    public static class ShippingTrackingResult {
        private boolean success;
        private ShippingTracking tracking;
        private String errorMessage;
        
        private ShippingTrackingResult() {}
        
        public static ShippingTrackingResult successful(ShippingTracking tracking) {
            ShippingTrackingResult result = new ShippingTrackingResult();
            result.success = true;
            result.tracking = tracking;
            return result;
        }
        
        public static ShippingTrackingResult failed(String errorMessage) {
            ShippingTrackingResult result = new ShippingTrackingResult();
            result.success = false;
            result.errorMessage = errorMessage;
            return result;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public ShippingTracking getTracking() { return tracking; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class TrackingEvent {
        private LocalDateTime eventTime;
        private String eventType;
        private String eventDescription;
        private String location;
        
        private TrackingEvent() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private TrackingEvent event = new TrackingEvent();
            
            public Builder eventTime(LocalDateTime eventTime) { event.eventTime = eventTime; return this; }
            public Builder eventType(String eventType) { event.eventType = eventType; return this; }
            public Builder eventDescription(String eventDescription) { event.eventDescription = eventDescription; return this; }
            public Builder location(String location) { event.location = location; return this; }
            
            public TrackingEvent build() { return event; }
        }
        
        // Getters
        public LocalDateTime getEventTime() { return eventTime; }
        public String getEventType() { return eventType; }
        public String getEventDescription() { return eventDescription; }
        public String getLocation() { return location; }
    }

    public static class AddressValidationResult {
        private boolean valid;
        private Address validatedAddress;
        private List<String> errors;
        
        private AddressValidationResult() {}
        
        public static AddressValidationResult successful(Address validatedAddress) {
            AddressValidationResult result = new AddressValidationResult();
            result.valid = true;
            result.validatedAddress = validatedAddress;
            result.errors = List.of();
            return result;
        }
        
        public static AddressValidationResult failed(List<String> errors) {
            AddressValidationResult result = new AddressValidationResult();
            result.valid = false;
            result.errors = errors;
            return result;
        }
        
        // Getters
        public boolean isValid() { return valid; }
        public Address getValidatedAddress() { return validatedAddress; }
        public List<String> getErrors() { return errors; }
    }
}