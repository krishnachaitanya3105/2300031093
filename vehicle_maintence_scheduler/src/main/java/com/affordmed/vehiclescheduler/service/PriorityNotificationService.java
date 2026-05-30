package com.affordmed.vehiclescheduler.service;

import com.affordmed.vehiclescheduler.client.NotificationClient;
import com.affordmed.vehiclescheduler.dto.NotificationDTO;
import com.affordmed.vehiclescheduler.dto.PriorityNotificationDTO;
import com.affordmed.vehiclescheduler.dto.TopPriorityNotificationsResponseDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.NotificationType;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/**
 * Service for handling priority-based notification retrieval and ranking.
 * Uses a Priority Queue (Min-Heap) for efficient top-K notification extraction.
 *
 * ALGORITHM: Min-Heap based Top-K Selection
 * TIME COMPLEXITY: O(n*log(k)) where n = total notifications, k = top count (10)
 * SPACE COMPLEXITY: O(k) where k = number of top notifications (constant 10)
 *
 * Priority Ranking:
 * 1. Notification Type: PLACEMENT (3) > RESULT (2) > EVENT (1)
 * 2. Timestamp: Newer timestamps ranked higher
 * 3. Read Status: Only unread notifications considered
 */
@Slf4j
@Service
public class PriorityNotificationService {

    private final NotificationClient notificationClient;
    private final LoggerMiddleware loggerMiddleware;
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_DATE_TIME;
    private static final int TOP_NOTIFICATIONS_COUNT = 10;

    /**
     * Constructor with dependency injection.
     *
     * @param notificationClient client for fetching notifications
     * @param loggerMiddleware logging middleware
     */
    public PriorityNotificationService(NotificationClient notificationClient, LoggerMiddleware loggerMiddleware) {
        this.notificationClient = notificationClient;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Retrieves top 10 highest-priority unread notifications for a recipient.
     * Uses Priority Queue for efficient heap-based selection.
     *
     * @param recipientId the ID of the recipient
     * @return response containing top 10 priority notifications
     */
    public TopPriorityNotificationsResponseDTO getTopPriorityNotifications(Long recipientId) {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                           "Fetching top priority notifications for recipient: " + recipientId);

        try {
            // Fetch unread notifications for the recipient
            List<NotificationDTO> unreadNotifications = notificationClient.fetchUnreadNotificationsByRecipient(recipientId);
            
            int totalUnread = unreadNotifications.size();
            loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.SERVICE,
                               "Found " + totalUnread + " unread notifications for recipient " + recipientId);

            // Convert to priority notifications with calculated scores
            List<PriorityNotificationDTO> priorityNotifications = unreadNotifications.stream()
                    .map(this::convertToPriorityNotification)
                    .collect(Collectors.toList());

            // Use min-heap to extract top K notifications efficiently
            List<PriorityNotificationDTO> topNotifications = extractTopNotifications(priorityNotifications, TOP_NOTIFICATIONS_COUNT);

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                               "Extracted " + topNotifications.size() + " top priority notifications");

            return TopPriorityNotificationsResponseDTO.builder()
                    .status("success")
                    .message("Top priority notifications retrieved successfully")
                    .recipientId(recipientId)
                    .topNotifications(topNotifications)
                    .totalUnreadCount(totalUnread)
                    .returnedCount(topNotifications.size())
                    .algorithmComplexity("Min-Heap based Top-K Selection - O(n*log(k)) where n=notifications, k=10")
                    .executionTimestamp(LocalDateTime.now().format(dateFormatter))
                    .build();

        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.SERVICE,
                               "Failed to fetch top priority notifications: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Converts a NotificationDTO to PriorityNotificationDTO with calculated priority score.
     * Priority is determined by type and recency.
     *
     * @param notification the original notification
     * @return notification with calculated priority metrics
     */
    private PriorityNotificationDTO convertToPriorityNotification(NotificationDTO notification) {
        NotificationType notificationType = NotificationType.fromValue(notification.getType());
        int typePriority = notificationType.getPriority();

        // Calculate epoch seconds for comparison
        Long createdAtEpoch = parseTimestampToEpoch(notification.getCreatedAt());

        // Priority score combines type priority (weighted) with recency
        // Formula: (typePriority * 1000000) + (recency bonus)
        int recencyBonus = calculateRecencyBonus(createdAtEpoch);
        int priorityScore = (typePriority * 1000000) + recencyBonus;

        return PriorityNotificationDTO.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .content(notification.getContent())
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .priorityScore(priorityScore)
                .typePriority(typePriority)
                .createdAtEpoch(createdAtEpoch)
                .recipientId(notification.getRecipientId())
                .build();
    }

    /**
     * Extracts top K notifications using a min-heap approach.
     * This is more efficient than sorting for large datasets when K is small.
     *
     * @param notifications the list of priority notifications
     * @param topK the number of top notifications to extract
     * @return list of top K notifications sorted by priority descending
     */
    private List<PriorityNotificationDTO> extractTopNotifications(List<PriorityNotificationDTO> notifications, int topK) {
        if (notifications.isEmpty()) {
            return new ArrayList<>();
        }

        // Min-heap: prioritize by score (ascending in heap, but we want highest scores)
        PriorityQueue<PriorityNotificationDTO> minHeap = new PriorityQueue<>(
                Comparator.comparingInt(PriorityNotificationDTO::getPriorityScore)
        );

        // Maintain a heap of size K with the highest scoring notifications
        for (PriorityNotificationDTO notification : notifications) {
            if (minHeap.size() < topK) {
                minHeap.offer(notification);
            } else if (notification.getPriorityScore() > minHeap.peek().getPriorityScore()) {
                minHeap.poll();
                minHeap.offer(notification);
            }
        }

        // Extract from heap and sort in descending order
        List<PriorityNotificationDTO> result = new ArrayList<>(minHeap);
        result.sort((n1, n2) -> Integer.compare(n2.getPriorityScore(), n1.getPriorityScore()));

        return result;
    }

    /**
     * Parses an ISO-8601 timestamp string to epoch seconds.
     * Used for internal comparisons.
     *
     * @param timestamp the ISO-8601 formatted timestamp
     * @return epoch seconds or current time if parsing fails
     */
    private Long parseTimestampToEpoch(String timestamp) {
        if (timestamp == null || timestamp.trim().isEmpty()) {
            return System.currentTimeMillis() / 1000;
        }

        try {
            LocalDateTime dateTime = LocalDateTime.parse(timestamp, dateFormatter);
            return dateTime.toLocalDate().atStartOfDay().atZone(java.time.ZoneId.systemDefault()).toEpochSecond();
        } catch (Exception e) {
            log.warn("Failed to parse timestamp: {}, using current time", timestamp);
            return System.currentTimeMillis() / 1000;
        }
    }

    /**
     * Calculates a recency bonus based on how recent the notification is.
     * Newer notifications receive higher bonus scores.
     *
     * @param createdAtEpoch the creation time in epoch seconds
     * @return recency bonus score (0-999999)
     */
    private int calculateRecencyBonus(Long createdAtEpoch) {
        long currentEpoch = System.currentTimeMillis() / 1000;
        long ageSeconds = currentEpoch - createdAtEpoch;

        // Cap the bonus to max 999999 (reserved for priority tier multiplier)
        // Newer is better: max bonus for very recent, minimum for very old
        long maxAgeSeconds = 30 * 24 * 60 * 60; // 30 days
        long bonus = Math.max(0, 999999 - (ageSeconds * 999999 / maxAgeSeconds));

        return (int) Math.min(bonus, 999999);
    }
}
