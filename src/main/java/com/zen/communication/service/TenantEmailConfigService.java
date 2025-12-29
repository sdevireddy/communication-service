package com.zen.communication.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tenant Email Configuration Service
 * Manages per-tenant email settings following AWS SES best practices
 * Implements the recommended architecture for multi-tenant SaaS email systems
 * 
 * KEY FEATURES:
 * - Per-tenant email configuration with AWS SES integration
 * - System domain (ipixelzen.com) for verification emails
 * - Rate limiting and compliance management
 * - GDPR-compliant subscription management
 * - Bounce and complaint handling
 */
@Service
public class TenantEmailConfigService {
    
    private static final Logger logger = LoggerFactory.getLogger(TenantEmailConfigService.class);
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Value("${app.email.system.domain:ipixelzen.com}")
    private String systemDomain;
    
    @Value("${app.email.system.from-name:iPIXELZEN}")
    private String systemFromName;
    
    // Email type constants
    public static final String EMAIL_TYPE_TRANSACTIONAL = "TRANSACTIONAL";
    public static final String EMAIL_TYPE_MARKETING = "MARKETING";
    public static final String EMAIL_TYPE_SUPPORT = "SUPPORT";
    
    // System tenant for verification emails
    private static final String SYSTEM_TENANT = "SYSTEM";
    
