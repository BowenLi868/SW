package com.silkywhisper.controllers.api;

import com.silkywhisper.models.User;
import com.silkywhisper.services.UserService;
import com.silkywhisper.services.EmailService;
import com.silkywhisper.services.UserAccountService;
import com.silkywhisper.services.GuestOrderService;
import com.silkywhisper.core.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Authentication REST API Controller for Silky Whisper Shop
 * Handles user registration, login, password reset with Canadian compliance
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class AuthController {

    @Autowired
    private UserService userService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private AuthenticationManager authenticationManager;
    
    @Autowired
    private UserAccountService userAccountService;
    
    @Autowired
    private GuestOrderService guestOrderService;

    // ⭐ CORE FEATURE: User Registration with age verification
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        try {
            // Validate age requirement
            if (request.getAge() == null || request.getAge() < 18) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "You must be 18 or older to create an account"));
            }
            
            // Create user
            User user = userService.createUser(
                request.getEmail(),
                request.getPassword(),
                request.getFirstName(),
                request.getLastName(),
                request.getProvince(),
                request.getMarketingConsent(),
                request.getAge()
            );
            
            // Send welcome email
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("email", user.getEmail());
            
            emailService.sendWelcomeEmail(user.getEmail(), templateData);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Account created successfully! Please check your email for verification.");
            response.put("userId", user.getId());
            response.put("requiresAgeVerification", !user.getIsAgeVerified());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // User Login
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            User user = userService.findByEmail(request.getEmail());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("user", Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName(),
                "isAgeVerified", user.getIsAgeVerified(),
                "province", user.getProvince(),
                "isActive", user.getIsActive()
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid email or password"));
        }
    }

    // ⭐ Age Verification Endpoint
    @PostMapping("/verify-age")
    public ResponseEntity<Map<String, Object>> verifyAge(
            @RequestParam Long userId,
            @RequestParam String verificationMethod,
            @RequestParam(required = false) String documentNumber) {
        
        try {
            User user = userService.verifyAge(userId, verificationMethod);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Age verification completed successfully");
            response.put("isAgeVerified", user.getIsAgeVerified());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Password Reset Request
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        try {
            User user = userService.findByEmail(request.getEmail());
            if (user == null) {
                // Don't reveal if email exists for security
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "If an account with that email exists, a password reset link has been sent."
                ));
            }
            
            String resetToken = userService.generatePasswordResetToken(user);
            
            // Send reset email
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("resetToken", resetToken);
            templateData.put("resetLink", "https://silkywhisper.ca/reset-password?token=" + resetToken);
            
            emailService.sendPasswordResetEmail(user.getEmail(), templateData);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "If an account with that email exists, a password reset link has been sent."
            ));
            
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "If an account with that email exists, a password reset link has been sent."
            ));
        }
    }

    // Reset Password
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        try {
            userService.resetPassword(request.getToken(), request.getNewPassword());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Password has been reset successfully"
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Update Marketing Consent (CASL compliance)
    @PostMapping("/marketing-consent")
    public ResponseEntity<Map<String, Object>> updateMarketingConsent(
            @RequestParam Long userId,
            @RequestParam Boolean consent) {
        
        try {
            User user = userService.updateMarketingConsent(userId, consent);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "marketingConsent", user.getMarketingConsent()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // User Profile
    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(Authentication authentication) {
        try {
            User user = userService.findByEmail(authentication.getName());
            
            Map<String, Object> profile = new HashMap<>();
            profile.put("id", user.getId());
            profile.put("email", user.getEmail());
            profile.put("firstName", user.getFirstName());
            profile.put("lastName", user.getLastName());
            profile.put("province", user.getProvince());
            profile.put("isAgeVerified", user.getIsAgeVerified());
            profile.put("marketingConsent", user.getMarketingConsent());
            profile.put("createdAt", user.getCreatedAt());
            
            return ResponseEntity.ok(Map.of("profile", profile));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Logout
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(Map.of("success", true, "message", "Logged out successfully"));
    }

    // ⭐ OAUTH ENDPOINTS

    // Get OAuth User Info (for post-authentication processing)
    @GetMapping("/oauth/user")
    public ResponseEntity<Map<String, Object>> getOAuthUser(Authentication authentication) {
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
            }

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            User user = userService.findById(userPrincipal.getId());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("user", Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName(),
                "username", user.getUsername(),
                "isAgeVerified", user.getIsAgeVerified(),
                "isGoogleLinked", user.getGoogleUserId() != null,
                "privacyConsentAccepted", user.getPrivacyConsentAccepted(),
                "termsAccepted", user.getTermsAccepted(),
                "marketingEmailsConsent", user.getMarketingEmailsConsent(),
                "accountStatus", user.getAccountStatus(),
                "registrationMethod", user.getRegistrationMethod()
            ));
            response.put("requiresCompliance", !userPrincipal.isFullyCompliant());
            response.put("canAccessAdultContent", userPrincipal.canAccessAdultContent());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get user info: " + e.getMessage()));
        }
    }

    // Link Google Account to Existing User
    @PostMapping("/oauth/link-google")
    public ResponseEntity<Map<String, Object>> linkGoogleAccount(
            @RequestParam Long userId,
            @RequestParam String googleUserId,
            @RequestParam String googleEmail) {
        
        try {
            UserAccountService.LinkAccountResult result = 
                userAccountService.linkGoogleAccount(userId, googleUserId, googleEmail);
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.getMessage()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to link Google account: " + e.getMessage()));
        }
    }

    // Unlink Google Account
    @PostMapping("/oauth/unlink-google")
    public ResponseEntity<Map<String, Object>> unlinkGoogleAccount(@RequestParam Long userId) {
        try {
            UserAccountService.UnlinkAccountResult result = 
                userAccountService.unlinkGoogleAccount(userId);
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.getMessage()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to unlink Google account: " + e.getMessage()));
        }
    }

    // ⭐ GUEST CHECKOUT ENDPOINTS

    // Guest Checkout
    @PostMapping("/guest/checkout")
    public ResponseEntity<Map<String, Object>> guestCheckout(@Valid @RequestBody GuestCheckoutRequest request) {
        try {
            GuestOrderService.GuestCheckoutResult result = guestOrderService.processGuestCheckout(
                convertToServiceRequest(request)
            );
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.getMessage(),
                    "orderId", result.getOrder().getId(),
                    "orderNumber", result.getOrder().getOrderNumber()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Guest checkout failed: " + e.getMessage()));
        }
    }

    // Track Guest Order
    @GetMapping("/guest/track-order")
    public ResponseEntity<Map<String, Object>> trackGuestOrder(
            @RequestParam String orderNumber,
            @RequestParam String email) {
        
        try {
            GuestOrderService.GuestOrderTrackingResult result = 
                guestOrderService.trackGuestOrder(orderNumber, email);
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "order", result.getOrder(),
                    "trackingInfo", result.getTrackingInfo()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to track order: " + e.getMessage()));
        }
    }

    // Convert Guest to User Account
    @PostMapping("/guest/create-account")
    public ResponseEntity<Map<String, Object>> convertGuestToUser(@Valid @RequestBody GuestToUserRequest request) {
        try {
            GuestOrderService.GuestToUserConversionRequest serviceRequest = new GuestOrderService.GuestToUserConversionRequest();
            serviceRequest.setEmail(request.getEmail());
            serviceRequest.setFirstName(request.getFirstName());
            serviceRequest.setLastName(request.getLastName());
            serviceRequest.setPassword(request.getPassword());
            serviceRequest.setAcceptedTerms(request.getAcceptedTerms());
            serviceRequest.setAcceptedPrivacy(request.getAcceptedPrivacy());
            serviceRequest.setGuestCartId(request.getGuestCartId());

            GuestOrderService.GuestConversionResult result = 
                guestOrderService.convertGuestToUser(serviceRequest);
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.getMessage(),
                    "userId", result.getUser().getId(),
                    "convertedOrderCount", result.getConvertedOrderCount()
                ));
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", result.getMessage()));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to create account: " + e.getMessage()));
        }
    }

    // Check Guest Upgrade Eligibility
    @GetMapping("/guest/upgrade-eligibility")
    public ResponseEntity<Map<String, Object>> checkGuestUpgradeEligibility(
            @RequestParam String email,
            @RequestParam(required = false) String sessionId) {
        
        try {
            GuestOrderService.GuestUpgradeEligibility eligibility = 
                guestOrderService.checkGuestUpgradeEligibility(email, sessionId);
            
            if (eligibility.isEligible()) {
                return ResponseEntity.ok(Map.of(
                    "eligible", true,
                    "existingOrderCount", eligibility.getExistingGuestOrderCount(),
                    "hasActiveCart", eligibility.hasActiveCart(),
                    "cartItemCount", eligibility.getCartItemCount(),
                    "benefits", eligibility.getBenefits()
                ));
            } else {
                return ResponseEntity.ok(Map.of(
                    "eligible", false,
                    "error", eligibility.getErrorMessage()
                ));
            }
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to check eligibility: " + e.getMessage()));
        }
    }

    // User Account Summary (includes OAuth and guest conversion info)
    @GetMapping("/account/summary")
    public ResponseEntity<Map<String, Object>> getAccountSummary(Authentication authentication) {
        try {
            if (authentication == null || !authentication.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not authenticated"));
            }

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            UserAccountService.UserAccountSummary summary = 
                userAccountService.getUserAccountSummary(userPrincipal.getId());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "summary", Map.of(
                    "user", summary.getUser(),
                    "totalOrders", summary.getTotalOrders(),
                    "isGoogleLinked", summary.isGoogleLinked(),
                    "hasPassword", summary.hasPassword(),
                    "needsPrivacyConsent", summary.needsPrivacyConsent(),
                    "needsTermsAcceptance", summary.needsTermsAcceptance(),
                    "needsAgeVerification", summary.needsAgeVerification(),
                    "lastOrderDate", summary.getLastOrderDate()
                )
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to get account summary: " + e.getMessage()));
        }
    }

    // Helper method to convert DTO to service request
    private GuestOrderService.GuestCheckoutRequest convertToServiceRequest(GuestCheckoutRequest request) {
        GuestOrderService.GuestCheckoutRequest serviceRequest = new GuestOrderService.GuestCheckoutRequest();
        serviceRequest.setEmail(request.getEmail());
        serviceRequest.setSessionId(request.getSessionId());
        serviceRequest.setShippingAddress(request.getShippingAddress());
        serviceRequest.setBillingAddress(request.getBillingAddress());
        serviceRequest.setOrderNotes(request.getOrderNotes());
        serviceRequest.setAgeVerified(request.getAgeVerified());
        return serviceRequest;
    }

    // Request DTOs
    @Data
    public static class RegisterRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
        
        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters long")
        private String password;
        
        @NotBlank(message = "First name is required")
        private String firstName;
        
        @NotBlank(message = "Last name is required")
        private String lastName;
        
        @NotBlank(message = "Province is required")
        private String province;
        
        private Boolean marketingConsent = false;
        
        private Integer age;
    }
    
    @Data
    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
        
        @NotBlank(message = "Password is required")
        private String password;
    }
    
    @Data
    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
    }
    
    @Data
    public static class ResetPasswordRequest {
        @NotBlank(message = "Reset token is required")
        private String token;
        
        @NotBlank(message = "New password is required")
        @Size(min = 8, message = "Password must be at least 8 characters long")
        private String newPassword;
    }
    
    @Data
    public static class GuestCheckoutRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
        
        private String sessionId;
        
        @Valid
        private com.silkywhisper.models.Address shippingAddress;
        
        private com.silkywhisper.models.Address billingAddress;
        
        private String orderNotes;
        
        private Boolean ageVerified;
    }
    
    @Data
    public static class GuestToUserRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
        
        @NotBlank(message = "First name is required")
        private String firstName;
        
        @NotBlank(message = "Last name is required")
        private String lastName;
        
        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters long")
        private String password;
        
        private Boolean acceptedTerms = false;
        
        private Boolean acceptedPrivacy = false;
        
        private String guestCartId;
    }
}