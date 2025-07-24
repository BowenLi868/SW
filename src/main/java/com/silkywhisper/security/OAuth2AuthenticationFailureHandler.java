package com.silkywhisper.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * OAuth2 Authentication Failure Handler for Silky Whisper Shop
 * Handles OAuth authentication failures with user-friendly error messages
 * Provides appropriate redirect paths for different failure scenarios
 */
@Component
public class OAuth2AuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                      AuthenticationException exception) throws IOException, ServletException {
        
        // Clear any authentication-related session data
        clearAuthenticationAttributes(request);
        
        // Determine the error type and redirect URL
        String redirectUrl = determineFailureRedirectUrl(request, exception);
        
        // Log the authentication failure for monitoring
        logAuthenticationFailure(request, exception);
        
        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }

    private String determineFailureRedirectUrl(HttpServletRequest request, AuthenticationException exception) {
        String errorCode = "unknown_error";
        String userMessage = "Authentication failed. Please try again.";
        
        if (exception instanceof OAuth2AuthenticationException) {
            OAuth2AuthenticationException oauth2Exception = (OAuth2AuthenticationException) exception;
            String errorDescription = oauth2Exception.getMessage();
            
            // Map OAuth2 errors to user-friendly messages
            if (errorDescription != null) {
                if (errorDescription.contains("access_denied")) {
                    errorCode = "access_denied";
                    userMessage = "You cancelled the Google sign-in process. Please try again if you want to sign in with Google.";
                } else if (errorDescription.contains("invalid_request")) {
                    errorCode = "invalid_request";
                    userMessage = "There was a problem with the sign-in request. Please try again.";
                } else if (errorDescription.contains("unauthorized_client")) {
                    errorCode = "unauthorized_client";
                    userMessage = "This application is not authorized to use Google sign-in. Please contact support.";
                } else if (errorDescription.contains("server_error")) {
                    errorCode = "server_error";
                    userMessage = "Google's servers are experiencing issues. Please try again later.";
                } else if (errorDescription.contains("temporarily_unavailable")) {
                    errorCode = "temporarily_unavailable";
                    userMessage = "Google sign-in is temporarily unavailable. Please try again later.";
                } else if (errorDescription.contains("Email not available")) {
                    errorCode = "email_required";
                    userMessage = "We need access to your email address to create your account. Please allow email access when signing in with Google.";
                } else if (errorDescription.contains("unsupported_response_type")) {
                    errorCode = "unsupported_response_type";
                    userMessage = "There was a technical issue with Google sign-in. Please try again or contact support.";
                }
            }
        } else {
            // Handle other authentication exceptions
            String exceptionMessage = exception.getMessage();
            if (exceptionMessage != null) {
                if (exceptionMessage.contains("User account is locked")) {
                    errorCode = "account_locked";
                    userMessage = "Your account has been locked. Please contact customer support for assistance.";
                } else if (exceptionMessage.contains("User account is disabled")) {
                    errorCode = "account_disabled";
                    userMessage = "Your account has been disabled. Please contact customer support for assistance.";
                }
            }
        }
        
        // Check if there was a specific redirect URL before authentication
        String originalUrl = getOriginalRequestUrl(request);
        
        // Build the error redirect URL
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/auth/login")
                .queryParam("error", errorCode)
                .queryParam("message", URLEncoder.encode(userMessage, StandardCharsets.UTF_8));
        
        // Add the original URL so user can retry after viewing the error
        if (originalUrl != null && !originalUrl.isEmpty()) {
            builder.queryParam("returnUrl", URLEncoder.encode(originalUrl, StandardCharsets.UTF_8));
        }
        
        // Add suggestion to try different authentication method
        if (!"email_required".equals(errorCode) && !"access_denied".equals(errorCode)) {
            builder.queryParam("suggestAlternative", "true");
        }
        
        return builder.build().toUriString();
    }

    private String getOriginalRequestUrl(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            String savedUrl = (String) session.getAttribute("SPRING_SECURITY_SAVED_REQUEST_URL");
            if (savedUrl != null) {
                return savedUrl;
            }
        }
        
        // Check referer header as fallback
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.contains("/auth/") && !referer.contains("/login")) {
            return referer;
        }
        
        return null;
    }

    private void logAuthenticationFailure(HttpServletRequest request, AuthenticationException exception) {
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = getClientIpAddress(request);
        String errorDetails = exception.getMessage();
        
        // Log authentication failure for security monitoring
        logger.warn("OAuth2 authentication failure - IP: {}, User-Agent: {}, Error: {}", 
                   ipAddress, userAgent, errorDetails);
        
        // For production, you might want to send this to a security monitoring service
        // or store in a security audit log
    }

    private String getClientIpAddress(HttpServletRequest request) {
        // Check for X-Forwarded-For header (common with load balancers/proxies)
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        // Check for X-Real-IP header
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        // Fallback to remote address
        return request.getRemoteAddr();
    }

    private void clearAuthenticationAttributes(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            // Clear OAuth2-specific session attributes
            session.removeAttribute("OAUTH2_AUTHORIZATION_REQUEST");
            session.removeAttribute("GOOGLE_AUTH_IN_PROGRESS");
            session.removeAttribute("OAUTH2_USER_INFO");
            
            // Clear any temporary authentication data
            session.removeAttribute("TEMP_AUTH_DATA");
        }
    }

    /**
     * Create a user-friendly error redirect for specific error scenarios
     */
    private String createSpecificErrorRedirect(String errorType, String originalUrl) {
        String redirectPath;
        
        switch (errorType) {
            case "account_needs_verification":
                redirectPath = "/auth/verification-required";
                break;
            case "adult_content_age_verification":
                redirectPath = "/auth/age-verification";
                break;
            case "privacy_consent_required":
                redirectPath = "/auth/privacy-consent";
                break;
            default:
                redirectPath = "/auth/login";
        }
        
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(redirectPath);
        
        if (originalUrl != null) {
            builder.queryParam("returnUrl", URLEncoder.encode(originalUrl, StandardCharsets.UTF_8));
        }
        
        return builder.build().toUriString();
    }
}