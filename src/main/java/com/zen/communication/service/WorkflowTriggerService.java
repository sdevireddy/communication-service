package com.zen.communication.service;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WorkflowTriggerService {
    
    private static final Logger logger = LoggerFactory.getLogger(WorkflowTriggerService.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Value("${workflow.service.url:http://localhost:8084}")
    private String workflowServiceUrl;
    
    @Value("${workflow.service.enabled:true}")
    private boolean workflowServiceEnabled;
    
    /**
     * Trigger workflow for new lead creation
     */
    public void triggerNewLeadWorkflow(String tenantId, String leadId, Map<String, Object> leadData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping workflow trigger for lead: {}", leadId);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("entityType", "LEAD");
            triggerData.put("entityId", leadId);
            triggerData.put("eventType", "LEAD_CREATED");
            triggerData.put("source", "SOCIAL_MEDIA");
            triggerData.put("data", leadData);
            
            triggerWorkflow("LEAD_CREATED", triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger new lead workflow for lead: {}", leadId, e);
        }
    }
    
    /**
     * Trigger workflow for lead status update
     */
    public void triggerLeadStatusUpdateWorkflow(String tenantId, String leadId, String oldStatus, String newStatus, Map<String, Object> leadData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping workflow trigger for lead status update: {}", leadId);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("entityType", "LEAD");
            triggerData.put("entityId", leadId);
            triggerData.put("eventType", "LEAD_STATUS_UPDATED");
            triggerData.put("source", "SOCIAL_MEDIA");
            triggerData.put("oldStatus", oldStatus);
            triggerData.put("newStatus", newStatus);
            triggerData.put("data", leadData);
            
            triggerWorkflow("LEAD_STATUS_UPDATED", triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger lead status update workflow for lead: {}", leadId, e);
        }
    }
    
    /**
     * Trigger workflow for lead assignment
     */
    public void triggerLeadAssignmentWorkflow(String tenantId, String leadId, String assignedTo, Map<String, Object> leadData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping workflow trigger for lead assignment: {}", leadId);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("entityType", "LEAD");
            triggerData.put("entityId", leadId);
            triggerData.put("eventType", "LEAD_ASSIGNED");
            triggerData.put("source", "SOCIAL_MEDIA");
            triggerData.put("assignedTo", assignedTo);
            triggerData.put("data", leadData);
            
            triggerWorkflow("LEAD_ASSIGNED", triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger lead assignment workflow for lead: {}", leadId, e);
        }
    }
    
    /**
     * Trigger workflow for high-value lead
     */
    public void triggerHighValueLeadWorkflow(String tenantId, String leadId, Double leadScore, Map<String, Object> leadData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping workflow trigger for high-value lead: {}", leadId);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("entityType", "LEAD");
            triggerData.put("entityId", leadId);
            triggerData.put("eventType", "HIGH_VALUE_LEAD");
            triggerData.put("source", "SOCIAL_MEDIA");
            triggerData.put("leadScore", leadScore);
            triggerData.put("data", leadData);
            
            triggerWorkflow("HIGH_VALUE_LEAD", triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger high-value lead workflow for lead: {}", leadId, e);
        }
    }
    
    /**
     * Trigger workflow for lead conversion
     */
    public void triggerLeadConversionWorkflow(String tenantId, String leadId, String convertedTo, Map<String, Object> leadData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping workflow trigger for lead conversion: {}", leadId);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("entityType", "LEAD");
            triggerData.put("entityId", leadId);
            triggerData.put("eventType", "LEAD_CONVERTED");
            triggerData.put("source", "SOCIAL_MEDIA");
            triggerData.put("convertedTo", convertedTo);
            triggerData.put("data", leadData);
            
            triggerWorkflow("LEAD_CONVERTED", triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger lead conversion workflow for lead: {}", leadId, e);
        }
    }
    
    /**
     * Generic workflow trigger method
     */
    public void triggerWorkflow(String eventType, Map<String, Object> triggerData) {
        try {
            String url = workflowServiceUrl + "/api/workflow/trigger";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(triggerData, headers);
            
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Successfully triggered workflow for event: {} with data: {}", eventType, triggerData.get("entityId"));
            } else {
                logger.warn("Workflow trigger returned non-success status: {} for event: {}", response.getStatusCode(), eventType);
            }
            
        } catch (Exception e) {
            logger.error("Failed to trigger workflow for event: {}", eventType, e);
            // Don't throw exception to avoid breaking the main flow
        }
    }
    
    /**
     * Trigger custom workflow with custom data
     */
    public void triggerCustomWorkflow(String tenantId, String workflowType, Map<String, Object> customData) {
        if (!workflowServiceEnabled) {
            logger.info("Workflow service is disabled, skipping custom workflow trigger: {}", workflowType);
            return;
        }
        
        try {
            Map<String, Object> triggerData = new HashMap<>();
            triggerData.put("tenantId", tenantId);
            triggerData.put("eventType", workflowType);
            triggerData.put("source", "COMMUNICATION_SERVICE");
            triggerData.putAll(customData);
            
            triggerWorkflow(workflowType, triggerData);
            
        } catch (Exception e) {
            logger.error("Failed to trigger custom workflow: {}", workflowType, e);
        }
    }
    
    /**
     * Check if workflow service is available
     */
    public boolean isWorkflowServiceAvailable() {
        if (!workflowServiceEnabled) {
            return false;
        }
        
        try {
            String url = workflowServiceUrl + "/api/workflow/health";
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.warn("Workflow service is not available: {}", e.getMessage());
            return false;
        }
    }
}
