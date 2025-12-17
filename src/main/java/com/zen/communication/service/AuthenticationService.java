package com.zen.communication.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

@Service
public class AuthenticationService {

    private static final Logger logger = LoggerFactory.getLogger(AuthenticationService.class);

    public Long getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> userDetails = (Map<String, Object>) principal;
                    Object userId = userDetails.get("userId");
                    
                    if (userId instanceof Number) {
                        return ((Number) userId).longValue();
                    } else if (userId instanceof String) {
                        return Long.parseLong((String) userId);
                    }
                }
                
                // Try to extract from authentication name
                String name = authentication.getName();
                if (name != null && !name.equals("anonymousUser")) {
                    try {
                        return Long.parseLong(name);
                    } catch (NumberFormatException e) {
                        logger.debug("Authentication name is not a user ID: {}", name);
                    }
                }
            }
            
            logger.debug("No authenticated user found, returning null");
            return null;
            
        } catch (Exception e) {
            logger.error("Error getting current user ID: {}", e.getMessage());
            return null;
        }
    }

    public String getCurrentUserEmail() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> userDetails = (Map<String, Object>) principal;
                    return (String) userDetails.get("email");
                }
            }
            
            return null;
            
        } catch (Exception e) {
            logger.error("Error getting current user email: {}", e.getMessage());
            return null;
        }
    }

    public String getCurrentTenant() {
        return com.zen.communication.config.TenantContext.getCurrentTenant();
    }

    public boolean isAuthenticated() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            return authentication != null && authentication.isAuthenticated() && 
                   !"anonymousUser".equals(authentication.getName());
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> getCurrentUserDetails() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> userDetails = (Map<String, Object>) principal;
                    return userDetails;
                }
            }
            
            return Map.of();
            
        } catch (Exception e) {
            logger.error("Error getting current user details: {}", e.getMessage());
            return Map.of();
        }
    }
}
