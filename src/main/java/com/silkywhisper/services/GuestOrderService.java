package com.silkywhisper.services;

import com.silkywhisper.models.Address;
import com.silkywhisper.models.Cart;
import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
import com.silkywhisper.repositories.OrderRepository;
import com.silkywhisper.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Guest Order Service for Silky Whisper Shop
 * Handles enhanced guest checkout, order tracking, and guest-to-user conversion
 * Ensures seamless experience for customers who prefer not to register initially
 */
@Service
@Transactional
public class GuestOrderService {

    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private CartService cartService;
    
    @Autowired
    private UserAccountService userAccountService;
    
    @Autowired
    private EmailService emailService;

    /**
     * Enhanced guest checkout with improved tracking
     */
    @Transactional
    public GuestCheckoutResult processGuestCheckout(GuestCheckoutRequest request) {
        try {
            // Validate guest checkout request
            GuestCheckoutValidation validation = validateGuestCheckoutRequest(request);
            if (!validation.isValid()) {
                return GuestCheckoutResult.failed(validation.getErrorMessage());
            }

            // Create order from guest cart
            OrderService.CheckoutRequest checkoutRequest = new OrderService.CheckoutRequest();
            checkoutRequest.setEmail(request.getEmail());
            checkoutRequest.setShippingAddress(request.getShippingAddress());
            checkoutRequest.setBillingAddress(request.getBillingAddress());
            checkoutRequest.setOrderNotes(request.getOrderNotes());
            checkoutRequest.setAgeVerified(request.getAgeVerified());

            // Create order as guest (userId = null)
            Order order = orderService.createOrderFromCart(null, checkoutRequest);

            // Store guest session information for order tracking
            storeGuestOrderTrackingInfo(order, request.getSessionId());

            // Send guest order confirmation
            sendGuestOrderConfirmation(order);

            return GuestCheckoutResult.successful(order, "Guest order created successfully");

        } catch (Exception e) {
            return GuestCheckoutResult.failed("Failed to process guest checkout: " + e.getMessage());
        }
    }

    /**
     * Track guest order by order number and email
     */
    public GuestOrderTrackingResult trackGuestOrder(String orderNumber, String email) {
        try {
            // Find the order
            Optional<Order> orderOptional = orderRepository.findByOrderNumber(orderNumber);
            if (!orderOptional.isPresent()) {
                return GuestOrderTrackingResult.failed("Order not found with number: " + orderNumber);
            }

            Order order = orderOptional.get();

            // Verify this is a guest order and email matches
            if (!order.getIsGuestOrder()) {
                return GuestOrderTrackingResult.failed("This is not a guest order");
            }

            if (!order.getGuestEmail().equalsIgnoreCase(email)) {
                return GuestOrderTrackingResult.failed("Email does not match order records");
            }

            // Get order tracking information
            Map<String, Object> trackingInfo = buildGuestOrderTrackingInfo(order);

            return GuestOrderTrackingResult.successful(order, trackingInfo);

        } catch (Exception e) {
            return GuestOrderTrackingResult.failed("Failed to track order: " + e.getMessage());
        }
    }

    /**
     * Get all guest orders for an email (for account conversion)
     */
    public List<Order> getGuestOrdersByEmail(String email) {
        return orderRepository.findByGuestEmailOrderByCreatedAtDesc(email);
    }

