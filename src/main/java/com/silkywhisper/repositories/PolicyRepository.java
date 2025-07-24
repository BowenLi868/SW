package com.silkywhisper.repositories;

import com.silkywhisper.models.Policy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Policy entity operations
 */
@Repository
public interface PolicyRepository extends JpaRepository<Policy, Long> {

    // Basic policy queries
    Optional<Policy> findBySlug(String slug);
    
    List<Policy> findByIsActiveTrueOrderByDisplayOrderAsc();
    
    List<Policy> findByPolicyTypeAndIsActiveTrue(Policy.PolicyType policyType);
    
    Optional<Policy> findByPolicyTypeAndIsActiveTrue(Policy.PolicyType policyType);

    // Footer menu queries
    @Query("SELECT p FROM Policy p WHERE p.showInFooter = true AND p.isActive = true " +
           "ORDER BY p.footerSection ASC, p.footerOrder ASC, p.title ASC")
    List<Policy> findPoliciesForFooter();
    
    @Query("SELECT p FROM Policy p WHERE p.showInFooter = true AND p.isActive = true " +
           "AND p.footerSection = :section ORDER BY p.footerOrder ASC, p.title ASC")
    List<Policy> findPoliciesForFooterSection(@Param("section") String section);
    
    @Query("SELECT DISTINCT p.footerSection FROM Policy p WHERE p.showInFooter = true " +
           "AND p.isActive = true AND p.footerSection IS NOT NULL " +
           "ORDER BY p.footerSection ASC")
    List<String> findDistinctFooterSections();

    // Compliance and legal queries
    @Query("SELECT p FROM Policy p WHERE p.isRequiredAcceptance = true AND p.isActive = true")
    List<Policy> findRequiredAcceptancePolicies();
    
    @Query("SELECT p FROM Policy p WHERE p.appliesToProvince IS NULL OR " +
           "p.appliesToProvince LIKE CONCAT('%', :province, '%') AND p.isActive = true")
    List<Policy> findPoliciesApplicableToProvince(@Param("province") String province);

    // Review and maintenance queries
    @Query("SELECT p FROM Policy p WHERE p.nextReviewDate IS NOT NULL AND " +
           "p.nextReviewDate <= :date AND p.isActive = true")
    List<Policy> findPoliciesNeedingReview(@Param("date") LocalDate date);
    
    @Query("SELECT p FROM Policy p WHERE p.lastReviewDate IS NULL OR " +
           "p.lastReviewDate < :cutoffDate AND p.isActive = true")
    List<Policy> findPoliciesNotReviewedSince(@Param("cutoffDate") LocalDate cutoffDate);

    // Effective date queries
    @Query("SELECT p FROM Policy p WHERE p.effectiveDate IS NULL OR " +
           "p.effectiveDate <= :date AND p.isActive = true")
    List<Policy> findEffectivePolicies(@Param("date") LocalDate date);
    
    @Query("SELECT p FROM Policy p WHERE p.effectiveDate > :date AND p.isActive = true")
    List<Policy> findFuturePolicies(@Param("date") LocalDate date);

    // Policy type queries
    @Query("SELECT p FROM Policy p WHERE p.policyType IN :types AND p.isActive = true " +
           "ORDER BY p.displayOrder ASC")
    List<Policy> findByPolicyTypes(@Param("types") List<Policy.PolicyType> types);

    // Search and content queries
    @Query("SELECT p FROM Policy p WHERE " +
           "(LOWER(p.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.titleFr) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.content) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.contentFr) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.summary) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.summaryFr) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) " +
           "AND p.isActive = true ORDER BY p.displayOrder ASC")
    List<Policy> searchPolicies(@Param("searchTerm") String searchTerm);

    // Analytics and reporting
    @Query("SELECT p.policyType, COUNT(p) FROM Policy p WHERE p.isActive = true " +
           "GROUP BY p.policyType ORDER BY COUNT(p) DESC")
    List<Object[]> getPolicyCountByType();
    
    @Query("SELECT COUNT(p) FROM Policy p WHERE p.isActive = true")
    Long countActivePolicies();
    
    @Query("SELECT COUNT(p) FROM Policy p WHERE p.isActive = false")
    Long countInactivePolicies();

    // Content management queries
    @Query("SELECT p FROM Policy p WHERE p.content IS NULL OR p.content = '' " +
           "AND p.isActive = true")
    List<Policy> findPoliciesWithoutContent();
    
    @Query("SELECT p FROM Policy p WHERE (p.contentFr IS NULL OR p.contentFr = '') " +
           "AND p.isActive = true")
    List<Policy> findPoliciesWithoutFrenchContent();

    // Bulk operations for admin
    @Query("SELECT p FROM Policy p ORDER BY p.policyType ASC, p.displayOrder ASC")
    List<Policy> findAllForAdmin();
    
    @Query("SELECT p FROM Policy p WHERE p.isActive = :active " +
           "ORDER BY p.policyType ASC, p.displayOrder ASC")
    List<Policy> findByActiveStatus(@Param("active") Boolean active);

    // Recent updates
    @Query("SELECT p FROM Policy p WHERE p.updatedAt >= :since AND p.isActive = true " +
           "ORDER BY p.updatedAt DESC")
    List<Policy> findRecentlyUpdated(@Param("since") java.time.LocalDateTime since);

    // Legal and operational policy separation
    @Query("SELECT p FROM Policy p WHERE p.policyType IN " +
           "('PRIVACY_POLICY', 'TERMS_OF_SERVICE', 'ADULT_CONTENT_POLICY', " +
           "'GDPR_POLICY', 'CASL_POLICY', 'PIPEDA_POLICY') " +
           "AND p.isActive = true ORDER BY p.displayOrder ASC")
    List<Policy> findLegalPolicies();
    
    @Query("SELECT p FROM Policy p WHERE p.policyType IN " +
           "('RETURN_POLICY', 'DELIVERY_POLICY', 'SHIPPING_POLICY', " +
           "'PAYMENT_POLICY', 'REFUND_POLICY') " +
           "AND p.isActive = true ORDER BY p.displayOrder ASC")
    List<Policy> findOperationalPolicies();
}