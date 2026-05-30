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
 * Retrieves notification records from the external evaluation service.
 * Provides convenience methods for filtering by recipient and read-status.
 */
@Slf4j
@Component
public class NotificationClient {

    private final WebClient webClient;
    private final ExternalApiProperties apiProps;
    private final LoggerMiddleware logger;

    public NotificationClient(WebClient webClient,
                               ExternalApiProperties apiProps,
                               LoggerMiddleware logger) {
        this.webClient = webClient;
        this.apiProps  = apiProps;
        this.logger    = logger;
    }

    /**
     * Fetches every notification from the external API.
     *
     * @return list of all notifications (may be empty)
     * @throws ApiException on HTTP or network errors
     */
    public List<NotificationDTO> fetchAllNotifications() {
        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Requesting notifications from external API");

        try {
            List<NotificationDTO> notifications = webClient.get()
                    .uri(apiProps.getNotificationsApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<NotificationDTO>>() {})
                    .retryWhen(Retry.backoff(apiProps.getRetryAttempts(),
                                    Duration.ofMillis(apiProps.getRetryDelayMs()))
                            .filter(this::isTransient)
                            .doBeforeRetry(sig -> logger.log(StackType.BACKEND, LogLevel.WARN,
                                    PackageType.REPOSITORY,
                                    "Retrying notifications API — attempt " + (sig.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                    .block();

            if (notifications == null) {
                notifications = List.of();
            }

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                    "Notifications loaded: " + notifications.size());
            return notifications;

        } catch (WebClientResponseException ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Notifications API error " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString());
            throw new ApiException("Notifications API error: " + ex.getMessage(),
                    "NOTIFICATIONS_API_ERROR", ex.getStatusCode().value(), ex);

        } catch (Exception ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Unexpected error fetching notifications: " + ex.getMessage());
            throw new ApiException("Could not fetch notifications: " + ex.getMessage(),
                    "NOTIFICATIONS_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), ex);
        }
    }

    /**
     * Returns all notifications addressed to a specific recipient.
     *
     * @param recipientId target recipient identifier
     * @return filtered list (may be empty)
     */
    public List<NotificationDTO> fetchNotificationsByRecipient(Long recipientId) {
        logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                "Filtering notifications for recipient " + recipientId);

        List<NotificationDTO> all = fetchAllNotifications();
        List<NotificationDTO> forRecipient = all.stream()
                .filter(n -> recipientId.equals(n.getRecipientId()))
                .toList();

        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Notifications for recipient " + recipientId + ": " + forRecipient.size());
        return forRecipient;
    }

    /**
     * Returns unread notifications for a specific recipient.
     * A notification is considered unread when {@code isRead} is null or false.
     *
     * @param recipientId target recipient identifier
     * @return filtered list of unread notifications (may be empty)
     */
    public List<NotificationDTO> fetchUnreadNotificationsByRecipient(Long recipientId) {
        logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                "Filtering unread notifications for recipient " + recipientId);

        List<NotificationDTO> forRecipient = fetchNotificationsByRecipient(recipientId);
        List<NotificationDTO> unread = forRecipient.stream()
                .filter(n -> n.getIsRead() == null || !n.getIsRead())
                .toList();

        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Unread notifications for recipient " + recipientId + ": " + unread.size());
        return unread;
    }

    private boolean isTransient(Throwable t) {
        if (t instanceof WebClientResponseException.ServiceUnavailable
                || t instanceof WebClientResponseException.BadGateway
                || t instanceof WebClientResponseException.GatewayTimeout) {
            return true;
        }
        if (t instanceof java.util.concurrent.TimeoutException
                || t instanceof java.io.IOException) {
            return true;
        }
        String msg = t.getMessage() != null ? t.getMessage().toLowerCase() : "";
        return msg.contains("timeout") || msg.contains("connection refused")
                || msg.contains("connection reset");
    }
}
