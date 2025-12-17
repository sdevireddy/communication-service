package com.zen.communication.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Enhanced Email Verification Retry Service
 * Handles retry logic specifically for email verification emails
 */
@Service
public class EmailVerificationRetryService {

    private static final Logger logger = LoggerFactory.getLogger(EmailVerificationRetryService.class);
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Autowired
    private CommunicationRepository communicationRepository;
    
    @Autowired
    private EmailRetryService emailRetryService;
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Value("${auth.service.url:http://localhost:8081}")
    private String authServiceUrl;
    
    @Value("${app.frontend.verification-url:http://localhost:3000/verify-email}")
    private String frontendVerificationUrl;
    
    /**
     * Handle email verification failure and setup retry
     */
    @Async
    @Transactional
    public CompletableFuture<Map<String, Object>> handleVerificationEmailFailure(String email, String orgName, 
                                                                                String adminName, String token, 
                                                                                String failureReason) {
        try {
            logger.warn("🚨 Email verification failed for: {} - Reason: {}", email, failureReason);
            
            // Create communication record for the failed verification email
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.EMAIL);
            communication.setDirection(Communication.Direction.OUTBOUND);
            communication.setEntityType(Communication.EntityType.ACCOUNT); // Tenant account
            communication.setEntityId(0L); // System generated
            communication.setSubject("Verify your email to activate your " + orgName + " account");
            communication.setContent(createVerificationEmailContent(adminName, orgName, token));
            communication.setFromAddress("noreply@zencrm.com");
            communication.setToAddress(email);
            communication.setStatus(Communication.CommunicationStatus.FAILED);
            communication.setFailureReason(failureReason);
            communication.setRetryCount(0);
            communication.setCreatedBy(0L); // System user
            
            Communication saved = communicationRepository.save(communication);
            
            // Schedule retry using the email retry service
            CompletableFuture<Boolean> retryScheduled = emailRetryService.retryFailedEmail(saved.getId());
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "Email verification failure handled, retry scheduled");
            result.put("communicationId", saved.getId());
            result.put("email", email);
            result.put("retryScheduled", retryScheduled.get());
            
