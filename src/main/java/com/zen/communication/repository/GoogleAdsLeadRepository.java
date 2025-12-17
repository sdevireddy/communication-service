package com.zen.communication.repository;

import com.zen.entities.tenant.GoogleAdsLead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// @Repository
public interface GoogleAdsLeadRepository extends JpaRepository<GoogleAdsLead, Long> {
    
    List<GoogleAdsLead> findByTenantId(String tenantId);
    
    List<GoogleAdsLead> findByTenantIdAndStatus(String tenantId, String status);
    
    Optional<GoogleAdsLead> findByTenantIdAndGoogleLeadId(String tenantId, String googleLeadId);
    
    boolean existsByTenantIdAndGoogleLeadId(String tenantId, String googleLeadId);
    
    List<GoogleAdsLead> findByTenantIdAndCampaignId(String tenantId, String campaignId);
    
    List<GoogleAdsLead> findByTenantIdAndCreatedAtBetween(String tenantId, LocalDateTime startDate, LocalDateTime endDate);
    
    @Query("SELECT g FROM GoogleAdsLead g WHERE g.tenantId = :tenantId AND g.assignedTo = :userId")
    List<GoogleAdsLead> findByTenantIdAndAssignedTo(@Param("tenantId") String tenantId, @Param("userId") Long userId);
    
    @Query("SELECT COUNT(g) FROM GoogleAdsLead g WHERE g.tenantId = :tenantId AND g.status = :status")
    long countByTenantIdAndStatus(@Param("tenantId") String tenantId, @Param("status") String status);
    
    @Query("SELECT g FROM GoogleAdsLead g WHERE g.tenantId = :tenantId AND g.leadScore >= :minScore ORDER BY g.leadScore DESC")
    List<GoogleAdsLead> findHighScoreLeads(@Param("tenantId") String tenantId, @Param("minScore") Integer minScore);
    
    @Query("SELECT g.campaignId, COUNT(g) FROM GoogleAdsLead g WHERE g.tenantId = :tenantId GROUP BY g.campaignId")
    List<Object[]> getLeadCountByCampaign(@Param("tenantId") String tenantId);
    
    @Query("SELECT g FROM GoogleAdsLead g WHERE g.tenantId = :tenantId AND g.crmLeadId IS NULL")
    List<GoogleAdsLead> findUnprocessedLeads(@Param("tenantId") String tenantId);
}
