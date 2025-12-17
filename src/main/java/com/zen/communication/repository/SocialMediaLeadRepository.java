package com.zen.communication.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.zen.entities.tenant.SocialMediaLead;

// @Repository
public interface SocialMediaLeadRepository extends JpaRepository<SocialMediaLead, Long> {
    
    /**
     * Find leads by tenant ID
     */
    List<SocialMediaLead> findByTenantId(String tenantId);
    
    /**
     * Find leads by platform
     */
    List<SocialMediaLead> findByPlatform(String platform);
    
    /**
     * Find leads by tenant ID and platform
     */
    List<SocialMediaLead> findByTenantIdAndPlatform(String tenantId, String platform);
    
    /**
     * Find leads by status
     */
    List<SocialMediaLead> findByStatus(String status);
    
    /**
     * Find leads by tenant ID and status
     */
    List<SocialMediaLead> findByTenantIdAndStatus(String tenantId, String status);
    
    /**
     * Find leads by email
     */
    Optional<SocialMediaLead> findByEmail(String email);
    
    /**
     * Find leads by tenant ID and email
     */
    Optional<SocialMediaLead> findByTenantIdAndEmail(String tenantId, String email);
    
    /**
     * Find leads by phone
     */
    List<SocialMediaLead> findByPhone(String phone);
    
    /**
     * Find leads by tenant ID and phone
     */
    List<SocialMediaLead> findByTenantIdAndPhone(String tenantId, String phone);
    
    /**
     * Find leads by platform lead ID (from social media platform)
     */
    Optional<SocialMediaLead> findByPlatformLeadId(String platformLeadId);
    
    /**
     * Find leads by tenant ID and platform lead ID
     */
    Optional<SocialMediaLead> findByTenantIdAndPlatformLeadId(String tenantId, String platformLeadId);
    
    /**
     * Find leads created within a date range
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.createdAt BETWEEN :startDate AND :endDate")
    List<SocialMediaLead> findByTenantIdAndCreatedAtBetween(
            @Param("tenantId") String tenantId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
    
    /**
     * Find leads by campaign ID
     */
    List<SocialMediaLead> findByCampaignId(String campaignId);
    
    /**
     * Find leads by tenant ID and campaign ID
     */
    List<SocialMediaLead> findByTenantIdAndCampaignId(String tenantId, String campaignId);
    
    /**
     * Find leads by ad ID
     */
    List<SocialMediaLead> findByAdId(String adId);
    
    /**
     * Find leads by tenant ID and ad ID
     */
    List<SocialMediaLead> findByTenantIdAndAdId(String tenantId, String adId);
    
    /**
     * Find leads assigned to a specific user
     */
    List<SocialMediaLead> findByAssignedTo(Long assignedTo);
    
    /**
     * Find leads by tenant ID and assigned user
     */
    List<SocialMediaLead> findByTenantIdAndAssignedTo(String tenantId, Long assignedTo);
    
    /**
    /**
    /**
    /**
    /**
     * Find leads by tenant ID and lead source
     */
    List<SocialMediaLead> findByTenantIdAndLeadSource(String tenantId, String leadSource);
    
    /**
     * Find leads by priority
     */
    List<SocialMediaLead> findByPriority(String priority);
    
    /**
     * Find leads by tenant ID and priority
     */
    List<SocialMediaLead> findByTenantIdAndPriority(String tenantId, String priority);
    
    /**
     * Count leads by tenant ID
     */
    long countByTenantId(String tenantId);
    
    /**
     * Count leads by tenant ID and status
     */
    long countByTenantIdAndStatus(String tenantId, String status);
    
    /**
     * Count leads by tenant ID and platform
     */
    long countByTenantIdAndPlatform(String tenantId, String platform);
    
