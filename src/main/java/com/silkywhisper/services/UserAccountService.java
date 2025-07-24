package com.silkywhisper.services;

import com.silkywhisper.models.Order;
import com.silkywhisper.models.User;
import com.silkywhisper.repositories.OrderRepository;
import com.silkywhisper.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * User Account Service for Silky Whisper Shop
 * Handles Google account linking, guest-to-user conversion, and account management
 * Ensures PIPEDA compliance for Canadian user data management
 */
@Service
@Transactional
public class UserAccountService {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private CartService cartService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Link existing user account with Google OAuth
     */
    @Transactional
    public LinkAccountResult linkGoogleAccount(Long userId, String googleUserId, String googleEmail) {
        try {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

            // Verify email matches
            if (!user.getEmail().equalsIgnoreCase(googleEmail)) {
                return LinkAccountResult.failed("Email addresses do not match");
            }

            // Check if Google account is already linked to another user
            Optional<User> existingGoogleUser = userRepository.findByGoogleUserId(googleUserId);
            if (existingGoogleUser.isPresent() && !existingGoogleUser.get().getId().equals(userId)) {
                return LinkAccountResult.failed("Google account is already linked to another user");
            }

            // Link the account
            user.setGoogleUserId(googleUserId);
            user.setGoogleLinkedAt(LocalDateTime.now());
            
            // Update email verification if not already verified
            if (!user.getIsEmailVerified()) {
                user.setIsEmailVerified(true);
                user.setEmailVerifiedAt(LocalDateTime.now());
                user.setEmailVerificationMethod("GOOGLE_OAUTH");
            }

            userRepository.save(user);

            // Send confirmation email
            sendAccountLinkingConfirmation(user);

            return LinkAccountResult.successful("Google account linked successfully");

        } catch (Exception e) {
            return LinkAccountResult.failed("Failed to link Google account: " + e.getMessage());
        }
    }

