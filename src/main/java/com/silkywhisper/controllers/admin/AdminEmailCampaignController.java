package com.silkywhisper.controllers.admin;

import com.silkywhisper.models.EmailCampaign;
import com.silkywhisper.models.EmailTemplate;
import com.silkywhisper.models.EmailSubscription;
import com.silkywhisper.services.EmailMarketingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Admin Email Campaign Controller for Silky Whisper Shop
 * Provides admin interface for managing promotional email campaigns
 * Direct implementation of user request for admin promotional email functionality
 */
@RestController
@RequestMapping("/api/admin/email-campaigns")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.com"})
public class AdminEmailCampaignController {

    @Autowired
    private EmailMarketingService emailMarketingService;

    // ⭐ CORE FEATURE: Create promotional campaign (as requested by user)
    @PostMapping("/promotional")
    public ResponseEntity<EmailCampaign> createPromotionalCampaign(
            @Valid @RequestBody CreatePromotionalCampaignRequest request) {
        
        EmailCampaign campaign = emailMarketingService.createPromotionalCampaign(
            request.getName(),
            request.getDescription(),
            request.getSubject(),
            request.getContent(),
            request.getTemplateId(),
            request.getTargetAudience(),
            request.getCreatedByName(),
            request.getCreatedByUserId()
        );
        
        return ResponseEntity.ok(campaign);
    }

