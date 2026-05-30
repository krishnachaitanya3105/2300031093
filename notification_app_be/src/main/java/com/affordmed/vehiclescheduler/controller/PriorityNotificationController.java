package com.affordmed.vehiclescheduler.controller;

import com.affordmed.vehiclescheduler.dto.TopPriorityNotificationsResponseDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.service.PriorityNotificationService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for notification-priority endpoints.
 *
 * Base path: /api/notifications
 *
 * Endpoints:
 *   GET /top-priority/{recipientId}  — top-10 unread notifications ranked by priority
 *   GET /health                      — liveness probe
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/notifications")
public class PriorityNotificationController {

    private final PriorityNotificationService notificationService;
    private final LoggerMiddleware logger;

    public PriorityNotificationController(PriorityNotificationService notificationService,
                                          LoggerMiddleware logger) {
        this.notificationService = notificationService;
        this.logger              = logger;
    }

    /**
     * Returns the top 10 highest-priority unread notifications for a recipient.
     * Notifications are ranked by type (PLACEMENT > RESULT > EVENT) and recency.
     *
     * @param recipientId positive recipient identifier
     * @return HTTP 200 with {@link TopPriorityNotificationsResponseDTO}
     */
    @GetMapping("/top-priority/{recipientId}")
    public ResponseEntity<TopPriorityNotificationsResponseDTO> getTopPriority(
            @PathVariable
            @NotNull(message = "Recipient ID must not be null")
            @Positive(message = "Recipient ID must be a positive number")
            Long recipientId) {

        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                "Top-priority request for recipient: " + recipientId);

        TopPriorityNotificationsResponseDTO response =
                notificationService.getTopPriorityNotifications(recipientId);

        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                "Returning " + response.getReturnedCount() + " notifications for recipient " + recipientId);

        return ResponseEntity.ok(response);
    }

    /**
     * Liveness probe for the notification subsystem.
     *
     * @return HTTP 200 with a plain-text status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.CONTROLLER,
                "Notification health check");
        return ResponseEntity.ok("Notification service is operational");
    }
}
