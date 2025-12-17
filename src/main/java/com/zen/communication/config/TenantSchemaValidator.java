package com.zen.communication.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Validates and auto-provisions communication schema for tenant databases
 * Ensures all required tables exist before processing communication requests
 */
@Service
public class TenantSchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(TenantSchemaValidator.class);

    // Cache of validated tenants to avoid repeated checks
    private final Set<String> validatedTenants = ConcurrentHashMap.newKeySet();

    @Autowired
    private MultiTenantConnectionProviderImpl connectionProvider;

    /**
     * Required communication tables for tenant schema
     */
    private static final String[] REQUIRED_TABLES = {
        "communications",
        "communication_associations", 
        "communication_templates",
        "whatsapp_config",
        "whatsapp_messages",
        "communication_attachments"
    };

    /**
     * Ensure tenant schema has all required communication tables
     * Auto-provisions missing tables if needed
     */
    public void ensureTenantSchemaReady(String tenantId) {
        if (tenantId == null || tenantId.trim().isEmpty()) {
            log.warn("⚠️ No tenant ID provided, skipping schema validation");
            return;
        }

        // Check cache first to avoid repeated validation
        if (validatedTenants.contains(tenantId)) {
            return;
        }

        try {
            log.debug("🔍 Validating communication schema for tenant: {}", tenantId);

            if (validateCommunicationSchema(tenantId)) {
                // Schema is valid, cache the result
                validatedTenants.add(tenantId);
                log.debug("✅ Communication schema validated for tenant: {}", tenantId);
            } else {
                // Schema is missing or incomplete, auto-provision
                log.warn("⚠️ Communication schema incomplete for tenant {}, auto-provisioning...", tenantId);
                provisionCommunicationSchema(tenantId);
                validatedTenants.add(tenantId);
                log.info("✅ Communication schema auto-provisioned for tenant: {}", tenantId);
            }

        } catch (Exception e) {
            log.error("❌ Failed to validate/provision communication schema for tenant {}: {}", 
                     tenantId, e.getMessage(), e);
            // Don't throw - allow service to continue, but log the issue
        }
    }

    /**
     * Validate that all required communication tables exist in tenant schema
     */
    private boolean validateCommunicationSchema(String tenantId) {
        try {
            DataSource tenantDataSource = connectionProvider.selectDataSource(tenantId);
            JdbcTemplate jdbcTemplate = new JdbcTemplate(tenantDataSource);

            for (String tableName : REQUIRED_TABLES) {
                Integer tableExists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables " +
                    "WHERE table_schema = DATABASE() AND table_name = ?",
                    Integer.class, tableName
                );

                if (tableExists == null || tableExists == 0) {
                    log.debug("❌ Missing table '{}' in tenant schema: {}", tableName, tenantId);
                    return false;
                }
            }

            log.debug("✅ All communication tables exist in tenant schema: {}", tenantId);
            return true;

        } catch (Exception e) {
            log.error("❌ Error validating schema for tenant {}: {}", tenantId, e.getMessage());
            return false;
        }
    }

    /**
     * Auto-provision missing communication tables in tenant schema
     */
    private void provisionCommunicationSchema(String tenantId) {
        try {
            DataSource tenantDataSource = connectionProvider.selectDataSource(tenantId);
            JdbcTemplate jdbcTemplate = new JdbcTemplate(tenantDataSource);

            log.info("🔧 Auto-provisioning communication schema for tenant: {}", tenantId);

            // Create communications table
            createCommunicationsTable(jdbcTemplate);
            
            // Create communication associations table
            createCommunicationAssociationsTable(jdbcTemplate);
            
            // Create communication templates table
            createCommunicationTemplatesTable(jdbcTemplate);
            
            // Create WhatsApp tables
            createWhatsAppTables(jdbcTemplate);
            
            // Create communication attachments table
            createCommunicationAttachmentsTable(jdbcTemplate);

            log.info("✅ Communication schema provisioned successfully for tenant: {}", tenantId);

        } catch (Exception e) {
            log.error("❌ Failed to provision communication schema for tenant {}: {}", 
                     tenantId, e.getMessage(), e);
            throw new RuntimeException("Failed to provision communication schema for tenant: " + tenantId, e);
        }
    }

    private void createCommunicationsTable(JdbcTemplate jdbcTemplate) {
        String sql = """
            CREATE TABLE IF NOT EXISTS communications (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                type VARCHAR(50) NOT NULL,
                subject VARCHAR(500),
                content TEXT,
                html_content LONGTEXT,
                from_email VARCHAR(255),
                from_phone VARCHAR(20),
                sent_by_user_id BIGINT,
                to_recipients TEXT,
                cc_recipients TEXT,
                bcc_recipients TEXT,
                status VARCHAR(50) DEFAULT 'PENDING',
                sent_at TIMESTAMP NULL,
                delivered_at TIMESTAMP NULL,
                opened_at TIMESTAMP NULL,
                duration_minutes INT DEFAULT 0,
                call_result VARCHAR(100),
                error_message TEXT,
                retry_count INT DEFAULT 0,
                priority VARCHAR(20) DEFAULT 'normal',
                template_name VARCHAR(100),
                campaign_id BIGINT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_type (type),
                INDEX idx_status (status),
                INDEX idx_sent_at (sent_at),
                INDEX idx_sent_by_user (sent_by_user_id),
                CONSTRAINT fk_communications_user FOREIGN KEY (sent_by_user_id) REFERENCES users(id) ON DELETE SET NULL
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(sql);
        log.debug("✅ Created communications table");
    }

    private void createCommunicationAssociationsTable(JdbcTemplate jdbcTemplate) {
        String sql = """
            CREATE TABLE IF NOT EXISTS communication_associations (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                communication_id BIGINT NOT NULL,
                entity_type VARCHAR(50) NOT NULL,
                entity_id BIGINT NOT NULL,
                role VARCHAR(20) DEFAULT 'PRIMARY',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (communication_id) REFERENCES communications(id) ON DELETE CASCADE,
                UNIQUE KEY unique_comm_entity (communication_id, entity_type, entity_id),
                INDEX idx_entity (entity_type, entity_id),
                INDEX idx_communication (communication_id)
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(sql);
        log.debug("✅ Created communication_associations table");
    }

    private void createCommunicationTemplatesTable(JdbcTemplate jdbcTemplate) {
        String sql = """
            CREATE TABLE IF NOT EXISTS communication_templates (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                type VARCHAR(50) NOT NULL,
                subject_template VARCHAR(500),
                content_template TEXT,
                html_template LONGTEXT,
                variables JSON,
                is_active BOOLEAN DEFAULT TRUE,
                created_by_user_id BIGINT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                UNIQUE KEY unique_name_type (name, type),
                INDEX idx_type (type),
                INDEX idx_active (is_active),
                CONSTRAINT fk_comm_templates_user FOREIGN KEY (created_by_user_id) REFERENCES users(id) ON DELETE SET NULL
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(sql);
        log.debug("✅ Created communication_templates table");
    }

    private void createWhatsAppTables(JdbcTemplate jdbcTemplate) {
        // WhatsApp Config
        String configSql = """
            CREATE TABLE IF NOT EXISTS whatsapp_config (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                access_token VARCHAR(500) NOT NULL,
                phone_number_id VARCHAR(255) NOT NULL,
                business_account_id VARCHAR(255),
                webhook_verify_token VARCHAR(255),
                phone_number VARCHAR(50),
                display_name VARCHAR(255),
                is_active BOOLEAN NOT NULL DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(configSql);

        // WhatsApp Messages
        String messagesSql = """
            CREATE TABLE IF NOT EXISTS whatsapp_messages (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                message_id VARCHAR(255) UNIQUE,
                waba_id VARCHAR(255),
                from_phone VARCHAR(50),
                to_phone VARCHAR(50) NOT NULL,
                message_type VARCHAR(50) DEFAULT 'text',
                content TEXT,
                status VARCHAR(50) DEFAULT 'sent',
                direction VARCHAR(20),
                entity_type VARCHAR(50),
                entity_id BIGINT,
                sent_by_user_id BIGINT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_entity (entity_type, entity_id),
                INDEX idx_phone (to_phone),
                INDEX idx_message_id (message_id),
                INDEX idx_created_at (created_at),
                CONSTRAINT fk_whatsapp_messages_user FOREIGN KEY (sent_by_user_id) REFERENCES users(id) ON DELETE SET NULL
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(messagesSql);
        log.debug("✅ Created WhatsApp tables");
    }

    private void createCommunicationAttachmentsTable(JdbcTemplate jdbcTemplate) {
        String sql = """
            CREATE TABLE IF NOT EXISTS communication_attachments (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                communication_id BIGINT NOT NULL,
                filename VARCHAR(255) NOT NULL,
                file_path VARCHAR(500),
                file_size BIGINT,
                mime_type VARCHAR(100),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (communication_id) REFERENCES communications(id) ON DELETE CASCADE,
                INDEX idx_communication (communication_id)
            ) ENGINE=InnoDB
            """;
        jdbcTemplate.execute(sql);
        log.debug("✅ Created communication_attachments table");
    }

    /**
     * Clear validation cache for a tenant (useful for testing or manual schema updates)
     */
    public void clearValidationCache(String tenantId) {
        validatedTenants.remove(tenantId);
        log.info("🗑️ Cleared validation cache for tenant: {}", tenantId);
    }

    /**
     * Clear all validation cache
     */
    public void clearAllValidationCache() {
        validatedTenants.clear();
        log.info("🗑️ Cleared all validation cache");
    }

    /**
     * Get validation status for debugging
     */
    public boolean isValidated(String tenantId) {
        return validatedTenants.contains(tenantId);
    }
}
