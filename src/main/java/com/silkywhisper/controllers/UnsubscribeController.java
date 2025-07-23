package com.silkywhisper.controllers;

import com.silkywhisper.models.EmailSubscription;
import com.silkywhisper.services.EmailMarketingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Map;

/**
 * Unsubscribe Management Controller for Silky Whisper Shop
 * Handles customer unsubscribe requests and preference management
 * Direct implementation of user request for unsubscribe functionality
 */
@Controller
@RequestMapping("/unsubscribe")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.com"})
public class UnsubscribeController {

    @Autowired
    private EmailMarketingService emailMarketingService;

    // ⭐ CORE FEATURE: Unsubscribe page (as requested by user)
    @GetMapping
    public String showUnsubscribePage(@RequestParam String email,
                                     @RequestParam(required = false) String token,
                                     Model model) {
        try {
            EmailSubscription subscription = emailMarketingService.getSubscriptionByEmail(email);
            
            if (subscription != null) {
                model.addAttribute("email", email);
                model.addAttribute("token", token);
                model.addAttribute("customerName", subscription.getFullName());
                model.addAttribute("isSubscribed", subscription.getIsSubscribed());
                model.addAttribute("subscription", subscription);
                return "unsubscribe/unsubscribe-form";
            } else {
                model.addAttribute("error", "Email address not found in our system");
                return "unsubscribe/error";
            }
        } catch (Exception e) {
            model.addAttribute("error", "An error occurred: " + e.getMessage());
            return "unsubscribe/error";
        }
    }

    // ⭐ Process unsubscribe request
    @PostMapping("/process")
    public String processUnsubscribe(@RequestParam String email,
                                    @RequestParam(required = false) String token,
                                    @RequestParam EmailSubscription.UnsubscribeReason reason,
                                    @RequestParam(required = false) String feedback,
                                    Model model) {
        try {
            emailMarketingService.processUnsubscribe(email, token, reason, feedback);
            
            model.addAttribute("email", email);
            model.addAttribute("message", "You have been successfully unsubscribed from our mailing list.");
            return "unsubscribe/success";
            
        } catch (Exception e) {
            model.addAttribute("error", "Failed to unsubscribe: " + e.getMessage());
            model.addAttribute("email", email);
            return "unsubscribe/error";
        }
    }

