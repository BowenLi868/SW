package com.silkywhisper.core.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Custom User Details Service for Silky Whisper Shop
 * Implements UserDetailsService for Spring Security integration
 * 
 * Note: This is a placeholder implementation. The actual User entity and UserRepository
 * will be implemented in Phase 1.2 when we create the database entities.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    // TODO: Inject UserRepository when entities are created
    // private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.debug("Loading user by username: {}", username);

        // TODO: Replace with actual database lookup
        // User user = userRepository.findByUsernameOrEmail(username, username)
        //     .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        // Temporary placeholder - will be replaced with actual user lookup
        throw new UsernameNotFoundException("User entity not yet implemented. User not found: " + username);

        // TODO: Implement actual user loading logic
        // return UserPrincipal.create(
        //     user.getId(),
        //     user.getUsername(),
        //     user.getEmail(),
        //     user.getFirstName(),
        //     user.getLastName(),
        //     user.getPassword(),
        //     user.isEnabled(),
        //     user.isAgeVerified(),
        //     user.getComplianceStatus(),
        //     user.isPipedaConsent(),
        //     user.isMarketingConsent(),
        //     user.getRoles().stream()
        //         .map(role -> role.getName())
        //         .collect(Collectors.toList())
        // );
    }

    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long id) {
        log.debug("Loading user by ID: {}", id);

        // TODO: Replace with actual database lookup
        // User user = userRepository.findById(id)
        //     .orElseThrow(() -> new UsernameNotFoundException("User not found: " + id));

        // Temporary placeholder - will be replaced with actual user lookup
        throw new UsernameNotFoundException("User entity not yet implemented. User not found with ID: " + id);

        // TODO: Implement actual user loading logic
        // return UserPrincipal.create(
        //     user.getId(),
        //     user.getUsername(),
        //     user.getEmail(),
        //     user.getFirstName(),
        //     user.getLastName(),
        //     user.getPassword(),
        //     user.isEnabled(),
        //     user.isAgeVerified(),
        //     user.getComplianceStatus(),
        //     user.isPipedaConsent(),
        //     user.isMarketingConsent(),
        //     user.getRoles().stream()
        //         .map(role -> role.getName())
        //         .collect(Collectors.toList())
        // );
    }
}