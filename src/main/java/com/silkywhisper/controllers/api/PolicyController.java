package com.silkywhisper.controllers.api;

import com.silkywhisper.models.Policy;
import com.silkywhisper.services.PolicyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Policy REST API Controller for Silky Whisper Shop
 * Handles public policy pages like 9rabbit footer menu structure
 */
@RestController
@RequestMapping("/api/policies")
@CrossOrigin(origins = {"http://localhost:3000", "https://silkywhisper.ca"})
public class PolicyController {

    @Autowired
    private PolicyService policyService;

    // ⭐ CORE FEATURE: Get policy by slug
    @GetMapping("/{slug}")
    public ResponseEntity<Map<String, Object>> getPolicy(
            @PathVariable String slug,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            Policy policy = policyService.findBySlug(slug);
            
            if (policy == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("policy", formatPolicyForResponse(policy, lang));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ CORE FEATURE: Get footer menu structure like 9rabbit
    @GetMapping("/footer-menu")
    public ResponseEntity<Map<String, List<Policy>>> getFooterMenu(
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            Map<String, List<Policy>> footerStructure = policyService.getFooterMenuStructure();
            
            // Format policies for response
            Map<String, List<Policy>> formattedStructure = new HashMap<>();
            for (Map.Entry<String, List<Policy>> entry : footerStructure.entrySet()) {
                List<Policy> formattedPolicies = entry.getValue().stream()
                    .map(policy -> formatPolicyForFooter(policy, lang))
                    .toList();
                formattedStructure.put(entry.getKey(), formattedPolicies);
            }
            
            return ResponseEntity.ok(formattedStructure);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get policy by type
    @GetMapping("/type/{policyType}")
    public ResponseEntity<Map<String, Object>> getPolicyByType(
            @PathVariable String policyType,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            Policy.PolicyType type = Policy.PolicyType.valueOf(policyType.toUpperCase());
            Policy policy = policyService.findByType(type);
            
            if (policy == null) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("policy", formatPolicyForResponse(policy, lang));
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid policy type"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }

    // ⭐ Get policies for specific province (Canadian compliance)
    @GetMapping("/province/{province}")
    public ResponseEntity<List<Policy>> getPoliciesForProvince(
            @PathVariable String province,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<Policy> policies = policyService.findPoliciesForProvince(province.toUpperCase());
            
            List<Policy> formattedPolicies = policies.stream()
                .map(policy -> formatPolicyForResponse(policy, lang))
                .toList();
            
            return ResponseEntity.ok(formattedPolicies);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get required acceptance policies for checkout
    @GetMapping("/required-acceptance")
    public ResponseEntity<List<Policy>> getRequiredAcceptancePolicies(
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<Policy> policies = policyService.getRequiredAcceptancePolicies();
            
            List<Policy> formattedPolicies = policies.stream()
                .map(policy -> formatPolicyForCheckout(policy, lang))
                .toList();
            
            return ResponseEntity.ok(formattedPolicies);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Search policies
    @GetMapping("/search")
    public ResponseEntity<List<Policy>> searchPolicies(
            @RequestParam String q,
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            List<Policy> policies = policyService.searchPolicies(q);
            
            List<Policy> formattedPolicies = policies.stream()
                .map(policy -> formatPolicyForResponse(policy, lang))
                .toList();
            
            return ResponseEntity.ok(formattedPolicies);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get policies by category
    @GetMapping("/categories")
    public ResponseEntity<Map<String, List<Policy>>> getPoliciesByCategory(
            @RequestParam(defaultValue = "en") String lang) {
        
        try {
            Map<String, List<Policy>> categorizedPolicies = policyService.getPoliciesByCategory();
            
            // Format policies for response
            Map<String, List<Policy>> formattedPolicies = new HashMap<>();
            for (Map.Entry<String, List<Policy>> entry : categorizedPolicies.entrySet()) {
                List<Policy> formatted = entry.getValue().stream()
                    .map(policy -> formatPolicyForResponse(policy, lang))
                    .toList();
                formattedPolicies.put(entry.getKey(), formatted);
            }
            
            return ResponseEntity.ok(formattedPolicies);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Get all policy types
    @GetMapping("/types")
    public ResponseEntity<List<Map<String, Object>>> getPolicyTypes() {
        try {
            List<Map<String, Object>> policyTypes = List.of(Policy.PolicyType.values())
                .stream()
                .map(type -> Map.of(
                    "type", type.name(),
                    "displayName", type.getDisplayName(),
                    "slug", type.name().toLowerCase().replace("_", "-")
                ))
                .toList();
            
            return ResponseEntity.ok(policyTypes);
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Helper methods to format policies for different contexts
    private Policy formatPolicyForResponse(Policy policy, String lang) {
        Policy formatted = new Policy();
        formatted.setId(policy.getId());
        formatted.setPolicyType(policy.getPolicyType());
        formatted.setTitle(policy.getDisplayTitle(lang));
        formatted.setSlug(policy.getSlug());
        formatted.setContent(policy.getDisplayContent(lang));
        formatted.setSummary(policy.getDisplaySummary(lang));
        formatted.setIsActive(policy.getIsActive());
        formatted.setEffectiveDate(policy.getEffectiveDate());
        formatted.setCreatedAt(policy.getCreatedAt());
        formatted.setUpdatedAt(policy.getUpdatedAt());
        
        // SEO data
        formatted.setSeoTitle(policy.getSeoTitle());
        formatted.setSeoDescription(policy.getSeoDescription());
        formatted.setSeoKeywords(policy.getSeoKeywords());
        
        return formatted;
    }

    private Policy formatPolicyForFooter(Policy policy, String lang) {
        Policy formatted = new Policy();
        formatted.setId(policy.getId());
        formatted.setPolicyType(policy.getPolicyType());
        formatted.setTitle(policy.getDisplayTitle(lang));
        formatted.setSlug(policy.getSlug());
        formatted.setSummary(policy.getDisplaySummary(lang));
        return formatted;
    }

    private Policy formatPolicyForCheckout(Policy policy, String lang) {
        Policy formatted = new Policy();
        formatted.setId(policy.getId());
        formatted.setPolicyType(policy.getPolicyType());
        formatted.setTitle(policy.getDisplayTitle(lang));
        formatted.setSlug(policy.getSlug());
        formatted.setSummary(policy.getDisplaySummary(lang));
        formatted.setIsRequiredAcceptance(policy.getIsRequiredAcceptance());
        return formatted;
    }
}