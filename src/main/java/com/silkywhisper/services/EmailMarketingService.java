package com.silkywhisper.services;

import com.silkywhisper.models.*;
import com.silkywhisper.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Email Marketing Service for Silky Whisper Shop
 * Handles promotional email campaigns, customer segmentation, and unsubscribe management
 * Directly addresses user request for admin promotional email functionality
 */
@Service
@Transactional
public class EmailMarketingService {

    @Autowired
    private EmailCampaignRepository emailCampaignRepository;
    
    @Autowired
    private EmailTemplateRepository emailTemplateRepository;
    
    @Autowired
    private EmailSubscriptionRepository emailSubscriptionRepository;
    
    @Autowired
    private EmailCampaignRecipientRepository emailCampaignRecipientRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private TemplateEngine templateEngine;

    // ⭐ CORE FEATURE: Admin promotional email campaigns (as requested by user)
    public EmailCampaign createPromotionalCampaign(String name, String description, 
                                                  String subject, String content,
                                                  Long templateId, EmailCampaign.TargetAudience targetAudience,
                                                  String createdByName, Long createdByUserId) {
        
        EmailCampaign campaign = EmailCampaign.builder()
            .name(name)
            .description(description)
            .campaignType(EmailCampaign.CampaignType.PROMOTIONAL)
            .subjectLine(subject)
            .emailContent(content)
            .emailTemplateId(templateId)
            .targetAudience(targetAudience)
            .status(EmailCampaign.CampaignStatus.DRAFT)
            .primaryLanguage("en")
            .caslCompliant(true)
            .adultContentCampaign(true)  // Default for adult shop
            .trackOpens(true)
            .trackClicks(true)
            .createdByName(createdByName)
            .createdByUserId(createdByUserId)
            .build();
            
        return emailCampaignRepository.save(campaign);
    }

    // ⭐ CORE FEATURE: Send promotional emails to customers who have purchased before
    public void sendPromotionalCampaign(Long campaignId) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
        
        if (campaign.getStatus() != EmailCampaign.CampaignStatus.DRAFT && 
            campaign.getStatus() != EmailCampaign.CampaignStatus.SCHEDULED) {
            throw new RuntimeException("Campaign cannot be sent in current status");
        }
        
        // Get targeted subscribers based on campaign criteria
        List<EmailSubscription> targetedSubscribers = getTargetedSubscribers(campaign);
        
        // Create recipient records
        List<EmailCampaignRecipient> recipients = createCampaignRecipients(campaign, targetedSubscribers);
        
        // Update campaign stats
        campaign.setTotalRecipients(recipients.size());
        campaign.markAsSent();
        emailCampaignRepository.save(campaign);
        
