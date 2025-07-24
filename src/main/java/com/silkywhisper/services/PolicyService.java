package com.silkywhisper.services;

import com.silkywhisper.models.Policy;
import com.silkywhisper.repositories.PolicyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Policy Service for Silky Whisper Shop
 * Manages store policies with Canadian compliance features and bilingual support
 */
@Service
@Transactional
public class PolicyService {

    @Autowired
    private PolicyRepository policyRepository;

    // ⭐ CORE FEATURE: Get policy by slug for public pages
    public Policy findBySlug(String slug) {
        return policyRepository.findBySlug(slug)
            .filter(policy -> policy.getIsActive() && policy.isEffective())
            .orElse(null);
    }

    // Get policy by type
    public Policy findByType(Policy.PolicyType policyType) {
        return policyRepository.findByPolicyTypeAndIsActiveTrue(policyType)
            .filter(Policy::isEffective)
            .orElse(null);
    }

    // ⭐ CORE FEATURE: Get footer menu structure like 9rabbit
    public Map<String, List<Policy>> getFooterMenuStructure() {
        List<Policy> footerPolicies = policyRepository.findPoliciesForFooter()
            .stream()
            .filter(Policy::isEffective)
            .collect(Collectors.toList());

        Map<String, List<Policy>> footerStructure = new LinkedHashMap<>();
        
        // Organize policies by footer section
        Map<String, List<Policy>> sections = footerPolicies.stream()
            .collect(Collectors.groupingBy(
                policy -> policy.getFooterSection() != null ? policy.getFooterSection() : "General",
                LinkedHashMap::new,
                Collectors.toList()
            ));

        // Create standard footer sections like 9rabbit
        footerStructure.put("Customer Care", sections.getOrDefault("Customer Care", new ArrayList<>()));
        footerStructure.put("Policies", sections.getOrDefault("Policies", new ArrayList<>()));
        footerStructure.put("Legal", sections.getOrDefault("Legal", new ArrayList<>()));
        footerStructure.put("Help", sections.getOrDefault("Help", new ArrayList<>()));

        return footerStructure;
    }

    // Get policies for specific province (Canadian compliance)
    public List<Policy> findPoliciesForProvince(String province) {
        return policyRepository.findPoliciesApplicableToProvince(province)
            .stream()
            .filter(Policy::isEffective)
            .collect(Collectors.toList());
    }

    // ⭐ Get required acceptance policies for checkout
    public List<Policy> getRequiredAcceptancePolicies() {
        return policyRepository.findRequiredAcceptancePolicies()
            .stream()
            .filter(Policy::isEffective)
            .collect(Collectors.toList());
    }

    // Search policies
    public List<Policy> searchPolicies(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return policyRepository.findByIsActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .filter(Policy::isEffective)
                .collect(Collectors.toList());
        }
        
