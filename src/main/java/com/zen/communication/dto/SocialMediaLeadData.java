package com.zen.communication.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;

public class SocialMediaLeadData {
    
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("email")
    private String email;
    
    @JsonProperty("phone")
    private String phone;
    
    @JsonProperty("platform")
    private String platform;
    
    @JsonProperty("source")
    private String source;
    
    @JsonProperty("campaign_id")
    private String campaignId;
    
    @JsonProperty("ad_id")
    private String adId;
    
    @JsonProperty("form_id")
    private String formId;
    
    @JsonProperty("created_time")
    private String createdTime;
    
    @JsonProperty("field_data")
    private Map<String, Object> fieldData;
    
    @JsonProperty("custom_disclaimer_responses")
    private Map<String, Object> customDisclaimerResponses;
    
    // Additional fields for internal processing
    private String tenantId;
    private String status;
    private LocalDateTime processedAt;
    private String assignedTo;
    private String leadSource;
    private String leadStatus;
    private String company;
    private String jobTitle;
    private String address;
    private String city;
    private String state;
    private String country;
    private String zipCode;
    private String notes;
    private Double leadScore;
    private String priority;
    private Map<String, Object> additionalData;
    
    // Default constructor
    public SocialMediaLeadData() {}
    
    // Constructor with basic fields
    public SocialMediaLeadData(String name, String email, String phone, String platform) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.platform = platform;
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getPhone() {
        return phone;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
    
    public String getPlatform() {
        return platform;
    }
    
    public void setPlatform(String platform) {
        this.platform = platform;
    }
    
    public String getSource() {
        return source;
    }
    
    public void setSource(String source) {
        this.source = source;
    }
    
    public String getCampaignId() {
        return campaignId;
    }
    
    public void setCampaignId(String campaignId) {
        this.campaignId = campaignId;
    }
    
    public String getAdId() {
        return adId;
    }
    
    public void setAdId(String adId) {
        this.adId = adId;
    }
    
    public String getFormId() {
        return formId;
    }
    
    public void setFormId(String formId) {
        this.formId = formId;
    }
    
    public String getCreatedTime() {
        return createdTime;
    }
    
    public void setCreatedTime(String createdTime) {
        this.createdTime = createdTime;
    }
    
    public Map<String, Object> getFieldData() {
        return fieldData;
    }
    
    public void setFieldData(Map<String, Object> fieldData) {
        this.fieldData = fieldData;
    }
    
    public Map<String, Object> getCustomDisclaimerResponses() {
        return customDisclaimerResponses;
    }
    
    public void setCustomDisclaimerResponses(Map<String, Object> customDisclaimerResponses) {
        this.customDisclaimerResponses = customDisclaimerResponses;
    }
    
    public String getTenantId() {
        return tenantId;
    }
    
    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
    
    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
    
    public String getAssignedTo() {
        return assignedTo;
    }
    
    public void setAssignedTo(String assignedTo) {
        this.assignedTo = assignedTo;
    }
    
    public String getLeadSource() {
        return leadSource;
    }
    
    public void setLeadSource(String leadSource) {
        this.leadSource = leadSource;
    }
    
    public String getLeadStatus() {
        return leadStatus;
    }
    
    public void setLeadStatus(String leadStatus) {
        this.leadStatus = leadStatus;
    }
    
    public String getCompany() {
        return company;
    }
    
    public void setCompany(String company) {
        this.company = company;
    }
    
    public String getJobTitle() {
        return jobTitle;
    }
    
    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }
    
    public String getAddress() {
        return address;
    }
    
    public void setAddress(String address) {
        this.address = address;
    }
    
    public String getCity() {
        return city;
    }
    
    public void setCity(String city) {
        this.city = city;
    }
    
    public String getState() {
        return state;
    }
    
    public void setState(String state) {
        this.state = state;
    }
    
    public String getCountry() {
        return country;
    }
    
    public void setCountry(String country) {
        this.country = country;
    }
    
    public String getZipCode() {
        return zipCode;
    }
    
    public void setZipCode(String zipCode) {
        this.zipCode = zipCode;
    }
    
    public String getNotes() {
        return notes;
    }
    
    public void setNotes(String notes) {
        this.notes = notes;
    }
    
    public Double getLeadScore() {
        return leadScore;
    }
    
    public void setLeadScore(Double leadScore) {
        this.leadScore = leadScore;
    }
    
    public String getPriority() {
        return priority;
    }
    
    public void setPriority(String priority) {
        this.priority = priority;
    }
    
    public Map<String, Object> getAdditionalData() {
        return additionalData;
    }
    
    public void setAdditionalData(Map<String, Object> additionalData) {
        this.additionalData = additionalData;
    }
    
    // Additional methods used in controller
    public String getPlatformLeadId() {
        return this.id;
    }
    
    public void setPlatformLeadId(String platformLeadId) {
        this.id = platformLeadId;
    }
    
    public String getCampaignName() {
        return this.campaignId;
    }
    
    public void setCampaignName(String campaignName) {
        this.campaignId = campaignName;
    }
    
    public Map<String, Object> getCustomFields() {
        return this.additionalData;
    }
    
    public void setCustomFields(Map<String, Object> customFields) {
        this.additionalData = customFields;
    }
    
    public Map<String, Object> getRawData() {
        Map<String, Object> rawData = new HashMap<>();
        rawData.put("id", this.id);
        rawData.put("name", this.name);
        rawData.put("email", this.email);
        rawData.put("phone", this.phone);
        rawData.put("platform", this.platform);
        rawData.put("source", this.source);
        rawData.put("campaignId", this.campaignId);
        rawData.put("adId", this.adId);
        rawData.put("formId", this.formId);
        rawData.put("createdTime", this.createdTime);
        rawData.put("fieldData", this.fieldData);
        rawData.put("customDisclaimerResponses", this.customDisclaimerResponses);
        rawData.put("tenantId", this.tenantId);
        rawData.put("status", this.status);
        rawData.put("assignedTo", this.assignedTo);
        rawData.put("leadSource", this.leadSource);
        rawData.put("leadStatus", this.leadStatus);
        rawData.put("company", this.company);
        rawData.put("jobTitle", this.jobTitle);
        rawData.put("address", this.address);
        rawData.put("city", this.city);
        rawData.put("state", this.state);
        rawData.put("country", this.country);
        rawData.put("zipCode", this.zipCode);
        rawData.put("notes", this.notes);
        rawData.put("leadScore", this.leadScore);
        rawData.put("priority", this.priority);
        if (this.additionalData != null) {
            rawData.putAll(this.additionalData);
        }
        return rawData;
    }
    
    @Override
    public String toString() {
        return "SocialMediaLeadData{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                ", platform='" + platform + '\'' +
                ", source='" + source + '\'' +
                ", tenantId='" + tenantId + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
