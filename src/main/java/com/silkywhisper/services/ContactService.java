package com.silkywhisper.services;

import com.silkywhisper.models.ContactMessage;
import com.silkywhisper.repositories.ContactMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service class for Contact/Support system with email functionality
 * Provides comprehensive customer support ticketing and management
 */
@Service
@Transactional
public class ContactService {

    @Autowired
    private ContactMessageRepository contactMessageRepository;

    @Autowired
    private EmailService emailService;

    // ⭐ Core contact message creation
    public ContactMessage createContactMessage(ContactMessage message) {
        // Set default values
        if (message.getPriority() == null) {
            message.setPriority(determinePriority(message));
        }
        
        // Auto-detect language preference
        if (message.getPreferredLanguage() == null) {
            message.setPreferredLanguage(detectLanguage(message.getMessage()));
        }
        
        // Check for registered user
        if (message.getUserId() != null) {
            message.setIsRegisteredUser(true);
        }
        
        // Save the message
        ContactMessage savedMessage = contactMessageRepository.save(message);
        
        // Send auto-response email
        sendAutoResponse(savedMessage);
        
        // Notify admin if high priority
        if (savedMessage.isHighPriority()) {
            notifyAdminOfHighPriorityMessage(savedMessage);
        }
        
        return savedMessage;
    }

    // ⭐ Email functionality - Auto-response
    private void sendAutoResponse(ContactMessage message) {
        try {
            String subject = message.getPreferredLanguage().equals("fr") 
                ? "Merci pour votre message - Silky Whisper"
                : "Thank you for contacting us - Silky Whisper";
            
            String template = message.getPreferredLanguage().equals("fr") 
                ? "contact-auto-response-fr" 
                : "contact-auto-response-en";
                
            emailService.sendTemplateEmail(
                message.getEmail(),
                subject,
                template,
                createEmailContext(message)
            );
            
            // Mark as sent
            message.setAutoResponseSent(true);
            contactMessageRepository.save(message);
            
        } catch (Exception e) {
            // Log error but don't fail the contact creation
            System.err.println("Failed to send auto-response: " + e.getMessage());
        }
    }

    // ⭐ Admin notification for high priority messages
    private void notifyAdminOfHighPriorityMessage(ContactMessage message) {
        try {
            emailService.sendAdminNotification(
                "New High Priority Contact Message",
                "admin-high-priority-notification",
                createAdminEmailContext(message)
            );
        } catch (Exception e) {
            System.err.println("Failed to send admin notification: " + e.getMessage());
        }
    }

    // Message management
    public Optional<ContactMessage> findById(Long id) {
        return contactMessageRepository.findById(id);
    }

    public Page<ContactMessage> findAllMessages(Pageable pageable) {
        return contactMessageRepository.findAll(pageable);
    }

    // ⭐ Support ticket management
    public List<ContactMessage> findNewMessages() {
        return contactMessageRepository.findNewMessagesOrderedByPriority();
    }

    public List<ContactMessage> findActiveMessages() {
        return contactMessageRepository.findActiveMessages();
    }

    public List<ContactMessage> findUnassignedMessages() {
        return contactMessageRepository.findUnassignedMessages();
    }

    public List<ContactMessage> findHighPriorityActiveMessages() {
        return contactMessageRepository.findHighPriorityActiveMessages();
    }

