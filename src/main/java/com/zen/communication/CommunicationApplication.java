package com.zen.communication;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync
@EnableRetry
@EnableTransactionManagement
@ConfigurationPropertiesScan
@ComponentScan(basePackages = {"com.zen.communication", "com.zen.entities"})
@EnableJpaRepositories(basePackages = {"com.zen.communication.repository"})
@EntityScan(basePackageClasses = {
    com.zen.entities.tenant.Communication.class,
    com.zen.entities.tenant.TenantWhatsAppConfig.class
})
public class CommunicationApplication {

    private static final Logger logger = LoggerFactory.getLogger(CommunicationApplication.class);

    public static void main(String[] args) {
        try {
            logger.info("Starting Communication Service...");
            SpringApplication.run(CommunicationApplication.class, args);
            logger.info("Communication Service started successfully!");
        } catch (Exception e) {
            logger.error("Failed to start Communication Service", e);
            System.exit(1);
        }
    }
}
