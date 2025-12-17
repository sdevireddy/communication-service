package com.zen.communication.service;

import com.zen.communication.config.TenantContext;
import com.zen.entities.tenant.GoogleAdsAccount;
import com.zen.entities.tenant.GoogleAdsLead;
import com.zen.entities.tenant.KeywordPerformance;
import com.zen.communication.repository.GoogleAdsAccountRepository;
import com.zen.communication.repository.GoogleAdsLeadRepository;
import com.zen.communication.repository.KeywordPerformanceRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Google Ads Service for managing Google Ads integration
 * Handles account management, lead capture, keyword tracking, and campaign analytics
 */
@Service
@Transactional
public class GoogleAdsService {
    
    private static final Logger logger = LoggerFactory.getLogger(GoogleAdsService.class);
    
    @Autowired
    private GoogleAdsAccountRepository googleAdsAccountRepository;
    
    @Autowired
    private GoogleAdsLeadRepository googleAdsLeadRepository;
    
    @Autowired
    private KeywordPerformanceRepository keywordPerformanceRepository;
    
    @Autowired
    private LeadIntegrationService leadIntegrationService;
    
    @Autowired
    private TenantConfigurationService tenantConfigurationService;
    
    // =====================================================
    // ACCOUNT MANAGEMENT
    // =====================================================
    
    /**
     * Connect a Google Ads account for the current tenant
     */
    public Map<String, Object> connectGoogleAdsAccount(Map<String, Object> request) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔗 Connecting Google Ads account for tenant: {}", tenantId);
        
