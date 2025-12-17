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

import com.zen.communication.repository.CommunicationRepository;
import com.zen.entities.tenant.Communication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Enhanced Email Retry Service for handling email delivery failures
 * Provides comprehensive retry mechanisms for critical emails like verification emails
 */
@Service
public class EmailRetryService {

    private static final Logger logger = LoggerFactory.getLogger(EmailRetryService.class);
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Autowired
    private CommunicationRepository communicationRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Value("${email.retry.max-attempts:5}")
    private int maxRetryAttempts;
    
    @Value("${email.retry.initial-delay-minutes:5}")
    private int initialDelayMinutes;
    
    @Value("${email.retry.max-delay-hours:24}")
    private int maxDelayHours;
    
    /**
     * Retry failed email with exponential backoff
     */
    @Async
    @Transactional
    public CompletableFuture<Boolean> retryFailedEmail(Long communicationId) {
        try {
            Communication communication = communicationRepository.findById(communicationId)
                .orElseThrow(() -> new RuntimeException("Communication not found: " + communicationId));
            
            if (communication.getRetryCount() >= maxRetryAttempts) {
                logger.warn("⚠️ Maximum retry attempts reached for email ID: {}", communicationId);
                communication.setStatus(Communication.CommunicationStatus.FAILED_PERMANENTLY);
                communicationRepository.save(communication);
                return CompletableFuture.completedFuture(false);
            }
            
            // Calculate next retry delay using exponential backoff
            int delayMinutes = calculateRetryDelay(communication.getRetryCount());
            LocalDateTime nextRetryTime = LocalDateTime.now().plusMinutes(delayMinutes);
            
            // Update retry information
            communication.setRetryCount(communication.getRetryCount() + 1);
            communication.setNextRetryAt(nextRetryTime);
            communication.setLastRetryAt(LocalDateTime.now());
            communication.setStatus(Communication.CommunicationStatus.RETRY_SCHEDULED);
            
            communicationRepository.save(communication);
            
            logger.info("📅 Email retry scheduled for ID: {} at {}", communicationId, nextRetryTime);
            
            return CompletableFuture.completedFuture(true);
            
        } catch (Exception e) {
            logger.error("❌ Error scheduling email retry for ID: {}", communicationId, e);
            return CompletableFuture.completedFuture(false);
        }
    }
    
    /**
     * Process scheduled email retries
     * Runs every 5 minutes to check for emails ready to retry
     */
    @Scheduled(fixedRate = 300000) // 5 minutes
    @Transactional
    public void processScheduledRetries() {
        try {
            List<Communication> retryEmails = communicationRepository
                .findByStatusAndNextRetryAtBefore(
                    Communication.CommunicationStatus.RETRY_SCHEDULED, 
                    LocalDateTime.now()
                );
            
            if (retryEmails.isEmpty()) {
                return;
            }
            
            logger.info("🔄 Processing {} scheduled email retries", retryEmails.size());
            
            for (Communication communication : retryEmails) {
                processEmailRetry(communication);
            }
            
        } catch (Exception e) {
            logger.error("❌ Error processing scheduled email retries", e);
        }
    }
    
    /**
     * Process individual email retry
     */
    private void processEmailRetry(Communication communication) {
        try {
            logger.info("🔄 Retrying email ID: {} (attempt {}/{})", 
                communication.getId(), communication.getRetryCount(), maxRetryAttempts);
            
            // Update status to sending
            communication.setStatus(Communication.CommunicationStatus.SENDING);
            communicationRepository.save(communication);
            
            // Attempt to resend email
            boolean success = attemptEmailResend(communication);
            
            if (success) {
                communication.setStatus(Communication.CommunicationStatus.SENT);
                communication.setSentAt(LocalDateTime.now());
                communication.setNextRetryAt(null);
                logger.info("✅ Email retry successful for ID: {}", communication.getId());
            } else {
                // Schedule next retry or mark as permanently failed
                if (communication.getRetryCount() >= maxRetryAttempts) {
                    communication.setStatus(Communication.CommunicationStatus.FAILED_PERMANENTLY);
                    communication.setNextRetryAt(null);
                    logger.warn("❌ Email permanently failed after {} attempts: {}", 
                        maxRetryAttempts, communication.getId());
                    
                    // Notify administrators about permanent failure
                    notifyAdminOfPermanentFailure(communication);
                } else {
                    // Schedule next retry
                    int delayMinutes = calculateRetryDelay(communication.getRetryCount());
                    communication.setNextRetryAt(LocalDateTime.now().plusMinutes(delayMinutes));
                    communication.setStatus(Communication.CommunicationStatus.RETRY_SCHEDULED);
                    logger.info("📅 Next retry scheduled for email ID: {} in {} minutes", 
                        communication.getId(), delayMinutes);
                }
            }
            
            communicationRepository.save(communication);
            
        } catch (Exception e) {
            logger.error("❌ Error processing email retry for ID: {}", communication.getId(), e);
            
            // Mark as failed and don't retry this cycle
            communication.setStatus(Communication.CommunicationStatus.FAILED);
            communicationRepository.save(communication);
        }
    }
    
