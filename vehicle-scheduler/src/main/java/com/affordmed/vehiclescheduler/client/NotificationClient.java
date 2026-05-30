package com.affordmed.vehiclescheduler.client;

import com.affordmed.vehiclescheduler.dto.NotificationDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.exception.ApiException;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;

/**
 * HTTP client for fetching notification data from the external Notifications API.
 * Handles API communication, retry logic, filtering, and error handling.
 */
@Slf4j
@Component
public class NotificationClient {

    private final WebClient webClient;
    private final ExternalApiProperties apiProperties;
    private final LoggerMiddleware loggerMiddleware;

    /**
     * Constructor with dependency injection.
     *
     * @param webClient configured WebClient
     * @param apiProperties external API configuration
     * @param loggerMiddleware logging middleware
     */
    public NotificationClient(WebClient webClient, ExternalApiProperties apiProperties, LoggerMiddleware loggerMiddleware) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Fetches all notifications from the external Notifications API.
     * Includes retry logic and comprehensive error handling.
     *
     * @return list of all notifications
     * @throws ApiException if the API call fails after retries
     */
    public List<NotificationDTO> fetchAllNotifications() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                           "Fetching notifications from external API");

        try {
            List<NotificationDTO> notifications = webClient.get()
                    .uri(apiProperties.getNotificationsApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<NotificationDTO>>() {})
                    .retryWhen(Retry.backoff(apiProperties.getRetryAttempts(),
                                           Duration.ofMillis(apiProperties.getRetryDelayMs()))
                            .filter(throwable -> isRetryableError(throwable))
                            .doBeforeRetry(signal -> loggerMiddleware.log(StackType.BACKEND, LogLevel.WARN,
                                                                        PackageType.REPOSITORY,
                                                                        "Retrying notifications API, attempt: " + (signal.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                    .block();

            if (notifications == null) {
                notifications = List.of();
            }

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                               "Successfully fetched " + notifications.size() + " notifications");

            return notifications;
        } catch (WebClientResponseException e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Notifications API returned error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
            throw new ApiException("Failed to fetch notifications: " + e.getMessage(),
                                 "NOTIFICATIONS_API_ERROR", e.getStatusCode().value(), e);
        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Failed to fetch notifications: " + e.getMessage());
            throw new ApiException("Failed to fetch notifications: " + e.getMessage(),
                                 "NOTIFICATIONS_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), e);
        }
    }

    /**
     * Fetches notifications for a specific recipient.
     * Filters notifications based on recipientId.
     *
     * @param recipientId the ID of the recipient
     * @return list of notifications for the recipient
     * @throws ApiException if the API call fails
     */
    public List<NotificationDTO> fetchNotificationsByRecipient(Long recipientId) {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                           "Fetching notifications for recipient: " + recipientId);

        List<NotificationDTO> allNotifications = fetchAllNotifications();

        List<NotificationDTO> recipientNotifications = allNotifications.stream()
                .filter(notification -> recipientId.equals(notification.getRecipientId()))
                .toList();

        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                           "Found " + recipientNotifications.size() + " notifications for recipient " + recipientId);

        return recipientNotifications;
    }

    /**
     * Fetches unread notifications for a specific recipient.
     * Filters notifications based on recipientId and read status.
     *
     * @param recipientId the ID of the recipient
     * @return list of unread notifications for the recipient
     * @throws ApiException if the API call fails
     */
    public List<NotificationDTO> fetchUnreadNotificationsByRecipient(Long recipientId) {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                           "Fetching unread notifications for recipient: " + recipientId);

        List<NotificationDTO> recipientNotifications = fetchNotificationsByRecipient(recipientId);

        List<NotificationDTO> unreadNotifications = recipientNotifications.stream()
                .filter(notification -> notification.getIsRead() == null || !notification.getIsRead())
                .toList();

        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                           "Found " + unreadNotifications.size() + " unread notifications for recipient " + recipientId);

        return unreadNotifications;
    }

    /**
     * Determines if an error is retryable.
     * Network errors and 5xx HTTP errors are retryable, while 4xx errors are not.
     *
     * @param throwable the error to evaluate
     * @return true if the error should trigger a retry
     */
    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof WebClientResponseException.ServiceUnavailable ||
            throwable instanceof WebClientResponseException.BadGateway ||
            throwable instanceof WebClientResponseException.GatewayTimeout) {
            return true;
        }

        if (throwable instanceof java.util.concurrent.TimeoutException ||
            throwable instanceof java.io.IOException) {
            return true;
        }

        String message = throwable.getMessage() != null ? throwable.getMessage().toLowerCase() : "";
        return message.contains("timeout") || message.contains("connection refused") ||
               message.contains("connection reset");
    }
}