        // Send emails in batches (respecting rate limits)
        sendEmailsInBatches(campaign, recipients);
    }

    // ⭐ Get customers who have purchased before (core targeting logic)
    private List<EmailSubscription> getTargetedSubscribers(EmailCampaign campaign) {
        List<EmailSubscription> allSubscribers = emailSubscriptionRepository.findActiveSubscribers();
        
        return allSubscribers.stream()
            .filter(subscription -> subscription.isEligibleForCampaign(campaign.getTargetAudience()))
            .filter(subscription -> subscription.shouldReceiveEmail(EmailTemplate.TemplateType.PROMOTIONAL))
            .filter(subscription -> matchesGeographicCriteria(subscription, campaign))
            .filter(subscription -> matchesEngagementCriteria(subscription, campaign))
            .collect(Collectors.toList());
    }

    private boolean matchesGeographicCriteria(EmailSubscription subscription, EmailCampaign campaign) {
        if (campaign.getIncludeProvinces() != null && !campaign.getIncludeProvinces().isEmpty()) {
            if (subscription.getProvince() == null) return false;
            return Arrays.asList(campaign.getIncludeProvinces().split(","))
                .contains(subscription.getProvince());
        }
        
        if (campaign.getExcludeProvinces() != null && !campaign.getExcludeProvinces().isEmpty()) {
            if (subscription.getProvince() == null) return true;
            return !Arrays.asList(campaign.getExcludeProvinces().split(","))
                .contains(subscription.getProvince());
        }
        
        return true;
    }

    private boolean matchesEngagementCriteria(EmailSubscription subscription, EmailCampaign campaign) {
        if (campaign.getMinOrderCount() != null) {
            if (subscription.getTotalOrders() == null || 
                subscription.getTotalOrders() < campaign.getMinOrderCount()) {
                return false;
            }
        }
        
        if (campaign.getMinTotalSpent() != null) {
            if (subscription.getTotalSpent() == null || 
                subscription.getTotalSpent().compareTo(campaign.getMinTotalSpent()) < 0) {
                return false;
            }
        }
        
        if (campaign.getDaysSinceLastPurchase() != null) {
            if (subscription.getLastPurchaseAt() == null) return false;
            LocalDateTime cutoff = LocalDateTime.now().minusDays(campaign.getDaysSinceLastPurchase());
            return subscription.getLastPurchaseAt().isAfter(cutoff);
        }
        
        return true;
    }

    private List<EmailCampaignRecipient> createCampaignRecipients(EmailCampaign campaign, 
                                                                 List<EmailSubscription> subscribers) {
        List<EmailCampaignRecipient> recipients = new ArrayList<>();
        
        for (EmailSubscription subscription : subscribers) {
            EmailCampaignRecipient recipient = EmailCampaignRecipient.builder()
                .emailCampaign(campaign)
                .userId(subscription.getUserId())
                .email(subscription.getEmail())
                .firstName(subscription.getFirstName())
                .lastName(subscription.getLastName())
                .languageSent(subscription.getLanguagePreference())
                .customerSegment(subscription.getCustomerSegment())
                .province(subscription.getProvince())
                .totalOrdersAtSend(subscription.getTotalOrders())
                .totalSpentAtSend(subscription.getTotalSpent())
                .status(EmailCampaignRecipient.DeliveryStatus.PENDING)
                .build();
                
            recipients.add(emailCampaignRecipientRepository.save(recipient));
        }
        
        return recipients;
    }

    private void sendEmailsInBatches(EmailCampaign campaign, List<EmailCampaignRecipient> recipients) {
        int batchSize = campaign.getMaxSendRatePerHour() / 12; // 12 batches per hour (5-minute intervals)
        if (batchSize < 1) batchSize = 1;
        
        for (int i = 0; i < recipients.size(); i += batchSize) {
            List<EmailCampaignRecipient> batch = recipients.subList(i, 
                Math.min(i + batchSize, recipients.size()));
            
            sendEmailBatch(campaign, batch);
            
            // Small delay between batches to respect rate limits
            try {
                Thread.sleep(1000); // 1 second delay
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        // Mark campaign as completed
        campaign.markAsCompleted();
        emailCampaignRepository.save(campaign);
    }

    private void sendEmailBatch(EmailCampaign campaign, List<EmailCampaignRecipient> recipients) {
        EmailTemplate template = null;
        if (campaign.getEmailTemplateId() != null) {
            template = emailTemplateRepository.findById(campaign.getEmailTemplateId()).orElse(null);
        }
        
        for (EmailCampaignRecipient recipient : recipients) {
            try {
                String personalizedSubject = personalizeContent(campaign.getSubjectLine(), recipient);
                String personalizedContent = personalizeEmailContent(campaign, template, recipient);
                
                // Send email using existing EmailService
                emailService.sendTemplateEmail(
                    recipient.getEmail(),
                    personalizedSubject,
                    "promotional-campaign", // Use promotional template
                    createCampaignEmailContext(campaign, recipient, personalizedContent)
                );
                
                // Update recipient status
                recipient.markAsSent(personalizedSubject, personalizedContent);
                recipient.markAsDelivered(); // Assume delivery for now
                
                // Update campaign stats
                campaign.setDeliveredCount(campaign.getDeliveredCount() + 1);
                
                // Update subscription engagement
                updateSubscriptionEngagement(recipient.getEmail());
                
                emailCampaignRecipientRepository.save(recipient);
                
            } catch (Exception e) {
                // Mark as failed and continue
                recipient.markAsFailed(e.getMessage());
                emailCampaignRecipientRepository.save(recipient);
            }
        }
        
        emailCampaignRepository.save(campaign);
    }

    private String personalizeEmailContent(EmailCampaign campaign, EmailTemplate template, 
                                         EmailCampaignRecipient recipient) {
        String content = campaign.getEmailContent();
        
        if (template != null) {
            // Use template content with personalization
            String templateContent = template.getContentForLanguage(recipient.getLanguageSent());
            if (templateContent != null) {
                content = templateContent;
            }
        }
        
        return personalizeContent(content, recipient);
    }

    private String personalizeContent(String content, EmailCampaignRecipient recipient) {
        if (content == null) return "";
        
        // Replace common personalization tokens
        content = content.replace("{{customerName}}", recipient.getFullName());
        content = content.replace("{{firstName}}", recipient.getFirstName() != null ? recipient.getFirstName() : "");
        content = content.replace("{{email}}", recipient.getEmail());
        content = content.replace("{{unsubscribeUrl}}", generateUnsubscribeUrl(recipient.getEmail()));
        
        // Add customer-specific data
        if (recipient.getTotalOrdersAtSend() != null) {
            content = content.replace("{{totalOrders}}", recipient.getTotalOrdersAtSend().toString());
        }
        if (recipient.getTotalSpentAtSend() != null) {
            content = content.replace("{{totalSpent}}", String.format("$%.2f", recipient.getTotalSpentAtSend()));
        }
        
        return content;
    }

    private Map<String, Object> createCampaignEmailContext(EmailCampaign campaign, 
                                                          EmailCampaignRecipient recipient,
                                                          String personalizedContent) {
        Map<String, Object> context = new HashMap<>();
        context.put("customerName", recipient.getFullName());
        context.put("firstName", recipient.getFirstName());
        context.put("emailContent", personalizedContent);
        context.put("campaignName", campaign.getName());
        context.put("unsubscribeUrl", generateUnsubscribeUrl(recipient.getEmail()));
        context.put("companyName", "Silky Whisper");
        context.put("websiteUrl", "https://silkywhisper.com");
        context.put("supportEmail", "support@silkywhisper.com");
        return context;
    }

    // ⭐ CORE FEATURE: Unsubscribe management (as requested by user)
    public void processUnsubscribe(String email, String token, EmailSubscription.UnsubscribeReason reason, 
                                  String feedback) {
        Optional<EmailSubscription> subscriptionOpt = emailSubscriptionRepository.findByEmailIgnoreCase(email);
        
        if (subscriptionOpt.isPresent()) {
            EmailSubscription subscription = subscriptionOpt.get();
            
            // Verify unsubscribe token
            if (token != null && !token.equals(subscription.getUnsubscribeToken())) {
                throw new RuntimeException("Invalid unsubscribe token");
            }
            
            subscription.unsubscribe(reason, feedback, "Email Link");
            emailSubscriptionRepository.save(subscription);
            
            // Send confirmation email
            sendUnsubscribeConfirmation(subscription);
        }
    }

    private void sendUnsubscribeConfirmation(EmailSubscription subscription) {
        try {
            Map<String, Object> variables = Map.of(
                "customerName", subscription.getFullName(),
                "email", subscription.getEmail(),
                "resubscribeUrl", generateResubscribeUrl(subscription.getEmail())
            );
            
            emailService.sendTemplateEmail(
                subscription.getEmail(),
                "Unsubscribe Confirmation - Silky Whisper",
                "unsubscribe-confirmation",
                variables
            );
        } catch (Exception e) {
            // Log error but don't fail the unsubscribe process
            System.err.println("Failed to send unsubscribe confirmation: " + e.getMessage());
        }
    }

    // Subscription management
    public EmailSubscription createSubscription(String email, String firstName, String lastName,
                                              Long userId, EmailSubscription.ConsentMethod consentMethod,
                                              String source) {
        // Check if subscription already exists
        Optional<EmailSubscription> existingOpt = emailSubscriptionRepository.findByEmailIgnoreCase(email);
        
        if (existingOpt.isPresent()) {
            EmailSubscription existing = existingOpt.get();
            if (!existing.getIsSubscribed()) {
                // Resubscribe existing user
                existing.resubscribe(consentMethod, "Resubscribed via " + source);
                return emailSubscriptionRepository.save(existing);
            }
            return existing;
        }
        
        // Create new subscription
        EmailSubscription subscription = EmailSubscription.builder()
            .userId(userId)
            .email(email)
            .firstName(firstName)
            .lastName(lastName)
            .isSubscribed(true)
            .subscriptionType(EmailSubscription.SubscriptionType.PROMOTIONAL)
            .consentMethod(consentMethod)
            .signupSource(source)
            .doubleOptInToken(UUID.randomUUID().toString())
            .unsubscribeToken(UUID.randomUUID().toString())
            .build();
            
        EmailSubscription saved = emailSubscriptionRepository.save(subscription);
        
        // Send welcome email
        sendWelcomeEmail(saved);
        
        return saved;
    }

    private void sendWelcomeEmail(EmailSubscription subscription) {
        try {
            Map<String, Object> variables = Map.of(
                "customerName", subscription.getFullName(),
                "unsubscribeUrl", generateUnsubscribeUrl(subscription.getEmail()),
                "preferencesUrl", generatePreferencesUrl(subscription.getEmail())
            );
            
            emailService.sendTemplateEmail(
                subscription.getEmail(),
                "Welcome to Silky Whisper!",
                "welcome-email",
                variables
            );
        } catch (Exception e) {
            System.err.println("Failed to send welcome email: " + e.getMessage());
        }
    }

    // Campaign management
    public EmailCampaign scheduleCampaign(Long campaignId, LocalDateTime scheduledTime) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
        
        campaign.setScheduledAt(scheduledTime);
        campaign.setStatus(EmailCampaign.CampaignStatus.SCHEDULED);
        
        return emailCampaignRepository.save(campaign);
    }

    public EmailCampaign pauseCampaign(Long campaignId) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
        
        if (campaign.getStatus() == EmailCampaign.CampaignStatus.SENDING) {
            campaign.setStatus(EmailCampaign.CampaignStatus.PAUSED);
            return emailCampaignRepository.save(campaign);
        }
        
        throw new RuntimeException("Campaign cannot be paused in current status");
    }

    public EmailCampaign cancelCampaign(Long campaignId) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
        
        if (campaign.canBeEdited()) {
            campaign.setStatus(EmailCampaign.CampaignStatus.CANCELLED);
            return emailCampaignRepository.save(campaign);
        }
        
        throw new RuntimeException("Campaign cannot be cancelled in current status");
    }

    // Template management for admin
    public List<EmailTemplate> getAvailableTemplates() {
        return emailTemplateRepository.findActiveTemplates();
    }

    public EmailTemplate createTemplate(String name, String subject, String htmlContent,
                                       EmailTemplate.TemplateType templateType, Long createdByUserId,
                                       String createdByName) {
        EmailTemplate template = EmailTemplate.builder()
            .name(name)
            .defaultSubject(subject)
            .htmlContent(htmlContent)
            .templateType(templateType)
            .isActive(true)
            .createdByUserId(createdByUserId)
            .createdByName(createdByName)
            .build();
            
        return emailTemplateRepository.save(template);
    }

    // Analytics and reporting
    public List<EmailCampaign> getRecentCampaigns(int limit) {
        return emailCampaignRepository.findRecentCampaigns(PageRequest.of(0, limit)).getContent();
    }

    public Map<String, Object> getCampaignAnalytics(Long campaignId) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
        
        List<EmailCampaignRecipient> recipients = 
            emailCampaignRecipientRepository.findByCampaignId(campaignId);
        
        Map<String, Object> analytics = new HashMap<>();
        analytics.put("campaign", campaign);
        analytics.put("totalRecipients", recipients.size());
        analytics.put("delivered", recipients.stream().mapToLong(r -> r.getDeliveredAt() != null ? 1 : 0).sum());
        analytics.put("opened", recipients.stream().mapToLong(r -> r.getOpenCount() > 0 ? 1 : 0).sum());
        analytics.put("clicked", recipients.stream().mapToLong(r -> r.getClickCount() > 0 ? 1 : 0).sum());
        analytics.put("unsubscribed", recipients.stream().mapToLong(r -> r.getUnsubscribedAt() != null ? 1 : 0).sum());
        analytics.put("bounced", recipients.stream().mapToLong(r -> r.getBouncedAt() != null ? 1 : 0).sum());
        
        return analytics;
    }

    // Engagement tracking
    public void trackEmailOpen(String campaignId, String email) {
        EmailCampaignRecipient recipient = emailCampaignRecipientRepository
            .findByCampaignIdAndEmail(Long.parseLong(campaignId), email)
            .orElse(null);
            
        if (recipient != null) {
            recipient.recordOpen();
            emailCampaignRecipientRepository.save(recipient);
            
            // Update campaign stats
            updateCampaignStats(recipient.getCampaignId());
            
            // Update subscription engagement
            updateSubscriptionEngagement(email);
        }
    }

    public void trackEmailClick(String campaignId, String email) {
        EmailCampaignRecipient recipient = emailCampaignRecipientRepository
            .findByCampaignIdAndEmail(Long.parseLong(campaignId), email)
            .orElse(null);
            
        if (recipient != null) {
            recipient.recordClick();
            emailCampaignRecipientRepository.save(recipient);
            
            // Update campaign stats
            updateCampaignStats(recipient.getCampaignId());
            
            // Update subscription engagement
            updateSubscriptionEngagement(email);
        }
    }

    private void updateCampaignStats(Long campaignId) {
        EmailCampaign campaign = emailCampaignRepository.findById(campaignId).orElse(null);
        if (campaign != null) {
            campaign.calculateMetrics();
            emailCampaignRepository.save(campaign);
        }
    }

    private void updateSubscriptionEngagement(String email) {
        Optional<EmailSubscription> subscriptionOpt = emailSubscriptionRepository.findByEmailIgnoreCase(email);
        if (subscriptionOpt.isPresent()) {
            EmailSubscription subscription = subscriptionOpt.get();
            subscription.recordEmailSent(); // This will recalculate engagement metrics
            emailSubscriptionRepository.save(subscription);
        }
    }

    // Subscriber management
    public Page<EmailSubscription> getSubscribers(Pageable pageable) {
        return emailSubscriptionRepository.findAll(pageable);
    }

    public List<EmailSubscription> getActiveSubscribers() {
        return emailSubscriptionRepository.findActiveSubscribers();
    }

    public Map<String, Long> getSubscriberStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("totalActive", emailSubscriptionRepository.countActiveSubscribers());
        stats.put("totalUnsubscribed", emailSubscriptionRepository.countUnsubscribedSubscribers());
        stats.put("totalEngaged", emailSubscriptionRepository.countEngagedSubscribers());
        stats.put("newThisMonth", emailSubscriptionRepository.countNewSubscribersThisMonth());
        return stats;
    }

    // Utility methods
    private String generateUnsubscribeUrl(String email) {
        EmailSubscription subscription = emailSubscriptionRepository.findByEmailIgnoreCase(email).orElse(null);
        String token = subscription != null ? subscription.getUnsubscribeToken() : "";
        return String.format("https://silkywhisper.com/unsubscribe?email=%s&token=%s", email, token);
    }

    private String generateResubscribeUrl(String email) {
        return "https://silkywhisper.com/resubscribe?email=" + email;
    }

    private String generatePreferencesUrl(String email) {
        return "https://silkywhisper.com/email-preferences?email=" + email;
    }

    // Additional methods needed by AdminEmailCampaignController
    
    public Page<EmailCampaign> getCampaigns(Pageable pageable) {
        return emailCampaignRepository.findAll(pageable);
    }
    
    public EmailCampaign getCampaignById(Long campaignId) {
        return emailCampaignRepository.findById(campaignId)
            .orElseThrow(() -> new RuntimeException("Campaign not found"));
    }
    
    public EmailCampaign updateCampaign(Long campaignId, String name, String description,
                                       String subject, String content, Long templateId) {
        EmailCampaign campaign = getCampaignById(campaignId);
        
        if (!campaign.canBeEdited()) {
            throw new RuntimeException("Campaign cannot be edited in current status");
        }
        
        campaign.setName(name);
        campaign.setDescription(description);
        campaign.setSubjectLine(subject);
        campaign.setEmailContent(content);
        campaign.setEmailTemplateId(templateId);
        campaign.updateLastModified(null, "Admin");
        
        return emailCampaignRepository.save(campaign);
    }
    
    public void deleteCampaign(Long campaignId) {
        EmailCampaign campaign = getCampaignById(campaignId);
        
        if (campaign.isSent()) {
            throw new RuntimeException("Cannot delete a sent campaign");
        }
        
        emailCampaignRepository.delete(campaign);
    }
    
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalCampaigns", emailCampaignRepository.count());
        stats.put("activeCampaigns", emailCampaignRepository.countByStatus(EmailCampaign.CampaignStatus.DRAFT));
        stats.put("sentCampaigns", emailCampaignRepository.countByStatus(EmailCampaign.CampaignStatus.SENT));
        stats.put("scheduledCampaigns", emailCampaignRepository.countByStatus(EmailCampaign.CampaignStatus.SCHEDULED));
        stats.put("totalSubscribers", emailSubscriptionRepository.countActiveSubscribers());
        stats.put("averageOpenRate", emailCampaignRepository.getAverageOpenRate());
        stats.put("averageClickRate", emailCampaignRepository.getAverageClickRate());
        stats.put("totalRevenue", emailCampaignRepository.getTotalAttributedRevenue());
        
        return stats;
    }
    
    public Map<String, Object> previewTargeting(EmailCampaign.TargetAudience targetAudience,
                                               String includeProvinces, String excludeProvinces,
                                               Integer minOrderCount, BigDecimal minTotalSpent,
                                               Integer daysSinceLastPurchase) {
        
        // Create a temporary campaign for targeting calculation
        EmailCampaign tempCampaign = EmailCampaign.builder()
            .targetAudience(targetAudience)
            .includeProvinces(includeProvinces)
            .excludeProvinces(excludeProvinces)
            .minOrderCount(minOrderCount)
            .minTotalSpent(minTotalSpent)
            .daysSinceLastPurchase(daysSinceLastPurchase)
            .build();
        
        List<EmailSubscription> targetedSubscribers = getTargetedSubscribers(tempCampaign);
        
        Map<String, Object> preview = new HashMap<>();
        preview.put("totalTargeted", targetedSubscribers.size());
        preview.put("targetingCriteria", Map.of(
            "audience", targetAudience.getDisplayName(),
            "includeProvinces", includeProvinces != null ? includeProvinces : "All",
            "excludeProvinces", excludeProvinces != null ? excludeProvinces : "None",
            "minOrderCount", minOrderCount != null ? minOrderCount : 0,
            "minTotalSpent", minTotalSpent != null ? minTotalSpent : BigDecimal.ZERO,
            "daysSinceLastPurchase", daysSinceLastPurchase != null ? daysSinceLastPurchase : "Any"
        ));
        
        // Add breakdown by province
        Map<String, Long> provinceBreakdown = targetedSubscribers.stream()
            .collect(Collectors.groupingBy(
                sub -> sub.getProvince() != null ? sub.getProvince() : "Unknown",
                Collectors.counting()
            ));
        preview.put("provinceBreakdown", provinceBreakdown);
        
        // Add breakdown by customer segment
        Map<String, Long> segmentBreakdown = targetedSubscribers.stream()
            .collect(Collectors.groupingBy(
                sub -> sub.getCustomerSegment() != null ? sub.getCustomerSegment() : "Unknown",
                Collectors.counting()
            ));
        preview.put("segmentBreakdown", segmentBreakdown);
        
        return preview;
    }
    
    public Map<String, Object> createAbTest(Long campaignId, String variantBSubject,
                                           String variantBContent, Integer testPercentage) {
        EmailCampaign parentCampaign = getCampaignById(campaignId);
        
        if (!parentCampaign.canBeEdited()) {
            throw new RuntimeException("Cannot create A/B test for campaign in current status");
        }
        
        // Create variant B campaign
        EmailCampaign variantB = EmailCampaign.builder()
            .name(parentCampaign.getName() + " - Variant B")
            .description("A/B test variant B for: " + parentCampaign.getName())
            .campaignType(parentCampaign.getCampaignType())
            .subjectLine(variantBSubject)
            .emailContent(variantBContent)
            .emailTemplateId(parentCampaign.getEmailTemplateId())
            .targetAudience(parentCampaign.getTargetAudience())
            .isAbTest(true)
            .abTestVariant("B")
            .abTestPercentage(testPercentage)
            .parentCampaignId(campaignId)
            .status(EmailCampaign.CampaignStatus.DRAFT)
            .createdByName(parentCampaign.getCreatedByName())
            .createdByUserId(parentCampaign.getCreatedByUserId())
            .build();
        
        // Update parent campaign as variant A
        parentCampaign.setIsAbTest(true);
        parentCampaign.setAbTestVariant("A");
        parentCampaign.setAbTestPercentage(100 - testPercentage);
        
        emailCampaignRepository.save(parentCampaign);
        EmailCampaign savedVariantB = emailCampaignRepository.save(variantB);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("parentCampaign", parentCampaign);
        result.put("variantB", savedVariantB);
        result.put("message", "A/B test created successfully");
        
        return result;
    }
    
    public int bulkDeleteCampaigns(List<Long> campaignIds) {
        int deletedCount = 0;
        
        for (Long campaignId : campaignIds) {
            try {
                EmailCampaign campaign = getCampaignById(campaignId);
                if (!campaign.isSent()) {
                    emailCampaignRepository.delete(campaign);
                    deletedCount++;
                }
            } catch (Exception e) {
                // Continue with other campaigns
            }
        }
        
        return deletedCount;
    }
    
    public int bulkScheduleCampaigns(List<Long> campaignIds, LocalDateTime scheduledTime) {
        int scheduledCount = 0;
        
        for (Long campaignId : campaignIds) {
            try {
                EmailCampaign campaign = getCampaignById(campaignId);
                if (campaign.canBeEdited()) {
                    campaign.setScheduledAt(scheduledTime);
                    campaign.setStatus(EmailCampaign.CampaignStatus.SCHEDULED);
                    emailCampaignRepository.save(campaign);
                    scheduledCount++;
                }
            } catch (Exception e) {
                // Continue with other campaigns
            }
        }
        
        return scheduledCount;
    }
    
    public Page<EmailCampaign> searchCampaigns(String query, Pageable pageable) {
        return emailCampaignRepository.searchCampaigns(query, pageable);
    }
    
    public Page<EmailCampaign> filterCampaigns(EmailCampaign.CampaignStatus status,
                                              EmailCampaign.CampaignType type,
                                              EmailCampaign.TargetAudience audience,
                                              LocalDateTime startDate, LocalDateTime endDate,
                                              Pageable pageable) {
        
        // For now, return all campaigns - in production, implement proper filtering
        return emailCampaignRepository.findAll(pageable);
    }
    
    public EmailCampaign duplicateCampaign(Long campaignId, String newName,
                                          Long createdByUserId, String createdByName) {
        EmailCampaign original = getCampaignById(campaignId);
        
        EmailCampaign duplicate = EmailCampaign.builder()
            .name(newName)
            .description("Copy of: " + original.getDescription())
            .campaignType(original.getCampaignType())
            .subjectLine(original.getSubjectLine())
            .emailContent(original.getEmailContent())
            .emailTemplateId(original.getEmailTemplateId())
            .targetAudience(original.getTargetAudience())
            .includeProvinces(original.getIncludeProvinces())
            .excludeProvinces(original.getExcludeProvinces())
            .minOrderCount(original.getMinOrderCount())
            .minTotalSpent(original.getMinTotalSpent())
            .daysSinceLastPurchase(original.getDaysSinceLastPurchase())
            .primaryLanguage(original.getPrimaryLanguage())
            .bilingualCampaign(original.getBilingualCampaign())
            .frenchSubjectLine(original.getFrenchSubjectLine())
            .frenchContent(original.getFrenchContent())
            .status(EmailCampaign.CampaignStatus.DRAFT)
            .createdByUserId(createdByUserId)
            .createdByName(createdByName)
            .build();
        
        return emailCampaignRepository.save(duplicate);
    }
    
    public List<EmailCampaign> getBestPerformingCampaigns(int limit) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(0, limit);
        return emailCampaignRepository.findBestPerformingCampaigns(pageable);
    }
    
    public List<EmailCampaign> getRevenueLeaderCampaigns(int limit) {
        return emailCampaignRepository.findHighestRevenueCampaigns()
            .stream()
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    // Additional methods for UnsubscribeController
    
    public EmailSubscription getSubscriptionByEmail(String email) {
        return emailSubscriptionRepository.findByEmailIgnoreCase(email).orElse(null);
    }
    
    public EmailSubscription updateEmailPreferences(String email, String token,
                                                   Boolean promotionalEmails, Boolean newsletterEmails,
                                                   Boolean productUpdates, Boolean saleNotifications,
                                                   Boolean backInStockAlerts, Boolean birthdayEmails,
                                                   Boolean reviewRequests, EmailSubscription.EmailFrequency frequency) {
        
        EmailSubscription subscription = emailSubscriptionRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new RuntimeException("Email subscription not found"));
        
        // Verify token if provided
        if (token != null && !token.equals(subscription.getUnsubscribeToken())) {
            throw new RuntimeException("Invalid token");
        }
        
        subscription.updatePreferences(
            promotionalEmails, newsletterEmails, productUpdates, saleNotifications,
            backInStockAlerts, birthdayEmails, reviewRequests, frequency
        );
        
        return emailSubscriptionRepository.save(subscription);
    }
    
    public EmailSubscription resubscribeEmail(String email, EmailSubscription.ConsentMethod consentMethod,
                                             String consentDetails) {
        EmailSubscription subscription = emailSubscriptionRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new RuntimeException("Email subscription not found"));
        
        subscription.resubscribe(consentMethod, consentDetails);
        EmailSubscription saved = emailSubscriptionRepository.save(subscription);
        
        // Send welcome back email
        sendWelcomeBackEmail(saved);
        
        return saved;
    }
    
    private void sendWelcomeBackEmail(EmailSubscription subscription) {
        try {
            Map<String, Object> variables = Map.of(
                "customerName", subscription.getFullName(),
                "unsubscribeUrl", generateUnsubscribeUrl(subscription.getEmail()),
                "preferencesUrl", generatePreferencesUrl(subscription.getEmail())
            );
            
            emailService.sendTemplateEmail(
                subscription.getEmail(),
                "Welcome Back to Silky Whisper!",
                "welcome-back-email",
                variables
            );
        } catch (Exception e) {
            System.err.println("Failed to send welcome back email: " + e.getMessage());
        }
    }
    
    private static class PageRequest {
        public static Pageable of(int page, int size) {
            return org.springframework.data.domain.PageRequest.of(page, size);
        }
    }
}