    /**
     * Attempt to resend the email
     */
    private boolean attemptEmailResend(Communication communication) {
        try {
            // Extract email details from communication record
            String toEmail = communication.getToAddress();
            String subject = communication.getSubject();
            String body = communication.getContent();
            String fromEmail = communication.getFromAddress();
            
            // Attempt to send email using EmailService
            Long emailId = emailService.sendSimpleEmail(null, toEmail, subject, body, communication.getCreatedBy());
            
            return emailId != null;
            
        } catch (Exception e) {
            logger.error("❌ Failed to resend email ID: {}", communication.getId(), e);
            return false;
        }
    }
    
    /**
     * Calculate retry delay using exponential backoff
     */
    private int calculateRetryDelay(int retryCount) {
        // Exponential backoff: 5, 10, 20, 40, 80 minutes (capped at max delay)
        int delayMinutes = initialDelayMinutes * (int) Math.pow(2, retryCount);
        int maxDelayMinutes = maxDelayHours * 60;
        
        return Math.min(delayMinutes, maxDelayMinutes);
    }
    
    /**
     * Get retry statistics for monitoring
     */
    public Map<String, Object> getRetryStatistics() {
        try {
            String sql = """
                SELECT 
                    status,
                    COUNT(*) as count,
                    AVG(retry_count) as avg_retry_count,
                    MAX(retry_count) as max_retry_count
                FROM communications 
                WHERE retry_count > 0 
                GROUP BY status
                """;
            
            List<Map<String, Object>> stats = jdbcTemplate.queryForList(sql);
            
            String totalSql = "SELECT COUNT(*) FROM communications WHERE retry_count > 0";
            Integer totalRetries = jdbcTemplate.queryForObject(totalSql, Integer.class);
            
            return Map.of(
                "totalEmailsWithRetries", totalRetries != null ? totalRetries : 0,
                "statusBreakdown", stats,
                "maxRetryAttempts", maxRetryAttempts,
                "currentTime", LocalDateTime.now()
            );
            
        } catch (Exception e) {
            logger.error("❌ Error getting retry statistics", e);
            return Map.of("error", e.getMessage());
        }
    }
    
    /**
     * Manually trigger retry for specific email
     */
    @Async
    public CompletableFuture<Map<String, Object>> manualRetry(Long communicationId) {
        try {
            Communication communication = communicationRepository.findById(communicationId)
                .orElseThrow(() -> new RuntimeException("Communication not found: " + communicationId));
            
            if (communication.getStatus() == Communication.CommunicationStatus.SENT) {
                return CompletableFuture.completedFuture(Map.of(
                    "success", false,
                    "message", "Email already sent successfully"
                ));
            }
            
            if (communication.getRetryCount() >= maxRetryAttempts) {
                return CompletableFuture.completedFuture(Map.of(
                    "success", false,
                    "message", "Maximum retry attempts exceeded"
                ));
            }
            
            // Process immediate retry
            processEmailRetry(communication);
            
            // Refresh communication to get updated status
            communication = communicationRepository.findById(communicationId).orElse(communication);
            
            return CompletableFuture.completedFuture(Map.of(
                "success", communication.getStatus() == Communication.CommunicationStatus.SENT,
                "status", communication.getStatus().toString(),
                "retryCount", communication.getRetryCount(),
                "message", communication.getStatus() == Communication.CommunicationStatus.SENT ? 
                    "Email sent successfully" : "Retry scheduled"
            ));
            
        } catch (Exception e) {
            logger.error("❌ Error in manual retry for ID: {}", communicationId, e);
            return CompletableFuture.completedFuture(Map.of(
                "success", false,
                "message", "Manual retry failed: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Get pending retries for monitoring
     */
    public List<Map<String, Object>> getPendingRetries() {
        try {
            String sql = """
                SELECT 
                    id,
                    to_address,
                    subject,
                    status,
                    retry_count,
                    next_retry_at,
                    last_retry_at,
                    created_at
                FROM communications 
                WHERE status IN ('RETRY_SCHEDULED', 'FAILED') 
                AND retry_count < ?
                ORDER BY next_retry_at ASC
                """;
            
            return jdbcTemplate.queryForList(sql, maxRetryAttempts);
            
        } catch (Exception e) {
            logger.error("❌ Error getting pending retries", e);
            return List.of();
        }
    }
    
    /**
     * Notify administrators about permanent email failures
     */
    private void notifyAdminOfPermanentFailure(Communication communication) {
        try {
            logger.warn("🚨 ADMIN ALERT: Email permanently failed - ID: {}, To: {}, Subject: {}", 
                communication.getId(), communication.getToAddress(), communication.getSubject());
            
            // TODO: Implement admin notification mechanism
            // This could be:
            // 1. Send notification to admin dashboard
            // 2. Send alert email to system administrators
            // 3. Create support ticket
            // 4. Log to monitoring system
            
        } catch (Exception e) {
            logger.error("❌ Error notifying admin of permanent failure", e);
        }
    }
    
    /**
     * Clean up old retry records (run daily)
     */
    @Scheduled(cron = "0 0 2 * * ?") // 2 AM daily
    @Transactional
    public void cleanupOldRetryRecords() {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);
            
            String sql = """
                UPDATE communications 
                SET retry_count = 0, next_retry_at = NULL, last_retry_at = NULL
                WHERE status IN ('SENT', 'FAILED_PERMANENTLY') 
                AND created_at < ?
                """;
            
            int cleaned = jdbcTemplate.update(sql, cutoffDate);
            
            if (cleaned > 0) {
                logger.info("🧹 Cleaned up {} old retry records", cleaned);
            }
            
        } catch (Exception e) {
            logger.error("❌ Error cleaning up old retry records", e);
        }
    }
}