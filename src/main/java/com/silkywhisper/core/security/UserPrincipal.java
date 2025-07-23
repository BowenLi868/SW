package com.silkywhisper.core.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * User Principal for Spring Security integration
 * Implements UserDetails for Silky Whisper Shop authentication and authorization
 * Includes Ontario compliance fields for age verification and legal requirements
 */
@Data
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    
    @JsonIgnore
    private String password;
    
    private boolean enabled;
    private boolean accountNonExpired;
    private boolean accountNonLocked;
    private boolean credentialsNonExpired;
    
    // Ontario compliance fields
    private boolean ageVerified;
    private String complianceStatus;
    private boolean pipedaConsent;
    private boolean marketingConsent;
    
    private Collection<? extends GrantedAuthority> authorities;

    public static UserPrincipal create(Long id, String username, String email, 
                                     String firstName, String lastName, String password,
                                     boolean enabled, boolean ageVerified, 
                                     String complianceStatus, boolean pipedaConsent,
                                     boolean marketingConsent, List<String> roles) {
        List<GrantedAuthority> authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .collect(Collectors.toList());

        return new UserPrincipal(
            id, username, email, firstName, lastName, password,
            enabled, true, true, true,
            ageVerified, complianceStatus, pipedaConsent, marketingConsent,
            authorities
        );
    }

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

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean hasRole(String role) {
        return authorities.stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role.toUpperCase()));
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

    public boolean canAccessAdultContent() {
        return ageVerified && "VERIFIED".equals(complianceStatus);
    }

    public boolean isPipedaCompliant() {
        return pipedaConsent && ageVerified;
    }
}