    /**
     * Get email configuration for a specific tenant and email type
     * For verification emails, always uses SYSTEM configuration
     */
    public Map<String, Object> getEmailConfig(String tenantId, String emailType) {
        try {
            // For verification emails, always use SYSTEM configuration
            if (EMAIL_TYPE_TRANSACTIONAL.equals(emailType) && isVerificationEmail(emailType)) {
                tenantId = SYSTEM_TENANT;
            }
            
            String sql = """
                SELECT 
                    provider,
                    aws_region,
                    aws_access_key_id,
                    aws_secret_access_key,
                    ses_configuration_set,
                    from_domain,
                    from_name,
                    reply_to_email,
                    CASE 
                        WHEN ? = 'TRANSACTIONAL' THEN transactional_from_email
                        WHEN ? = 'MARKETING' THEN marketing_from_email
                        WHEN ? = 'SUPPORT' THEN support_from_email
                        ELSE transactional_from_email
                    END as from_email,
                    daily_send_limit,
                    hourly_send_limit,
                    current_daily_count,
                    current_hourly_count,
                    enable_open_tracking,
                    enable_click_tracking,
                    include_unsubscribe_link
                FROM tenant_email_config 
                WHERE tenant_id = ? AND is_active = TRUE AND is_verified = TRUE
                LIMIT 1
                """;
            
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, 
                emailType, emailType, emailType, tenantId);
            
            if (results.isEmpty()) {
                logger.warn("No email configuration found for tenant: {} and type: {}", tenantId, emailType);
                return getDefaultSystemConfig(emailType);
            }
            
            return results.get(0);
            
        } catch (Exception e) {
            logger.error("Error getting email config for tenant: {} and type: {}", tenantId, emailType, e);
            return getDefaultSystemConfig(emailType);
        }
    }
    
    /**
     * Get system configuration for verification emails
     * This ensures verification emails always work regardless of tenant setup
     */
    public Map<String, Object> getSystemEmailConfig() {
        return getEmailConfig(SYSTEM_TENANT, EMAIL_TYPE_TRANSACTIONAL);
    }
    
    /**
     * Check if tenant can send email (rate limiting)
     */
    public boolean canSendEmail(String tenantId, String emailType) {
        try {
            String sql = """
                SELECT 
                    daily_send_limit,
                    hourly_send_limit,
                    current_daily_count,
                    current_hourly_count,
                    last_reset_date,
                    last_reset_hour
                FROM tenant_email_config 
                WHERE tenant_id = ? AND is_active = TRUE
                """;
            
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, tenantId);
            
            if (results.isEmpty()) {
                return false; // No config = no sending
            }
            
            Map<String, Object> config = results.get(0);
            int dailyLimit = (Integer) config.get("daily_send_limit");
            int hourlyLimit = (Integer) config.get("hourly_send_limit");
            int dailyCount = (Integer) config.get("current_daily_count");
            int hourlyCount = (Integer) config.get("current_hourly_count");
            
            // Check limits
            return dailyCount < dailyLimit && hourlyCount < hourlyLimit;
            
        } catch (Exception e) {
            logger.error("Error checking send limits for tenant: {}", tenantId, e);
            return false;
        }
    }
    
    /**
     * Increment send count for rate limiting
     */
    @Transactional
    public void incrementSendCount(String tenantId, String emailType) {
        try {
            // Reset counters if needed
            resetCountersIfNeeded(tenantId);
            
            // Increment counters
            String sql = """
                UPDATE tenant_email_config 
                SET 
                    current_daily_count = current_daily_count + 1,
                    current_hourly_count = current_hourly_count + 1
                WHERE tenant_id = ?
                """;
            
            jdbcTemplate.update(sql, tenantId);
            
            // Log to rate limits table
            logRateLimit(tenantId, emailType);
            
        } catch (Exception e) {
            logger.error("Error incrementing send count for tenant: {}", tenantId, e);
        }
    }
    
    /**
     * Check if email is subscribed and not suppressed
     */
    public boolean isEmailSubscribed(String tenantId, String email, String emailType) {
        try {
            String sql = """
                SELECT 
                    CASE 
                        WHEN ? = 'TRANSACTIONAL' THEN transactional_emails
                        WHEN ? = 'MARKETING' THEN marketing_emails
                        WHEN ? = 'SUPPORT' THEN support_emails
                        ELSE TRUE
                    END as is_subscribed,
                    is_unsubscribed,
                    is_suppressed
                FROM tenant_email_subscriptions 
                WHERE tenant_id = ? AND email = ?
                """;
            
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, 
                emailType, emailType, emailType, tenantId, email);
            
            if (results.isEmpty()) {
                // No subscription record = subscribed for transactional, not for marketing
                return EMAIL_TYPE_TRANSACTIONAL.equals(emailType);
            }
            
            Map<String, Object> subscription = results.get(0);
            boolean isSubscribed = (Boolean) subscription.get("is_subscribed");
            boolean isUnsubscribed = (Boolean) subscription.get("is_unsubscribed");
            boolean isSuppressed = (Boolean) subscription.get("is_suppressed");
            
            return isSubscribed && !isUnsubscribed && !isSuppressed;
            
        } catch (Exception e) {
            logger.error("Error checking subscription for email: {} in tenant: {}", email, tenantId, e);
            return false;
        }
    }
    
    /**
     * Log email delivery for tracking
     */
    @Transactional
    public void logEmailDelivery(String tenantId, String messageId, String emailType, 
                                String fromEmail, String toEmail, String subject, String status) {
        try {
            String sql = """
                INSERT INTO tenant_email_delivery_log 
                (tenant_id, message_id, email_type, from_email, to_email, subject, status, sent_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
                """;
            
            jdbcTemplate.update(sql, tenantId, messageId, emailType, fromEmail, toEmail, subject, status);
            
        } catch (Exception e) {
            logger.error("Error logging email delivery for tenant: {}", tenantId, e);
        }
    }
    
    /**
     * Handle email bounce
     */
    @Transactional
    public void handleEmailBounce(String tenantId, String email, String bounceType, String reason) {
        try {
            // Update delivery log
            String updateLogSql = """
                UPDATE tenant_email_delivery_log 
                SET status = 'BOUNCED', bounced_at = NOW(), bounce_type = ?, bounce_reason = ?
                WHERE tenant_id = ? AND to_email = ? AND status = 'SENT'
                ORDER BY sent_at DESC LIMIT 1
                """;
            
            jdbcTemplate.update(updateLogSql, bounceType, reason, tenantId, email);
            
            // Update subscription record
            String updateSubSql = """
                UPDATE tenant_email_subscriptions 
                SET 
                    bounce_count = bounce_count + 1,
                    last_bounce_date = NOW(),
                    is_suppressed = CASE WHEN bounce_count >= 3 THEN TRUE ELSE is_suppressed END,
                    suppression_reason = CASE WHEN bounce_count >= 3 THEN 'High bounce rate' ELSE suppression_reason END
                WHERE tenant_id = ? AND email = ?
                """;
            
            jdbcTemplate.update(updateSubSql, tenantId, email);
            
        } catch (Exception e) {
            logger.error("Error handling bounce for email: {} in tenant: {}", email, tenantId, e);
        }
    }
    
    /**
     * Create or update tenant email configuration
     */
    @Transactional
    public void createOrUpdateTenantConfig(String tenantId, Map<String, Object> config) {
        try {
            String sql = """
                INSERT INTO tenant_email_config 
                (tenant_id, provider, from_domain, from_name, transactional_from_email, 
                 marketing_from_email, support_from_email, reply_to_email, daily_send_limit, hourly_send_limit)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    provider = VALUES(provider),
                    from_domain = VALUES(from_domain),
                    from_name = VALUES(from_name),
                    transactional_from_email = VALUES(transactional_from_email),
                    marketing_from_email = VALUES(marketing_from_email),
                    support_from_email = VALUES(support_from_email),
                    reply_to_email = VALUES(reply_to_email),
                    daily_send_limit = VALUES(daily_send_limit),
                    hourly_send_limit = VALUES(hourly_send_limit),
                    updated_at = NOW()
                """;
            
            jdbcTemplate.update(sql,
                tenantId,
                config.get("provider"),
                config.get("from_domain"),
                config.get("from_name"),
                config.get("transactional_from_email"),
                config.get("marketing_from_email"),
                config.get("support_from_email"),
                config.get("reply_to_email"),
                config.get("daily_send_limit"),
                config.get("hourly_send_limit")
            );
            
        } catch (Exception e) {
            logger.error("Error creating/updating tenant config for: {}", tenantId, e);
            throw new RuntimeException("Failed to update tenant email configuration", e);
        }
    }
    
    // Private helper methods
    
    private boolean isVerificationEmail(String emailType) {
        // Add logic to determine if this is a verification email
        // This could be based on email content, subject, or other criteria
        return EMAIL_TYPE_TRANSACTIONAL.equals(emailType);
    }
    
    private Map<String, Object> getDefaultSystemConfig(String emailType) {
        Map<String, Object> config = new HashMap<>();
        config.put("provider", "SES");
        config.put("from_domain", systemDomain);
        config.put("from_name", systemFromName);
        config.put("from_email", "noreply@" + systemDomain);
        config.put("reply_to_email", "support@" + systemDomain);
        config.put("enable_open_tracking", true);
        config.put("enable_click_tracking", true);
        config.put("include_unsubscribe_link", !EMAIL_TYPE_TRANSACTIONAL.equals(emailType));
        return config;
    }
    
    private void resetCountersIfNeeded(String tenantId) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String today = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            int currentHour = now.getHour();
            
            String sql = """
                UPDATE tenant_email_config 
                SET 
                    current_daily_count = CASE WHEN last_reset_date != ? THEN 0 ELSE current_daily_count END,
                    current_hourly_count = CASE WHEN last_reset_hour != ? THEN 0 ELSE current_hourly_count END,
                    last_reset_date = ?,
                    last_reset_hour = ?
                WHERE tenant_id = ?
                """;
            
            jdbcTemplate.update(sql, today, currentHour, today, currentHour, tenantId);
            
        } catch (Exception e) {
            logger.error("Error resetting counters for tenant: {}", tenantId, e);
        }
    }
    
    private void logRateLimit(String tenantId, String emailType) {
        try {
            LocalDateTime now = LocalDateTime.now();
            String dateHour = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:00:00"));
            
            String sql = """
                INSERT INTO tenant_email_rate_limits 
                (tenant_id, date_hour, total_sent)
                VALUES (?, ?, 1)
                ON DUPLICATE KEY UPDATE
                    total_sent = total_sent + 1,
                    updated_at = NOW()
                """;
            
            jdbcTemplate.update(sql, tenantId, dateHour);
            
        } catch (Exception e) {
            logger.error("Error logging rate limit for tenant: {}", tenantId, e);
        }
    }
}