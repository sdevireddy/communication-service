package com.zen.communication.repository;

import com.zen.entities.tenant.TenantWhatsAppConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface TenantWhatsAppConfigRepository extends JpaRepository<TenantWhatsAppConfig, Long> {
    Optional<TenantWhatsAppConfig> findByTenantIdAndIsActive(String tenantId, Boolean isActive);
}
