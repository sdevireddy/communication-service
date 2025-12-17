package com.zen.communication.repository;

import com.zen.entities.tenant.SocialMediaAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// @Repository
public interface SocialMediaAccountRepository extends JpaRepository<SocialMediaAccount, Long> {
    
    List<SocialMediaAccount> findByTenantId(String tenantId);
    
    List<SocialMediaAccount> findByTenantIdAndIsActive(String tenantId, Boolean isActive);
    
    List<SocialMediaAccount> findByTenantIdAndPlatform(String tenantId, String platform);
    
    Optional<SocialMediaAccount> findByTenantIdAndPlatformAndAccountId(String tenantId, String platform, String accountId);
    
    boolean existsByTenantIdAndPlatformAndAccountId(String tenantId, String platform, String accountId);
    
    @Query("SELECT s FROM SocialMediaAccount s WHERE s.tenantId = :tenantId AND s.isActive = true")
    List<SocialMediaAccount> findActiveAccountsByTenant(@Param("tenantId") String tenantId);
    
    @Query("SELECT s FROM SocialMediaAccount s WHERE s.tenantId = :tenantId AND s.platform = :platform AND s.isActive = true")
    List<SocialMediaAccount> findActiveAccountsByTenantAndPlatform(@Param("tenantId") String tenantId, @Param("platform") String platform);
    
    @Query("SELECT s FROM SocialMediaAccount s WHERE s.tokenExpiresAt < :expiryTime AND s.isActive = true")
    List<SocialMediaAccount> findAccountsWithExpiringTokens(@Param("expiryTime") LocalDateTime expiryTime);
    
    @Query("SELECT s FROM SocialMediaAccount s WHERE s.syncStatus = :status")
    List<SocialMediaAccount> findAccountsBySyncStatus(@Param("status") String status);
    
    @Query("SELECT COUNT(s) FROM SocialMediaAccount s WHERE s.tenantId = :tenantId AND s.platform = :platform AND s.isActive = true")
    long countActiveAccountsByTenantAndPlatform(@Param("tenantId") String tenantId, @Param("platform") String platform);
    
    @Query("SELECT s.platform, COUNT(s) FROM SocialMediaAccount s WHERE s.tenantId = :tenantId AND s.isActive = true GROUP BY s.platform")
    List<Object[]> getAccountCountByPlatform(@Param("tenantId") String tenantId);
}
