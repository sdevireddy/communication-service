package com.zen.communication.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;

/**
 * AWS SES configuration for production email sending
 */
@Configuration
@ConditionalOnProperty(name = "app.email.provider", havingValue = "SES")
@RequiredArgsConstructor
public class SesConfig {
    
    private final AwsSesProperties sesProperties;
    
    @Bean
    public SesV2Client sesV2Client() {
        AwsCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(
            AwsBasicCredentials.create(
                sesProperties.getAccessKeyId(),
                sesProperties.getSecretAccessKey()
            )
        );
        
        return SesV2Client.builder()
                .region(Region.of(sesProperties.getRegion()))
                .credentialsProvider(credentialsProvider)
                .build();
    }
}