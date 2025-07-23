package com.silkywhisper.repositories;

import com.silkywhisper.models.EmailTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for EmailTemplate entity
 */
@Repository
public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Long> {

    // Basic queries
    List<EmailTemplate> findByIsActiveTrue();
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.isActive = true ORDER BY et.name")
    List<EmailTemplate> findActiveTemplates();
    
    List<EmailTemplate> findByTemplateType(EmailTemplate.TemplateType templateType);
    
    Optional<EmailTemplate> findByNameIgnoreCase(String name);
    
    // Template management
    @Query("SELECT et FROM EmailTemplate et WHERE et.isActive = true AND et.isArchived = false")
    List<EmailTemplate> findAvailableTemplates();
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.isDefault = true AND et.templateType = :templateType")
    Optional<EmailTemplate> findDefaultTemplateByType(@Param("templateType") EmailTemplate.TemplateType templateType);
    
    List<EmailTemplate> findByIsSystemTemplateTrue();
    
    List<EmailTemplate> findByCreatedByUserId(Long userId);
    
    // Language support
    List<EmailTemplate> findByLanguage(String language);
    
    List<EmailTemplate> findByBilingualSupportTrue();
    
    // Search and filtering
    @Query("SELECT et FROM EmailTemplate et WHERE " +
           "LOWER(et.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(et.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(et.defaultSubject) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<EmailTemplate> searchTemplates(@Param("searchTerm") String searchTerm, Pageable pageable);
    
    // Performance and analytics
    @Query("SELECT et FROM EmailTemplate et WHERE et.usageCount > 0 ORDER BY et.usageCount DESC")
    List<EmailTemplate> findMostUsedTemplates(Pageable pageable);
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.averageOpenRate IS NOT NULL ORDER BY et.averageOpenRate DESC")
    List<EmailTemplate> findBestPerformingTemplates(Pageable pageable);
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.lastUsedAt IS NOT NULL ORDER BY et.lastUsedAt DESC")
    List<EmailTemplate> findRecentlyUsedTemplates(Pageable pageable);
    
    // Template versions
    List<EmailTemplate> findByParentTemplateId(Long parentTemplateId);
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.parentTemplateId IS NULL ORDER BY et.name")
    List<EmailTemplate> findRootTemplates();
    
    // Content validation
    @Query("SELECT et FROM EmailTemplate et WHERE et.includesUnsubscribeLink = false AND et.templateType != 'TRANSACTIONAL'")
    List<EmailTemplate> findTemplatesWithoutUnsubscribeLink();
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.caslCompliant = false")
    List<EmailTemplate> findNonCompliantTemplates();
    
    // Statistics
    @Query("SELECT COUNT(et) FROM EmailTemplate et WHERE et.isActive = true")
    Long countActiveTemplates();
    
    @Query("SELECT COUNT(et) FROM EmailTemplate et WHERE et.isArchived = true")
    Long countArchivedTemplates();
    
    @Query("SELECT et.templateType, COUNT(et) FROM EmailTemplate et WHERE et.isActive = true GROUP BY et.templateType")
    List<Object[]> getTemplateTypeStats();
    
    @Query("SELECT et.language, COUNT(et) FROM EmailTemplate et WHERE et.isActive = true GROUP BY et.language")
    List<Object[]> getLanguageStats();
    
    // Maintenance queries
    @Query("SELECT et FROM EmailTemplate et WHERE et.lastUsedAt < :cutoffDate OR et.lastUsedAt IS NULL")
    List<EmailTemplate> findUnusedTemplates(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.isActive = true AND et.htmlContent IS NULL")
    List<EmailTemplate> findIncompleteTemplates();
    
    // Admin queries
    @Query("SELECT et FROM EmailTemplate et WHERE et.createdAt >= :startDate ORDER BY et.createdAt DESC")
    List<EmailTemplate> findTemplatesCreatedSince(@Param("startDate") LocalDateTime startDate);
    
    @Query("SELECT et FROM EmailTemplate et WHERE et.lastModifiedAt >= :startDate ORDER BY et.lastModifiedAt DESC")
    List<EmailTemplate> findRecentlyModifiedTemplates(@Param("startDate") LocalDateTime startDate);
    
    // Custom business logic
    @Query("SELECT et FROM EmailTemplate et WHERE " +
           "et.isActive = true AND " +
           "et.adultContentTemplate = :isAdultContent AND " +
           "et.templateType = :templateType")
    List<EmailTemplate> findTemplatesForContentType(@Param("isAdultContent") Boolean isAdultContent, 
                                                   @Param("templateType") EmailTemplate.TemplateType templateType);
    
    @Query("SELECT et FROM EmailTemplate et WHERE " +
           "et.isActive = true AND " +
           "et.isReadyForUse = true AND " +
           "(:language IS NULL OR et.language = :language OR et.bilingualSupport = true)")
    List<EmailTemplate> findUsableTemplates(@Param("language") String language);
}