package com.zen.communication.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Data;

/**
 * AWS SES configuration properties
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "aws.ses")
public class AwsSesProperties {
    
    private String accessKeyId;
    private String secretAccessKey;
    private String region = "us-east-1";
    
    private String fromDomain = "ipixelzen.com";
    private String mailFromDomain = "mail.ipixelzen.com";
    
    private ConfigurationSet configurationSet = new ConfigurationSet();
    
    @Data
    public static class ConfigurationSet {
        private String transactional = "ipixelzen-transactional";
        private String marketing = "ipixelzen-marketing";
    }
}