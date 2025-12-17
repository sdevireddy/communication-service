package com.zen.communication.repository;

import com.zen.entities.tenant.KeywordPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// @Repository
public interface KeywordPerformanceRepository extends JpaRepository<KeywordPerformance, Long> {
    
    List<KeywordPerformance> findByTenantId(String tenantId);
    
    List<KeywordPerformance> findByTenantIdAndCampaignId(String tenantId, String campaignId);
    
    List<KeywordPerformance> findByTenantIdAndKeyword(String tenantId, String keyword);
    
    List<KeywordPerformance> findByTenantIdAndDateBetween(String tenantId, LocalDate startDate, LocalDate endDate);
    
    Optional<KeywordPerformance> findByTenantIdAndKeywordAndCampaignIdAndDate(
        String tenantId, String keyword, String campaignId, LocalDate date);
    
    @Query("SELECT k FROM KeywordPerformance k WHERE k.tenantId = :tenantId ORDER BY k.clicks DESC")
    List<KeywordPerformance> findTopPerformingKeywords(@Param("tenantId") String tenantId);
    
    @Query("SELECT k FROM KeywordPerformance k WHERE k.tenantId = :tenantId ORDER BY k.conversions DESC")
    List<KeywordPerformance> findTopConvertingKeywords(@Param("tenantId") String tenantId);
    
    @Query("SELECT k FROM KeywordPerformance k WHERE k.tenantId = :tenantId ORDER BY k.ctr DESC")
    List<KeywordPerformance> findHighestCTRKeywords(@Param("tenantId") String tenantId);
    
    @Query("SELECT SUM(k.cost) FROM KeywordPerformance k WHERE k.tenantId = :tenantId AND k.date BETWEEN :startDate AND :endDate")
    Double getTotalSpendByDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    @Query("SELECT SUM(k.clicks) FROM KeywordPerformance k WHERE k.tenantId = :tenantId AND k.date BETWEEN :startDate AND :endDate")
    Long getTotalClicksByDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    @Query("SELECT SUM(k.conversions) FROM KeywordPerformance k WHERE k.tenantId = :tenantId AND k.date BETWEEN :startDate AND :endDate")
    Long getTotalConversionsByDateRange(@Param("tenantId") String tenantId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    @Query("SELECT k.keyword, SUM(k.clicks), SUM(k.cost), SUM(k.conversions) FROM KeywordPerformance k " +
           "WHERE k.tenantId = :tenantId AND k.date BETWEEN :startDate AND :endDate " +
           "GROUP BY k.keyword ORDER BY SUM(k.clicks) DESC")
    List<Object[]> getKeywordSummaryByDateRange(@Param("tenantId") String tenantId, 
                                               @Param("startDate") LocalDate startDate, 
                                               @Param("endDate") LocalDate endDate);
}