        try {
            // Get tenant-specific Google Ads configuration
            Map<String, Object> tenantConfig = tenantConfigurationService.getGoogleAdsConfig();
            
            String customerId = (String) request.get("customerId");
            String accessToken = (String) request.get("accessToken");
            String refreshToken = (String) request.get("refreshToken");
            
            // Validate required fields
            if (customerId == null || accessToken == null) {
                return Map.of(
                    "status", "error",
                    "message", "Customer ID and access token are required"
                );
            }
            
            // Validate tenant has Google Ads configuration
            if (!tenantConfig.containsKey("clientId") || tenantConfig.get("clientId") == null) {
                return Map.of(
                    "status", "error",
                    "message", "Google Ads not configured for this tenant. Please contact administrator."
                );
            }
            
            // Check if account already exists in tenant schema
            if (googleAdsAccountRepository.existsByTenantIdAndCustomerId(tenantId, customerId)) {
                return Map.of(
                    "status", "error",
                    "message", "Google Ads account already connected for this tenant"
                );
            }
            
            // Create new account record in tenant schema
            GoogleAdsAccount account = new GoogleAdsAccount(tenantId, customerId);
            account.setAccessToken(accessToken);
            account.setRefreshToken(refreshToken);
            account.setAccountName((String) request.get("accountName"));
            account.setAccountEmail((String) request.get("accountEmail"));
            account.setCurrencyCode((String) request.get("currencyCode"));
            account.setTimeZone((String) request.get("timeZone"));
            
            // Save account to tenant schema
            account = googleAdsAccountRepository.save(account);
            
            // Test connection using tenant-specific config
            Map<String, Object> accountDetails = fetchAccountDetailsWithTenantConfig(account, tenantConfig);
            
            // Update account with fetched details
            if ("success".equals(accountDetails.get("status"))) {
                updateAccountDetails(account, accountDetails);
                googleAdsAccountRepository.save(account);
            }
            
            // Save Google Ads configuration to tenant if provided
            if (request.containsKey("clientId") || request.containsKey("clientSecret")) {
                Map<String, Object> configToSave = new HashMap<>();
                if (request.get("clientId") != null) {
                    configToSave.put("client_id", request.get("clientId"));
                }
                if (request.get("clientSecret") != null) {
                    configToSave.put("client_secret", request.get("clientSecret"));
                }
                if (request.get("developerToken") != null) {
                    configToSave.put("developer_token", request.get("developerToken"));
                }
                
                tenantConfigurationService.saveTenantConfiguration("GOOGLE_ADS", configToSave);
            }
            
            logger.info("✅ Google Ads account connected successfully for tenant {}: {}", tenantId, customerId);
            
            return Map.of(
                "status", "success",
                "tenantId", tenantId,
                "accountId", account.getId(),
                "customerId", customerId,
                "accountDetails", accountDetails,
                "webhookUrl", tenantConfigurationService.getTenantWebhookUrl("google-ads", "lead"),
                "message", "Google Ads account connected successfully"
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to connect Google Ads account for tenant {}: {}", tenantId, e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to connect account: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get all connected Google Ads accounts for current tenant
     */
    public Map<String, Object> getConnectedAccounts() {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📋 Getting connected Google Ads accounts for tenant: {}", tenantId);
        
        try {
            List<GoogleAdsAccount> accounts = googleAdsAccountRepository.findByTenantId(tenantId);
            
            List<Map<String, Object>> accountList = new ArrayList<>();
            for (GoogleAdsAccount account : accounts) {
                Map<String, Object> accountInfo = new HashMap<>();
                accountInfo.put("id", account.getId());
                accountInfo.put("customerId", account.getCustomerId());
                accountInfo.put("accountName", account.getAccountName());
                accountInfo.put("accountEmail", account.getAccountEmail());
                accountInfo.put("currencyCode", account.getCurrencyCode());
                accountInfo.put("timeZone", account.getTimeZone());
                accountInfo.put("isActive", account.getIsActive());
                accountInfo.put("lastSyncAt", account.getLastSyncAt());
                accountInfo.put("createdAt", account.getCreatedAt());
                
                accountList.add(accountInfo);
            }
            
            return Map.of(
                "status", "success",
                "accounts", accountList,
                "totalAccounts", accounts.size()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get connected accounts: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get accounts: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // LEAD MANAGEMENT
    // =====================================================
    
    /**
     * Sync leads from Google Ads for all connected accounts
     */
    public Map<String, Object> syncGoogleAdsLeads(String dateRange) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🔄 Syncing Google Ads leads for tenant: {} ({})", tenantId, dateRange);
        
        try {
            List<GoogleAdsAccount> activeAccounts = googleAdsAccountRepository.findActiveAccountsByTenant(tenantId);
            
            if (activeAccounts.isEmpty()) {
                return Map.of(
                    "status", "warning",
                    "message", "No active Google Ads accounts found"
                );
            }
            
            int totalProcessed = 0;
            int totalNewLeads = 0;
            int totalErrors = 0;
            Map<String, Object> accountResults = new HashMap<>();
            
            for (GoogleAdsAccount account : activeAccounts) {
                try {
                    Map<String, Object> result = syncLeadsForAccount(account, dateRange);
                    accountResults.put(account.getCustomerId(), result);
                    
                    totalProcessed += (Integer) result.getOrDefault("processedCount", 0);
                    totalNewLeads += (Integer) result.getOrDefault("newLeadsCount", 0);
                    totalErrors += (Integer) result.getOrDefault("errorCount", 0);
                    
                } catch (Exception e) {
                    logger.error("Failed to sync leads for account {}: {}", account.getCustomerId(), e.getMessage());
                    totalErrors++;
                    accountResults.put(account.getCustomerId(), Map.of(
                        "status", "error",
                        "message", e.getMessage()
                    ));
                }
            }
            
            logger.info("✅ Google Ads lead sync completed: {} processed, {} new leads", totalProcessed, totalNewLeads);
            
            return Map.of(
                "status", "success",
                "totalProcessed", totalProcessed,
                "totalNewLeads", totalNewLeads,
                "totalErrors", totalErrors,
                "accountResults", accountResults,
                "message", String.format("Synced %d new leads from %d accounts", totalNewLeads, activeAccounts.size())
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to sync Google Ads leads: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to sync leads: " + e.getMessage()
            );
        }
    }
    
    /**
     * Process a Google Ads lead and integrate with CRM
     */
    public Map<String, Object> processGoogleAdsLead(GoogleAdsLead googleAdsLead) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("🎯 Processing Google Ads lead for tenant: {}", tenantId);
        
        try {
            // Calculate lead score
            int leadScore = calculateGoogleAdsLeadScore(googleAdsLead);
            googleAdsLead.setLeadScore(leadScore);
            
            // Create CRM lead data
            Map<String, Object> crmLeadData = createCRMLeadData(googleAdsLead);
            
            // Integrate with CRM service
            Map<String, Object> crmResult = leadIntegrationService.processSocialMediaLead(null); // Placeholder
            
            if ("success".equals(crmResult.get("status"))) {
                Long crmLeadId = (Long) crmResult.get("leadId");
                googleAdsLead.setCrmLeadId(crmLeadId);
                googleAdsLead.setStatus("PROCESSED");
                
                // Assign lead based on score
                assignGoogleAdsLead(googleAdsLead, leadScore);
                
                // Save updated lead
                googleAdsLeadRepository.save(googleAdsLead);
                
                logger.info("✅ Google Ads lead processed successfully: {} -> CRM Lead: {}", 
                           googleAdsLead.getGoogleLeadId(), crmLeadId);
                
                return Map.of(
                    "status", "success",
                    "googleLeadId", googleAdsLead.getId(),
                    "crmLeadId", crmLeadId,
                    "leadScore", leadScore,
                    "assignedTo", googleAdsLead.getAssignedTo(),
                    "message", "Google Ads lead processed successfully"
                );
            } else {
                googleAdsLead.setStatus("ERROR");
                googleAdsLeadRepository.save(googleAdsLead);
                
                return Map.of(
                    "status", "error",
                    "message", "Failed to create CRM lead: " + crmResult.get("message")
                );
            }
            
        } catch (Exception e) {
            logger.error("❌ Failed to process Google Ads lead: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to process lead: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // KEYWORD TRACKING
    // =====================================================
    
    /**
     * Sync keyword performance data from Google Ads
     */
    public Map<String, Object> syncKeywordPerformance(String dateRange) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📊 Syncing keyword performance for tenant: {} ({})", tenantId, dateRange);
        
        try {
            List<GoogleAdsAccount> activeAccounts = googleAdsAccountRepository.findActiveAccountsByTenant(tenantId);
            
            if (activeAccounts.isEmpty()) {
                return Map.of(
                    "status", "warning",
                    "message", "No active Google Ads accounts found"
                );
            }
            
            int totalKeywords = 0;
            Map<String, Object> accountResults = new HashMap<>();
            
            for (GoogleAdsAccount account : activeAccounts) {
                try {
                    Map<String, Object> result = syncKeywordsForAccount(account, dateRange);
                    accountResults.put(account.getCustomerId(), result);
                    totalKeywords += (Integer) result.getOrDefault("keywordCount", 0);
                    
                } catch (Exception e) {
                    logger.error("Failed to sync keywords for account {}: {}", account.getCustomerId(), e.getMessage());
                    accountResults.put(account.getCustomerId(), Map.of(
                        "status", "error",
                        "message", e.getMessage()
                    ));
                }
            }
            
            logger.info("✅ Keyword performance sync completed: {} keywords processed", totalKeywords);
            
            return Map.of(
                "status", "success",
                "totalKeywords", totalKeywords,
                "accountResults", accountResults,
                "message", String.format("Synced performance data for %d keywords", totalKeywords)
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to sync keyword performance: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to sync keyword performance: " + e.getMessage()
            );
        }
    }
    
    /**
     * Get keyword performance analytics
     */
    public Map<String, Object> getKeywordAnalytics(String dateRange, String campaignId) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📈 Getting keyword analytics for tenant: {} ({})", tenantId, dateRange);
        
        try {
            LocalDate[] dates = parseDateRange(dateRange);
            LocalDate startDate = dates[0];
            LocalDate endDate = dates[1];
            
            List<KeywordPerformance> keywords;
            if (campaignId != null && !campaignId.isEmpty()) {
                keywords = keywordPerformanceRepository.findByTenantIdAndCampaignId(tenantId, campaignId);
            } else {
                keywords = keywordPerformanceRepository.findByTenantIdAndDateBetween(tenantId, startDate, endDate);
            }
            
            // Calculate summary metrics
            Map<String, Object> summary = calculateKeywordSummary(keywords);
            
            // Get top performing keywords
            List<Map<String, Object>> topKeywords = getTopKeywords(keywords, 10);
            
            // Get keyword trends
            Map<String, Object> trends = calculateKeywordTrends(tenantId, startDate, endDate);
            
            return Map.of(
                "status", "success",
                "dateRange", dateRange,
                "summary", summary,
                "topKeywords", topKeywords,
                "trends", trends,
                "totalKeywords", keywords.size()
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get keyword analytics: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get keyword analytics: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // CAMPAIGN ANALYTICS
    // =====================================================
    
    /**
     * Get comprehensive Google Ads dashboard
     */
    public Map<String, Object> getGoogleAdsDashboard(String dateRange) {
        String tenantId = TenantContext.getCurrentTenant();
        logger.info("📊 Getting Google Ads dashboard for tenant: {} ({})", tenantId, dateRange);
        
        try {
            LocalDate[] dates = parseDateRange(dateRange);
            LocalDate startDate = dates[0];
            LocalDate endDate = dates[1];
            
            // Account summary
            Map<String, Object> accountSummary = getAccountSummary(tenantId);
            
            // Lead metrics
            Map<String, Object> leadMetrics = getLeadMetrics(tenantId, startDate, endDate);
            
            // Keyword performance
            Map<String, Object> keywordMetrics = getKeywordMetrics(tenantId, startDate, endDate);
            
            // Campaign performance
            Map<String, Object> campaignMetrics = getCampaignMetrics(tenantId, startDate, endDate);
            
            // ROI analysis
            Map<String, Object> roiAnalysis = getROIAnalysis(tenantId, startDate, endDate);
            
            return Map.of(
                "status", "success",
                "dateRange", dateRange,
                "accountSummary", accountSummary,
                "leadMetrics", leadMetrics,
                "keywordMetrics", keywordMetrics,
                "campaignMetrics", campaignMetrics,
                "roiAnalysis", roiAnalysis,
                "generatedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            );
            
        } catch (Exception e) {
            logger.error("❌ Failed to get Google Ads dashboard: {}", e.getMessage(), e);
            return Map.of(
                "status", "error",
                "message", "Failed to get dashboard: " + e.getMessage()
            );
        }
    }
    
    // =====================================================
    // HELPER METHODS
    // =====================================================
    
    private Map<String, Object> fetchAccountDetailsWithTenantConfig(GoogleAdsAccount account, Map<String, Object> tenantConfig) {
        // Implementation to fetch account details from Google Ads API using tenant-specific config
        String clientId = (String) tenantConfig.get("clientId");
        String developerToken = (String) tenantConfig.get("developer_token");
        
        logger.info("Fetching account details for tenant {} using client ID: {}", account.getTenantId(), clientId);
        
        // This would use the Google Ads API client with tenant-specific credentials
        return Map.of(
            "status", "success",
            "accountName", "Tenant " + account.getTenantId() + " Account",
            "currencyCode", "USD",
            "timeZone", "America/New_York",
            "clientId", clientId
        );
    }
    
    private void updateAccountDetails(GoogleAdsAccount account, Map<String, Object> details) {
        if (details.get("accountName") != null) {
            account.setAccountName((String) details.get("accountName"));
        }
        if (details.get("currencyCode") != null) {
            account.setCurrencyCode((String) details.get("currencyCode"));
        }
        if (details.get("timeZone") != null) {
            account.setTimeZone((String) details.get("timeZone"));
        }
        account.setLastSyncAt(LocalDateTime.now());
    }
    
    private Map<String, Object> syncLeadsForAccount(GoogleAdsAccount account, String dateRange) {
        // Implementation to sync leads from Google Ads API
        // This would fetch leads from Google Ads Lead Forms
        
        // Mock implementation
        List<Map<String, Object>> mockLeads = Arrays.asList(
            Map.of(
                "googleLeadId", "lead_123",
                "name", "John Doe",
                "email", "john@example.com",
                "phone", "+1234567890",
                "campaignId", "campaign_123",
                "campaignName", "Sample Campaign"
            )
        );
        
        int processedCount = 0;
        int newLeadsCount = 0;
        
        for (Map<String, Object> leadData : mockLeads) {
            String googleLeadId = (String) leadData.get("googleLeadId");
            
            if (!googleAdsLeadRepository.existsByTenantIdAndGoogleLeadId(account.getTenantId(), googleLeadId)) {
                GoogleAdsLead lead = createGoogleAdsLeadFromData(account, leadData);
                googleAdsLeadRepository.save(lead);
                
                // Process lead
                processGoogleAdsLead(lead);
                newLeadsCount++;
            }
            processedCount++;
        }
        
        return Map.of(
            "status", "success",
            "processedCount", processedCount,
            "newLeadsCount", newLeadsCount,
            "errorCount", 0
        );
    }
    
    private GoogleAdsLead createGoogleAdsLeadFromData(GoogleAdsAccount account, Map<String, Object> leadData) {
        GoogleAdsLead lead = new GoogleAdsLead(account.getTenantId(), (String) leadData.get("googleLeadId"));
        lead.setGoogleAdsAccountId(account.getId());
        lead.setCampaignId((String) leadData.get("campaignId"));
        lead.setCampaignName((String) leadData.get("campaignName"));
        lead.setName((String) leadData.get("name"));
        lead.setEmail((String) leadData.get("email"));
        lead.setPhone((String) leadData.get("phone"));
        lead.setCompany((String) leadData.get("company"));
        lead.setJobTitle((String) leadData.get("jobTitle"));
        lead.setLocation((String) leadData.get("location"));
        
        return lead;
    }
    
    private int calculateGoogleAdsLeadScore(GoogleAdsLead lead) {
        int score = 50; // Base score
        
        // Email scoring
        if (lead.getEmail() != null && !lead.getEmail().isEmpty()) {
            score += 15;
            if (isBusinessEmail(lead.getEmail())) {
                score += 10;
            }
        }
        
        // Phone scoring
        if (lead.getPhone() != null && !lead.getPhone().isEmpty()) {
            score += 15;
        }
        
        // Company scoring
        if (lead.getCompany() != null && !lead.getCompany().isEmpty()) {
            score += 20;
        }
        
        // Job title scoring
        if (lead.getJobTitle() != null && !lead.getJobTitle().isEmpty()) {
            score += 10;
            if (isDecisionMakerTitle(lead.getJobTitle())) {
                score += 15;
            }
        }
        
        return Math.min(score, 100);
    }
    
    private boolean isBusinessEmail(String email) {
        String[] personalDomains = {"gmail.com", "yahoo.com", "hotmail.com", "outlook.com"};
        String domain = email.substring(email.indexOf("@") + 1).toLowerCase();
        return Arrays.stream(personalDomains).noneMatch(domain::equals);
    }
    
    private boolean isDecisionMakerTitle(String title) {
        String[] decisionMakerTitles = {"ceo", "cto", "cfo", "president", "director", "manager", "head"};
        String lowerTitle = title.toLowerCase();
        return Arrays.stream(decisionMakerTitles).anyMatch(lowerTitle::contains);
    }
    
    private Map<String, Object> createCRMLeadData(GoogleAdsLead googleAdsLead) {
        Map<String, Object> crmData = new HashMap<>();
        crmData.put("name", googleAdsLead.getName());
        crmData.put("email", googleAdsLead.getEmail());
        crmData.put("phone", googleAdsLead.getPhone());
        crmData.put("company", googleAdsLead.getCompany());
        crmData.put("jobTitle", googleAdsLead.getJobTitle());
        crmData.put("location", googleAdsLead.getLocation());
        crmData.put("leadScore", googleAdsLead.getLeadScore());
        crmData.put("source", "Google Ads");
        crmData.put("sourceDetails", Map.of(
            "campaignId", googleAdsLead.getCampaignId(),
            "campaignName", googleAdsLead.getCampaignName(),
            "keyword", googleAdsLead.getKeyword()
        ));
        
        return crmData;
    }
    
    private void assignGoogleAdsLead(GoogleAdsLead lead, int score) {
        // Simple assignment logic based on score
        if (score >= 80) {
            lead.setAssignedTo(1L); // Senior sales rep
        } else if (score >= 60) {
            lead.setAssignedTo(2L); // Regular sales rep
        } else {
            lead.setAssignedTo(3L); // Inside sales
        }
    }
    
    private Map<String, Object> syncKeywordsForAccount(GoogleAdsAccount account, String dateRange) {
        // Mock implementation - would use Google Ads API
        return Map.of(
            "status", "success",
            "keywordCount", 25
        );
    }
    
    private LocalDate[] parseDateRange(String dateRange) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate;
        
        switch (dateRange.toLowerCase()) {
            case "today":
                startDate = endDate;
                break;
            case "yesterday":
                startDate = endDate.minusDays(1);
                endDate = startDate;
                break;
            case "last_7_days":
                startDate = endDate.minusDays(7);
                break;
            case "last_30_days":
                startDate = endDate.minusDays(30);
                break;
            case "last_90_days":
                startDate = endDate.minusDays(90);
                break;
            default:
                startDate = endDate.minusDays(30);
        }
        
        return new LocalDate[]{startDate, endDate};
    }
    
    // Additional helper methods for analytics
    private Map<String, Object> calculateKeywordSummary(List<KeywordPerformance> keywords) {
        long totalImpressions = keywords.stream().mapToLong(k -> k.getImpressions() != null ? k.getImpressions() : 0).sum();
        long totalClicks = keywords.stream().mapToLong(k -> k.getClicks() != null ? k.getClicks() : 0).sum();
        BigDecimal totalCost = keywords.stream()
            .map(k -> k.getCost() != null ? k.getCost() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalConversions = keywords.stream().mapToLong(k -> k.getConversions() != null ? k.getConversions() : 0).sum();
        
        BigDecimal avgCTR = totalImpressions > 0 ? 
            BigDecimal.valueOf(totalClicks).divide(BigDecimal.valueOf(totalImpressions), 4, RoundingMode.HALF_UP) : 
            BigDecimal.ZERO;
        
        BigDecimal avgCPC = totalClicks > 0 ? 
            totalCost.divide(BigDecimal.valueOf(totalClicks), 2, RoundingMode.HALF_UP) : 
            BigDecimal.ZERO;
        
        return Map.of(
            "totalImpressions", totalImpressions,
            "totalClicks", totalClicks,
            "totalCost", totalCost,
            "totalConversions", totalConversions,
            "avgCTR", avgCTR,
            "avgCPC", avgCPC
        );
    }
    
    private List<Map<String, Object>> getTopKeywords(List<KeywordPerformance> keywords, int limit) {
        return keywords.stream()
            .sorted((k1, k2) -> Long.compare(
                k2.getClicks() != null ? k2.getClicks() : 0,
                k1.getClicks() != null ? k1.getClicks() : 0
            ))
            .limit(limit)
            .map(k -> {
                Map<String, Object> keywordMap = new HashMap<>();
                keywordMap.put("keyword", k.getKeyword());
                keywordMap.put("clicks", k.getClicks() != null ? k.getClicks() : 0);
                keywordMap.put("impressions", k.getImpressions() != null ? k.getImpressions() : 0);
                keywordMap.put("cost", k.getCost() != null ? k.getCost() : BigDecimal.ZERO);
                keywordMap.put("conversions", k.getConversions() != null ? k.getConversions() : 0);
                keywordMap.put("ctr", k.getCtr() != null ? k.getCtr() : BigDecimal.ZERO);
                return keywordMap;
            })
            .collect(java.util.stream.Collectors.toList());
    }
    
    // Placeholder methods for analytics
    private Map<String, Object> calculateKeywordTrends(String tenantId, LocalDate startDate, LocalDate endDate) {
        return Map.of("trend", "increasing");
    }
    
    private Map<String, Object> getAccountSummary(String tenantId) {
        long activeAccounts = googleAdsAccountRepository.countActiveAccountsByTenant(tenantId);
        return Map.of("activeAccounts", activeAccounts);
    }
    
    private Map<String, Object> getLeadMetrics(String tenantId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        
        List<GoogleAdsLead> leads = googleAdsLeadRepository.findByTenantIdAndCreatedAtBetween(tenantId, start, end);
        
        return Map.of(
            "totalLeads", leads.size(),
            "newLeads", leads.stream().mapToInt(l -> "NEW".equals(l.getStatus()) ? 1 : 0).sum(),
            "convertedLeads", leads.stream().mapToInt(l -> "CONVERTED".equals(l.getStatus()) ? 1 : 0).sum()
        );
    }
    
    private Map<String, Object> getKeywordMetrics(String tenantId, LocalDate startDate, LocalDate endDate) {
        Double totalSpend = keywordPerformanceRepository.getTotalSpendByDateRange(tenantId, startDate, endDate);
        Long totalClicks = keywordPerformanceRepository.getTotalClicksByDateRange(tenantId, startDate, endDate);
        Long totalConversions = keywordPerformanceRepository.getTotalConversionsByDateRange(tenantId, startDate, endDate);
        
        return Map.of(
            "totalSpend", totalSpend != null ? totalSpend : 0.0,
            "totalClicks", totalClicks != null ? totalClicks : 0L,
            "totalConversions", totalConversions != null ? totalConversions : 0L
        );
    }
    
    private Map<String, Object> getCampaignMetrics(String tenantId, LocalDate startDate, LocalDate endDate) {
        return Map.of("activeCampaigns", 5); // Placeholder
    }
    
    private Map<String, Object> getROIAnalysis(String tenantId, LocalDate startDate, LocalDate endDate) {
        return Map.of("roi", 2.5); // Placeholder
    }
}
