package com.silkywhisper.services;

import com.silkywhisper.models.EmailTemplate;
import com.silkywhisper.repositories.EmailTemplateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Email Template Service for Silky Whisper Shop
 * Handles email template creation, editing, and management for admin interface
 * Direct implementation of user request for editable email templates
 */
@Service
@Transactional
public class EmailTemplateService {

    @Autowired
    private EmailTemplateRepository emailTemplateRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private TemplateEngine templateEngine;

    // ⭐ CORE FEATURE: Create email template (as requested by user)
    public EmailTemplate createTemplate(String name, String description, String defaultSubject,
                                       String htmlContent, String plainTextContent,
                                       EmailTemplate.TemplateType templateType,
                                       EmailTemplate.LayoutType layoutType, String language,
                                       Long createdByUserId, String createdByName) {
        
        EmailTemplate template = EmailTemplate.builder()
            .name(name)
            .description(description)
            .defaultSubject(defaultSubject)
            .htmlContent(htmlContent)
            .plainTextContent(plainTextContent)
            .templateType(templateType != null ? templateType : EmailTemplate.TemplateType.PROMOTIONAL)
            .layoutType(layoutType != null ? layoutType : EmailTemplate.LayoutType.SINGLE_COLUMN)
            .language(language != null ? language : "en")
            .isActive(true)
            .isSystemTemplate(false)
            .createdByUserId(createdByUserId)
            .createdByName(createdByName)
            .versionNumber(1)
            .build();
            
        return emailTemplateRepository.save(template);
    }

    // ⭐ CORE FEATURE: Update/edit email template (as requested by user)
    public EmailTemplate updateTemplate(Long templateId, String name, String description,
                                       String defaultSubject, String htmlContent, String plainTextContent,
                                       EmailTemplate.TemplateType templateType,
                                       EmailTemplate.LayoutType layoutType,
                                       Long modifiedByUserId, String modifiedByName) {
        
        EmailTemplate template = getTemplateById(templateId);
        
        template.setName(name);
        template.setDescription(description);
        template.setDefaultSubject(defaultSubject);
        template.setHtmlContent(htmlContent);
        template.setPlainTextContent(plainTextContent);
        template.setTemplateType(templateType);
        template.setLayoutType(layoutType);
        template.updateLastModified(modifiedByUserId, modifiedByName);
        template.createNewVersion();
        
        return emailTemplateRepository.save(template);
    }

    public Page<EmailTemplate> getAllTemplates(Pageable pageable) {
        return emailTemplateRepository.findAll(pageable);
    }

    public EmailTemplate getTemplateById(Long templateId) {
        return emailTemplateRepository.findById(templateId)
            .orElseThrow(() -> new RuntimeException("Template not found"));
    }

    public void deleteTemplate(Long templateId) {
        EmailTemplate template = getTemplateById(templateId);
        
        if (template.getIsSystemTemplate()) {
            throw new RuntimeException("Cannot delete system templates");
        }
        
        // Check if template is being used in any campaigns
        if (isTemplateInUse(templateId)) {
            // Archive instead of delete
            template.archive();
            emailTemplateRepository.save(template);
        } else {
            emailTemplateRepository.delete(template);
        }
    }

    // ⭐ Template preview functionality
    public Map<String, Object> previewTemplate(Long templateId, Map<String, Object> previewData) {
        EmailTemplate template = getTemplateById(templateId);
        
        try {
            Context context = new Context();
            if (previewData != null) {
                context.setVariables(previewData);
            }
            
            // Add default variables for preview
            context.setVariable("customerName", previewData.getOrDefault("customerName", "John Doe"));
            context.setVariable("companyName", "Silky Whisper");
            context.setVariable("unsubscribeUrl", "#unsubscribe");
            context.setVariable("websiteUrl", "https://silkywhisper.com");
            
            String processedContent = templateEngine.process("string:" + template.getHtmlContent(), context);
            String processedSubject = templateEngine.process("string:" + template.getDefaultSubject(), context);
            
            Map<String, Object> preview = new HashMap<>();
            preview.put("subject", processedSubject);
            preview.put("htmlContent", processedContent);
            preview.put("plainTextContent", template.getPlainTextContent());
            preview.put("template", template);
            
            return preview;
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to preview template: " + e.getMessage(), e);
        }
    }

