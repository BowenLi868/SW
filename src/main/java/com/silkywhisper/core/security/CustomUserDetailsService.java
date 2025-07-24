package com.silkywhisper.core.security;

import com.silkywhisper.models.User;
import com.silkywhisper.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Custom User Details Service for Silky Whisper Shop
 * Implements UserDetailsService for Spring Security integration
 * Handles user authentication with Canadian compliance requirements
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.debug("Loading user by username: {}", username);

        // Try to find user by username first, then by email
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (!userOptional.isPresent()) {
            userOptional = userRepository.findByEmail(username);
        }

        User user = userOptional.orElseThrow(() -> {
            log.warn("User not found with username/email: {}", username);
            return new UsernameNotFoundException("User not found: " + username);
        });

        // Check if account is active
        if (user.getAccountStatus() == User.AccountStatus.SUSPENDED) {
            log.warn("Attempted login for suspended user: {}", username);
            throw new UsernameNotFoundException("User account is suspended: " + username);
        }
        
        if (user.getAccountStatus() == User.AccountStatus.DELETED) {
            log.warn("Attempted login for deleted user: {}", username);
            throw new UsernameNotFoundException("User account not found: " + username);
        }

        // Update last activity timestamp
        user.setLastActivityAt(LocalDateTime.now());
        userRepository.save(user);

        log.debug("Successfully loaded user: {} (ID: {})", user.getUsername(), user.getId());
        
        return UserPrincipal.create(user);
    }

    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long id) {
        log.debug("Loading user by ID: {}", id);

        User user = userRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("User not found with ID: {}", id);
                return new UsernameNotFoundException("User not found with ID: " + id);
            });

        // Check if account is active
        if (user.getAccountStatus() == User.AccountStatus.SUSPENDED) {
            log.warn("Attempted access for suspended user ID: {}", id);
            throw new UsernameNotFoundException("User account is suspended with ID: " + id);
        }
        
        if (user.getAccountStatus() == User.AccountStatus.DELETED) {
            log.warn("Attempted access for deleted user ID: {}", id);
            throw new UsernameNotFoundException("User account not found with ID: " + id);
        }

        // Update last activity timestamp
        user.setLastActivityAt(LocalDateTime.now());
        userRepository.save(user);

        log.debug("Successfully loaded user by ID: {} (username: {})", id, user.getUsername());
        
        return UserPrincipal.create(user);
    }
    
    /**
     * Load user for OAuth2 authentication
     */
    @Transactional(readOnly = true)
    public UserDetails loadUserByEmail(String email) {
        log.debug("Loading user by email: {}", email);

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> {
                log.warn("User not found with email: {}", email);
                return new UsernameNotFoundException("User not found with email: " + email);
            });

        // Check if account is active
        if (user.getAccountStatus() == User.AccountStatus.SUSPENDED) {
            log.warn("Attempted login for suspended user email: {}", email);
            throw new UsernameNotFoundException("User account is suspended: " + email);
        }
        
        if (user.getAccountStatus() == User.AccountStatus.DELETED) {
            log.warn("Attempted login for deleted user email: {}", email);
            throw new UsernameNotFoundException("User account not found: " + email);
        }

        log.debug("Successfully loaded user by email: {} (ID: {})", email, user.getId());
        
        return UserPrincipal.create(user);
    }
}