    /**
     * Find recent leads for a tenant (last 30 days)
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.createdAt >= :thirtyDaysAgo ORDER BY s.createdAt DESC")
    List<SocialMediaLead> findRecentLeadsByTenantId(
            @Param("tenantId") String tenantId,
            @Param("thirtyDaysAgo") LocalDateTime thirtyDaysAgo
    );
    
    /**
     * Find leads with high lead score
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.leadScore >= :minScore ORDER BY s.leadScore DESC")
    List<SocialMediaLead> findHighScoreLeadsByTenantId(
            @Param("tenantId") String tenantId,
            @Param("minScore") Double minScore
    );
    
    /**
     * Find unassigned leads
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.assignedTo IS NULL")
    List<SocialMediaLead> findUnassignedLeadsByTenantId(@Param("tenantId") String tenantId);
    
    /**
     * Find leads that need follow-up
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.status IN ('NEW', 'CONTACTED', 'QUALIFIED') AND s.updatedAt < :followUpDate")
    List<SocialMediaLead> findLeadsNeedingFollowUp(
            @Param("tenantId") String tenantId,
            @Param("followUpDate") LocalDateTime followUpDate
    );
    
    /**
     * Find leads by tenant ID and date range
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND DATE(s.createdAt) BETWEEN :startDate AND :endDate")
    List<SocialMediaLead> findByTenantIdAndDateRange(
            @Param("tenantId") String tenantId,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate
    );
    
    /**
     * Check if lead exists by platform lead ID and platform
     */
    boolean existsByPlatformLeadIdAndPlatform(String platformLeadId, String platform);
    
    /**
     * Find leads by tenant ID, platform, and platform lead ID
     */
    Optional<SocialMediaLead> findByTenantIdAndPlatformAndPlatformLeadId(String tenantId, String platform, String platformLeadId);
    
    /**
     * Find leads by tenant ID and lead score greater than threshold
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.leadScore > :minScore AND s.status = :status ORDER BY s.leadScore DESC")
    List<SocialMediaLead> findByTenantIdAndLeadScoreGreaterThanAndStatus(
            @Param("tenantId") String tenantId,
            @Param("minScore") Integer minScore,
            @Param("status") String status
    );
    

    
    /**
     * Find leads by interest level
     */
    List<SocialMediaLead> findByTenantIdAndInterestLevel(String tenantId, String interestLevel);
    
    /**
     * Find leads by timeline
     */
    List<SocialMediaLead> findByTenantIdAndTimeline(String tenantId, String timeline);
    
    /**
     * Find leads by budget range
     */
    List<SocialMediaLead> findByTenantIdAndBudgetRange(String tenantId, String budgetRange);
    

    
    /**
     * Find leads by ad set ID
     */
    List<SocialMediaLead> findByTenantIdAndAdSetId(String tenantId, String adSetId);
    
    /**
     * Find leads by UTM parameters
     */
    List<SocialMediaLead> findByTenantIdAndUtmSource(String tenantId, String utmSource);
    List<SocialMediaLead> findByTenantIdAndUtmCampaign(String tenantId, String utmCampaign);
    
    /**
     * Find leads that need follow-up today
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND DATE(s.nextFollowUpAt) = CURRENT_DATE")
    List<SocialMediaLead> findLeadsForFollowUpToday(@Param("tenantId") String tenantId);
    
    /**
     * Find overdue follow-ups
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.nextFollowUpAt < :now AND s.status NOT IN ('CONVERTED', 'REJECTED', 'LOST')")
    List<SocialMediaLead> findOverdueFollowUps(@Param("tenantId") String tenantId, @Param("now") LocalDateTime now);
    
    /**
     * Find hot leads (high score, recent, not contacted)
     */
    @Query("SELECT s FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.leadScore >= 80 AND s.createdAt >= :recentDate AND s.lastContactedAt IS NULL ORDER BY s.leadScore DESC, s.createdAt DESC")
    List<SocialMediaLead> findHotLeads(@Param("tenantId") String tenantId, @Param("recentDate") LocalDateTime recentDate);
    
    /**
     * Find leads by location
     */
    List<SocialMediaLead> findByTenantIdAndCountry(String tenantId, String country);
    List<SocialMediaLead> findByTenantIdAndCity(String tenantId, String city);
    
    /**
     * Count leads by various dimensions for analytics
     */
    @Query("SELECT s.platform, COUNT(s) FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.createdAt BETWEEN :startDate AND :endDate GROUP BY s.platform")
    List<Object[]> countByPlatformAndDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT s.status, COUNT(s) FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.createdAt BETWEEN :startDate AND :endDate GROUP BY s.status")
    List<Object[]> countByStatusAndDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT s.leadSource, COUNT(s) FROM SocialMediaLead s WHERE s.tenantId = :tenantId AND s.createdAt BETWEEN :startDate AND :endDate GROUP BY s.leadSource")
    List<Object[]> countByLeadSourceAndDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