    // API endpoint for unsubscribe
    @PostMapping("/api")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiUnsubscribe(@Valid @RequestBody UnsubscribeRequest request) {
        try {
            emailMarketingService.processUnsubscribe(
                request.getEmail(),
                request.getToken(),
                request.getReason(),
                request.getFeedback()
            );
            
            Map<String, Object> response = Map.of(
                "success", true,
                "message", "Successfully unsubscribed from mailing list"
            );
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> response = Map.of(
                "success", false,
                "message", e.getMessage()
            );
            
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Email preferences management
    @GetMapping("/preferences")
    public String showPreferencesPage(@RequestParam String email,
                                     @RequestParam(required = false) String token,
                                     Model model) {
        try {
            EmailSubscription subscription = emailMarketingService.getSubscriptionByEmail(email);
            
            if (subscription != null) {
                model.addAttribute("subscription", subscription);
                model.addAttribute("email", email);
                model.addAttribute("token", token);
                return "unsubscribe/preferences";
            } else {
                model.addAttribute("error", "Email address not found");
                return "unsubscribe/error";
            }
        } catch (Exception e) {
            model.addAttribute("error", "An error occurred: " + e.getMessage());
            return "unsubscribe/error";
        }
    }

    // Update email preferences
    @PostMapping("/preferences/update")
    public String updatePreferences(@RequestParam String email,
                                   @RequestParam(required = false) String token,
                                   @RequestParam(required = false) Boolean promotionalEmails,
                                   @RequestParam(required = false) Boolean newsletterEmails,
                                   @RequestParam(required = false) Boolean productUpdates,
                                   @RequestParam(required = false) Boolean saleNotifications,
                                   @RequestParam(required = false) Boolean backInStockAlerts,
                                   @RequestParam(required = false) Boolean birthdayEmails,
                                   @RequestParam(required = false) Boolean reviewRequests,
                                   @RequestParam(required = false) EmailSubscription.EmailFrequency frequency,
                                   Model model) {
        try {
            emailMarketingService.updateEmailPreferences(
                email, token, promotionalEmails, newsletterEmails, productUpdates,
                saleNotifications, backInStockAlerts, birthdayEmails, reviewRequests, frequency
            );
            
            model.addAttribute("message", "Your email preferences have been updated successfully.");
            model.addAttribute("email", email);
            return "unsubscribe/preferences-updated";
            
        } catch (Exception e) {
            model.addAttribute("error", "Failed to update preferences: " + e.getMessage());
            return "unsubscribe/error";
        }
    }

    // API endpoint for updating preferences
    @PostMapping("/preferences/api")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiUpdatePreferences(@Valid @RequestBody UpdatePreferencesRequest request) {
        try {
            emailMarketingService.updateEmailPreferences(
                request.getEmail(),
                request.getToken(),
                request.getPromotionalEmails(),
                request.getNewsletterEmails(),
                request.getProductUpdates(),
                request.getSaleNotifications(),
                request.getBackInStockAlerts(),
                request.getBirthdayEmails(),
                request.getReviewRequests(),
                request.getFrequency()
            );
            
            Map<String, Object> response = Map.of(
                "success", true,
                "message", "Email preferences updated successfully"
            );
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> response = Map.of(
                "success", false,
                "message", e.getMessage()
            );
            
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Resubscribe functionality
    @GetMapping("/resubscribe")
    public String showResubscribePage(@RequestParam String email, Model model) {
        model.addAttribute("email", email);
        return "unsubscribe/resubscribe";
    }

    @PostMapping("/resubscribe/process")
    public String processResubscribe(@RequestParam String email,
                                    @RequestParam EmailSubscription.ConsentMethod consentMethod,
                                    @RequestParam(required = false) String consentDetails,
                                    Model model) {
        try {
            emailMarketingService.resubscribeEmail(email, consentMethod, consentDetails);
            
            model.addAttribute("message", "Welcome back! You have been resubscribed to our mailing list.");
            model.addAttribute("email", email);
            return "unsubscribe/resubscribe-success";
            
        } catch (Exception e) {
            model.addAttribute("error", "Failed to resubscribe: " + e.getMessage());
            return "unsubscribe/error";
        }
    }

    // Email tracking endpoints (for click/open tracking)
    @GetMapping("/track/open")
    @ResponseBody
    public ResponseEntity<byte[]> trackEmailOpen(@RequestParam String campaignId,
                                                @RequestParam String email) {
        try {
            emailMarketingService.trackEmailOpen(campaignId, email);
            
            // Return 1x1 transparent pixel
            byte[] pixel = new byte[] {
                (byte) 0x47, (byte) 0x49, (byte) 0x46, (byte) 0x38, (byte) 0x39, (byte) 0x61,
                (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x80, (byte) 0x00,
                (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0xFF, (byte) 0xFF,
                (byte) 0xFF, (byte) 0x21, (byte) 0xF9, (byte) 0x04, (byte) 0x01, (byte) 0x00,
                (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x2C, (byte) 0x00, (byte) 0x00,
                (byte) 0x00, (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x01, (byte) 0x00,
                (byte) 0x00, (byte) 0x02, (byte) 0x02, (byte) 0x44, (byte) 0x01, (byte) 0x00,
                (byte) 0x3B
            };
            
            return ResponseEntity.ok()
                .header("Content-Type", "image/gif")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Expires", "0")
                .body(pixel);
                
        } catch (Exception e) {
            // Still return pixel even if tracking fails
            byte[] pixel = new byte[0];
            return ResponseEntity.ok().body(pixel);
        }
    }

    @GetMapping("/track/click")
    public String trackEmailClick(@RequestParam String campaignId,
                                 @RequestParam String email,
                                 @RequestParam String url) {
        try {
            emailMarketingService.trackEmailClick(campaignId, email);
        } catch (Exception e) {
            // Continue to redirect even if tracking fails
        }
        
        return "redirect:" + url;
    }

    // Subscription status check
    @GetMapping("/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> checkSubscriptionStatus(@RequestParam String email) {
        try {
            EmailSubscription subscription = emailMarketingService.getSubscriptionByEmail(email);
            
            Map<String, Object> response = Map.of(
                "found", subscription != null,
                "subscribed", subscription != null ? subscription.getIsSubscribed() : false,
                "status", subscription != null ? subscription.getSubscriptionStatus().getDisplayName() : "Not Found"
            );
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> response = Map.of(
                "found", false,
                "error", e.getMessage()
            );
            
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Request DTOs
    public static class UnsubscribeRequest {
        private String email;
        private String token;
        private EmailSubscription.UnsubscribeReason reason;
        private String feedback;

        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public EmailSubscription.UnsubscribeReason getReason() { return reason; }
        public void setReason(EmailSubscription.UnsubscribeReason reason) { this.reason = reason; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
    }

    public static class UpdatePreferencesRequest {
        private String email;
        private String token;
        private Boolean promotionalEmails;
        private Boolean newsletterEmails;
        private Boolean productUpdates;
        private Boolean saleNotifications;
        private Boolean backInStockAlerts;
        private Boolean birthdayEmails;
        private Boolean reviewRequests;
        private EmailSubscription.EmailFrequency frequency;

        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public Boolean getPromotionalEmails() { return promotionalEmails; }
        public void setPromotionalEmails(Boolean promotionalEmails) { this.promotionalEmails = promotionalEmails; }
        public Boolean getNewsletterEmails() { return newsletterEmails; }
        public void setNewsletterEmails(Boolean newsletterEmails) { this.newsletterEmails = newsletterEmails; }
        public Boolean getProductUpdates() { return productUpdates; }
        public void setProductUpdates(Boolean productUpdates) { this.productUpdates = productUpdates; }
        public Boolean getSaleNotifications() { return saleNotifications; }
        public void setSaleNotifications(Boolean saleNotifications) { this.saleNotifications = saleNotifications; }
        public Boolean getBackInStockAlerts() { return backInStockAlerts; }
        public void setBackInStockAlerts(Boolean backInStockAlerts) { this.backInStockAlerts = backInStockAlerts; }
        public Boolean getBirthdayEmails() { return birthdayEmails; }
        public void setBirthdayEmails(Boolean birthdayEmails) { this.birthdayEmails = birthdayEmails; }
        public Boolean getReviewRequests() { return reviewRequests; }
        public void setReviewRequests(Boolean reviewRequests) { this.reviewRequests = reviewRequests; }
        public EmailSubscription.EmailFrequency getFrequency() { return frequency; }
        public void setFrequency(EmailSubscription.EmailFrequency frequency) { this.frequency = frequency; }
    }
}