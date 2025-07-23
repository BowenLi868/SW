package com.silkywhisper.services;

import com.silkywhisper.models.User;
import com.silkywhisper.models.Role;
import com.silkywhisper.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service class for User entity operations with Canadian compliance features
 */
@Service
@Transactional
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Basic user operations
    public User createUser(User user) {
        // Encode password
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        // Set default values for Canadian compliance
        user.setDataRetentionExpiresAt(LocalDateTime.now().plusYears(7)); // PIPEDA compliance
        user.setAccountCreatedAt(LocalDateTime.now());
        
        return userRepository.save(user);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    // Age verification
    public User verifyAge(Long userId, String verificationMethod) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setIsAgeVerified(true);
        user.setAgeVerificationMethod(verificationMethod);
        user.setAgeVerifiedAt(LocalDateTime.now());
        
        return userRepository.save(user);
    }

    public List<User> findUnverifiedUsersOlderThan(int days) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        return userRepository.findUnverifiedUsersOlderThan(cutoff);
    }

    // PIPEDA compliance
    public void updateMarketingConsent(Long userId, boolean consent) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setMarketingConsent(consent);
        user.setMarketingConsentDate(LocalDateTime.now());
        
        userRepository.save(user);
    }

    public List<User> findUsersWithExpiredDataRetention() {
        return userRepository.findUsersWithExpiredDataRetention(LocalDateTime.now());
    }

    // User activity tracking
    public void updateLastLogin(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
    }

    public List<User> findActiveUsersSince(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return userRepository.findActiveUsersSince(since);
    }

    // Profile management
    public User updateProfile(Long userId, User updatedUser) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Update allowed fields
        user.setFirstName(updatedUser.getFirstName());
        user.setLastName(updatedUser.getLastName());
        user.setPhoneNumber(updatedUser.getPhoneNumber());
        user.setPreferredLanguage(updatedUser.getPreferredLanguage());
        user.setDiscreetPackaging(updatedUser.getDiscreetPackaging());
        
        return userRepository.save(user);
    }

    // Password management
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    // Admin functions
    public List<User> findByRoleName(String roleName) {
        return userRepository.findByRoleName(roleName);
    }

    public List<User> findByProvince(String province) {
        return userRepository.findByProvince(province);
    }

    // Analytics
    public Long countNewUsersInPeriod(LocalDateTime startDate, LocalDateTime endDate) {
        return userRepository.countNewUsersInPeriod(startDate, endDate);
    }

    public List<Object[]> getUserRegistrationStats(LocalDateTime startDate, LocalDateTime endDate) {
        return userRepository.getUserRegistrationStats(startDate, endDate);
    }

    public List<Object[]> countUsersByProvince() {
        return userRepository.countUsersByProvince();
    }

    // Account management
    public void deactivateAccount(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setIsActive(false);
        user.setAccountDeactivatedAt(LocalDateTime.now());
        
        userRepository.save(user);
    }

    public void deleteAccount(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Mark for deletion instead of hard delete for PIPEDA compliance
        user.setAccountDeletedAt(LocalDateTime.now());
        user.setIsActive(false);
        
        userRepository.save(user);
    }

    // Privacy and data retention
    public void requestDataDeletion(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setDataDeletionRequested(true);
        user.setDataDeletionRequestedAt(LocalDateTime.now());
        
        userRepository.save(user);
    }

    public void processDataRetentionExpiry() {
        List<User> expiredUsers = findUsersWithExpiredDataRetention();
        
        for (User user : expiredUsers) {
            // Anonymize user data
            user.setFirstName("Deleted");
            user.setLastName("User");
            user.setEmail("deleted_" + user.getId() + "@silkywhisper.com");
            user.setPhoneNumber(null);
            user.setIsActive(false);
            
            userRepository.save(user);
        }
    }

    // Search functionality
    public List<User> searchUsers(String searchTerm) {
        return userRepository.findBySearchTerm(searchTerm, 
            org.springframework.data.domain.PageRequest.of(0, 50)).getContent();
    }

    // Validation helpers
    public boolean isValidCanadianUser(User user) {
        return user.getDefaultShippingAddress() != null && 
               "Canada".equalsIgnoreCase(user.getDefaultShippingAddress().getCountry());
    }

    public boolean canAccessAdultContent(User user) {
        return user.getIsAgeVerified() && user.getIsActive();
    }
}