    // ⭐ Send test email functionality
    public void sendTestEmail(Long templateId, String testEmail, String testSubject, Map<String, Object> testData) {
        EmailTemplate template = getTemplateById(templateId);
        
        Map<String, Object> variables = new HashMap<>();
        if (testData != null) {
            variables.putAll(testData);
        }
        
        // Add default test variables
        variables.put("customerName", testData != null ? testData.getOrDefault("customerName", "Test User") : "Test User");
        variables.put("companyName", "Silky Whisper");
        variables.put("unsubscribeUrl", "https://silkywhisper.com/unsubscribe?email=" + testEmail);
        variables.put("websiteUrl", "https://silkywhisper.com");
        variables.put("supportEmail", "support@silkywhisper.com");
        
        String subject = testSubject != null ? testSubject : "[TEST] " + template.getDefaultSubject();
        
        emailService.sendTemplateEmail(testEmail, subject, "string:" + template.getHtmlContent(), variables);
        
        // Update template test tracking
        template.setTestEmailSent(true);
        template.setLastTestSentAt(LocalDateTime.now());
        emailTemplateRepository.save(template);
    }

    // Template duplication
    public EmailTemplate duplicateTemplate(Long templateId, String newName, Long createdByUserId, String createdByName) {
        EmailTemplate original = getTemplateById(templateId);
        
        EmailTemplate duplicate = EmailTemplate.builder()
            .name(newName)
            .description("Copy of: " + original.getDescription())
            .defaultSubject(original.getDefaultSubject())
            .htmlContent(original.getHtmlContent())
            .plainTextContent(original.getPlainTextContent())
            .templateType(original.getTemplateType())
            .layoutType(original.getLayoutType())
            .language(original.getLanguage())
            .primaryColor(original.getPrimaryColor())
            .secondaryColor(original.getSecondaryColor())
            .fontFamily(original.getFontFamily())
            .customCss(original.getCustomCss())
            .availableVariables(original.getAvailableVariables())
            .requiredVariables(original.getRequiredVariables())
            .isActive(true)
            .isSystemTemplate(false)
            .createdByUserId(createdByUserId)
            .createdByName(createdByName)
            .versionNumber(1)
            .build();
            
        return emailTemplateRepository.save(duplicate);
    }

    // Search and filtering
    public Page<EmailTemplate> searchTemplates(String query, Pageable pageable) {
        return emailTemplateRepository.searchTemplates(query, pageable);
    }

    public Page<EmailTemplate> filterTemplates(EmailTemplate.TemplateType type,
                                              EmailTemplate.LayoutType layout,
                                              String language, Boolean isActive,
                                              Boolean isSystem, Pageable pageable) {
        
        // For now, return all templates - in production, implement proper filtering
        return emailTemplateRepository.findAll(pageable);
    }