    // ⭐ CORE FEATURE: Send promotional campaign to customers who bought before
    @PostMapping("/{campaignId}/send")
    public ResponseEntity<Map<String, Object>> sendCampaign(@PathVariable Long campaignId) {
        try {
            emailMarketingService.sendPromotionalCampaign(campaignId);
            
            Map<String, Object> response = Map.of(
                "success", true,
                "message", "Campaign sent successfully",
                "campaignId", campaignId
            );
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = Map.of(
                "success", false,
                "message", e.getMessage(),
                "campaignId", campaignId
            );
            
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Campaign management
    @GetMapping
    public ResponseEntity<Page<EmailCampaign>> getAllCampaigns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        Sort sort = sortDir.equalsIgnoreCase("desc") 
            ? Sort.by(sortBy).descending() 
            : Sort.by(sortBy).ascending();
            
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<EmailCampaign> campaigns = emailMarketingService.getCampaigns(pageable);
        
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/recent")
    public ResponseEntity<List<EmailCampaign>> getRecentCampaigns(
            @RequestParam(defaultValue = "10") int limit) {
        
        List<EmailCampaign> campaigns = emailMarketingService.getRecentCampaigns(limit);
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/{campaignId}")
    public ResponseEntity<EmailCampaign> getCampaign(@PathVariable Long campaignId) {
        EmailCampaign campaign = emailMarketingService.getCampaignById(campaignId);
        return ResponseEntity.ok(campaign);
    }

    @PutMapping("/{campaignId}")
    public ResponseEntity<EmailCampaign> updateCampaign(
            @PathVariable Long campaignId,
            @Valid @RequestBody UpdateCampaignRequest request) {
        
        EmailCampaign campaign = emailMarketingService.updateCampaign(
            campaignId, request.getName(), request.getDescription(),
            request.getSubject(), request.getContent(), request.getTemplateId()
        );
        
        return ResponseEntity.ok(campaign);
    }

    @DeleteMapping("/{campaignId}")
    public ResponseEntity<Map<String, Object>> deleteCampaign(@PathVariable Long campaignId) {
        emailMarketingService.deleteCampaign(campaignId);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "message", "Campaign deleted successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    // Campaign scheduling
    @PostMapping("/{campaignId}/schedule")
    public ResponseEntity<EmailCampaign> scheduleCampaign(
            @PathVariable Long campaignId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime scheduledTime) {
        
        EmailCampaign campaign = emailMarketingService.scheduleCampaign(campaignId, scheduledTime);
        return ResponseEntity.ok(campaign);
    }

    @PostMapping("/{campaignId}/pause")
    public ResponseEntity<EmailCampaign> pauseCampaign(@PathVariable Long campaignId) {
        EmailCampaign campaign = emailMarketingService.pauseCampaign(campaignId);
        return ResponseEntity.ok(campaign);
    }

    @PostMapping("/{campaignId}/cancel")
    public ResponseEntity<EmailCampaign> cancelCampaign(@PathVariable Long campaignId) {
        EmailCampaign campaign = emailMarketingService.cancelCampaign(campaignId);
        return ResponseEntity.ok(campaign);
    }

    // ⭐ Campaign analytics (performance tracking)
    @GetMapping("/{campaignId}/analytics")
    public ResponseEntity<Map<String, Object>> getCampaignAnalytics(@PathVariable Long campaignId) {
        Map<String, Object> analytics = emailMarketingService.getCampaignAnalytics(campaignId);
        return ResponseEntity.ok(analytics);
    }

    @GetMapping("/analytics/dashboard")
    public ResponseEntity<Map<String, Object>> getCampaignDashboard() {
        Map<String, Object> dashboard = emailMarketingService.getDashboardStats();
        return ResponseEntity.ok(dashboard);
    }

    // ⭐ Template management for admin (as requested)
    @GetMapping("/templates")
    public ResponseEntity<List<EmailTemplate>> getAvailableTemplates() {
        List<EmailTemplate> templates = emailMarketingService.getAvailableTemplates();
        return ResponseEntity.ok(templates);
    }

    @PostMapping("/templates")
    public ResponseEntity<EmailTemplate> createTemplate(@Valid @RequestBody CreateTemplateRequest request) {
        EmailTemplate template = emailMarketingService.createTemplate(
            request.getName(),
            request.getSubject(),
            request.getHtmlContent(),
            request.getTemplateType(),
            request.getCreatedByUserId(),
            request.getCreatedByName()
        );
        
        return ResponseEntity.ok(template);
    }

    // Subscriber management
    @GetMapping("/subscribers")
    public ResponseEntity<Page<EmailSubscription>> getSubscribers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<EmailSubscription> subscribers = emailMarketingService.getSubscribers(pageable);
        
        return ResponseEntity.ok(subscribers);
    }

    @GetMapping("/subscribers/stats")
    public ResponseEntity<Map<String, Long>> getSubscriberStats() {
        Map<String, Long> stats = emailMarketingService.getSubscriberStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/subscribers/active")
    public ResponseEntity<List<EmailSubscription>> getActiveSubscribers() {
        List<EmailSubscription> subscribers = emailMarketingService.getActiveSubscribers();
        return ResponseEntity.ok(subscribers);
    }

    // Campaign targeting preview
    @PostMapping("/targeting/preview")
    public ResponseEntity<Map<String, Object>> previewTargeting(@RequestBody TargetingPreviewRequest request) {
        Map<String, Object> preview = emailMarketingService.previewTargeting(
            request.getTargetAudience(),
            request.getIncludeProvinces(),
            request.getExcludeProvinces(),
            request.getMinOrderCount(),
            request.getMinTotalSpent(),
            request.getDaysSinceLastPurchase()
        );
        
        return ResponseEntity.ok(preview);
    }

    // A/B Testing
    @PostMapping("/{campaignId}/ab-test")
    public ResponseEntity<Map<String, Object>> createAbTest(
            @PathVariable Long campaignId,
            @RequestBody CreateAbTestRequest request) {
        
        Map<String, Object> result = emailMarketingService.createAbTest(
            campaignId,
            request.getVariantBSubject(),
            request.getVariantBContent(),
            request.getTestPercentage()
        );
        
        return ResponseEntity.ok(result);
    }

    // Bulk operations
    @PostMapping("/bulk-delete")
    public ResponseEntity<Map<String, Object>> bulkDeleteCampaigns(@RequestBody List<Long> campaignIds) {
        int deletedCount = emailMarketingService.bulkDeleteCampaigns(campaignIds);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "deletedCount", deletedCount,
            "message", deletedCount + " campaigns deleted successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bulk-schedule")
    public ResponseEntity<Map<String, Object>> bulkScheduleCampaigns(
            @RequestBody BulkScheduleRequest request) {
        
        int scheduledCount = emailMarketingService.bulkScheduleCampaigns(
            request.getCampaignIds(),
            request.getScheduledTime()
        );
        
        Map<String, Object> response = Map.of(
            "success", true,
            "scheduledCount", scheduledCount,
            "message", scheduledCount + " campaigns scheduled successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    // Search and filtering
    @GetMapping("/search")
    public ResponseEntity<Page<EmailCampaign>> searchCampaigns(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<EmailCampaign> campaigns = emailMarketingService.searchCampaigns(query, pageable);
        
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/filter")
    public ResponseEntity<Page<EmailCampaign>> filterCampaigns(
            @RequestParam(required = false) EmailCampaign.CampaignStatus status,
            @RequestParam(required = false) EmailCampaign.CampaignType type,
            @RequestParam(required = false) EmailCampaign.TargetAudience audience,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<EmailCampaign> campaigns = emailMarketingService.filterCampaigns(
            status, type, audience, startDate, endDate, pageable
        );
        
        return ResponseEntity.ok(campaigns);
    }

    // Campaign duplication
    @PostMapping("/{campaignId}/duplicate")
    public ResponseEntity<EmailCampaign> duplicateCampaign(
            @PathVariable Long campaignId,
            @RequestBody DuplicateCampaignRequest request) {
        
        EmailCampaign duplicatedCampaign = emailMarketingService.duplicateCampaign(
            campaignId,
            request.getNewName(),
            request.getCreatedByUserId(),
            request.getCreatedByName()
        );
        
        return ResponseEntity.ok(duplicatedCampaign);
    }

    // Performance insights
    @GetMapping("/insights/best-performing")
    public ResponseEntity<List<EmailCampaign>> getBestPerformingCampaigns(
            @RequestParam(defaultValue = "10") int limit) {
        
        List<EmailCampaign> campaigns = emailMarketingService.getBestPerformingCampaigns(limit);
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/insights/revenue-leaders")
    public ResponseEntity<List<EmailCampaign>> getRevenueLeaderCampaigns(
            @RequestParam(defaultValue = "10") int limit) {
        
        List<EmailCampaign> campaigns = emailMarketingService.getRevenueLeaderCampaigns(limit);
        return ResponseEntity.ok(campaigns);
    }

    // Request DTOs
    public static class CreatePromotionalCampaignRequest {
        private String name;
        private String description;
        private String subject;
        private String content;
        private Long templateId;
        private EmailCampaign.TargetAudience targetAudience;
        private String createdByName;
        private Long createdByUserId;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Long getTemplateId() { return templateId; }
        public void setTemplateId(Long templateId) { this.templateId = templateId; }
        public EmailCampaign.TargetAudience getTargetAudience() { return targetAudience; }
        public void setTargetAudience(EmailCampaign.TargetAudience targetAudience) { this.targetAudience = targetAudience; }
        public String getCreatedByName() { return createdByName; }
        public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
        public Long getCreatedByUserId() { return createdByUserId; }
        public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
    }

    public static class UpdateCampaignRequest {
        private String name;
        private String description;
        private String subject;
        private String content;
        private Long templateId;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Long getTemplateId() { return templateId; }
        public void setTemplateId(Long templateId) { this.templateId = templateId; }
    }

    public static class CreateTemplateRequest {
        private String name;
        private String subject;
        private String htmlContent;
        private EmailTemplate.TemplateType templateType;
        private Long createdByUserId;
        private String createdByName;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }
        public String getHtmlContent() { return htmlContent; }
        public void setHtmlContent(String htmlContent) { this.htmlContent = htmlContent; }
        public EmailTemplate.TemplateType getTemplateType() { return templateType; }
        public void setTemplateType(EmailTemplate.TemplateType templateType) { this.templateType = templateType; }
        public Long getCreatedByUserId() { return createdByUserId; }
        public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
        public String getCreatedByName() { return createdByName; }
        public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    }

    public static class TargetingPreviewRequest {
        private EmailCampaign.TargetAudience targetAudience;
        private String includeProvinces;
        private String excludeProvinces;
        private Integer minOrderCount;
        private java.math.BigDecimal minTotalSpent;
        private Integer daysSinceLastPurchase;

        // Getters and setters
        public EmailCampaign.TargetAudience getTargetAudience() { return targetAudience; }
        public void setTargetAudience(EmailCampaign.TargetAudience targetAudience) { this.targetAudience = targetAudience; }
        public String getIncludeProvinces() { return includeProvinces; }
        public void setIncludeProvinces(String includeProvinces) { this.includeProvinces = includeProvinces; }
        public String getExcludeProvinces() { return excludeProvinces; }
        public void setExcludeProvinces(String excludeProvinces) { this.excludeProvinces = excludeProvinces; }
        public Integer getMinOrderCount() { return minOrderCount; }
        public void setMinOrderCount(Integer minOrderCount) { this.minOrderCount = minOrderCount; }
        public java.math.BigDecimal getMinTotalSpent() { return minTotalSpent; }
        public void setMinTotalSpent(java.math.BigDecimal minTotalSpent) { this.minTotalSpent = minTotalSpent; }
        public Integer getDaysSinceLastPurchase() { return daysSinceLastPurchase; }
        public void setDaysSinceLastPurchase(Integer daysSinceLastPurchase) { this.daysSinceLastPurchase = daysSinceLastPurchase; }
    }

    public static class CreateAbTestRequest {
        private String variantBSubject;
        private String variantBContent;
        private Integer testPercentage;

        // Getters and setters
        public String getVariantBSubject() { return variantBSubject; }
        public void setVariantBSubject(String variantBSubject) { this.variantBSubject = variantBSubject; }
        public String getVariantBContent() { return variantBContent; }
        public void setVariantBContent(String variantBContent) { this.variantBContent = variantBContent; }
        public Integer getTestPercentage() { return testPercentage; }
        public void setTestPercentage(Integer testPercentage) { this.testPercentage = testPercentage; }
    }

    public static class BulkScheduleRequest {
        private List<Long> campaignIds;
        private LocalDateTime scheduledTime;

        // Getters and setters
        public List<Long> getCampaignIds() { return campaignIds; }
        public void setCampaignIds(List<Long> campaignIds) { this.campaignIds = campaignIds; }
        public LocalDateTime getScheduledTime() { return scheduledTime; }
        public void setScheduledTime(LocalDateTime scheduledTime) { this.scheduledTime = scheduledTime; }
    }

    public static class DuplicateCampaignRequest {
        private String newName;
        private Long createdByUserId;
        private String createdByName;

        // Getters and setters
        public String getNewName() { return newName; }
        public void setNewName(String newName) { this.newName = newName; }
        public Long getCreatedByUserId() { return createdByUserId; }
        public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
        public String getCreatedByName() { return createdByName; }
        public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    }
}