    /**
     * Unlink Google account from user
     */
    @Transactional
    public UnlinkAccountResult unlinkGoogleAccount(Long userId) {
        try {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

            if (user.getGoogleUserId() == null) {
                return UnlinkAccountResult.failed("No Google account is linked to this user");
            }

            // Check if user has a password set (needed for login after unlinking)
            if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
                return UnlinkAccountResult.failed("Please set a password before unlinking Google account");
            }

            // Unlink the account
            user.setGoogleUserId(null);
            user.setGoogleLinkedAt(null);
            userRepository.save(user);

            // Send confirmation email
            sendAccountUnlinkingConfirmation(user);

            return UnlinkAccountResult.successful("Google account unlinked successfully");

        } catch (Exception e) {
            return UnlinkAccountResult.failed("Failed to unlink Google account: " + e.getMessage());
        }
    }

    /**
     * Convert guest orders to registered user account
     */
    @Transactional
    public GuestConversionResult convertGuestOrdersToUser(String guestEmail, Long newUserId) {
        try {
            User user = userRepository.findById(newUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

            // Verify email matches
            if (!user.getEmail().equalsIgnoreCase(guestEmail)) {
                return GuestConversionResult.failed("Email addresses do not match");
            }

            // Find all guest orders for this email
            List<Order> guestOrders = orderRepository.findByGuestEmailOrderByCreatedAtDesc(guestEmail);

            if (guestOrders.isEmpty()) {
                return GuestConversionResult.successful("No guest orders found to convert", 0);
            }

            // Convert each guest order to user order
            int convertedCount = 0;
            for (Order order : guestOrders) {
                if (order.getIsGuestOrder() && order.getUser() == null) {
                    order.setUser(user);
                    order.setIsGuestOrder(false);
                    order.setGuestEmail(null); // Clear guest email since it's now a user order
                    orderRepository.save(order);
                    convertedCount++;
                }
            }

            // Send confirmation email
            sendGuestOrderConversionConfirmation(user, convertedCount);

            return GuestConversionResult.successful(
                String.format("Successfully converted %d guest orders to your account", convertedCount),
                convertedCount
            );

        } catch (Exception e) {
            return GuestConversionResult.failed("Failed to convert guest orders: " + e.getMessage());
        }
    }

    /**
     * Create user account from guest checkout
     */
    @Transactional
    public User createUserFromGuestCheckout(String email, String firstName, String lastName, 
                                          String password, boolean acceptedTerms, boolean acceptedPrivacy) {
        
        // Check if user already exists
        Optional<User> existingUser = userRepository.findByEmail(email);
        if (existingUser.isPresent()) {
            throw new RuntimeException("User with this email already exists");
        }

        // Create new user
        User user = User.builder()
            .email(email)
            .firstName(firstName != null ? firstName : "")
            .lastName(lastName != null ? lastName : "")
            .username(generateUsernameFromEmail(email))
            .password(password != null ? passwordEncoder.encode(password) : null)
            .registrationMethod("GUEST_CONVERSION")
            .accountStatus(User.AccountStatus.ACTIVE)
            .isEmailVerified(false) // Will need to verify email
            .privacyConsentAccepted(acceptedPrivacy)
            .termsAccepted(acceptedTerms)
            .privacyConsentDate(acceptedPrivacy ? LocalDateTime.now() : null)
            .termsAcceptanceDate(acceptedTerms ? LocalDateTime.now() : null)
            .marketingEmailsConsent(false) // Default to false, user can opt-in later
            .lastActivityAt(LocalDateTime.now())
            .build();

        User savedUser = userRepository.save(user);

        // Convert any existing guest orders
        convertGuestOrdersToUser(email, savedUser.getId());

        // Send welcome email
        sendGuestConversionWelcomeEmail(savedUser);

        return savedUser;
    }

    /**
     * Merge guest cart with user account
     */
    @Transactional
    public CartMergeResult mergeGuestCartWithUser(String guestCartId, Long userId) {
        try {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

            // Use CartService to merge the carts
            Map<String, Object> mergeResult = cartService.mergeGuestCartWithUser(guestCartId, userId);
            
            boolean success = (Boolean) mergeResult.get("success");
            String message = (String) mergeResult.get("message");
            Integer itemsMerged = (Integer) mergeResult.getOrDefault("itemsMerged", 0);

            if (success) {
                return CartMergeResult.successful(message, itemsMerged);
            } else {
                return CartMergeResult.failed(message);
            }

        } catch (Exception e) {
            return CartMergeResult.failed("Failed to merge cart: " + e.getMessage());
        }
    }

    /**
     * Check if email is available for registration
     */
    public boolean isEmailAvailable(String email) {
        return !userRepository.findByEmail(email).isPresent();
    }

    /**
     * Get user account summary including order history and preferences
     */
    public UserAccountSummary getUserAccountSummary(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));

        // Get user's order statistics
        List<Order> userOrders = orderRepository.findByUserOrderByCreatedAtDesc(user);
        
        return UserAccountSummary.builder()
            .user(user)
            .totalOrders(userOrders.size())
            .isGoogleLinked(user.getGoogleUserId() != null)
            .hasPassword(user.getPassword() != null && !user.getPassword().trim().isEmpty())
            .needsPrivacyConsent(!user.getPrivacyConsentAccepted())
            .needsTermsAcceptance(!user.getTermsAccepted())
            .needsAgeVerification(user.getIsAgeVerified() == null || !user.getIsAgeVerified())
            .lastOrderDate(userOrders.isEmpty() ? null : userOrders.get(0).getCreatedAt())
            .build();
    }

    // Private helper methods
    private String generateUsernameFromEmail(String email) {
        String baseUsername = email.split("@")[0];
        
        // Check if username already exists
        Optional<User> existingUser = userRepository.findByUsername(baseUsername);
        if (!existingUser.isPresent()) {
            return baseUsername;
        }
        
        // If exists, append number until we find available username
        int counter = 1;
        String candidateUsername;
        do {
            candidateUsername = baseUsername + counter;
            existingUser = userRepository.findByUsername(candidateUsername);
            counter++;
        } while (existingUser.isPresent() && counter < 100);
        
        return candidateUsername;
    }

    private void sendAccountLinkingConfirmation(User user) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("linkingDate", LocalDateTime.now());
            
            emailService.sendTemplate(
                user.getEmail(),
                "google-account-linked",
                "Google Account Linked - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            // Log error but don't fail the process
            System.err.println("Failed to send account linking confirmation: " + e.getMessage());
        }
    }

    private void sendAccountUnlinkingConfirmation(User user) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("unlinkingDate", LocalDateTime.now());
            
            emailService.sendTemplate(
                user.getEmail(),
                "google-account-unlinked",
                "Google Account Unlinked - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send account unlinking confirmation: " + e.getMessage());
        }
    }

    private void sendGuestOrderConversionConfirmation(User user, int convertedCount) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("convertedOrderCount", convertedCount);
            templateData.put("conversionDate", LocalDateTime.now());
            
            emailService.sendTemplate(
                user.getEmail(),
                "guest-orders-converted",
                "Your Order History Has Been Updated - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send guest order conversion confirmation: " + e.getMessage());
        }
    }

    private void sendGuestConversionWelcomeEmail(User user) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("registrationDate", user.getCreatedAt());
            templateData.put("needsEmailVerification", !user.getIsEmailVerified());
            
            emailService.sendTemplate(
                user.getEmail(),
                "welcome-guest-conversion",
                "Welcome to Silky Whisper Shop - Account Created",
                templateData
            );
        } catch (Exception e) {
            System.err.println("Failed to send guest conversion welcome email: " + e.getMessage());
        }
    }

    // Result classes
    public static class LinkAccountResult {
        private boolean success;
        private String message;
        
        private LinkAccountResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static LinkAccountResult successful(String message) {
            return new LinkAccountResult(true, message);
        }
        
        public static LinkAccountResult failed(String message) {
            return new LinkAccountResult(false, message);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class UnlinkAccountResult {
        private boolean success;
        private String message;
        
        private UnlinkAccountResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static UnlinkAccountResult successful(String message) {
            return new UnlinkAccountResult(true, message);
        }
        
        public static UnlinkAccountResult failed(String message) {
            return new UnlinkAccountResult(false, message);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class GuestConversionResult {
        private boolean success;
        private String message;
        private int convertedOrderCount;
        
        private GuestConversionResult(boolean success, String message, int convertedOrderCount) {
            this.success = success;
            this.message = message;
            this.convertedOrderCount = convertedOrderCount;
        }
        
        public static GuestConversionResult successful(String message, int convertedOrderCount) {
            return new GuestConversionResult(true, message, convertedOrderCount);
        }
        
        public static GuestConversionResult failed(String message) {
            return new GuestConversionResult(false, message, 0);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getConvertedOrderCount() { return convertedOrderCount; }
    }

    public static class CartMergeResult {
        private boolean success;
        private String message;
        private int itemsMerged;
        
        private CartMergeResult(boolean success, String message, int itemsMerged) {
            this.success = success;
            this.message = message;
            this.itemsMerged = itemsMerged;
        }
        
        public static CartMergeResult successful(String message, int itemsMerged) {
            return new CartMergeResult(true, message, itemsMerged);
        }
        
        public static CartMergeResult failed(String message) {
            return new CartMergeResult(false, message, 0);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getItemsMerged() { return itemsMerged; }
    }

    public static class UserAccountSummary {
        private User user;
        private int totalOrders;
        private boolean isGoogleLinked;
        private boolean hasPassword;
        private boolean needsPrivacyConsent;
        private boolean needsTermsAcceptance;
        private boolean needsAgeVerification;
        private LocalDateTime lastOrderDate;
        
        private UserAccountSummary() {}
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private UserAccountSummary summary = new UserAccountSummary();
            
            public Builder user(User user) { summary.user = user; return this; }
            public Builder totalOrders(int totalOrders) { summary.totalOrders = totalOrders; return this; }
            public Builder isGoogleLinked(boolean isGoogleLinked) { summary.isGoogleLinked = isGoogleLinked; return this; }
            public Builder hasPassword(boolean hasPassword) { summary.hasPassword = hasPassword; return this; }
            public Builder needsPrivacyConsent(boolean needsPrivacyConsent) { summary.needsPrivacyConsent = needsPrivacyConsent; return this; }
            public Builder needsTermsAcceptance(boolean needsTermsAcceptance) { summary.needsTermsAcceptance = needsTermsAcceptance; return this; }
            public Builder needsAgeVerification(boolean needsAgeVerification) { summary.needsAgeVerification = needsAgeVerification; return this; }
            public Builder lastOrderDate(LocalDateTime lastOrderDate) { summary.lastOrderDate = lastOrderDate; return this; }
            
            public UserAccountSummary build() { return summary; }
        }
        
        // Getters
        public User getUser() { return user; }
        public int getTotalOrders() { return totalOrders; }
        public boolean isGoogleLinked() { return isGoogleLinked; }
        public boolean hasPassword() { return hasPassword; }
        public boolean needsPrivacyConsent() { return needsPrivacyConsent; }
        public boolean needsTermsAcceptance() { return needsTermsAcceptance; }
        public boolean needsAgeVerification() { return needsAgeVerification; }
        public LocalDateTime getLastOrderDate() { return lastOrderDate; }
    }
}