    // Template types and layouts
    public List<Map<String, Object>> getTemplateTypes() {
        return Arrays.stream(EmailTemplate.TemplateType.values())
            .map(type -> Map.of(
                "value", type.name(),
                "label", type.getDisplayName()
            ))
            .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getLayoutTypes() {
        return Arrays.stream(EmailTemplate.LayoutType.values())
            .map(layout -> Map.of(
                "value", layout.name(),
                "label", layout.getDisplayName()
            ))
            .collect(Collectors.toList());
    }

    // Analytics
    public Map<String, Object> getTemplateAnalytics(Long templateId) {
        EmailTemplate template = getTemplateById(templateId);
        
        Map<String, Object> analytics = new HashMap<>();
        analytics.put("template", template);
        analytics.put("usageCount", template.getUsageCount());
        analytics.put("averageOpenRate", template.getAverageOpenRate());
        analytics.put("averageClickRate", template.getAverageClickRate());
        analytics.put("lastUsed", template.getLastUsedAt());
        analytics.put("performanceDisplay", template.getPerformanceDisplay());
        
        return analytics;
    }

    public Map<String, Object> getTemplateAnalyticsSummary() {
        Map<String, Object> summary = new HashMap<>();
        
        summary.put("totalTemplates", emailTemplateRepository.count());
        summary.put("activeTemplates", emailTemplateRepository.countActiveTemplates());
        summary.put("archivedTemplates", emailTemplateRepository.countArchivedTemplates());
        summary.put("systemTemplates", emailTemplateRepository.findByIsSystemTemplateTrue().size());
        summary.put("typeStats", emailTemplateRepository.getTemplateTypeStats());
        summary.put("languageStats", emailTemplateRepository.getLanguageStats());
        
        return summary;
    }

    // Template versioning
    public EmailTemplate createTemplateVersion(Long templateId, String versionNotes,
                                              Long createdByUserId, String createdByName) {
        EmailTemplate original = getTemplateById(templateId);
        
        EmailTemplate version = EmailTemplate.builder()
            .name(original.getName() + " v" + (original.getVersionNumber() + 1))
            .description(original.getDescription())
            .defaultSubject(original.getDefaultSubject())
            .htmlContent(original.getHtmlContent())
            .plainTextContent(original.getPlainTextContent())
            .templateType(original.getTemplateType())
            .layoutType(original.getLayoutType())
            .language(original.getLanguage())
            .primaryColor(original.getPrimaryColor())
            .secondaryColor(original.getSecondaryColor())
            .fontFamily(original.getFontFamily())
            .customCss(original.getCustomCss())
            .availableVariables(original.getAvailableVariables())
            .requiredVariables(original.getRequiredVariables())
            .isActive(true)
            .isSystemTemplate(original.getIsSystemTemplate())
            .parentTemplateId(templateId)
            .versionNumber(original.getVersionNumber() + 1)
            .createdByUserId(createdByUserId)
            .createdByName(createdByName)
            .build();
            
        return emailTemplateRepository.save(version);
    }

    public List<EmailTemplate> getTemplateVersions(Long templateId) {
        return emailTemplateRepository.findByParentTemplateId(templateId);
    }

    // Bulk operations
    public int bulkActivateTemplates(List<Long> templateIds) {
        int activatedCount = 0;
        
        for (Long templateId : templateIds) {
            try {
                EmailTemplate template = getTemplateById(templateId);
                template.setIsActive(true);
                emailTemplateRepository.save(template);
                activatedCount++;
            } catch (Exception e) {
                // Continue with other templates
            }
        }
        
        return activatedCount;
    }

    public int bulkDeactivateTemplates(List<Long> templateIds) {
        int deactivatedCount = 0;
        
        for (Long templateId : templateIds) {
            try {
                EmailTemplate template = getTemplateById(templateId);
                template.setIsActive(false);
                emailTemplateRepository.save(template);
                deactivatedCount++;
            } catch (Exception e) {
                // Continue with other templates
            }
        }
        
        return deactivatedCount;
    }

    public int bulkDeleteTemplates(List<Long> templateIds) {
        int deletedCount = 0;
        
        for (Long templateId : templateIds) {
            try {
                deleteTemplate(templateId);
                deletedCount++;
            } catch (Exception e) {
                // Continue with other templates
            }
        }
        
        return deletedCount;
    }

    // Template validation
    public Map<String, Object> validateTemplate(Long templateId) {
        EmailTemplate template = getTemplateById(templateId);
        
        Map<String, Object> validation = new HashMap<>();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        
        // Check required fields
        if (template.getHtmlContent() == null || template.getHtmlContent().trim().isEmpty()) {
            errors.add("HTML content is required");
        }
        
        if (template.getDefaultSubject() == null || template.getDefaultSubject().trim().isEmpty()) {
            errors.add("Default subject is required");
        }
        
        // Check CASL compliance
        if (!template.getIncludesUnsubscribeLink()) {
            errors.add("Template must include unsubscribe link for CASL compliance");
        }
        
        // Check for common template variables
        if (template.getHtmlContent() != null) {
            if (!template.getHtmlContent().contains("{{customerName}}") && 
                !template.getHtmlContent().contains("{{firstName}}")) {
                warnings.add("Consider adding customer personalization ({{customerName}} or {{firstName}})");
            }
        }
        
        validation.put("isValid", errors.isEmpty());
        validation.put("errors", errors);
        validation.put("warnings", warnings);
        validation.put("readyForUse", template.isReadyForUse());
        
        return validation;
    }

    // Template export/import
    public Map<String, Object> exportTemplate(Long templateId) {
        EmailTemplate template = getTemplateById(templateId);
        
        Map<String, Object> exportData = new HashMap<>();
        exportData.put("name", template.getName());
        exportData.put("description", template.getDescription());
        exportData.put("defaultSubject", template.getDefaultSubject());
        exportData.put("htmlContent", template.getHtmlContent());
        exportData.put("plainTextContent", template.getPlainTextContent());
        exportData.put("templateType", template.getTemplateType().name());
        exportData.put("layoutType", template.getLayoutType().name());
        exportData.put("language", template.getLanguage());
        exportData.put("primaryColor", template.getPrimaryColor());
        exportData.put("secondaryColor", template.getSecondaryColor());
        exportData.put("fontFamily", template.getFontFamily());
        exportData.put("customCss", template.getCustomCss());
        exportData.put("availableVariables", template.getAvailableVariables());
        exportData.put("requiredVariables", template.getRequiredVariables());
        exportData.put("exportedAt", LocalDateTime.now());
        exportData.put("version", "1.0");
        
        return exportData;
    }

    public EmailTemplate importTemplate(Map<String, Object> templateData,
                                       Long importedByUserId, String importedByName) {
        
        EmailTemplate template = EmailTemplate.builder()
            .name((String) templateData.get("name"))
            .description((String) templateData.get("description"))
            .defaultSubject((String) templateData.get("defaultSubject"))
            .htmlContent((String) templateData.get("htmlContent"))
            .plainTextContent((String) templateData.get("plainTextContent"))
            .templateType(EmailTemplate.TemplateType.valueOf((String) templateData.get("templateType")))
            .layoutType(EmailTemplate.LayoutType.valueOf((String) templateData.get("layoutType")))
            .language((String) templateData.getOrDefault("language", "en"))
            .primaryColor((String) templateData.getOrDefault("primaryColor", "#E91E63"))
            .secondaryColor((String) templateData.getOrDefault("secondaryColor", "#F48FB1"))
            .fontFamily((String) templateData.getOrDefault("fontFamily", "Arial, sans-serif"))
            .customCss((String) templateData.get("customCss"))
            .availableVariables((String) templateData.get("availableVariables"))
            .requiredVariables((String) templateData.get("requiredVariables"))
            .isActive(true)
            .isSystemTemplate(false)
            .versionNumber(1)
            .createdByUserId(importedByUserId)
            .createdByName(importedByName)
            .build();
            
        return emailTemplateRepository.save(template);
    }

    // Utility methods
    private boolean isTemplateInUse(Long templateId) {
        // In a full implementation, check if any campaigns are using this template
        // For now, return false
        return false;
    }

    // ⭐ ORDER NOTIFICATION TEMPLATE METHODS
    
    /**
     * Send order confirmation email using Thymeleaf template
     */
    public void sendOrderConfirmationEmail(String customerEmail, Map<String, Object> orderData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(orderData);
        addCanadianComplianceData(context, orderData);
        
        String htmlContent = templateEngine.process("email/order-confirmation", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            "Order Confirmation - Silky Whisper Shop",
            htmlContent,
            "Your order has been confirmed! Thank you for choosing Silky Whisper Shop."
        );
    }

    /**
     * Send shipping notification email using Thymeleaf template
     */
    public void sendShippingNotificationEmail(String customerEmail, Map<String, Object> shippingData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(shippingData);
        addTrackingUrl(context, shippingData);
        
        String htmlContent = templateEngine.process("email/shipping-notification", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            "Your Order Has Shipped - Silky Whisper Shop",
            htmlContent,
            "Good news! Your order is on its way. Track your package with the details inside."
        );
    }

    /**
     * Send return request confirmation email using Thymeleaf template
     */
    public void sendReturnRequestConfirmationEmail(String customerEmail, Map<String, Object> returnData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(returnData);
        addConsumerRightsData(context);
        
        String htmlContent = templateEngine.process("email/return-request-confirmation", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            "Return Request Confirmation - Silky Whisper Shop",
            htmlContent,
            "We've received your return request. Here's what happens next."
        );
    }

    /**
     * Send return approval email using Thymeleaf template
     */
    public void sendReturnApprovalEmail(String customerEmail, Map<String, Object> approvalData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(approvalData);
        addReturnShippingData(context, approvalData);
        
        String htmlContent = templateEngine.process("email/return-approved", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            "Return Approved - Silky Whisper Shop",
            htmlContent,
            "Great news! Your return has been approved. Download your shipping label and send it back."
        );
    }

    /**
     * Send refund processed email using Thymeleaf template
     */
    public void sendRefundProcessedEmail(String customerEmail, Map<String, Object> refundData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(refundData);
        addRefundTimelineData(context, refundData);
        
        String htmlContent = templateEngine.process("email/refund-processed", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            "Refund Processed - Silky Whisper Shop",
            htmlContent,
            "Your refund has been processed! It will appear on your payment method in 5-10 business days."
        );
    }

    /**
     * Send return status update email using Thymeleaf template
     */
    public void sendReturnStatusUpdateEmail(String customerEmail, Map<String, Object> statusData) {
        Context context = new Context(Locale.CANADA);
        context.setVariables(statusData);
        
        String status = (String) statusData.get("newStatus");
        String subject = "Return Status Update - " + getStatusDisplayName(status);
        
        // For now, use return-request-confirmation template with updated data
        // In production, create specific status update templates
        String htmlContent = templateEngine.process("email/return-request-confirmation", context);
        
        emailService.sendHtmlEmail(
            customerEmail,
            subject,
            htmlContent,
            "Update on your return request RMA #" + statusData.get("rmaNumber")
        );
    }

    // Helper methods for template processing
    
    private void addCanadianComplianceData(Context context, Map<String, Object> orderData) {
        context.setVariable("taxJurisdiction", orderData.getOrDefault("taxJurisdiction", "ON"));
        context.setVariable("consumerRightsNotice", true);
        context.setVariable("pipedaCompliance", true);
        context.setVariable("distanceSaleRights", "14 days");
        context.setVariable("businessNumber", "123456789RT0001");
        context.setVariable("businessAddress", "123 Business Street, Mississauga, ON L5B 3A1");
        context.setVariable("adultRetailerLicense", true);
    }

    private void addTrackingUrl(Context context, Map<String, Object> shippingData) {
        String carrier = (String) shippingData.get("shippingCarrier");
        String trackingNumber = (String) shippingData.get("trackingNumber");
        
        if (carrier != null && trackingNumber != null) {
            String trackingUrl = switch (carrier.toLowerCase()) {
                case "canada post" -> "https://www.canadapost.ca/trackweb/en#/details/" + trackingNumber;
                case "purolator" -> "https://www.purolator.com/en/shipping/tracker?pins=" + trackingNumber;
                case "fedex" -> "https://www.fedex.com/fedextrack/?trknbr=" + trackingNumber;
                case "ups" -> "https://www.ups.com/track?tracknum=" + trackingNumber;
                default -> null;
            };
            context.setVariable("trackingUrl", trackingUrl);
        }
    }

    private void addConsumerRightsData(Context context) {
        context.setVariable("consumerProtectionAct", true);
        context.setVariable("coolingOffPeriod", "14 days");
        context.setVariable("provincialConsumerOffice", "Ontario Ministry of Government and Consumer Services");
        context.setVariable("consumerHotline", "1-800-889-9768");
        context.setVariable("consumerWebsite", "https://www.ontario.ca/page/consumer-protection-ontario");
    }

    private void addReturnShippingData(Context context, Map<String, Object> approvalData) {
        String returnCarrier = (String) approvalData.getOrDefault("returnCarrier", "Canada Post");
        context.setVariable("returnCarrier", returnCarrier);
        
        String rmaNumber = (String) approvalData.get("rmaNumber");
        context.setVariable("shippingLabelUrl", "/api/returns/shipping-label/" + rmaNumber);
        
        context.setVariable("returnAddress", Map.of(
            "company", "Silky Whisper Shop - Returns",
            "address", "123 Business Street",
            "city", "Mississauga",
            "province", "ON",
            "postalCode", "L5B 3A1",
            "country", "Canada"
        ));
    }

    private void addRefundTimelineData(Context context, Map<String, Object> refundData) {
        String paymentMethod = (String) refundData.get("originalPaymentMethod");
        
        String timeline = switch (paymentMethod != null ? paymentMethod.toLowerCase() : "credit") {
            case "credit", "visa", "mastercard", "amex" -> "5-10 business days";
            case "debit", "interac" -> "3-7 business days";
            case "paypal" -> "1-3 business days";
            case "bank transfer" -> "3-5 business days";
            default -> "5-10 business days";
        };
        
        context.setVariable("refundTimeline", timeline);
        context.setVariable("refundDate", LocalDateTime.now());
    }

    private String getStatusDisplayName(String status) {
        return switch (status != null ? status.toUpperCase() : "") {
            case "UNDER_REVIEW" -> "Under Review";
            case "APPROVED" -> "Approved";
            case "DENIED" -> "Denied";
            case "SHIPPING_LABEL_SENT" -> "Shipping Label Sent";
            case "IN_TRANSIT" -> "In Transit";
            case "RECEIVED" -> "Package Received";
            case "INSPECTING" -> "Quality Inspection";
            case "INSPECTION_COMPLETE" -> "Inspection Complete";
            case "REFUND_PROCESSING" -> "Processing Refund";
            case "REFUND_PROCESSED" -> "Refund Processed";
            case "COMPLETED" -> "Return Complete";
            case "CANCELLED" -> "Return Cancelled";
            default -> "Status Update";
        };
    }

    /**
     * Template data builders for order notifications
     */
    public static class OrderTemplateDataBuilder {
        
        public static Map<String, Object> buildOrderConfirmationData(
                com.silkywhisper.models.Order order,
                List<com.silkywhisper.models.OrderItem> orderItems) {
            
            return Map.of(
                "order", order,
                "orderItems", orderItems,
                "orderNumber", order.getOrderNumber(),
                "customerName", order.getCustomerName(),
                "customerEmail", order.getCustomerEmail(),
                "orderDate", order.getCreatedAt(),
                "orderTotal", order.getTotalAmount(),
                "estimatedDelivery", order.getEstimatedDeliveryDate(),
                "requiresAgeVerification", order.getRequiresAgeVerification(),
                "shippingAddress", buildAddressMap(order),
                "billingAddress", buildBillingAddressMap(order)
            );
        }
        
        public static Map<String, Object> buildShippingNotificationData(
                com.silkywhisper.models.Order order,
                String trackingNumber,
                String carrier) {
            
            return Map.of(
                "order", order,
                "orderNumber", order.getOrderNumber(),
                "customerName", order.getCustomerName(),
                "customerEmail", order.getCustomerEmail(),
                "trackingNumber", trackingNumber,
                "shippingCarrier", carrier,
                "shippedDate", order.getShippedAt(),
                "estimatedDelivery", order.getEstimatedDeliveryDate(),
                "requiresAgeVerification", order.getRequiresAgeVerification(),
                "orderItems", order.getOrderItems(),
                "shippingAddress", buildAddressMap(order)
            );
        }
        
        private static Map<String, Object> buildAddressMap(com.silkywhisper.models.Order order) {
            return Map.of(
                "name", order.getShippingName(),
                "address", order.getShippingAddress(),
                "city", order.getShippingCity(),
                "province", order.getShippingProvince(),
                "postalCode", order.getShippingPostalCode(),
                "country", order.getShippingCountry(),
                "phone", order.getShippingPhone() != null ? order.getShippingPhone() : ""
            );
        }
        
        private static Map<String, Object> buildBillingAddressMap(com.silkywhisper.models.Order order) {
            return Map.of(
                "name", order.getBillingName(),
                "address", order.getBillingAddress(),
                "city", order.getBillingCity(),
                "province", order.getBillingProvince(),
                "postalCode", order.getBillingPostalCode(),
                "country", order.getBillingCountry()
            );
        }
    }

    // Default templates creation
    public void createDefaultTemplates() {
        if (emailTemplateRepository.count() == 0) {
            // Create default promotional template
            createTemplate(
                "Default Promotional Template",
                "Basic promotional email template",
                "Special Offer Just for You!",
                "<html><body><h1>Hello {{customerName}}!</h1><p>We have a special offer for you.</p><p><a href=\"{{unsubscribeUrl}}\">Unsubscribe</a></p></body></html>",
                "Hello {{customerName}}! We have a special offer for you. Unsubscribe: {{unsubscribeUrl}}",
                EmailTemplate.TemplateType.PROMOTIONAL,
                EmailTemplate.LayoutType.SINGLE_COLUMN,
                "en",
                null,
                "System"
            );
            
            // Create default welcome template
            createTemplate(
                "Default Welcome Template",
                "Welcome email for new customers",
                "Welcome to Silky Whisper!",
                "<html><body><h1>Welcome {{customerName}}!</h1><p>Thank you for joining us.</p><p><a href=\"{{unsubscribeUrl}}\">Unsubscribe</a></p></body></html>",
                "Welcome {{customerName}}! Thank you for joining us. Unsubscribe: {{unsubscribeUrl}}",
                EmailTemplate.TemplateType.WELCOME,
                EmailTemplate.LayoutType.SINGLE_COLUMN,
                "en",
                null,
                "System"
            );
        }
    }
}