        return policyRepository.searchPolicies(searchTerm.trim())
            .stream()
            .filter(Policy::isEffective)
            .collect(Collectors.toList());
    }

    // Get legal vs operational policies
    public Map<String, List<Policy>> getPoliciesByCategory() {
        List<Policy> allPolicies = policyRepository.findByIsActiveTrueOrderByDisplayOrderAsc()
            .stream()
            .filter(Policy::isEffective)
            .collect(Collectors.toList());

        Map<String, List<Policy>> categorized = new HashMap<>();
        categorized.put("legal", allPolicies.stream()
            .filter(Policy::isLegalPolicy)
            .collect(Collectors.toList()));
        categorized.put("operational", allPolicies.stream()
            .filter(Policy::isOperationalPolicy)
            .collect(Collectors.toList()));
        categorized.put("other", allPolicies.stream()
            .filter(p -> !p.isLegalPolicy() && !p.isOperationalPolicy())
            .collect(Collectors.toList()));

        return categorized;
    }

    // Create standard Canadian policies
    public void createStandardCanadianPolicies() {
        createReturnPolicy();
        createDeliveryPolicy();
        createPrivacyPolicy();
        createTermsOfService();
        createAdultContentPolicy();
        createAgeVerificationPolicy();
        createShippingPolicy();
        createCASLPolicy();
        createPIPEDAPolicy();
    }

    // ⭐ Canadian Return Policy
    private void createReturnPolicy() {
        if (policyRepository.findByPolicyTypeAndIsActiveTrue(Policy.PolicyType.RETURN_POLICY).isPresent()) {
            return;
        }

        Policy policy = Policy.builder()
            .policyType(Policy.PolicyType.RETURN_POLICY)
            .title("Return & Exchange Policy")
            .titleFr("Politique de retour et d'échange")
            .slug("return-policy")
            .content(getReturnPolicyContent())
            .contentFr(getReturnPolicyContentFr())
            .summary("Our 30-day return policy for your satisfaction")
            .summaryFr("Notre politique de retour de 30 jours pour votre satisfaction")
            .isActive(true)
            .isRequiredAcceptance(false)
            .displayOrder(10)
            .showInFooter(true)
            .footerSection("Customer Care")
            .footerOrder(1)
            .effectiveDate(LocalDate.now())
            .nextReviewDate(LocalDate.now().plusMonths(6))
            .complianceNotes("Compliant with Canadian Consumer Protection Acts across all provinces")
            .legalReference("Consumer Protection Act (Ontario), Consumer Protection Act (BC), etc.")
            .build();

        policyRepository.save(policy);
    }

    // ⭐ Canadian Delivery Policy
    private void createDeliveryPolicy() {
        if (policyRepository.findByPolicyTypeAndIsActiveTrue(Policy.PolicyType.DELIVERY_POLICY).isPresent()) {
            return;
        }

        Policy policy = Policy.builder()
            .policyType(Policy.PolicyType.DELIVERY_POLICY)
            .title("Shipping & Delivery Policy")
            .titleFr("Politique d'expédition et de livraison")
            .slug("delivery-policy")
            .content(getDeliveryPolicyContent())
            .contentFr(getDeliveryPolicyContentFr())
            .summary("Fast and discreet shipping across Canada")
            .summaryFr("Expédition rapide et discrète partout au Canada")
            .isActive(true)
            .showInFooter(true)
            .footerSection("Customer Care")
            .footerOrder(2)
            .effectiveDate(LocalDate.now())
            .build();

        policyRepository.save(policy);
    }

    // ⭐ PIPEDA Privacy Policy
    private void createPrivacyPolicy() {
        if (policyRepository.findByPolicyTypeAndIsActiveTrue(Policy.PolicyType.PRIVACY_POLICY).isPresent()) {
            return;
        }

        Policy policy = Policy.builder()
            .policyType(Policy.PolicyType.PRIVACY_POLICY)
            .title("Privacy Policy")
            .titleFr("Politique de confidentialité")
            .slug("privacy-policy")
            .content(getPrivacyPolicyContent())
            .contentFr(getPrivacyPolicyContentFr())
            .summary("How we protect and use your personal information")
            .summaryFr("Comment nous protégeons et utilisons vos informations personnelles")
            .isActive(true)
            .isRequiredAcceptance(true)
            .showInFooter(true)
            .footerSection("Legal")
            .footerOrder(1)
            .effectiveDate(LocalDate.now())
            .nextReviewDate(LocalDate.now().plusMonths(12))
            .complianceNotes("PIPEDA compliant privacy policy for Canadian businesses")
            .legalReference("Personal Information Protection and Electronic Documents Act (PIPEDA)")
            .build();

        policyRepository.save(policy);
    }

    // ⭐ Adult Content Policy
    private void createAdultContentPolicy() {
        if (policyRepository.findByPolicyTypeAndIsActiveTrue(Policy.PolicyType.ADULT_CONTENT_POLICY).isPresent()) {
            return;
        }

        Policy policy = Policy.builder()
            .policyType(Policy.PolicyType.ADULT_CONTENT_POLICY)
            .title("Adult Content Policy")
            .titleFr("Politique de contenu pour adultes")
            .slug("adult-content-policy")
            .content(getAdultContentPolicyContent())
            .contentFr(getAdultContentPolicyContentFr())
            .summary("Age verification and adult content guidelines")
            .summaryFr("Vérification de l'âge et directives de contenu pour adultes")
            .isActive(true)
            .isRequiredAcceptance(true)
            .showInFooter(true)
            .footerSection("Legal")
            .footerOrder(3)
            .effectiveDate(LocalDate.now())
            .build();

        policyRepository.save(policy);
    }

    // Admin methods
    public Policy savePolicy(Policy policy) {
        if (policy.getEffectiveDate() == null) {
            policy.setEffectiveDate(LocalDate.now());
        }
        return policyRepository.save(policy);
    }

    public void deletePolicy(Long policyId) {
        policyRepository.deleteById(policyId);
    }

    public List<Policy> findAllForAdmin() {
        return policyRepository.findAllForAdmin();
    }

    public List<Policy> findPoliciesNeedingReview() {
        return policyRepository.findPoliciesNeedingReview(LocalDate.now());
    }

    // Policy content templates
    private String getReturnPolicyContent() {
        return """
        # Return & Exchange Policy
        
        ## 30-Day Return Window
        We offer a 30-day return window for most items from the date of delivery.
        
        ## Return Conditions
        - Items must be unused and in original packaging
        - Hygienic items cannot be returned for health reasons
        - Custom or personalized items are not returnable
        
        ## Return Process
        1. Contact our customer service team
        2. Receive return authorization and prepaid shipping label
        3. Package items securely
        4. Drop off at designated shipping location
        
        ## Refund Timeline
        Refunds are processed within 5-7 business days after we receive your return.
        
        ## Provincial Variations
        Some provinces may have additional consumer protection rights.
        
        For questions, contact: returns@silkywhisper.ca
        """;
    }

    private String getReturnPolicyContentFr() {
        return """
        # Politique de retour et d'échange
        
        ## Fenêtre de retour de 30 jours
        Nous offrons une fenêtre de retour de 30 jours pour la plupart des articles à partir de la date de livraison.
        
        ## Conditions de retour
        - Les articles doivent être inutilisés et dans leur emballage d'origine
        - Les articles d'hygiène ne peuvent pas être retournés pour des raisons de santé
        - Les articles personnalisés ne sont pas retournables
        
        ## Processus de retour
        1. Contactez notre équipe de service à la clientèle
        2. Recevez l'autorisation de retour et l'étiquette d'expédition prépayée
        3. Emballez les articles en toute sécurité
        4. Déposez au lieu d'expédition désigné
        
        ## Délai de remboursement
        Les remboursements sont traités dans les 5 à 7 jours ouvrables après réception de votre retour.
        
        Pour questions, contactez: returns@silkywhisper.ca
        """;
    }

    private String getDeliveryPolicyContent() {
        return """
        # Shipping & Delivery Policy
        
        ## Shipping Across Canada
        We ship to all provinces and territories across Canada with discreet packaging.
        
        ## Shipping Methods
        - **Standard Shipping**: 5-7 business days
        - **Express Shipping**: 2-3 business days
        - **Same-Day Delivery**: Available in select cities
        
        ## Shipping Costs
        - Free shipping on orders over $75 (Ontario & Quebec)
        - Free shipping on orders over $100 (Other provinces)
        - Free shipping on orders over $125 (Territories)
        
        ## Discreet Packaging
        All orders are shipped in plain, unmarked packaging for your privacy.
        
        ## Delivery Confirmation
        You'll receive tracking information via email once your order ships.
        
        ## Age Verification
        Adult signature required for delivery (19+ years).
        """;
    }

    private String getDeliveryPolicyContentFr() {
        return """
        # Politique d'expédition et de livraison
        
        ## Expédition partout au Canada
        Nous expédions dans toutes les provinces et territoires du Canada avec un emballage discret.
        
        ## Méthodes d'expédition
        - **Expédition standard**: 5-7 jours ouvrables
        - **Expédition express**: 2-3 jours ouvrables
        - **Livraison le jour même**: Disponible dans certaines villes
        
        ## Frais d'expédition
        - Livraison gratuite sur les commandes de plus de 75$ (Ontario et Québec)
        - Livraison gratuite sur les commandes de plus de 100$ (Autres provinces)
        - Livraison gratuite sur les commandes de plus de 125$ (Territoires)
        
        ## Emballage discret
        Toutes les commandes sont expédiées dans un emballage uni et non marqué pour votre intimité.
        
        ## Vérification d'âge
        Signature adulte requise pour la livraison (19+ ans).
        """;
    }

    private String getPrivacyPolicyContent() {
        return """
        # Privacy Policy - PIPEDA Compliant
        
        ## Information We Collect
        We collect personal information necessary to process your orders and improve your experience:
        - Contact information (name, email, phone)
        - Billing and shipping addresses
        - Payment information (processed securely)
        - Age verification data
        - Browsing and purchase history
        
        ## How We Use Your Information
        - Process and fulfill orders
        - Provide customer support
        - Send order confirmations and updates
        - Improve our products and services
        - Marketing communications (with consent)
        
        ## Information Sharing
        We do not sell or rent your personal information. We may share information with:
        - Payment processors and shipping partners
        - Legal authorities when required by law
        
        ## Data Security
        We use industry-standard security measures to protect your information.
        
        ## Your Rights
        Under PIPEDA, you have the right to:
        - Access your personal information
        - Request corrections to inaccurate data
        - Withdraw consent for marketing
        - Request deletion of your data
        
        ## Contact Us
        Privacy Officer: privacy@silkywhisper.ca
        """;
    }

    private String getPrivacyPolicyContentFr() {
        return """
        # Politique de confidentialité - Conforme PIPEDA
        
        ## Informations que nous collectons
        Nous collectons les informations personnelles nécessaires pour traiter vos commandes:
        - Informations de contact (nom, email, téléphone)
        - Adresses de facturation et d'expédition
        - Informations de paiement (traitées de manière sécurisée)
        - Données de vérification d'âge
        - Historique de navigation et d'achat
        
        ## Comment nous utilisons vos informations
        - Traiter et exécuter les commandes
        - Fournir un support client
        - Envoyer des confirmations et mises à jour de commande
        - Améliorer nos produits et services
        - Communications marketing (avec consentement)
        
        ## Vos droits
        Sous PIPEDA, vous avez le droit de:
        - Accéder à vos informations personnelles
        - Demander des corrections aux données inexactes
        - Retirer le consentement pour le marketing
        - Demander la suppression de vos données
        
        ## Contactez-nous
        Responsable de la confidentialité: privacy@silkywhisper.ca
        """;
    }

    private String getAdultContentPolicyContent() {
        return """
        # Adult Content Policy
        
        ## Age Requirement
        You must be 18 years of age or older to access this website and purchase our products.
        
        ## Age Verification
        We require age verification before accessing adult content:
        - Credit card verification
        - Government-issued ID verification
        - Third-party age verification services
        
        ## Content Standards
        Our products are designed for consenting adults and are used for intimate purposes between adults.
        
        ## Parental Controls
        We recommend using parental control software to restrict access for minors.
        
        ## Legal Compliance
        Our adult content policies comply with:
        - Criminal Code of Canada
        - Provincial regulations
        - Municipal bylaws
        
        ## Reporting Inappropriate Content
        Report concerns to: content@silkywhisper.ca
        """;
    }

    private String getAdultContentPolicyContentFr() {
        return """
        # Politique de contenu pour adultes
        
        ## Exigence d'âge
        Vous devez être âgé de 18 ans ou plus pour accéder à ce site Web et acheter nos produits.
        
        ## Vérification d'âge
        Nous exigeons une vérification d'âge avant d'accéder au contenu pour adultes:
        - Vérification par carte de crédit
        - Vérification d'identité émise par le gouvernement
        - Services de vérification d'âge tiers
        
        ## Normes de contenu
        Nos produits sont conçus pour les adultes consentants et sont utilisés à des fins intimes entre adultes.
        
        ## Conformité légale
        Nos politiques de contenu pour adultes sont conformes au:
        - Code criminel du Canada
        - Réglementations provinciales
        - Règlements municipaux
        
        ## Signaler un contenu inapproprié
        Signaler les préoccupations à: content@silkywhisper.ca
        """;
    }

    private void createTermsOfService() {
        // Implementation for Terms of Service
    }

    private void createAgeVerificationPolicy() {
        // Implementation for Age Verification Policy
    }

    private void createShippingPolicy() {
        // Implementation for Shipping Policy
    }

    private void createCASLPolicy() {
        // Implementation for CASL Policy
    }

    private void createPIPEDAPolicy() {
        // Implementation for PIPEDA Policy
    }
}