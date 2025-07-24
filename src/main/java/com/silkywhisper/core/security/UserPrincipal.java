package com.silkywhisper.core.security;

import com.silkywhisper.models.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * UserPrincipal for Silky Whisper Shop
 * Implements Spring Security UserDetails with Canadian compliance tracking
 * Handles user authentication state and permissions
 */
public class UserPrincipal implements UserDetails {
    
    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String password;
    private boolean enabled;
    private boolean accountNonExpired;
    private boolean accountNonLocked;
    private boolean credentialsNonExpired;
    private Collection<? extends GrantedAuthority> authorities;
    
    // Canadian compliance fields
    private boolean ageVerified;
    private boolean privacyConsentAccepted;
    private boolean termsAccepted;
    private boolean marketingEmailsConsent;
    private User.AccountStatus accountStatus;

    private UserPrincipal(Long id, String username, String email, String firstName, String lastName,
                         String password, boolean enabled, boolean accountNonExpired, 
                         boolean accountNonLocked, boolean credentialsNonExpired,
                         Collection<? extends GrantedAuthority> authorities,
                         boolean ageVerified, boolean privacyConsentAccepted, 
                         boolean termsAccepted, boolean marketingEmailsConsent,
                         User.AccountStatus accountStatus) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.password = password;
        this.enabled = enabled;
        this.accountNonExpired = accountNonExpired;
        this.accountNonLocked = accountNonLocked;
        this.credentialsNonExpired = credentialsNonExpired;
        this.authorities = authorities;
        this.ageVerified = ageVerified;
        this.privacyConsentAccepted = privacyConsentAccepted;
        this.termsAccepted = termsAccepted;
        this.marketingEmailsConsent = marketingEmailsConsent;
        this.accountStatus = accountStatus;
    }

    public static UserPrincipal create(User user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        
        // Add role-based authority
        if (user.getRole() != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        } else {
            // Default role for customers
            authorities.add(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
        }
        
        // Add compliance-based authorities
        if (user.getIsAgeVerified() != null && user.getIsAgeVerified()) {
            authorities.add(new SimpleGrantedAuthority("AGE_VERIFIED"));
        }
        
        if (user.getPrivacyConsentAccepted() != null && user.getPrivacyConsentAccepted()) {
            authorities.add(new SimpleGrantedAuthority("PRIVACY_CONSENT_ACCEPTED"));
        }
        
        if (user.getTermsAccepted() != null && user.getTermsAccepted()) {
            authorities.add(new SimpleGrantedAuthority("TERMS_ACCEPTED"));
        }

        return new UserPrincipal(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            user.getPassword(),
            user.getAccountStatus() == User.AccountStatus.ACTIVE,
            user.getAccountStatus() != User.AccountStatus.EXPIRED,
            user.getAccountStatus() != User.AccountStatus.LOCKED && user.getAccountStatus() != User.AccountStatus.SUSPENDED,
            true, // credentials non expired - could be extended based on password policy
            authorities,
            user.getIsAgeVerified() != null ? user.getIsAgeVerified() : false,
            user.getPrivacyConsentAccepted() != null ? user.getPrivacyConsentAccepted() : false,
            user.getTermsAccepted() != null ? user.getTermsAccepted() : false,
            user.getMarketingEmailsConsent() != null ? user.getMarketingEmailsConsent() : false,
            user.getAccountStatus()
        );
    }

    // UserDetails interface methods
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return accountNonExpired;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return credentialsNonExpired;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    // Custom getters
    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        if (firstName != null && lastName != null) {
            return firstName + " " + lastName;
        } else if (firstName != null) {
            return firstName;
        } else if (lastName != null) {
            return lastName;
        }
        return username;
    }

    // Canadian compliance getters
    public boolean isAgeVerified() {
        return ageVerified;
    }

    public boolean isPrivacyConsentAccepted() {
        return privacyConsentAccepted;
    }

    public boolean isTermsAccepted() {
        return termsAccepted;
    }

    public boolean isMarketingEmailsConsent() {
        return marketingEmailsConsent;
    }

    public User.AccountStatus getAccountStatus() {
        return accountStatus;
    }

    // Compliance check methods
    public boolean isFullyCompliant() {
        return privacyConsentAccepted && termsAccepted;
    }

    public boolean canAccessAdultContent() {
        return ageVerified && isFullyCompliant();
    }

    public boolean canReceiveMarketingEmails() {
        return marketingEmailsConsent && privacyConsentAccepted;
    }

    public boolean hasRole(String role) {
        return authorities.stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }

    public boolean hasAuthority(String authority) {
        return authorities.stream()
            .anyMatch(auth -> auth.getAuthority().equals(authority));
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public boolean isManager() {
        return hasRole("MANAGER") || hasRole("ADMIN");
    }

    public boolean isCustomer() {
        return hasRole("CUSTOMER");
    }

    public boolean isStaff() {
        return hasRole("ADMIN") || hasRole("MANAGER") || hasRole("SUPPORT") || hasRole("INVENTORY") || hasRole("SHIPPING");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserPrincipal that = (UserPrincipal) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "UserPrincipal{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", enabled=" + enabled +
                ", accountStatus=" + accountStatus +
                ", ageVerified=" + ageVerified +
                ", privacyConsentAccepted=" + privacyConsentAccepted +
                ", termsAccepted=" + termsAccepted +
                '}';
    }
}