package com.silkywhisper.security;

import com.silkywhisper.models.User;
import com.silkywhisper.repositories.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * OAuth2 Authentication Success Handler for Silky Whisper Shop
 * Handles post-authentication redirects and session setup for Google OAuth users
 * Includes Canadian compliance checks and age verification requirements
 */
@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                      Authentication authentication) throws IOException, ServletException {
        
        try {
            // Get the OAuth2 user from authentication
            OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
            CustomOAuth2UserService.CustomOAuth2User customUser = (CustomOAuth2UserService.CustomOAuth2User) oauth2User;
            User user = customUser.getUser();
            
            // Update user's last login time
            user.setLastLoginAt(LocalDateTime.now());
            user.setLastActivityAt(LocalDateTime.now());
            userRepository.save(user);
            
            // Set user information in session
            HttpSession session = request.getSession();
            session.setAttribute("userId", user.getId());
            session.setAttribute("userEmail", user.getEmail());
            session.setAttribute("userName", user.getFirstName() + " " + user.getLastName());
            session.setAttribute("isGoogleUser", true);
            session.setAttribute("requiresComplianceCheck", requiresComplianceCheck(user));
            
            // Determine redirect URL based on user state and compliance requirements
            String redirectUrl = determineRedirectUrl(request, user);
            
            // Clear any authentication-related session attributes
            clearAuthenticationAttributes(request);
            
            getRedirectStrategy().sendRedirect(request, response, redirectUrl);
            
        } catch (Exception e) {
            // Log error and redirect to error page
            logger.error("Error in OAuth2 authentication success handling", e);
            getRedirectStrategy().sendRedirect(request, response, "/auth/error?message=oauth_processing_error");
        }
    }

    private boolean requiresComplianceCheck(User user) {
        // Check if user needs to complete Canadian compliance requirements
        return !user.getPrivacyConsentAccepted() || 
               !user.getTermsAccepted() || 
               !user.getMarketingEmailsConsent() != null; // Needs to explicitly set preference
    }

    private String determineRedirectUrl(HttpServletRequest request, User user) {
        // Check for saved redirect URL in session (from before authentication)
        HttpSession session = request.getSession();
        String savedRedirectUrl = (String) session.getAttribute("SPRING_SECURITY_SAVED_REQUEST_URL");
        
        if (savedRedirectUrl != null) {
            // Clear the saved URL
            session.removeAttribute("SPRING_SECURITY_SAVED_REQUEST_URL");
            
            // If user needs compliance check, save the intended destination and redirect to compliance
            if (requiresComplianceCheck(user)) {
                session.setAttribute("POST_COMPLIANCE_REDIRECT_URL", savedRedirectUrl);
                return "/auth/compliance-required";
            }
            
            return savedRedirectUrl;
        }
        
        // Check if user needs to complete compliance requirements
        if (requiresComplianceCheck(user)) {
            return "/auth/compliance-required";
        }
        
        // Check if user needs age verification for adult content
        if (user.getIsAgeVerified() == null || !user.getIsAgeVerified()) {
            return "/auth/age-verification-required";
        }
        
        // Check if this is a new user (first login)
        if (isNewUser(user)) {
            return "/welcome?newGoogleUser=true";
        }
        
        // Check for pending cart or order
        String cartRedirect = checkForPendingCart(request, user);
        if (cartRedirect != null) {
            return cartRedirect;
        }
        
        // Default redirect to account dashboard
        return "/account/dashboard";
    }

    private boolean isNewUser(User user) {
        // Consider user new if they registered via Google in the last 5 minutes
        return user.getRegistrationMethod() != null && 
               user.getRegistrationMethod().equals("GOOGLE_OAUTH") &&
               user.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(5));
    }

    private String checkForPendingCart(HttpServletRequest request, User user) {
        HttpSession session = request.getSession();
        
        // Check if there's a guest cart that needs to be merged
        Object guestCartId = session.getAttribute("guestCartId");
        if (guestCartId != null) {
            // Redirect to cart merge process
            return "/cart/merge?guestCartId=" + guestCartId;
        }
        
        // Check if user was in checkout process
        Object checkoutInProgress = session.getAttribute("checkoutInProgress");
        if (checkoutInProgress != null && Boolean.TRUE.equals(checkoutInProgress)) {
            return "/checkout/resume";
        }
        
        // Check if there are items in the user's cart
        // This would require a CartService call - for now return null
        return null;
    }

    @Override
    protected void clearAuthenticationAttributes(HttpServletRequest request) {
        super.clearAuthenticationAttributes(request);
        
        // Clear any custom authentication attributes
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute("OAUTH2_AUTHORIZATION_REQUEST");
            session.removeAttribute("GOOGLE_AUTH_IN_PROGRESS");
        }
    }

    /**
     * Build error redirect URL with appropriate error message
     */
    private String buildErrorRedirectUrl(String errorCode, String errorMessage) {
        return UriComponentsBuilder.fromPath("/auth/error")
                .queryParam("error", errorCode)
                .queryParam("message", errorMessage)
                .build()
                .toUriString();
    }

    /**
     * Build success redirect URL with user information
     */
    private String buildSuccessRedirectUrl(String basePath, User user) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(basePath);
        
        if (isNewUser(user)) {
            builder.queryParam("newUser", "true");
        }
        
        if (user.getGoogleLinkedAt() != null && 
            user.getGoogleLinkedAt().isAfter(LocalDateTime.now().minusMinutes(5))) {
            builder.queryParam("googleLinked", "true");
        }
        
        return builder.build().toUriString();
    }
}