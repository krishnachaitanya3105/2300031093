package com.affordmed.vehiclescheduler.controller;

import com.affordmed.vehiclescheduler.dto.TopPriorityNotificationsResponseDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.service.PriorityNotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * REST Controller for priority notification endpoints.
 * Exposes APIs to retrieve top-priority unread notifications for recipients.
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/notifications")
public class PriorityNotificationController {

    private final PriorityNotificationService priorityNotificationService;
    private final LoggerMiddleware loggerMiddleware;

    /**
     * Constructor with dependency injection.
     *
     * @param priorityNotificationService the priority notification service
     * @param loggerMiddleware logging middleware
     */
    public PriorityNotificationController(PriorityNotificationService priorityNotificationService,
                                         LoggerMiddleware loggerMiddleware) {
        this.priorityNotificationService = priorityNotificationService;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Retrieves top 10 highest-priority unread notifications for a recipient.
     * Notifications are prioritized by type (PLACEMENT > RESULT > EVENT)
     * and recency (newer is higher priority).
     *
     * @param recipientId the recipient's ID (must be positive)
     * @return top priority notifications response
     */
    @GetMapping("/top-priority/{recipientId}")
    public ResponseEntity<TopPriorityNotificationsResponseDTO> getTopPriorityNotifications(
            @PathVariable
            @NotNull(message = "Recipient ID cannot be null")
            @Positive(message = "Recipient ID must be positive")
            Long recipientId) {

        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                           "Received request for top priority notifications for recipient: " + recipientId);

        try {
            TopPriorityNotificationsResponseDTO response = 
                    priorityNotificationService.getTopPriorityNotifications(recipientId);

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                               "Retrieved " + response.getReturnedCount() + " top priority notifications");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.CONTROLLER,
                               "Failed to retrieve top priority notifications: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Health check endpoint for the notification service.
     * Returns a simple success response.
     *
     * @return HTTP 200 OK with status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.CONTROLLER,
                           "Notification service health check");
        return ResponseEntity.ok("Notification service is healthy");
    }
}