    /**
     * Convert guest to registered user with existing orders
     */
    @Transactional
    public GuestConversionResult convertGuestToUser(GuestToUserConversionRequest request) {
        try {
            // Check if user already exists
            if (!userAccountService.isEmailAvailable(request.getEmail())) {
                return GuestConversionResult.failed("An account with this email already exists");
            }

            // Get existing guest orders
            List<Order> guestOrders = getGuestOrdersByEmail(request.getEmail());

            // Create new user account
            User newUser = userAccountService.createUserFromGuestCheckout(
                request.getEmail(),
                request.getFirstName(),
                request.getLastName(),
                request.getPassword(),
                request.getAcceptedTerms(),
                request.getAcceptedPrivacy()
            );

            // Convert guest orders to user orders (handled by UserAccountService)
            UserAccountService.GuestConversionResult conversionResult = 
                userAccountService.convertGuestOrdersToUser(request.getEmail(), newUser.getId());

            // Merge any active guest cart
            if (request.getGuestCartId() != null) {
                userAccountService.mergeGuestCartWithUser(request.getGuestCartId(), newUser.getId());
            }

            return GuestConversionResult.successful(
                newUser, 
                conversionResult.getConvertedOrderCount(),
                "Account created successfully with " + conversionResult.getConvertedOrderCount() + " orders converted"
            );

        } catch (Exception e) {
            return GuestConversionResult.failed("Failed to convert guest to user: " + e.getMessage());
        }
    }

    /**
     * Create guest cart (for users who don't want to register)
     */
    @Transactional
    public GuestCartResult createGuestCart(String sessionId, String email) {
        try {
            // Create guest cart using CartService
            Map<String, Object> cartResult = cartService.createGuestCart(sessionId, email);

            boolean success = (Boolean) cartResult.get("success");
            if (success) {
                Cart cart = (Cart) cartResult.get("cart");
                return GuestCartResult.successful(cart, "Guest cart created successfully");
            } else {
                String message = (String) cartResult.get("message");
                return GuestCartResult.failed(message);
            }

        } catch (Exception e) {
            return GuestCartResult.failed("Failed to create guest cart: " + e.getMessage());
        }
    }

    /**
     * Check if guest can upgrade to account without losing cart/orders
     */
    public GuestUpgradeEligibility checkGuestUpgradeEligibility(String email, String sessionId) {
        try {
            List<Order> guestOrders = getGuestOrdersByEmail(email);
            
            // Check if there's an active guest cart
            Map<String, Object> cartInfo = cartService.getGuestCartInfo(sessionId, email);
            boolean hasActiveCart = (Boolean) cartInfo.getOrDefault("hasCart", false);
            int cartItemCount = (Integer) cartInfo.getOrDefault("itemCount", 0);

            return GuestUpgradeEligibility.builder()
                .eligible(true)
                .existingGuestOrderCount(guestOrders.size())
                .hasActiveCart(hasActiveCart)
                .cartItemCount(cartItemCount)
                .benefits(List.of(
                    "Order history tracking",
                    "Faster checkout",
                    "Wishlist functionality",
                    "Exclusive member offers",
                    "Easy returns and refunds",
                    "Canadian privacy protection"
                ))
                .build();

        } catch (Exception e) {
            return GuestUpgradeEligibility.builder()
                .eligible(false)
                .errorMessage("Failed to check upgrade eligibility: " + e.getMessage())
                .build();
        }
    }

    // Private helper methods
    private GuestCheckoutValidation validateGuestCheckoutRequest(GuestCheckoutRequest request) {
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            return GuestCheckoutValidation.invalid("Email is required for guest checkout");
        }

        if (request.getShippingAddress() == null) {
            return GuestCheckoutValidation.invalid("Shipping address is required");
        }

        if (request.getAgeVerified() == null || !request.getAgeVerified()) {
            return GuestCheckoutValidation.invalid("Age verification is required for guest checkout");
        }

        // Check for existing user account
        Optional<User> existingUser = userRepository.findByEmail(request.getEmail());
        if (existingUser.isPresent()) {
            return GuestCheckoutValidation.invalid("An account with this email already exists. Please log in instead.");
        }

