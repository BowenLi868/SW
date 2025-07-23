package com.silkywhisper.controllers.admin;

import com.silkywhisper.models.EmailTemplate;
import com.silkywhisper.services.EmailTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * Admin Email Template Controller for Silky Whisper Shop
 * Manages email template creation, editing, and management for promotional campaigns
 * Direct implementation of user request for editable email templates in admin
 */
@RestController
@RequestMapping("/api/admin/email-templates")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.com"})
public class AdminEmailTemplateController {

    @Autowired
    private EmailTemplateService emailTemplateService;

    // ⭐ CORE FEATURE: Get all templates for admin management
    @GetMapping
    public ResponseEntity<Page<EmailTemplate>> getAllTemplates(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        
        Sort sort = sortDir.equalsIgnoreCase("desc") 
            ? Sort.by(sortBy).descending() 
            : Sort.by(sortBy).ascending();
            
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<EmailTemplate> templates = emailTemplateService.getAllTemplates(pageable);
        
        return ResponseEntity.ok(templates);
    }

    // ⭐ CORE FEATURE: Create new email template (as requested by user)
    @PostMapping
    public ResponseEntity<EmailTemplate> createTemplate(@Valid @RequestBody CreateTemplateRequest request) {
        EmailTemplate template = emailTemplateService.createTemplate(
            request.getName(),
            request.getDescription(),
            request.getDefaultSubject(),
            request.getHtmlContent(),
            request.getPlainTextContent(),
            request.getTemplateType(),
            request.getLayoutType(),
            request.getLanguage(),
            request.getCreatedByUserId(),
            request.getCreatedByName()
        );
        
        return ResponseEntity.ok(template);
    }

    // ⭐ CORE FEATURE: Get template for editing
    @GetMapping("/{templateId}")
    public ResponseEntity<EmailTemplate> getTemplate(@PathVariable Long templateId) {
        EmailTemplate template = emailTemplateService.getTemplateById(templateId);
        return ResponseEntity.ok(template);
    }

    // ⭐ CORE FEATURE: Update/edit email template (as requested by user)
    @PutMapping("/{templateId}")
    public ResponseEntity<EmailTemplate> updateTemplate(
            @PathVariable Long templateId,
            @Valid @RequestBody UpdateTemplateRequest request) {
        
        EmailTemplate template = emailTemplateService.updateTemplate(
            templateId,
            request.getName(),
            request.getDescription(),
            request.getDefaultSubject(),
            request.getHtmlContent(),
            request.getPlainTextContent(),
            request.getTemplateType(),
            request.getLayoutType(),
            request.getModifiedByUserId(),
            request.getModifiedByName()
        );
        
        return ResponseEntity.ok(template);
    }

    // Delete template
    @DeleteMapping("/{templateId}")
    public ResponseEntity<Map<String, Object>> deleteTemplate(@PathVariable Long templateId) {
        emailTemplateService.deleteTemplate(templateId);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "message", "Template deleted successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    // Template preview
    @PostMapping("/{templateId}/preview")
    public ResponseEntity<Map<String, Object>> previewTemplate(
            @PathVariable Long templateId,
            @RequestBody Map<String, Object> previewData) {
        
        Map<String, Object> preview = emailTemplateService.previewTemplate(templateId, previewData);
        return ResponseEntity.ok(preview);
    }

    // Test email sending
    @PostMapping("/{templateId}/test")
    public ResponseEntity<Map<String, Object>> sendTestEmail(
            @PathVariable Long templateId,
            @RequestBody TestEmailRequest request) {
        
        try {
            emailTemplateService.sendTestEmail(
                templateId,
                request.getTestEmail(),
                request.getTestSubject(),
                request.getTestData()
            );
            
            Map<String, Object> response = Map.of(
                "success", true,
                "message", "Test email sent successfully to " + request.getTestEmail()
            );
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            Map<String, Object> response = Map.of(
                "success", false,
                "message", "Failed to send test email: " + e.getMessage()
            );
            
            return ResponseEntity.badRequest().body(response);
        }
    }

    // Duplicate template
    @PostMapping("/{templateId}/duplicate")
    public ResponseEntity<EmailTemplate> duplicateTemplate(
            @PathVariable Long templateId,
            @RequestBody DuplicateTemplateRequest request) {
        
        EmailTemplate duplicated = emailTemplateService.duplicateTemplate(
            templateId,
            request.getNewName(),
            request.getCreatedByUserId(),
            request.getCreatedByName()
        );
        
        return ResponseEntity.ok(duplicated);
    }

    // Template filtering and search
    @GetMapping("/search")
    public ResponseEntity<Page<EmailTemplate>> searchTemplates(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Page<EmailTemplate> templates = emailTemplateService.searchTemplates(query, pageable);
        
        return ResponseEntity.ok(templates);
    }

    @GetMapping("/filter")
    public ResponseEntity<Page<EmailTemplate>> filterTemplates(
            @RequestParam(required = false) EmailTemplate.TemplateType type,
            @RequestParam(required = false) EmailTemplate.LayoutType layout,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) Boolean isSystem,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Page<EmailTemplate> templates = emailTemplateService.filterTemplates(
            type, layout, language, isActive, isSystem, pageable
        );
        
        return ResponseEntity.ok(templates);
    }