    // Assignment and workflow
    public ContactMessage assignMessage(Long messageId, Long userId, String userName) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.assignTo(userId, userName);
        return contactMessageRepository.save(message);
    }

    public ContactMessage respondToMessage(Long messageId, String response, Long responderId) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.setResponse(response);
        message.markFirstResponse();
        
        ContactMessage savedMessage = contactMessageRepository.save(message);
        
        // Send response email to customer
        sendResponseEmail(savedMessage);
        
        return savedMessage;
    }

    public ContactMessage resolveMessage(Long messageId, String resolutionSummary) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.resolve(resolutionSummary);
        ContactMessage savedMessage = contactMessageRepository.save(message);
        
        // Send satisfaction survey
        sendSatisfactionSurvey(savedMessage);
        
        return savedMessage;
    }

    public ContactMessage closeMessage(Long messageId) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.close();
        return contactMessageRepository.save(message);
    }

    // ⭐ Email functionality - Response to customer
    private void sendResponseEmail(ContactMessage message) {
        try {
            String subject = String.format("Re: %s - Silky Whisper Support", message.getSubject());
            
            String template = message.getPreferredLanguage().equals("fr")
                ? "contact-response-fr"
                : "contact-response-en";
            
            emailService.sendTemplateEmail(
                message.getEmail(),
                subject,
                template,
                createResponseEmailContext(message)
            );
            
            message.setEmailSent(true);
            message.setEmailSentAt(LocalDateTime.now());
            contactMessageRepository.save(message);
            
        } catch (Exception e) {
            System.err.println("Failed to send response email: " + e.getMessage());
        }
    }

    // ⭐ Customer satisfaction survey
    private void sendSatisfactionSurvey(ContactMessage message) {
        try {
            String subject = message.getPreferredLanguage().equals("fr")
                ? "Comment était notre service? - Silky Whisper"
                : "How was our service? - Silky Whisper";
            
            String template = message.getPreferredLanguage().equals("fr")
                ? "satisfaction-survey-fr"
                : "satisfaction-survey-en";
            
            emailService.sendTemplateEmail(
                message.getEmail(),
                subject,
                template,
                createSurveyEmailContext(message)
            );
            
            message.requestFeedback();
            contactMessageRepository.save(message);
            
        } catch (Exception e) {
            System.err.println("Failed to send satisfaction survey: " + e.getMessage());
        }
    }

    // Customer interactions
    public List<ContactMessage> findMessagesByEmail(String email) {
        return contactMessageRepository.findByEmail(email);
    }

    public List<ContactMessage> findMessagesByUserId(Long userId) {
        return contactMessageRepository.findByUserId(userId);
    }

    // Search and filtering
    public Page<ContactMessage> searchMessages(String searchTerm, Pageable pageable) {
        return contactMessageRepository.searchMessages(searchTerm, pageable);
    }

    public List<ContactMessage> findByMessageType(ContactMessage.MessageType messageType) {
        return contactMessageRepository.findByMessageType(messageType);
    }

    public List<ContactMessage> findByStatus(ContactMessage.Status status) {
        return contactMessageRepository.findByStatus(status);
    }

    // SLA and performance tracking
    public List<ContactMessage> findOverdueMessages() {
        LocalDateTime now = LocalDateTime.now();
        return contactMessageRepository.findOverdueMessages(
            now.minusHours(1),  // Urgent
            now.minusHours(4),  // High
            now.minusHours(24), // Medium
            now.minusHours(72)  // Low
        );
    }

    public Double getAverageResponseTime(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return contactMessageRepository.getAverageResponseTimeHours(startDate);
    }

    // Language support
    public List<ContactMessage> findMessagesRequiringFrenchResponse() {
        return contactMessageRepository.findMessagesRequiringFrenchResponse();
    }

    // Spam detection
    public List<ContactMessage> findPotentialSpamMessages() {
        return contactMessageRepository.findPotentialSpamMessages(new java.math.BigDecimal("50"));
    }

    public ContactMessage markAsSpam(Long messageId) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.markAsSpam();
        return contactMessageRepository.save(message);
    }

    // Analytics and reporting
    public List<Object[]> getMessageTypeStats(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return contactMessageRepository.getMessageTypeStats(startDate);
    }

    public List<Object[]> getStatusStats(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return contactMessageRepository.getStatusStats(startDate);
    }

    public List<Object[]> getDailyMessageStats(LocalDateTime startDate, LocalDateTime endDate) {
        return contactMessageRepository.getDailyMessageStats(startDate, endDate);
    }

    public List<Object[]> getAgentPerformanceStats(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return contactMessageRepository.getAgentPerformanceStats(startDate);
    }

    // Customer satisfaction
    public ContactMessage addCustomerFeedback(Long messageId, int score, String feedback) {
        ContactMessage message = contactMessageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Message not found"));
        
        message.addCustomerFeedback(score, feedback);
        return contactMessageRepository.save(message);
    }

    public Double getAverageSatisfactionScore(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return contactMessageRepository.getAverageSatisfactionScore(startDate);
    }

    // Privacy and compliance
    public List<ContactMessage> findMessagesWithExpiredRetention() {
        return contactMessageRepository.findMessagesWithExpiredRetention(LocalDateTime.now());
    }

    public void processDataRetentionExpiry() {
        List<ContactMessage> expiredMessages = findMessagesWithExpiredRetention();
        
        for (ContactMessage message : expiredMessages) {
            // Anonymize message data for PIPEDA compliance
            message.setName("Deleted User");
            message.setEmail("deleted_" + message.getId() + "@deleted.com");
            message.setPhone(null);
            message.setMessage("Message content deleted due to data retention policy");
            
            contactMessageRepository.save(message);
        }
    }

    // Utility methods
    private ContactMessage.Priority determinePriority(ContactMessage message) {
        // Auto-determine priority based on message type and content
        if (message.getMessageType() == ContactMessage.MessageType.COMPLAINT ||
            message.getMessageType() == ContactMessage.MessageType.BILLING_QUESTION) {
            return ContactMessage.Priority.HIGH;
        }
        
        if (message.getMessage() != null) {
            String lowerMessage = message.getMessage().toLowerCase();
            if (lowerMessage.contains("urgent") || lowerMessage.contains("asap") ||
                lowerMessage.contains("immediately") || lowerMessage.contains("emergency")) {
                return ContactMessage.Priority.URGENT;
            }
        }
        
        return ContactMessage.Priority.MEDIUM;
    }

    private String detectLanguage(String text) {
        if (text == null) return "en";
        
        // Simple French detection - in production, use proper language detection
        String lowerText = text.toLowerCase();
        if (lowerText.contains("bonjour") || lowerText.contains("merci") ||
            lowerText.contains("français") || lowerText.contains("québec")) {
            return "fr";
        }
        
        return "en";
    }

    private java.util.Map<String, Object> createEmailContext(ContactMessage message) {
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("customerName", message.getName());
        context.put("messageType", message.getMessageType().getDisplayName());
        context.put("referenceNumber", "SW-" + message.getId());
        context.put("expectedResponse", message.getResponseDeadline());
        return context;
    }

    private java.util.Map<String, Object> createAdminEmailContext(ContactMessage message) {
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("messageId", message.getId());
        context.put("customerName", message.getName());
        context.put("customerEmail", message.getEmail());
        context.put("messageType", message.getMessageType().getDisplayName());
        context.put("priority", message.getPriority().getDisplayName());
        context.put("subject", message.getSubject());
        context.put("message", message.getMessage());
        return context;
    }

    private java.util.Map<String, Object> createResponseEmailContext(ContactMessage message) {
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("customerName", message.getName());
        context.put("originalMessage", message.getMessage());
        context.put("response", message.getResponse());
        context.put("agentName", message.getAssignedToName());
        context.put("referenceNumber", "SW-" + message.getId());
        return context;
    }

    private java.util.Map<String, Object> createSurveyEmailContext(ContactMessage message) {
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("customerName", message.getName());
        context.put("messageId", message.getId());
        context.put("surveyUrl", generateSurveyUrl(message.getId()));
        return context;
    }

    private String generateSurveyUrl(Long messageId) {
        return "https://silkywhisper.com/support/survey/" + messageId;
    }
}