package com.silkywhisper.services;

import com.silkywhisper.models.FAQ;
import com.silkywhisper.repositories.FAQRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * FAQ Service for Silky Whisper Shop
 * Manages frequently asked questions with categories and bilingual support
 */
@Service
@Transactional
public class FAQService {

    @Autowired
    private FAQRepository faqRepository;

    // ⭐ CORE FEATURE: Get FAQ by ID and increment view count
    public FAQ findById(Long id) {
        FAQ faq = faqRepository.findById(id).orElse(null);
        if (faq != null && faq.getIsActive()) {
            faqRepository.incrementViewCount(id);
            return faq;
        }
        return null;
    }

    // Get all active FAQs
    public List<FAQ> findAllActive() {
        return faqRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
    }

    // ⭐ Get FAQs by category
    public List<FAQ> findByCategory(FAQ.FAQCategory category) {
        return faqRepository.findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(category);
    }

    // Get FAQs by category with pagination
    public Page<FAQ> findByCategory(FAQ.FAQCategory category, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return faqRepository.findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(category, pageable);
    }

    // ⭐ Get featured FAQs for homepage
    public List<FAQ> getFeaturedFAQs(int limit) {
        return faqRepository.findByIsFeaturedTrueAndIsActiveTrueOrderByDisplayOrderAsc()
            .stream()
            .limit(limit)
            .collect(Collectors.toList());
    }

    // ⭐ CORE FEATURE: Search FAQs
    public Page<FAQ> searchFAQs(String searchTerm, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return faqRepository.searchFAQs(searchTerm, pageable);
    }

    // Get FAQs applicable to specific province
    public List<FAQ> findFAQsForProvince(String province) {
        return faqRepository.findFAQsApplicableToProvince(province);
    }

    // Get most viewed FAQs
    public List<FAQ> getMostViewedFAQs(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return faqRepository.findMostViewedFAQs(pageable);
    }

    // Get most helpful FAQs
    public List<FAQ> getMostHelpfulFAQs(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return faqRepository.findMostHelpfulFAQs(pageable);
    }

    // ⭐ Get FAQ categories with counts
    public Map<FAQ.FAQCategory, Long> getCategoriesWithCounts() {
        List<Object[]> results = faqRepository.getFAQCountByCategory();
        Map<FAQ.FAQCategory, Long> categoryStats = new HashMap<>();
        
        for (Object[] result : results) {
            FAQ.FAQCategory category = (FAQ.FAQCategory) result[0];
            Long count = (Long) result[1];
            categoryStats.put(category, count);
        }
        
        return categoryStats;
    }

    // Get active categories
    public List<FAQ.FAQCategory> getActiveCategories() {
        return faqRepository.findActiveCategories();
    }

    // Get related FAQs
    public List<FAQ> getRelatedFAQs(FAQ faq, int limit) {
        List<Long> relatedIds = faq.getRelatedFaqIdsList();
        if (relatedIds.isEmpty()) {
            // If no specific related FAQs, return FAQs from same category
            return faqRepository.findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(faq.getCategory())
                .stream()
                .filter(f -> !f.getId().equals(faq.getId()))
                .limit(limit)
                .collect(Collectors.toList());
        }
        
        return faqRepository.findRelatedFAQs(relatedIds)
            .stream()
            .limit(limit)
            .collect(Collectors.toList());
    }

    // Mark FAQ as helpful
    public void markAsHelpful(Long faqId) {
        faqRepository.incrementHelpfulCount(faqId);
    }

    // Mark FAQ as not helpful
    public void markAsNotHelpful(Long faqId) {
        faqRepository.incrementNotHelpfulCount(faqId);
    }

    // Get FAQs by tag
    public List<FAQ> findByTag(String tag) {
        return faqRepository.findByTag(tag);
    }

    // Get all tags
    public List<String> getAllTags() {
        return faqRepository.findAllTags();
    }

    // Create standard FAQ entries
    public void createStandardFAQs() {
        createGeneralFAQs();
        createOrderingFAQs();
        createShippingFAQs();
        createReturnsFAQs();
        createProductFAQs();
        createAgeVerificationFAQs();
        createPrivacyFAQs();
        createCanadianComplianceFAQs();
    }

    // ⭐ Create General FAQs
    private void createGeneralFAQs() {
        saveFAQ(FAQ.builder()
            .question("What is Silky Whisper Shop?")
            .questionFr("Qu'est-ce que Silky Whisper Shop?")
            .answer("Silky Whisper Shop is Canada's premier online destination for adult lifestyle products, intimate apparel, and wellness items. We provide a discreet, safe, and professional shopping experience for adults across Canada.")
            .answerFr("Silky Whisper Shop est la première destination en ligne du Canada pour les produits de style de vie pour adultes, les vêtements intimes et les articles de bien-être. Nous offrons une expérience d'achat discrète, sûre et professionnelle pour les adultes partout au Canada.")
            .category(FAQ.FAQCategory.GENERAL)
            .isFeatured(true)
            .displayOrder(1)
            .keywords("about, company, canada, adult, products")
            .tags("general, about-us, canada")
            .build());

        saveFAQ(FAQ.builder()
            .question("Do you ship across Canada?")
            .questionFr("Livrez-vous partout au Canada?")
            .answer("Yes! We ship to all provinces and territories across Canada with fast, discreet packaging. Shipping times vary by location, with most orders arriving within 3-7 business days.")
            .answerFr("Oui! Nous livrons dans toutes les provinces et territoires du Canada avec un emballage rapide et discret. Les délais de livraison varient selon l'emplacement, la plupart des commandes arrivant dans les 3 à 7 jours ouvrables.")
            .category(FAQ.FAQCategory.GENERAL)
            .isFeatured(true)
            .displayOrder(2)
            .keywords("shipping, canada, provinces, territories, delivery")
            .tags("shipping, canada, delivery")
            .build());
    }