    // Template categories and types
    @GetMapping("/types")
    public ResponseEntity<List<Map<String, Object>>> getTemplateTypes() {
        List<Map<String, Object>> types = emailTemplateService.getTemplateTypes();
        return ResponseEntity.ok(types);
    }

    @GetMapping("/layouts")
    public ResponseEntity<List<Map<String, Object>>> getLayoutTypes() {
        List<Map<String, Object>> layouts = emailTemplateService.getLayoutTypes();
        return ResponseEntity.ok(layouts);
    }

    // Template analytics
    @GetMapping("/{templateId}/analytics")
    public ResponseEntity<Map<String, Object>> getTemplateAnalytics(@PathVariable Long templateId) {
        Map<String, Object> analytics = emailTemplateService.getTemplateAnalytics(templateId);
        return ResponseEntity.ok(analytics);
    }

    @GetMapping("/analytics/summary")
    public ResponseEntity<Map<String, Object>> getTemplateAnalyticsSummary() {
        Map<String, Object> summary = emailTemplateService.getTemplateAnalyticsSummary();
        return ResponseEntity.ok(summary);
    }

    // Template versioning
    @PostMapping("/{templateId}/version")
    public ResponseEntity<EmailTemplate> createTemplateVersion(
            @PathVariable Long templateId,
            @RequestBody CreateVersionRequest request) {
        
        EmailTemplate version = emailTemplateService.createTemplateVersion(
            templateId,
            request.getVersionNotes(),
            request.getCreatedByUserId(),
            request.getCreatedByName()
        );
        
        return ResponseEntity.ok(version);
    }

    @GetMapping("/{templateId}/versions")
    public ResponseEntity<List<EmailTemplate>> getTemplateVersions(@PathVariable Long templateId) {
        List<EmailTemplate> versions = emailTemplateService.getTemplateVersions(templateId);
        return ResponseEntity.ok(versions);
    }

    // Bulk operations
    @PostMapping("/bulk-activate")
    public ResponseEntity<Map<String, Object>> bulkActivateTemplates(@RequestBody List<Long> templateIds) {
        int activatedCount = emailTemplateService.bulkActivateTemplates(templateIds);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "activatedCount", activatedCount,
            "message", activatedCount + " templates activated successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bulk-deactivate")
    public ResponseEntity<Map<String, Object>> bulkDeactivateTemplates(@RequestBody List<Long> templateIds) {
        int deactivatedCount = emailTemplateService.bulkDeactivateTemplates(templateIds);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "deactivatedCount", deactivatedCount,
            "message", deactivatedCount + " templates deactivated successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bulk-delete")
    public ResponseEntity<Map<String, Object>> bulkDeleteTemplates(@RequestBody List<Long> templateIds) {
        int deletedCount = emailTemplateService.bulkDeleteTemplates(templateIds);
        
        Map<String, Object> response = Map.of(
            "success", true,
            "deletedCount", deletedCount,
            "message", deletedCount + " templates deleted successfully"
        );
        
        return ResponseEntity.ok(response);
    }

    // Template validation
    @PostMapping("/{templateId}/validate")
    public ResponseEntity<Map<String, Object>> validateTemplate(@PathVariable Long templateId) {
        Map<String, Object> validation = emailTemplateService.validateTemplate(templateId);
        return ResponseEntity.ok(validation);
    }

    // Template export/import
    @GetMapping("/{templateId}/export")
    public ResponseEntity<Map<String, Object>> exportTemplate(@PathVariable Long templateId) {
        Map<String, Object> exportData = emailTemplateService.exportTemplate(templateId);
        return ResponseEntity.ok(exportData);
    }

    @PostMapping("/import")
    public ResponseEntity<EmailTemplate> importTemplate(@RequestBody ImportTemplateRequest request) {
        EmailTemplate imported = emailTemplateService.importTemplate(
            request.getTemplateData(),
            request.getImportedByUserId(),
            request.getImportedByName()
        );
        
        return ResponseEntity.ok(imported);
    }

