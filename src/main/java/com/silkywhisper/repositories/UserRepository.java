package com.silkywhisper.repositories;

import com.silkywhisper.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User entity operations
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Basic user queries
    Optional<User> findByEmail(String email);
    
    Optional<User> findByEmailIgnoreCase(String email);
    
    boolean existsByEmail(String email);
    
    boolean existsByEmailIgnoreCase(String email);

    // Age verification queries
    @Query("SELECT u FROM User u WHERE u.isAgeVerified = true")
    List<User> findAgeVerifiedUsers();

    @Query("SELECT u FROM User u WHERE u.isAgeVerified = false AND u.createdAt < :cutoffDate")
    List<User> findUnverifiedUsersOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    // PIPEDA compliance queries
    @Query("SELECT u FROM User u WHERE u.dataRetentionExpiresAt IS NOT NULL AND u.dataRetentionExpiresAt < :now")
    List<User> findUsersWithExpiredDataRetention(@Param("now") LocalDateTime now);

    @Query("SELECT u FROM User u WHERE u.marketingConsent = true")
    List<User> findUsersWithMarketingConsent();

    // User activity queries
    @Query("SELECT u FROM User u WHERE u.lastLoginAt > :since")
    List<User> findActiveUsersSince(@Param("since") LocalDateTime since);

    @Query("SELECT u FROM User u WHERE u.lastLoginAt < :cutoff OR u.lastLoginAt IS NULL")
    List<User> findInactiveUsersBefore(@Param("cutoff") LocalDateTime cutoff);

    // Search and filtering
    @Query("SELECT u FROM User u WHERE " +
           "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<User> findBySearchTerm(@Param("searchTerm") String searchTerm, Pageable pageable);

    // Role-based queries
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findByRoleName(@Param("roleName") String roleName);

    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name IN :roleNames")
    List<User> findByRoleNames(@Param("roleNames") List<String> roleNames);

    // Location-based queries (for Canadian provinces)
    @Query("SELECT u FROM User u WHERE u.defaultShippingAddress.province = :province")
    List<User> findByProvince(@Param("province") String province);

    @Query("SELECT u.defaultShippingAddress.province, COUNT(u) FROM User u " +
           "WHERE u.defaultShippingAddress.province IS NOT NULL " +
           "GROUP BY u.defaultShippingAddress.province")
    List<Object[]> countUsersByProvince();

    // Analytics queries
    @Query("SELECT COUNT(u) FROM User u WHERE u.createdAt >= :startDate AND u.createdAt <= :endDate")
    Long countNewUsersInPeriod(@Param("startDate") LocalDateTime startDate, 
                               @Param("endDate") LocalDateTime endDate);

    @Query("SELECT DATE(u.createdAt), COUNT(u) FROM User u " +
           "WHERE u.createdAt >= :startDate AND u.createdAt <= :endDate " +
           "GROUP BY DATE(u.createdAt) ORDER BY DATE(u.createdAt)")
    List<Object[]> getUserRegistrationStats(@Param("startDate") LocalDateTime startDate,
                                           @Param("endDate") LocalDateTime endDate);
}