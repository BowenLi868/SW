package com.silkywhisper.controllers.api;

import com.silkywhisper.models.FAQ;
import com.silkywhisper.services.FAQService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FAQ REST API Controller for Silky Whisper Shop
 * Handles frequently asked questions with categories and search
 */
@RestController
@RequestMapping("/api/faq")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class FAQController {

    @Autowired
    private FAQService faqService;

    // ⭐ CORE FEATURE: Get all FAQs with optional category filter
    @GetMapping
    public ResponseEntity<Map<String, Object>> getFAQs(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            if (category != null) {
                FAQ.FAQCategory faqCategory = FAQ.FAQCategory.valueOf(category.toUpperCase());
                Page<FAQ> faqPage = faqService.findByCategory(faqCategory, page, size);
                
                Map<String, Object> response = new HashMap<>();
                response.put("faqs", formatFAQsForResponse(faqPage.getContent(), lang));
                response.put("currentPage", faqPage.getNumber());
                response.put("totalItems", faqPage.getTotalElements());
                response.put("totalPages", faqPage.getTotalPages());
                response.put("category", category);
                
                return ResponseEntity.ok(response);
            } else {
                List<FAQ> faqs = faqService.findAllActive();
                Map<String, Object> response = new HashMap<>();
                response.put("faqs", formatFAQsForResponse(faqs, lang));
                
                return ResponseEntity.ok(response);
            }
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid category"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get FAQ by ID
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getFAQ(
            @PathVariable Long id,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            FAQ faq = faqService.findById(id); // This also increments view count
            
            if (faq == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("faq", formatFAQForResponse(faq, lang));
            
            // Get related FAQs
            List<FAQ> relatedFAQs = faqService.getRelatedFAQs(faq, 5);
            response.put("relatedFAQs", formatFAQsForResponse(relatedFAQs, lang));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get featured FAQs for homepage
    @GetMapping("/featured")
    public ResponseEntity<List<FAQ>> getFeaturedFAQs(
            @RequestParam(defaultValue = "6") int limit,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<FAQ> featuredFAQs = faqService.getFeaturedFAQs(limit);
            List<FAQ> formattedFAQs = formatFAQsForResponse(featuredFAQs, lang);
            
            return ResponseEntity.ok(formattedFAQs);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ⭐ Search FAQs
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchFAQs(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            Page<FAQ> faqPage = faqService.searchFAQs(q, page, size);
            
            Map<String, Object> response = new HashMap<>();
            response.put("faqs", formatFAQsForResponse(faqPage.getContent(), lang));
            response.put("query", q);
            response.put("currentPage", faqPage.getNumber());
            response.put("totalItems", faqPage.getTotalElements());
            response.put("totalPages", faqPage.getTotalPages());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get FAQ categories with counts
    @GetMapping("/categories")
    public ResponseEntity<Map<String, Object>> getCategories() {
        try {
            Map<FAQ.FAQCategory, Long> categoriesWithCounts = faqService.getCategoriesWithCounts();
            
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> categories = categoriesWithCounts.entrySet().stream()
                .map(entry -> Map.of(
                    "category", entry.getKey().name(),
                    "displayName", entry.getKey().getDisplayName(),
                    "slug", entry.getKey().getSlug(),
                    "icon", entry.getKey().getIcon(),
                    "count", entry.getValue()
                ))
                .toList();
            
            response.put("categories", categories);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get FAQs by category name
    @GetMapping("/category/{categorySlug}")
    public ResponseEntity<Map<String, Object>> getFAQsByCategory(
            @PathVariable String categorySlug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            // Convert slug to category enum
            String categoryName = categorySlug.toUpperCase().replace("-", "_");
            FAQ.FAQCategory category = FAQ.FAQCategory.valueOf(categoryName);
            
            Page<FAQ> faqPage = faqService.findByCategory(category, page, size);
            
            Map<String, Object> response = new HashMap<>();
            response.put("faqs", formatFAQsForResponse(faqPage.getContent(), lang));
            response.put("currentPage", faqPage.getNumber());
            response.put("totalItems", faqPage.getTotalElements());
            response.put("totalPages", faqPage.getTotalPages());
            response.put("category", Map.of(
                "name", category.name(),
                "displayName", category.getDisplayName(),
                "slug", category.getSlug(),
                "icon", category.getIcon()
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid category"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get most viewed FAQs
    @GetMapping("/popular")
    public ResponseEntity<List<FAQ>> getPopularFAQs(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<FAQ> popularFAQs = faqService.getMostViewedFAQs(limit);
            List<FAQ> formattedFAQs = formatFAQsForResponse(popularFAQs, lang);
            
            return ResponseEntity.ok(formattedFAQs);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get most helpful FAQs
    @GetMapping("/helpful")
    public ResponseEntity<List<FAQ>> getHelpfulFAQs(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<FAQ> helpfulFAQs = faqService.getMostHelpfulFAQs(limit);
            List<FAQ> formattedFAQs = formatFAQsForResponse(helpfulFAQs, lang);
            
            return ResponseEntity.ok(formattedFAQs);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get FAQs for specific province
    @GetMapping("/province/{province}")
    public ResponseEntity<List<FAQ>> getFAQsForProvince(
            @PathVariable String province,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<FAQ> provinceFAQs = faqService.findFAQsForProvince(province.toUpperCase());
            List<FAQ> formattedFAQs = formatFAQsForResponse(provinceFAQs, lang);
            
            return ResponseEntity.ok(formattedFAQs);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Mark FAQ as helpful
    @PostMapping("/{id}/helpful")
    public ResponseEntity<Map<String, Object>> markAsHelpful(@PathVariable Long id) {
        try {
            faqService.markAsHelpful(id);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Thank you for your feedback!"
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Mark FAQ as not helpful
    @PostMapping("/{id}/not-helpful")
    public ResponseEntity<Map<String, Object>> markAsNotHelpful(@PathVariable Long id) {
        try {
            faqService.markAsNotHelpful(id);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Thank you for your feedback!"
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // Get FAQs by tag
    @GetMapping("/tag/{tag}")
    public ResponseEntity<List<FAQ>> getFAQsByTag(
            @PathVariable String tag,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<FAQ> taggedFAQs = faqService.findByTag(tag);
            List<FAQ> formattedFAQs = formatFAQsForResponse(taggedFAQs, lang);
            
            return ResponseEntity.ok(formattedFAQs);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get all tags
    @GetMapping("/tags")
    public ResponseEntity<List<String>> getAllTags() {
        try {
            List<String> tags = faqService.getAllTags();
            return ResponseEntity.ok(tags);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Helper methods to format FAQs for response
    private List<FAQ> formatFAQsForResponse(List<FAQ> faqs, String lang) {
        return faqs.stream()
            .map(faq -> formatFAQForResponse(faq, lang))
            .toList();
    }

    private FAQ formatFAQForResponse(FAQ faq, String lang) {
        FAQ formatted = new FAQ();
        formatted.setId(faq.getId());
        formatted.setQuestion(faq.getDisplayQuestion(lang));
        formatted.setAnswer(faq.getDisplayAnswer(lang));
        formatted.setCategory(faq.getCategory());
        formatted.setIsFeatured(faq.getIsFeatured());
        formatted.setViewCount(faq.getViewCount());
        formatted.setHelpfulCount(faq.getHelpfulCount());
        formatted.setNotHelpfulCount(faq.getNotHelpfulCount());
        formatted.setTags(faq.getTags());
        formatted.setCreatedAt(faq.getCreatedAt());
        formatted.setUpdatedAt(faq.getUpdatedAt());
        
        return formatted;
    }
}