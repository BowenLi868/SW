package com.silkywhisper.security;

import com.silkywhisper.models.User;
import com.silkywhisper.repositories.UserRepository;
import com.silkywhisper.services.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Custom OAuth2 User Service for Silky Whisper Shop
 * Handles Google OAuth authentication and user account creation/linking
 * Ensures PIPEDA compliance for Canadian users
 */
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private EmailService emailService;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        // Get user info from Google
        OAuth2User oauth2User = super.loadUser(userRequest);
        
        try {
            // Extract user information from Google profile
            String email = oauth2User.getAttribute("email");
            String firstName = oauth2User.getAttribute("given_name");
            String lastName = oauth2User.getAttribute("family_name");
            String googleUserId = oauth2User.getAttribute("sub");
            String profilePictureUrl = oauth2User.getAttribute("picture");
            Boolean emailVerified = oauth2User.getAttribute("email_verified");
            
            if (email == null || email.trim().isEmpty()) {
                throw new OAuth2AuthenticationException("Email not available from Google account");
            }

            // Find or create user
            User user = findOrCreateUser(email, firstName, lastName, googleUserId, profilePictureUrl, emailVerified);
            
            // Create custom OAuth2User with our user data
            return new CustomOAuth2User(oauth2User, user);
            
        } catch (Exception e) {
            throw new OAuth2AuthenticationException("Error processing Google OAuth user: " + e.getMessage());
        }
    }

    @Transactional
    private User findOrCreateUser(String email, String firstName, String lastName, 
                                 String googleUserId, String profilePictureUrl, Boolean emailVerified) {
        
        // Check if user already exists by email
        Optional<User> existingUser = userRepository.findByEmail(email);
        
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            
            // Link Google account if not already linked
            if (user.getGoogleUserId() == null || !user.getGoogleUserId().equals(googleUserId)) {
                user.setGoogleUserId(googleUserId);
                user.setGoogleLinkedAt(LocalDateTime.now());
                
                // Update profile picture if user doesn't have one
                if ((user.getProfilePictureUrl() == null || user.getProfilePictureUrl().trim().isEmpty()) 
                    && profilePictureUrl != null) {
                    user.setProfilePictureUrl(profilePictureUrl);
                }
                
                // Update email verification status from Google
                if (Boolean.TRUE.equals(emailVerified) && !user.getIsEmailVerified()) {
                    user.setIsEmailVerified(true);
                    user.setEmailVerifiedAt(LocalDateTime.now());
                    user.setEmailVerificationMethod("GOOGLE_OAUTH");
                }
                
                // Update last login
                user.setLastLoginAt(LocalDateTime.now());
                user.setLastActivityAt(LocalDateTime.now());
                
                userRepository.save(user);
                
                // Send account linking notification
                sendAccountLinkingNotification(user);
            } else {
                // Update last login for existing linked account
                user.setLastLoginAt(LocalDateTime.now());
                user.setLastActivityAt(LocalDateTime.now());
                userRepository.save(user);
            }
            
            return user;
        } else {
            // Create new user from Google profile
            return createNewUserFromGoogle(email, firstName, lastName, googleUserId, profilePictureUrl, emailVerified);
        }
    }

    @Transactional
    private User createNewUserFromGoogle(String email, String firstName, String lastName, 
                                        String googleUserId, String profilePictureUrl, Boolean emailVerified) {
        
        User user = User.builder()
            .email(email)
            .firstName(firstName != null ? firstName : "")
            .lastName(lastName != null ? lastName : "")
            .googleUserId(googleUserId)
            .googleLinkedAt(LocalDateTime.now())
            .profilePictureUrl(profilePictureUrl)
            .isEmailVerified(Boolean.TRUE.equals(emailVerified))
            .emailVerifiedAt(Boolean.TRUE.equals(emailVerified) ? LocalDateTime.now() : null)
            .emailVerificationMethod(Boolean.TRUE.equals(emailVerified) ? "GOOGLE_OAUTH" : null)
            .registrationMethod("GOOGLE_OAUTH")
            .accountStatus(User.AccountStatus.ACTIVE)
            .privacyConsentAccepted(false) // Will be prompted on first login
            .termsAccepted(false) // Will be prompted on first login
            .marketingEmailsConsent(false) // Will be prompted on first login
            .lastLoginAt(LocalDateTime.now())
            .lastActivityAt(LocalDateTime.now())
            .build();

        // Generate username from email if not provided
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            user.setUsername(generateUsernameFromEmail(email));
        }

        User savedUser = userRepository.save(user);
        
        // Send welcome email for new Google users
        sendWelcomeEmailForGoogleUser(savedUser);
        
        return savedUser;
    }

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

    private void sendAccountLinkingNotification(User user) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("linkingDate", LocalDateTime.now());
            templateData.put("companyName", "Silky Whisper Shop");
            
            emailService.sendTemplate(
                user.getEmail(),
                "google-account-linked",
                "Your Google Account Has Been Linked - Silky Whisper Shop",
                templateData
            );
        } catch (Exception e) {
            // Log error but don't fail the authentication process
            System.err.println("Failed to send account linking notification to " + user.getEmail() + ": " + e.getMessage());
        }
    }

    private void sendWelcomeEmailForGoogleUser(User user) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("firstName", user.getFirstName());
            templateData.put("lastName", user.getLastName());
            templateData.put("email", user.getEmail());
            templateData.put("registrationDate", user.getCreatedAt());
            templateData.put("companyName", "Silky Whisper Shop");
            templateData.put("loginMethod", "Google");
            templateData.put("needsPrivacyConsent", !user.getPrivacyConsentAccepted());
            templateData.put("needsTermsAcceptance", !user.getTermsAccepted());
            
            emailService.sendTemplate(
                user.getEmail(),
                "welcome-google-user",
                "Welcome to Silky Whisper Shop - Account Created with Google",
                templateData
            );
        } catch (Exception e) {
            // Log error but don't fail the authentication process
            System.err.println("Failed to send welcome email to " + user.getEmail() + ": " + e.getMessage());
        }
    }

    /**
     * Custom OAuth2User implementation that includes our User entity
     */
    public static class CustomOAuth2User implements OAuth2User {
        private OAuth2User oauth2User;
        private User user;

        public CustomOAuth2User(OAuth2User oauth2User, User user) {
            this.oauth2User = oauth2User;
            this.user = user;
        }

        @Override
        public Map<String, Object> getAttributes() {
            Map<String, Object> attributes = new HashMap<>(oauth2User.getAttributes());
            // Add our custom user data to attributes
            attributes.put("userId", user.getId());
            attributes.put("userEntity", user);
            return attributes;
        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            // Convert user roles to Spring Security authorities
            List<GrantedAuthority> authorities = new ArrayList<>();
            
            if (user.getRole() != null) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
            } else {
                authorities.add(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
            }
            
            return authorities;
        }

        @Override
        public String getName() {
            return user.getEmail(); // Use email as the principal name
        }

        // Getter for our custom user entity
        public User getUser() {
            return user;
        }

        // Delegate to original OAuth2User for other methods
        public OAuth2User getOAuth2User() {
            return oauth2User;
        }
    }
}