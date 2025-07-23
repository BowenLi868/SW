package com.silkywhisper.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.Map;

/**
 * Email service for Silky Whisper Shop with template support
 * Handles contact form responses, notifications, and marketing emails
 */
@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Value("${app.email.from:noreply@silkywhisper.com}")
    private String fromEmail;

    @Value("${app.email.admin:admin@silkywhisper.com}")
    private String adminEmail;

    @Value("${app.email.support:support@silkywhisper.com}")
    private String supportEmail;

    @Value("${app.name:Silky Whisper Shop}")
    private String appName;

    // ⭐ Basic email sending
    public void sendSimpleEmail(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }

    // ⭐ Template-based email sending
    public void sendTemplateEmail(String to, String subject, String templateName, Map<String, Object> variables) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(fromEmail, appName);
            helper.setTo(to);
            helper.setSubject(subject);
            
            // Process template
            Context context = new Context();
            if (variables != null) {
                context.setVariables(variables);
            }
            
            String htmlContent = templateEngine.process(templateName, context);
            helper.setText(htmlContent, true);
            
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send template email: " + e.getMessage(), e);
        }
    }

    // ⭐ Admin notifications
    public void sendAdminNotification(String subject, String templateName, Map<String, Object> variables) {
        sendTemplateEmail(adminEmail, "[ADMIN] " + subject, templateName, variables);
    }

    // Contact form auto-responses
    public void sendContactAutoResponse(String to, String customerName, String messageType, String referenceNumber) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "messageType", messageType,
            "referenceNumber", referenceNumber,
            "supportEmail", supportEmail,
            "appName", appName
        );
        
        sendTemplateEmail(to, "Thank you for contacting " + appName, 
                         "contact-auto-response-en", variables);
    }

    public void sendContactAutoResponseFrench(String to, String customerName, String messageType, String referenceNumber) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "messageType", messageType,
            "referenceNumber", referenceNumber,
            "supportEmail", supportEmail,
            "appName", appName
        );
        
        sendTemplateEmail(to, "Merci de nous avoir contactés - " + appName, 
                         "contact-auto-response-fr", variables);
    }

    // Customer support responses
    public void sendSupportResponse(String to, String customerName, String originalMessage, 
                                  String response, String agentName, String referenceNumber) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "originalMessage", originalMessage,
            "response", response,
            "agentName", agentName,
            "referenceNumber", referenceNumber,
            "supportEmail", supportEmail
        );
        
        sendTemplateEmail(to, "Re: Your inquiry - " + appName, 
                         "support-response-en", variables);
    }

    // Satisfaction surveys
    public void sendSatisfactionSurvey(String to, String customerName, Long messageId) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "messageId", messageId,
            "surveyUrl", generateSurveyUrl(messageId),
            "appName", appName
        );
        
        sendTemplateEmail(to, "How was our service? - " + appName, 
                         "satisfaction-survey-en", variables);
    }

    // Order-related emails
    public void sendOrderConfirmation(String to, String customerName, String orderNumber, 
                                    String orderTotal, Map<String, Object> orderDetails) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "orderNumber", orderNumber,
            "orderTotal", orderTotal,
            "orderDetails", orderDetails,
            "appName", appName
        );
        
        sendTemplateEmail(to, "Order Confirmation #" + orderNumber + " - " + appName, 
                         "order-confirmation", variables);
    }

    public void sendShippingNotification(String to, String customerName, String orderNumber, 
                                       String trackingNumber, String carrier) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "orderNumber", orderNumber,
            "trackingNumber", trackingNumber,
            "carrier", carrier,
            "trackingUrl", generateTrackingUrl(carrier, trackingNumber),
            "appName", appName
        );
        
        sendTemplateEmail(to, "Your order #" + orderNumber + " has shipped - " + appName, 
                         "shipping-notification", variables);
    }

    // Age verification emails
    public void sendAgeVerificationReminder(String to, String customerName) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "verificationUrl", generateVerificationUrl(),
            "appName", appName
        );
        
        sendTemplateEmail(to, "Age Verification Required - " + appName, 
                         "age-verification-reminder", variables);
    }

    // Marketing emails (with consent)
    public void sendWelcomeEmail(String to, String customerName, String welcomeCoupon) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "welcomeCoupon", welcomeCoupon,
            "appName", appName,
            "unsubscribeUrl", generateUnsubscribeUrl(to)
        );
        
        sendTemplateEmail(to, "Welcome to " + appName + "!", 
                         "welcome-email", variables);
    }

    public void sendPromotionalEmail(String to, String customerName, String subject, 
                                   String promoCode, String promoDescription) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "promoCode", promoCode,
            "promoDescription", promoDescription,
            "appName", appName,
            "unsubscribeUrl", generateUnsubscribeUrl(to)
        );
        
        sendTemplateEmail(to, subject, "promotional-email", variables);
    }

    // Cart abandonment emails
    public void sendAbandonedCartEmail(String to, String customerName, 
                                     Map<String, Object> cartDetails, String recoveryUrl) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "cartDetails", cartDetails,
            "recoveryUrl", recoveryUrl,
            "appName", appName,
            "unsubscribeUrl", generateUnsubscribeUrl(to)
        );
        
        sendTemplateEmail(to, "You left something behind - " + appName, 
                         "abandoned-cart", variables);
    }

    // Password reset
    public void sendPasswordResetEmail(String to, String customerName, String resetToken) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "resetUrl", generatePasswordResetUrl(resetToken),
            "appName", appName
        );
        
        sendTemplateEmail(to, "Password Reset Request - " + appName, 
                         "password-reset", variables);
    }

    // Review request emails
    public void sendReviewRequestEmail(String to, String customerName, String orderNumber, 
                                     Map<String, Object> products) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "orderNumber", orderNumber,
            "products", products,
            "reviewUrl", generateReviewUrl(orderNumber),
            "appName", appName,
            "unsubscribeUrl", generateUnsubscribeUrl(to)
        );
        
        sendTemplateEmail(to, "How did we do? - " + appName, 
                         "review-request", variables);
    }

    // Back in stock notifications
    public void sendBackInStockNotification(String to, String customerName, 
                                          String productName, String productUrl) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "productName", productName,
            "productUrl", productUrl,
            "appName", appName,
            "unsubscribeUrl", generateUnsubscribeUrl(to)
        );
        
        sendTemplateEmail(to, productName + " is back in stock! - " + appName, 
                         "back-in-stock", variables);
    }

    // Privacy and compliance emails
    public void sendDataRetentionNotice(String to, String customerName, int daysRemaining) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "daysRemaining", daysRemaining,
            "privacyUrl", generatePrivacyUrl(),
            "appName", appName
        );
        
        sendTemplateEmail(to, "Data Retention Notice - " + appName, 
                         "data-retention-notice", variables);
    }

    public void sendMarketingConsentConfirmation(String to, String customerName) {
        Map<String, Object> variables = Map.of(
            "customerName", customerName,
            "preferencesUrl", generatePreferencesUrl(),
            "appName", appName
        );
        
        sendTemplateEmail(to, "Marketing Preferences Updated - " + appName, 
                         "consent-confirmation", variables);
    }

    // Utility methods for URL generation
    private String generateSurveyUrl(Long messageId) {
        return "https://silkywhisper.com/support/survey/" + messageId;
    }

    private String generateTrackingUrl(String carrier, String trackingNumber) {
        return switch (carrier.toLowerCase()) {
            case "canada post" -> "https://www.canadapost.ca/track-reperage/en#/search?searchFor=" + trackingNumber;
            case "ups" -> "https://www.ups.com/track?tracknum=" + trackingNumber;
            case "fedex" -> "https://www.fedex.com/apps/fedextrack/?tracknumbers=" + trackingNumber;
            default -> "https://silkywhisper.com/track/" + trackingNumber;
        };
    }

    private String generateVerificationUrl() {
        return "https://silkywhisper.com/verify-age";
    }

    private String generateUnsubscribeUrl(String email) {
        return "https://silkywhisper.com/unsubscribe?email=" + email;
    }

    private String generatePasswordResetUrl(String token) {
        return "https://silkywhisper.com/reset-password?token=" + token;
    }

    private String generateReviewUrl(String orderNumber) {
        return "https://silkywhisper.com/review-order/" + orderNumber;
    }

    private String generatePrivacyUrl() {
        return "https://silkywhisper.com/privacy-policy";
    }

    private String generatePreferencesUrl() {
        return "https://silkywhisper.com/account/preferences";
    }

    // Email validation
    public boolean isValidEmail(String email) {
        return email != null && 
               email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    // Test email connectivity
    public boolean testEmailConnection() {
        try {
            sendSimpleEmail(adminEmail, "Email Test", "This is a test email from " + appName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}