    // Request DTOs
    public static class CreateTemplateRequest {
        private String name;
        private String description;
        private String defaultSubject;
        private String htmlContent;
        private String plainTextContent;
        private EmailTemplate.TemplateType templateType;
        private EmailTemplate.LayoutType layoutType;
        private String language;
        private Long createdByUserId;
        private String createdByName;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDefaultSubject() { return defaultSubject; }
        public void setDefaultSubject(String defaultSubject) { this.defaultSubject = defaultSubject; }
        public String getHtmlContent() { return htmlContent; }
        public void setHtmlContent(String htmlContent) { this.htmlContent = htmlContent; }
        public String getPlainTextContent() { return plainTextContent; }
        public void setPlainTextContent(String plainTextContent) { this.plainTextContent = plainTextContent; }
        public EmailTemplate.TemplateType getTemplateType() { return templateType; }
        public void setTemplateType(EmailTemplate.TemplateType templateType) { this.templateType = templateType; }
        public EmailTemplate.LayoutType getLayoutType() { return layoutType; }
        public void setLayoutType(EmailTemplate.LayoutType layoutType) { this.layoutType = layoutType; }
        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        public Long getCreatedByUserId() { return createdByUserId; }
        public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
        public String getCreatedByName() { return createdByName; }
        public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    }

    public static class UpdateTemplateRequest {
        private String name;
        private String description;
        private String defaultSubject;
        private String htmlContent;
        private String plainTextContent;
        private EmailTemplate.TemplateType templateType;
        private EmailTemplate.LayoutType layoutType;
        private Long modifiedByUserId;
        private String modifiedByName;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDefaultSubject() { return defaultSubject; }
        public void setDefaultSubject(String defaultSubject) { this.defaultSubject = defaultSubject; }
        public String getHtmlContent() { return htmlContent; }
        public void setHtmlContent(String htmlContent) { this.htmlContent = htmlContent; }
        public String getPlainTextContent() { return plainTextContent; }
        public void setPlainTextContent(String plainTextContent) { this.plainTextContent = plainTextContent; }
        public EmailTemplate.TemplateType getTemplateType() { return templateType; }
        public void setTemplateType(EmailTemplate.TemplateType templateType) { this.templateType = templateType; }
        public EmailTemplate.LayoutType getLayoutType() { return layoutType; }
        public void setLayoutType(EmailTemplate.LayoutType layoutType) { this.layoutType = layoutType; }
        public Long getModifiedByUserId() { return modifiedByUserId; }
        public void setModifiedByUserId(Long modifiedByUserId) { this.modifiedByUserId = modifiedByUserId; }
        public String getModifiedByName() { return modifiedByName; }
        public void setModifiedByName(String modifiedByName) { this.modifiedByName = modifiedByName; }
    }

    public static class TestEmailRequest {
        private String testEmail;
        private String testSubject;
        private Map<String, Object> testData;

        // Getters and setters
        public String getTestEmail() { return testEmail; }
        public void setTestEmail(String testEmail) { this.testEmail = testEmail; }
        public String getTestSubject() { return testSubject; }
        public void setTestSubject(String testSubject) { this.testSubject = testSubject; }
        public Map<String, Object> getTestData() { return testData; }
        public void setTestData(Map<String, Object> testData) { this.testData = testData; }
    }

    public static class DuplicateTemplateRequest {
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

    public static class CreateVersionRequest {
        private String versionNotes;
        private Long createdByUserId;
        private String createdByName;

        // Getters and setters
        public String getVersionNotes() { return versionNotes; }
        public void setVersionNotes(String versionNotes) { this.versionNotes = versionNotes; }
        public Long getCreatedByUserId() { return createdByUserId; }
        public void setCreatedByUserId(Long createdByUserId) { this.createdByUserId = createdByUserId; }
        public String getCreatedByName() { return createdByName; }
        public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    }

    public static class ImportTemplateRequest {
        private Map<String, Object> templateData;
        private Long importedByUserId;
        private String importedByName;

        // Getters and setters
        public Map<String, Object> getTemplateData() { return templateData; }
        public void setTemplateData(Map<String, Object> templateData) { this.templateData = templateData; }
        public Long getImportedByUserId() { return importedByUserId; }
        public void setImportedByUserId(Long importedByUserId) { this.importedByUserId = importedByUserId; }
        public String getImportedByName() { return importedByName; }
        public void setImportedByName(String importedByName) { this.importedByName = importedByName; }
    }
}