        return GuestCheckoutValidation.valid();
    }

    private void storeGuestOrderTrackingInfo(Order order, String sessionId) {
        // In a real implementation, you might store additional tracking info
        // For now, the order entity already contains the necessary guest information
        
        // Could extend to store session ID or other tracking data if needed
        // This might be useful for analytics or to provide better guest experience
    }

    private void sendGuestOrderConfirmation(Order order) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("order", order);
            templateData.put("orderNumber", order.getOrderNumber());
            templateData.put("customerEmail", order.getGuestEmail());
            templateData.put("orderTotal", order.getTotalAmount());
            templateData.put("trackingUrl", "/track-order?orderNumber=" + order.getOrderNumber() + "&email=" + order.getGuestEmail());
            templateData.put("createAccountUrl", "/register?email=" + order.getGuestEmail());
            templateData.put("isGuestOrder", true);

            emailService.sendTemplate(
                order.getGuestEmail(),
                "guest-order-confirmation",
                "Order Confirmation - Silky Whisper Shop",
                templateData
            );

        } catch (Exception e) {
            System.err.println("Failed to send guest order confirmation: " + e.getMessage());
        }
    }

    private Map<String, Object> buildGuestOrderTrackingInfo(Order order) {
        Map<String, Object> trackingInfo = new HashMap<>();
        
        trackingInfo.put("orderNumber", order.getOrderNumber());
        trackingInfo.put("orderStatus", order.getOrderStatus());
        trackingInfo.put("paymentStatus", order.getPaymentStatus());
        trackingInfo.put("fulfillmentStatus", order.getFulfillmentStatus());
        trackingInfo.put("orderDate", order.getCreatedAt());
        trackingInfo.put("totalAmount", order.getTotalAmount());
        trackingInfo.put("trackingNumber", order.getTrackingNumber());
        trackingInfo.put("estimatedDelivery", order.getEstimatedDeliveryDate());
        trackingInfo.put("shippingAddress", order.getShippingAddress());
        trackingInfo.put("canCreateAccount", true);
        trackingInfo.put("items", order.getOrderItems());

        return trackingInfo;
    }

    // Request and Result classes
    public static class GuestCheckoutRequest {
        private String email;
        private String sessionId;
        private Address shippingAddress;
        private Address billingAddress;
        private String orderNotes;
        private Boolean ageVerified;

        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public Address getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(Address shippingAddress) { this.shippingAddress = shippingAddress; }
        public Address getBillingAddress() { return billingAddress; }
        public void setBillingAddress(Address billingAddress) { this.billingAddress = billingAddress; }
        public String getOrderNotes() { return orderNotes; }
        public void setOrderNotes(String orderNotes) { this.orderNotes = orderNotes; }
        public Boolean getAgeVerified() { return ageVerified; }
        public void setAgeVerified(Boolean ageVerified) { this.ageVerified = ageVerified; }
    }

    public static class GuestToUserConversionRequest {
        private String email;
        private String firstName;
        private String lastName;
        private String password;
        private Boolean acceptedTerms;
        private Boolean acceptedPrivacy;
        private String guestCartId;

        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public Boolean getAcceptedTerms() { return acceptedTerms; }
        public void setAcceptedTerms(Boolean acceptedTerms) { this.acceptedTerms = acceptedTerms; }
        public Boolean getAcceptedPrivacy() { return acceptedPrivacy; }
        public void setAcceptedPrivacy(Boolean acceptedPrivacy) { this.acceptedPrivacy = acceptedPrivacy; }
        public String getGuestCartId() { return guestCartId; }
        public void setGuestCartId(String guestCartId) { this.guestCartId = guestCartId; }
    }

    // Result classes
    public static class GuestCheckoutResult {
        private boolean success;
        private Order order;
        private String message;

        private GuestCheckoutResult(boolean success, Order order, String message) {
            this.success = success;
            this.order = order;
            this.message = message;
        }

        public static GuestCheckoutResult successful(Order order, String message) {
            return new GuestCheckoutResult(true, order, message);
        }

        public static GuestCheckoutResult failed(String message) {
            return new GuestCheckoutResult(false, null, message);
        }

        public boolean isSuccess() { return success; }
        public Order getOrder() { return order; }
        public String getMessage() { return message; }
    }

    public static class GuestOrderTrackingResult {
        private boolean success;
        private Order order;
        private Map<String, Object> trackingInfo;
        private String message;

        private GuestOrderTrackingResult(boolean success, Order order, Map<String, Object> trackingInfo, String message) {
            this.success = success;
            this.order = order;
            this.trackingInfo = trackingInfo;
            this.message = message;
        }

        public static GuestOrderTrackingResult successful(Order order, Map<String, Object> trackingInfo) {
            return new GuestOrderTrackingResult(true, order, trackingInfo, "Order found successfully");
        }

        public static GuestOrderTrackingResult failed(String message) {
            return new GuestOrderTrackingResult(false, null, null, message);
        }

        public boolean isSuccess() { return success; }
        public Order getOrder() { return order; }
        public Map<String, Object> getTrackingInfo() { return trackingInfo; }
        public String getMessage() { return message; }
    }

    public static class GuestConversionResult {
        private boolean success;
        private User user;
        private int convertedOrderCount;
        private String message;

        private GuestConversionResult(boolean success, User user, int convertedOrderCount, String message) {
            this.success = success;
            this.user = user;
            this.convertedOrderCount = convertedOrderCount;
            this.message = message;
        }

        public static GuestConversionResult successful(User user, int convertedOrderCount, String message) {
            return new GuestConversionResult(true, user, convertedOrderCount, message);
        }

        public static GuestConversionResult failed(String message) {
            return new GuestConversionResult(false, null, 0, message);
        }

        public boolean isSuccess() { return success; }
        public User getUser() { return user; }
        public int getConvertedOrderCount() { return convertedOrderCount; }
        public String getMessage() { return message; }
    }

    public static class GuestCartResult {
        private boolean success;
        private Cart cart;
        private String message;

        private GuestCartResult(boolean success, Cart cart, String message) {
            this.success = success;
            this.cart = cart;
            this.message = message;
        }

        public static GuestCartResult successful(Cart cart, String message) {
            return new GuestCartResult(true, cart, message);
        }

        public static GuestCartResult failed(String message) {
            return new GuestCartResult(false, null, message);
        }

        public boolean isSuccess() { return success; }
        public Cart getCart() { return cart; }
        public String getMessage() { return message; }
    }

    public static class GuestCheckoutValidation {
        private boolean valid;
        private String errorMessage;

        private GuestCheckoutValidation(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static GuestCheckoutValidation valid() {
            return new GuestCheckoutValidation(true, null);
        }

        public static GuestCheckoutValidation invalid(String errorMessage) {
            return new GuestCheckoutValidation(false, errorMessage);
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
    }

    public static class GuestUpgradeEligibility {
        private boolean eligible;
        private int existingGuestOrderCount;
        private boolean hasActiveCart;
        private int cartItemCount;
        private List<String> benefits;
        private String errorMessage;

        private GuestUpgradeEligibility() {}

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private GuestUpgradeEligibility eligibility = new GuestUpgradeEligibility();

            public Builder eligible(boolean eligible) { eligibility.eligible = eligible; return this; }
            public Builder existingGuestOrderCount(int count) { eligibility.existingGuestOrderCount = count; return this; }
            public Builder hasActiveCart(boolean hasCart) { eligibility.hasActiveCart = hasCart; return this; }
            public Builder cartItemCount(int count) { eligibility.cartItemCount = count; return this; }
            public Builder benefits(List<String> benefits) { eligibility.benefits = benefits; return this; }
            public Builder errorMessage(String message) { eligibility.errorMessage = message; return this; }

            public GuestUpgradeEligibility build() { return eligibility; }
        }

        // Getters
        public boolean isEligible() { return eligible; }
        public int getExistingGuestOrderCount() { return existingGuestOrderCount; }
        public boolean hasActiveCart() { return hasActiveCart; }
        public int getCartItemCount() { return cartItemCount; }
        public List<String> getBenefits() { return benefits; }
        public String getErrorMessage() { return errorMessage; }
    }
}