            return CompletableFuture.completedFuture(result);
            
        } catch (Exception e) {
            logger.error("❌ Error handling verification email failure for: {}", email, e);
            return CompletableFuture.completedFuture(Map.of(
                "success", false,
                "message", "Failed to handle email verification failure: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Resend verification email for pending tenants
     */
    @Async
    public CompletableFuture<Map<String, Object>> resendVerificationEmail(String email) {
        try {
            // Get tenant information from auth service
            Map<String, Object> tenantInfo = getTenantInfoByEmail(email);
            
            if (tenantInfo == null || !tenantInfo.containsKey("verification_token")) {
                return CompletableFuture.completedFuture(Map.of(
                    "success", false,
                    "message", "No pending verification found for this email"
                ));
            }
            
            String token = (String) tenantInfo.get("verification_token");
            String orgName = (String) tenantInfo.get("org_name");
            String adminName = (String) tenantInfo.get("admin_username");
            
            // Check if there are existing failed communications for this email
            List<Communication> existingCommunications = communicationRepository
                .findByStatusAndCommunicationType(
                    Communication.CommunicationStatus.FAILED_PERMANENTLY,
                    Communication.CommunicationType.EMAIL
                );
            
            boolean hasFailedPermanently = existingCommunications.stream()
                .anyMatch(c -> email.equals(c.getToAddress()) && 
                              c.getSubject().contains("Verify your email"));
            
            if (hasFailedPermanently) {
                logger.warn("⚠️ Email {} has permanently failed verification emails", email);
                return CompletableFuture.completedFuture(Map.of(
                    "success", false,
                    "message", "Email verification has permanently failed. Please contact support or use a different email."
                ));
            }
            
            // Create new communication record for resend
            Communication communication = new Communication();
            communication.setCommunicationType(Communication.CommunicationType.EMAIL);
            communication.setDirection(Communication.Direction.OUTBOUND);
            communication.setEntityType(Communication.EntityType.ACCOUNT);
            communication.setEntityId(0L);
            communication.setSubject("Verify your email to activate your " + orgName + " account");
            communication.setContent(createVerificationEmailContent(adminName, orgName, token));
            communication.setFromAddress("noreply@zencrm.com");
            communication.setToAddress(email);
            communication.setStatus(Communication.CommunicationStatus.DRAFT);
            communication.setRetryCount(0);
            communication.setCreatedBy(0L);
            
            Communication saved = communicationRepository.save(communication);
            
            // Attempt to send immediately
            boolean sent = attemptVerificationEmailSend(saved, token, adminName, orgName);
            
            if (sent) {
                saved.setStatus(Communication.CommunicationStatus.SENT);
                saved.setSentAt(LocalDateTime.now());
                communicationRepository.save(saved);
                
                return CompletableFuture.completedFuture(Map.of(
                    "success", true,
                    "message", "Verification email resent successfully"
                ));
            } else {
                // Schedule for retry
                emailRetryService.retryFailedEmail(saved.getId());
                
                return CompletableFuture.completedFuture(Map.of(
                    "success", true,
                    "message", "Verification email queued for retry"
                ));
            }
            
        } catch (Exception e) {
            logger.error("❌ Error resending verification email for: {}", email, e);
            return CompletableFuture.completedFuture(Map.of(
                "success", false,
                "message", "Failed to resend verification email: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Check for expired verification tokens and handle them
     */
    @Scheduled(fixedRate = 3600000) // Every hour
    @Transactional
    public void handleExpiredVerificationTokens() {
        try {
            logger.info("🔍 Checking for expired verification tokens...");
            
            // Get expired tokens from auth service
            List<Map<String, Object>> expiredTokens = getExpiredVerificationTokens();
            
            for (Map<String, Object> tokenInfo : expiredTokens) {
                String email = (String) tokenInfo.get("email");
                String orgName = (String) tokenInfo.get("org_name");
                String adminName = (String) tokenInfo.get("admin_username");
                
                // Check if there are pending retry communications for this email
                List<Communication> pendingRetries = communicationRepository
                    .findByStatus(Communication.CommunicationStatus.RETRY_SCHEDULED)
                    .stream()
                    .filter(c -> email.equals(c.getToAddress()) && 
                                c.getSubject().contains("Verify your email"))
                    .toList();
                
                if (!pendingRetries.isEmpty()) {
                    logger.info("📧 Found {} pending retries for expired token: {}", pendingRetries.size(), email);
                    
                    // Generate new token via auth service
                    String newToken = generateNewVerificationToken(email);
                    
                    if (newToken != null) {
                        // Update pending communications with new token
                        for (Communication comm : pendingRetries) {
                            comm.setContent(createVerificationEmailContent(adminName, orgName, newToken));
                            communicationRepository.save(comm);
                        }
                        
                        logger.info("✅ Updated {} communications with new token for: {}", 
                            pendingRetries.size(), email);
                    }
                }
            }
            
        } catch (Exception e) {
            logger.error("❌ Error handling expired verification tokens", e);
        }
    }
    
    /**
     * Get verification email statistics
     */
    public Map<String, Object> getVerificationEmailStatistics() {
        try {
            String sql = """
                SELECT 
                    status,
                    COUNT(*) as count,
                    AVG(retry_count) as avg_retry_count
                FROM communications 
                WHERE communication_type = 'EMAIL' 
                AND subject LIKE '%Verify your email%'
                GROUP BY status
                """;
            
            List<Map<String, Object>> stats = jdbcTemplate.queryForList(sql);
            
            String totalSql = """
                SELECT COUNT(*) FROM communications 
                WHERE communication_type = 'EMAIL' 
                AND subject LIKE '%Verify your email%'
                """;
            Integer total = jdbcTemplate.queryForObject(totalSql, Integer.class);
            
            String failedSql = """
                SELECT COUNT(*) FROM communications 
                WHERE communication_type = 'EMAIL' 
                AND subject LIKE '%Verify your email%'
                AND status IN ('FAILED', 'FAILED_PERMANENTLY')
                """;
            Integer failed = jdbcTemplate.queryForObject(failedSql, Integer.class);
            
            return Map.of(
                "totalVerificationEmails", total != null ? total : 0,
                "failedVerificationEmails", failed != null ? failed : 0,
                "statusBreakdown", stats,
                "successRate", total != null && total > 0 ? 
                    ((double)(total - (failed != null ? failed : 0)) / total) * 100 : 0.0
            );
            
        } catch (Exception e) {
            logger.error("❌ Error getting verification email statistics", e);
            return Map.of("error", e.getMessage());
        }
    }
    
    /**
     * Attempt to send verification email
     */
    private boolean attemptVerificationEmailSend(Communication communication, String token, 
                                               String adminName, String orgName) {
        try {
            String verificationLink = frontendVerificationUrl + "?token=" + token;
            
            Map<String, Object> emailRequest = new HashMap<>();
            emailRequest.put("to", communication.getToAddress());
            emailRequest.put("subject", communication.getSubject());
            emailRequest.put("templateType", "TENANT_EMAIL_VERIFICATION");
            
            Map<String, String> variables = new HashMap<>();
            variables.put("name", adminName);
            variables.put("orgName", orgName);
            variables.put("verificationLink", verificationLink);
            variables.put("token", token);
            emailRequest.put("variables", variables);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(emailRequest, headers);
            
            String emailUrl = "http://localhost:8082/communi/message/email/send-template";
            ResponseEntity<Map> response = restTemplate.postForEntity(emailUrl, entity, Map.class);
            
            return response.getStatusCode().is2xxSuccessful();
            
        } catch (Exception e) {
            logger.error("❌ Error sending verification email", e);
            communication.setFailureReason(e.getMessage());
            communication.setStatus(Communication.CommunicationStatus.FAILED);
            communicationRepository.save(communication);
            return false;
        }
    }
    
    /**
     * Create verification email content
     */
    private String createVerificationEmailContent(String adminName, String orgName, String token) {
        String verificationLink = frontendVerificationUrl + "?token=" + token;
        
        return String.format("""
            Dear %s,
            
            Welcome to %s! Please verify your email address to activate your account.
            
            Click the link below to verify your email:
            %s
            
            This link will expire in 24 hours.
            
            If you didn't create this account, please ignore this email.
            
            Best regards,
            The %s Team
            """, adminName, orgName, verificationLink, orgName);
    }
    
    /**
     * Get tenant information by email from auth service
     */
    private Map<String, Object> getTenantInfoByEmail(String email) {
        try {
            String url = authServiceUrl + "/auth/tenant/info?email=" + email;
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                return response.getBody();
            }
            
        } catch (Exception e) {
            logger.error("❌ Error getting tenant info for email: {}", email, e);
        }
        
        return null;
    }
    
    /**
     * Get expired verification tokens from auth service
     */
    private List<Map<String, Object>> getExpiredVerificationTokens() {
        try {
            String url = authServiceUrl + "/auth/tenant/expired-tokens";
            ResponseEntity<List> response = restTemplate.getForEntity(url, List.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                return (List<Map<String, Object>>) response.getBody();
            }
            
        } catch (Exception e) {
            logger.error("❌ Error getting expired verification tokens", e);
        }
        
        return List.of();
    }
    
    /**
     * Generate new verification token via auth service
     */
    private String generateNewVerificationToken(String email) {
        try {
            String url = authServiceUrl + "/auth/tenant/regenerate-token";
            
            Map<String, String> request = Map.of("email", email);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return (String) response.getBody().get("token");
            }
            
        } catch (Exception e) {
            logger.error("❌ Error generating new verification token for: {}", email, e);
        }
        
        return null;
    }
}