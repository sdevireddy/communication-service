package com.zen.communication.service;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class TemplateEngineService {

    private static final Logger logger = LoggerFactory.getLogger(TemplateEngineService.class);
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");
    private static final Pattern CONDITION_PATTERN = Pattern.compile("\\{\\{#if\\s+([^}]+)\\}\\}(.*?)\\{\\{/if\\}\\}", Pattern.DOTALL);
    private static final Pattern LOOP_PATTERN = Pattern.compile("\\{\\{#each\\s+([^}]+)\\}\\}(.*?)\\{\\{/each\\}\\}", Pattern.DOTALL);

    public String processTemplate(String template, Map<String, Object> variables) {
        if (template == null || template.isEmpty()) {
            return template;
        }

        try {
            String processed = template;
            
            // Add system variables
            Map<String, Object> allVariables = new HashMap<>(variables);
            addSystemVariables(allVariables);
            
            // Process conditionals first
            processed = processConditionals(processed, allVariables);
            
            // Process loops
            processed = processLoops(processed, allVariables);
            
            // Process simple variables
            processed = processVariables(processed, allVariables);
            
            // Process functions
            processed = processFunctions(processed, allVariables);
            
            return processed;
            
        } catch (Exception e) {
            logger.error("Template processing failed: {}", e.getMessage());
            return template; // Return original template on error
        }
    }

    private void addSystemVariables(Map<String, Object> variables) {
        LocalDateTime now = LocalDateTime.now();
        variables.put("currentDate", now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        variables.put("currentTime", now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        variables.put("currentDateTime", now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        variables.put("currentYear", String.valueOf(now.getYear()));
        variables.put("currentMonth", now.format(DateTimeFormatter.ofPattern("MMMM")));
        variables.put("currentDay", String.valueOf(now.getDayOfMonth()));
    }

    private String processVariables(String template, Map<String, Object> variables) {
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String variableName = matcher.group(1).trim();
            Object value = getVariableValue(variableName, variables);
            String replacement = value != null ? value.toString() : "";
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        
        matcher.appendTail(result);
        return result.toString();
    }

    private String processConditionals(String template, Map<String, Object> variables) {
        Matcher matcher = CONDITION_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String condition = matcher.group(1).trim();
            String content = matcher.group(2);
            
            boolean conditionResult = evaluateCondition(condition, variables);
            String replacement = conditionResult ? content : "";
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        
        matcher.appendTail(result);
        return result.toString();
    }

    private String processLoops(String template, Map<String, Object> variables) {
        Matcher matcher = LOOP_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String arrayName = matcher.group(1).trim();
            String loopTemplate = matcher.group(2);
            
            StringBuilder loopResult = new StringBuilder();
            Object arrayValue = variables.get(arrayName);
            
            if (arrayValue instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> list = (List<Object>) arrayValue;
                for (int i = 0; i < list.size(); i++) {
                    Object item = list.get(i);
                    Map<String, Object> loopVariables = new HashMap<>(variables);
                    loopVariables.put("this", item);
                    loopVariables.put("index", i);
                    loopVariables.put("first", i == 0);
                    loopVariables.put("last", i == list.size() - 1);
                    
                    if (item instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> itemMap = (Map<String, Object>) item;
                        loopVariables.putAll(itemMap);
                    }
                    
                    String processedLoop = processTemplate(loopTemplate, loopVariables);
                    loopResult.append(processedLoop);
                }
            }
            
            matcher.appendReplacement(result, Matcher.quoteReplacement(loopResult.toString()));
        }
        
        matcher.appendTail(result);
        return result.toString();
    }

    private String processFunctions(String template, Map<String, Object> variables) {
        // Process built-in functions like {{uppercase variableName}}, {{lowercase variableName}}, etc.
        Pattern functionPattern = Pattern.compile("\\{\\{(\\w+)\\s+([^}]+)\\}\\}");
        Matcher matcher = functionPattern.matcher(template);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String function = matcher.group(1).trim();
            String argument = matcher.group(2).trim();
            
            Object value = getVariableValue(argument, variables);
            String replacement = applyFunction(function, value);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        
        matcher.appendTail(result);
        return result.toString();
    }

    private Object getVariableValue(String variableName, Map<String, Object> variables) {
        if (variableName.contains(".")) {
            // Handle nested properties like user.firstName
            String[] parts = variableName.split("\\.");
            Object current = variables.get(parts[0]);
            
            for (int i = 1; i < parts.length && current != null; i++) {
                if (current instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> map = (Map<String, Object>) current;
                    current = map.get(parts[i]);
                } else {
                    // Use reflection for object properties
                    try {
                        current = current.getClass().getMethod("get" + capitalize(parts[i])).invoke(current);
                    } catch (Exception e) {
                        current = null;
                    }
                }
            }
            
            return current;
        } else {
            return variables.get(variableName);
        }
    }

    private boolean evaluateCondition(String condition, Map<String, Object> variables) {
        try {
            // Simple condition evaluation
            if (condition.contains("==")) {
                String[] parts = condition.split("==");
                Object left = getVariableValue(parts[0].trim(), variables);
                String right = parts[1].trim().replace("\"", "").replace("'", "");
                return Objects.equals(String.valueOf(left), right);
            } else if (condition.contains("!=")) {
                String[] parts = condition.split("!=");
                Object left = getVariableValue(parts[0].trim(), variables);
                String right = parts[1].trim().replace("\"", "").replace("'", "");
                return !Objects.equals(String.valueOf(left), right);
            } else {
                // Simple truthiness check
                Object value = getVariableValue(condition, variables);
                return value != null && !value.toString().isEmpty() && !"false".equals(value.toString());
            }
        } catch (Exception e) {
            logger.warn("Condition evaluation failed for '{}': {}", condition, e.getMessage());
            return false;
        }
    }

    private String applyFunction(String function, Object value) {
        if (value == null) {
            return "";
        }
        
        String stringValue = value.toString();
        
        switch (function.toLowerCase()) {
            case "uppercase":
                return stringValue.toUpperCase();
            case "lowercase":
                return stringValue.toLowerCase();
            case "capitalize":
                return capitalize(stringValue);
            case "length":
                return String.valueOf(stringValue.length());
            case "trim":
                return stringValue.trim();
            case "reverse":
                return new StringBuilder(stringValue).reverse().toString();
            case "urlEncode":
                return java.net.URLEncoder.encode(stringValue, java.nio.charset.StandardCharsets.UTF_8);
            default:
                return stringValue;
        }
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    public String generatePreview(String template, Map<String, Object> sampleData) {
        // Add sample data for preview
        Map<String, Object> previewData = new HashMap<>();
        previewData.put("firstName", "John");
        previewData.put("lastName", "Doe");
        previewData.put("email", "john.doe@example.com");
        previewData.put("companyName", "Acme Corp");
        previewData.put("productName", "Premium Service");
        previewData.put("amount", "$99.99");
        
        // Merge with provided sample data
        if (sampleData != null) {
            previewData.putAll(sampleData);
        }
        
        return processTemplate(template, previewData);
    }

    public List<String> extractVariables(String template) {
        Set<String> variables = new HashSet<>();
        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        
        while (matcher.find()) {
            String variableName = matcher.group(1).trim();
            // Skip functions
            if (!variableName.contains(" ")) {
                variables.add(variableName);
            }
        }
        
        return new ArrayList<>(variables);
    }

    public boolean validateTemplate(String template) {
        try {
            // Basic validation - check for balanced braces
            int openBraces = 0;
            for (int i = 0; i < template.length() - 1; i++) {
                if (template.charAt(i) == '{' && template.charAt(i + 1) == '{') {
                    openBraces++;
                    i++; // Skip next character
                } else if (template.charAt(i) == '}' && template.charAt(i + 1) == '}') {
                    openBraces--;
                    i++; // Skip next character
                }
            }
            
            return openBraces == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
