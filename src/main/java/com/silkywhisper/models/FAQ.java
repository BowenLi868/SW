package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * FAQ Entity for Silky Whisper Shop
 * Frequently Asked Questions with categories and bilingual support
 */
@Entity
@Table(name = "faqs", indexes = {
    @Index(name = "idx_faq_category", columnList = "category"),
    @Index(name = "idx_faq_active", columnList = "is_active"),
    @Index(name = "idx_faq_order", columnList = "display_order"),
    @Index(name = "idx_faq_featured", columnList = "is_featured")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FAQ extends BaseEntity {

    @NotBlank(message = "Question is required")
    @Size(max = 500, message = "Question must not exceed 500 characters")
    @Column(name = "question", nullable = false, length = 500)
    private String question;

    @Size(max = 500, message = "French question must not exceed 500 characters")
    @Column(name = "question_fr", length = 500)
    private String questionFr;

    @NotBlank(message = "Answer is required")
    @Column(name = "answer", nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(name = "answer_fr", columnDefinition = "TEXT")
    private String answerFr;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private FAQCategory category;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_featured", nullable = false)
    @Builder.Default
    private Boolean isFeatured = false;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "view_count")
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "helpful_count")
    @Builder.Default
    private Long helpfulCount = 0L;

    @Column(name = "not_helpful_count")
    @Builder.Default
    private Long notHelpfulCount = 0L;

    // SEO and search optimization
    @Size(max = 1000, message = "Keywords must not exceed 1000 characters")
    @Column(name = "keywords", length = 1000)
    private String keywords;

    @Size(max = 255, message = "Tags must not exceed 255 characters")
    @Column(name = "tags", length = 255)
    private String tags; // Comma-separated

    // Age restriction for adult content FAQs
    @Column(name = "age_restricted", nullable = false)
    @Builder.Default
    private Boolean ageRestricted = false;

    // Province-specific FAQs (for legal/shipping questions)
    @Column(name = "applicable_provinces", length = 255)
    private String applicableProvinces; // Comma-separated

    // Related FAQ references
    @Column(name = "related_faq_ids", length = 255)
    private String relatedFaqIds; // Comma-separated IDs

    // FAQ Categories
    public enum FAQCategory {
        GENERAL("General Questions"),
        ORDERING("Ordering & Payment"),
        SHIPPING("Shipping & Delivery"),
        RETURNS("Returns & Exchanges"),
        PRODUCTS("Product Information"),
        ACCOUNT("Account & Profile"),
        PRIVACY("Privacy & Security"),
        AGE_VERIFICATION("Age Verification"),
        ADULT_CONTENT("Adult Content"),
        TECHNICAL("Technical Support"),
        POLICIES("Policies & Legal"),
        CANADIAN_COMPLIANCE("Canadian Compliance"),
        BILLING("Billing & Invoices"),
        PROMOTIONS("Promotions & Coupons"),
        ACCESSIBILITY("Accessibility");

        private final String displayName;

        FAQCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getSlug() {
            return name().toLowerCase().replace("_", "-");
        }

        public String getIcon() {
            return switch (this) {
                case GENERAL -> "help-circle";
                case ORDERING -> "shopping-cart";
                case SHIPPING -> "truck";
                case RETURNS -> "return-box";
                case PRODUCTS -> "package";
                case ACCOUNT -> "user";
                case PRIVACY -> "shield";
                case AGE_VERIFICATION -> "user-check";
                case ADULT_CONTENT -> "alert-triangle";
                case TECHNICAL -> "tool";
                case POLICIES -> "file-text";
                case CANADIAN_COMPLIANCE -> "maple-leaf";
                case BILLING -> "credit-card";
                case PROMOTIONS -> "percent";
                case ACCESSIBILITY -> "accessibility";
            };
        }
    }

    // Utility methods
    public String getDisplayQuestion(String language) {
        if ("fr".equalsIgnoreCase(language) && questionFr != null && !questionFr.trim().isEmpty()) {
            return questionFr;
        }
        return question;
    }

    public String getDisplayAnswer(String language) {
        if ("fr".equalsIgnoreCase(language) && answerFr != null && !answerFr.trim().isEmpty()) {
            return answerFr;
        }
        return answer;
    }

    public boolean isApplicableToProvince(String province) {
        if (applicableProvinces == null || applicableProvinces.trim().isEmpty()) {
            return true; // Applies to all provinces if not specified
        }
        return applicableProvinces.toUpperCase().contains(province.toUpperCase());
    }

    public java.util.List<String> getTagsList() {
        if (tags == null || tags.trim().isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return java.util.Arrays.asList(tags.split(","))
                .stream()
                .map(String::trim)
                .filter(tag -> !tag.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }

    public java.util.List<Long> getRelatedFaqIdsList() {
        if (relatedFaqIds == null || relatedFaqIds.trim().isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return java.util.Arrays.asList(relatedFaqIds.split(","))
                .stream()
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .map(Long::parseLong)
                .collect(java.util.stream.Collectors.toList());
    }

    public void incrementViewCount() {
        this.viewCount = (this.viewCount == null ? 0 : this.viewCount) + 1;
    }

    public void incrementHelpfulCount() {
        this.helpfulCount = (this.helpfulCount == null ? 0 : this.helpfulCount) + 1;
    }

    public void incrementNotHelpfulCount() {
        this.notHelpfulCount = (this.notHelpfulCount == null ? 0 : this.notHelpfulCount) + 1;
    }

    public double getHelpfulnessRatio() {
        long total = (helpfulCount == null ? 0 : helpfulCount) + 
                    (notHelpfulCount == null ? 0 : notHelpfulCount);
        if (total == 0) return 0.0;
        
        return (double) (helpfulCount == null ? 0 : helpfulCount) / total;
    }

    public boolean isPopular() {
        return viewCount != null && viewCount > 100;
    }

    public boolean isHelpful() {
        return getHelpfulnessRatio() >= 0.7 && 
               (helpfulCount != null && helpfulCount >= 5);
    }

    public String getSlug() {
        return question.toLowerCase()
                .replaceAll("[^a-zA-Z0-9\\s]", "")
                .replaceAll("\\s+", "-")
                .substring(0, Math.min(50, question.length()));
    }

    public String getCanonicalUrl() {
        return "/faq/" + category.getSlug() + "/" + getId();
    }

    public String getCssClass() {
        return "faq-" + category.name().toLowerCase().replace("_", "-");
    }

    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return false;
        
        String searchTerm = keyword.toLowerCase();
        return question.toLowerCase().contains(searchTerm) ||
               answer.toLowerCase().contains(searchTerm) ||
               (keywords != null && keywords.toLowerCase().contains(searchTerm)) ||
               (tags != null && tags.toLowerCase().contains(searchTerm));
    }
}