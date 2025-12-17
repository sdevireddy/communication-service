package com.zen.communication.repository;

import com.zen.entities.tenant.TenantWhatsAppConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface WhatsAppConfigRepository extends JpaRepository<TenantWhatsAppConfig, Long> {
    
    /**
     * Find active WhatsApp configuration
     */
    Optional<TenantWhatsAppConfig> findByIsActive(Boolean isActive);
    
    /**
     * Find active configuration for a specific tenant
     */
    Optional<TenantWhatsAppConfig> findByTenantIdAndIsActive(String tenantId, Boolean isActive);
    
    /**
     * Find all configurations for a tenant
     */
    List<TenantWhatsAppConfig> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    
    /**
     * Find configuration by phone number
     */
    Optional<TenantWhatsAppConfig> findByPhoneNumberAndIsActive(String phoneNumber, Boolean isActive);
    
    /**
     * Find configuration by business account ID
     */
    Optional<TenantWhatsAppConfig> findByBusinessAccountIdAndIsActive(String businessAccountId, Boolean isActive);
    
    /**
     * Find the most recent configuration
     */
    Optional<TenantWhatsAppConfig> findFirstByOrderByIdDesc();
    
    /**
     * Check if tenant has active WhatsApp configuration
     */
    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM TenantWhatsAppConfig c " +
           "WHERE c.tenantId = :tenantId AND c.isActive = true")
    boolean existsByTenantIdAndIsActive(@Param("tenantId") String tenantId);
    
    /**
     * Find all active configurations
     */
    List<TenantWhatsAppConfig> findByIsActiveOrderByCreatedAtDesc(Boolean isActive);
}