    // ⭐ Create Age Verification FAQs
    private void createAgeVerificationFAQs() {
        saveFAQ(FAQ.builder()
            .question("Why do I need to verify my age?")
            .questionFr("Pourquoi dois-je vérifier mon âge?")
            .answer("Age verification is required by Canadian law for adult content and products. You must be 18 years or older to purchase from our store. This protects minors and ensures legal compliance.")
            .answerFr("La vérification de l'âge est requise par la loi canadienne pour le contenu et les produits pour adultes. Vous devez être âgé de 18 ans ou plus pour acheter dans notre magasin. Cela protège les mineurs et assure la conformité légale.")
            .category(FAQ.FAQCategory.AGE_VERIFICATION)
            .ageRestricted(true)
            .isFeatured(true)
            .displayOrder(1)
            .keywords("age verification, 18, adult, legal, canadian law")
            .tags("age-verification, legal, compliance")
            .build());

        saveFAQ(FAQ.builder()
            .question("How do I verify my age?")
            .questionFr("Comment puis-je vérifier mon âge?")
            .answer("We offer several age verification methods: credit card verification, government-issued ID upload, or third-party verification services. The process is secure and your information is protected.")
            .answerFr("Nous offrons plusieurs méthodes de vérification d'âge: vérification par carte de crédit, téléchargement d'une pièce d'identité émise par le gouvernement, ou services de vérification tiers. Le processus est sécurisé et vos informations sont protégées.")
            .category(FAQ.FAQCategory.AGE_VERIFICATION)
            .ageRestricted(true)
            .displayOrder(2)
            .keywords("verify age, credit card, ID, government, secure")
            .tags("age-verification, security, identity")
            .build());
    }

    // ⭐ Create Canadian Compliance FAQs
    private void createCanadianComplianceFAQs() {
        saveFAQ(FAQ.builder()
            .question("How do you handle GST/PST/HST on orders?")
            .questionFr("Comment gérez-vous la TPS/TVP/TVH sur les commandes?")
            .answer("We automatically calculate and collect appropriate taxes based on your shipping province. This includes GST, PST, HST, or QST as required by Canadian tax law. Tax amounts are clearly shown before you complete your purchase.")
            .answerFr("Nous calculons et percevons automatiquement les taxes appropriées en fonction de votre province d'expédition. Cela inclut la TPS, la TVP, la TVH ou la TVQ selon la loi fiscale canadienne. Les montants de taxes sont clairement affichés avant de finaliser votre achat.")
            .category(FAQ.FAQCategory.CANADIAN_COMPLIANCE)
            .displayOrder(1)
            .keywords("GST, PST, HST, QST, taxes, canadian, provinces")
            .tags("taxes, compliance, canada, gst, pst, hst")
            .applicableProvinces("ON,QC,BC,AB,MB,SK,NS,NB,PE,NL,YT,NT,NU")
            .build());

        saveFAQ(FAQ.builder()
            .question("Are you PIPEDA compliant?")
            .questionFr("Êtes-vous conforme à PIPEDA?")
            .answer("Yes, we are fully compliant with the Personal Information Protection and Electronic Documents Act (PIPEDA). We protect your personal information, obtain proper consent, and provide transparency about how we use your data.")
            .answerFr("Oui, nous sommes entièrement conformes à la Loi sur la protection des renseignements personnels et les documents électroniques (LPRPDE). Nous protégeons vos informations personnelles, obtenons le consentement approprié et offrons la transparence sur la façon dont nous utilisons vos données.")
            .category(FAQ.FAQCategory.CANADIAN_COMPLIANCE)
            .displayOrder(2)
            .keywords("PIPEDA, privacy, personal information, consent, compliance")
            .tags("pipeda, privacy, compliance, canada")
            .build());
    }

    // Helper method to save FAQ if it doesn't exist
    private void saveFAQ(FAQ faq) {
        // Check if FAQ with similar question already exists
        List<FAQ> existingFAQs = faqRepository.findByCategoryAndIsActiveTrueOrderByDisplayOrderAsc(faq.getCategory());
        boolean exists = existingFAQs.stream()
            .anyMatch(existing -> existing.getQuestion().equalsIgnoreCase(faq.getQuestion()));
        
        if (!exists) {
            faqRepository.save(faq);
        }
    }

    // Admin methods
    public FAQ saveFAQ(FAQ faq) {
        return faqRepository.save(faq);
    }

    public void deleteFAQ(Long faqId) {
        faqRepository.deleteById(faqId);
    }

    public List<FAQ> findAllForAdmin() {
        return faqRepository.findAllByOrderByCategoryAscDisplayOrderAsc();
    }

    public List<FAQ> findFAQsWithoutFrenchContent() {
        return faqRepository.findFAQsWithoutFrenchAnswer();
    }

    public Map<String, Object> getFAQStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalActiveFAQs", faqRepository.countActiveFAQs());
        stats.put("averageViewCount", faqRepository.getAverageViewCount());
        stats.put("averageHelpfulnessRatio", faqRepository.getAverageHelpfulnessRatio());
        stats.put("categoryBreakdown", getCategoriesWithCounts());
        return stats;
    }

    // Stub methods for creating other FAQ categories
    private void createOrderingFAQs() {
        // Implementation for ordering FAQs
    }

    private void createShippingFAQs() {
        // Implementation for shipping FAQs  
    }

    private void createReturnsFAQs() {
        // Implementation for returns FAQs
    }

    private void createProductFAQs() {
        // Implementation for product FAQs
    }

    private void createPrivacyFAQs() {
        // Implementation for privacy FAQs
    }
}