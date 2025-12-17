package com.zen.communication.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.zen.communication.service.EmailRetryService;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Controller for managing email retry operations
 */
@RestController
@RequestMapping("/communi/email/retry")
@CrossOrigin(origins = "*")
public class EmailRetryController {

    @Autowired
    private EmailRetryService emailRetryService;

    /**
     * Get retry statistics for monitoring
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getRetryStatistics() {
        try {
            Map<String, Object> stats = emailRetryService.getRetryStatistics();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "Failed to get retry statistics: " + e.getMessage()));
        }
    }

    /**
     * Get pending retries
     */
    @GetMapping("/pending")
    public ResponseEntity<List<Map<String, Object>>> getPendingRetries() {
        try {
            List<Map<String, Object>> pending = emailRetryService.getPendingRetries();
            return ResponseEntity.ok(pending);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(List.of(Map.of("error", "Failed to get pending retries: " + e.getMessage())));
        }
    }

    /**
     * Manually trigger retry for specific email
     */
    @PostMapping("/manual/{communicationId}")
    public ResponseEntity<CompletableFuture<Map<String, Object>>> manualRetry(@PathVariable Long communicationId) {
        try {
            CompletableFuture<Map<String, Object>> result = emailRetryService.manualRetry(communicationId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            CompletableFuture<Map<String, Object>> errorResult = CompletableFuture.completedFuture(
                Map.of("success", false, "message", "Manual retry failed: " + e.getMessage())
            );
            return ResponseEntity.internalServerError().body(errorResult);
        }
    }

    /**
     * Schedule retry for failed email
     */
    @PostMapping("/schedule/{communicationId}")
    public ResponseEntity<CompletableFuture<Boolean>> scheduleRetry(@PathVariable Long communicationId) {
        try {
            CompletableFuture<Boolean> result = emailRetryService.retryFailedEmail(communicationId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            CompletableFuture<Boolean> errorResult = CompletableFuture.completedFuture(false);
            return ResponseEntity.internalServerError().body(errorResult);
        }
    }
}