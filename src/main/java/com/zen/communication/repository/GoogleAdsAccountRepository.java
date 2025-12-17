package com.zen.communication.repository;

import com.zen.entities.tenant.GoogleAdsAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// @Repository
public interface GoogleAdsAccountRepository extends JpaRepository<GoogleAdsAccount, Long> {
    
    List<GoogleAdsAccount> findByTenantIdAndIsActive(String tenantId, Boolean isActive);
    
    Optional<GoogleAdsAccount> findByTenantIdAndCustomerId(String tenantId, String customerId);
    
    List<GoogleAdsAccount> findByTenantId(String tenantId);
    
    boolean existsByTenantIdAndCustomerId(String tenantId, String customerId);
    
    @Query("SELECT g FROM GoogleAdsAccount g WHERE g.tenantId = :tenantId AND g.isActive = true")
    List<GoogleAdsAccount> findActiveAccountsByTenant(@Param("tenantId") String tenantId);
    
    @Query("SELECT COUNT(g) FROM GoogleAdsAccount g WHERE g.tenantId = :tenantId AND g.isActive = true")
    long countActiveAccountsByTenant(@Param("tenantId") String tenantId);
}
