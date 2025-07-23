package com.silkywhisper.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * User Entity for Silky Whisper Shop
 * Implements Ontario compliance requirements including age verification and PIPEDA consent
 */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_username", columnList = "username", unique = true),
    @Index(name = "idx_user_email", columnList = "email", unique = true),
    @Index(name = "idx_user_created_at", columnList = "created_at"),
    @Index(name = "idx_user_age_verified", columnList = "age_verified"),
    @Index(name = "idx_user_compliance_status", columnList = "compliance_status")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Column(name = "username", unique = true, nullable = false, length = 50)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    @Column(name = "email", unique = true, nullable = false, length = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Column(name = "password", nullable = false)
    private String password;

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name must not exceed 50 characters")
    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name must not exceed 50 characters")
    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender", length = 20)
    private String gender;

    @Column(name = "enabled", nullable = false)
    @Builder.Default
    private Boolean enabled = true;

    @Column(name = "email_verified", nullable = false)
    @Builder.Default
    private Boolean emailVerified = false;

    @Column(name = "phone_verified", nullable = false)
    @Builder.Default
    private Boolean phoneVerified = false;

    // Ontario Compliance Fields
    @Column(name = "age_verified", nullable = false)
    @Builder.Default
    private Boolean ageVerified = false;

    @Column(name = "age_verification_method", length = 50)
    private String ageVerificationMethod;

    @Column(name = "age_verified_at")
    private LocalDateTime ageVerifiedAt;

    @Column(name = "pipeda_consent", nullable = false)
    @Builder.Default
    private Boolean pipedaConsent = false;

    @Column(name = "pipeda_consent_at")
    private LocalDateTime pipedaConsentAt;

    @Column(name = "marketing_consent", nullable = false)
    @Builder.Default
    private Boolean marketingConsent = false;

    @Column(name = "marketing_consent_at")
    private LocalDateTime marketingConsentAt;

    @Column(name = "terms_accepted", nullable = false)
    @Builder.Default
    private Boolean termsAccepted = false;

    @Column(name = "terms_accepted_at")
    private LocalDateTime termsAcceptedAt;

    @Column(name = "privacy_policy_accepted", nullable = false)
    @Builder.Default
    private Boolean privacyPolicyAccepted = false;

    @Column(name = "privacy_policy_accepted_at")
    private LocalDateTime privacyPolicyAcceptedAt;

    // Account Security
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "last_login_ip", length = 45)
    private String lastLoginIp;

    @Column(name = "failed_login_attempts")
    @Builder.Default
    private Integer failedLoginAttempts = 0;

    @Column(name = "account_locked_until")
    private LocalDateTime accountLockedUntil;

    @Column(name = "password_changed_at")
    private LocalDateTime passwordChangedAt;

    @Column(name = "two_factor_enabled", nullable = false)
    @Builder.Default
    private Boolean twoFactorEnabled = false;

    @Column(name = "two_factor_secret")
    private String twoFactorSecret;

    // Preferences
    @Column(name = "preferred_language", length = 10)
    @Builder.Default
    private String preferredLanguage = "en_CA";

    @Column(name = "preferred_currency", length = 10)
    @Builder.Default
    private String preferredCurrency = "CAD";

    @Column(name = "timezone", length = 50)
    @Builder.Default
    private String timezone = "America/Toronto";

    // Social Login
    @Column(name = "google_id", length = 100)
    private String googleId;

    @Column(name = "facebook_id", length = 100)
    private String facebookId;

    @Column(name = "avatar_url")
    private String avatarUrl;

    // Relationships
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Address> addresses = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Order> orders = new HashSet<>();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Cart cart;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Wishlist> wishlists = new HashSet<>();

    // Utility Methods
    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isAccountNonLocked() {
        return accountLockedUntil == null || accountLockedUntil.isBefore(LocalDateTime.now());
    }

    public boolean isAgeEligible() {
        if (dateOfBirth == null) return false;
        return dateOfBirth.isBefore(LocalDate.now().minusYears(18));
    }

    public boolean canAccessAdultContent() {
        return ageVerified && ageEligible() && pipedaConsent && enabled;
    }

    public boolean isPipedaCompliant() {
        return pipedaConsent && privacyPolicyAccepted && termsAccepted;
    }

    public void incrementFailedLoginAttempts() {
        this.failedLoginAttempts = (this.failedLoginAttempts == null ? 0 : this.failedLoginAttempts) + 1;
    }

    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
        this.accountLockedUntil = null;
    }

    public void lockAccount(int lockDurationMinutes) {
        this.accountLockedUntil = LocalDateTime.now().plusMinutes(lockDurationMinutes);
    }

    public void recordLogin(String ipAddress) {
        this.lastLoginAt = LocalDateTime.now();
        this.lastLoginIp = ipAddress;
        resetFailedLoginAttempts();
    }

    public void verifyAge(String method) {
        this.ageVerified = true;
        this.ageVerificationMethod = method;
        this.ageVerifiedAt = LocalDateTime.now();
    }

    public void grantPipedaConsent() {
        this.pipedaConsent = true;
        this.pipedaConsentAt = LocalDateTime.now();
    }

    public void revokePipedaConsent() {
        this.pipedaConsent = false;
        this.pipedaConsentAt = LocalDateTime.now();
    }

    public void grantMarketingConsent() {
        this.marketingConsent = true;
        this.marketingConsentAt = LocalDateTime.now();
    }

    public void revokeMarketingConsent() {
        this.marketingConsent = false;
        this.marketingConsentAt = LocalDateTime.now();
    }
}