package com.zen.communication.service.email;

/**
 * Email type enumeration for configuration set selection
 * Used to determine which SES configuration set to use
 */
public enum EmailType {
    
    /**
     * Transactional emails - account verification, password reset, notifications
     * High deliverability priority, strict compliance
     */
    TRANSACTIONAL,
    
    /**
     * Marketing emails - newsletters, promotions, campaigns
     * Bulk sending optimized, marketing compliance
     */
    MARKETING
}