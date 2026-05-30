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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/**
 * Retrieves and ranks unread notifications for a given recipient.
 *
 * Algorithm: Min-Heap Top-K Selection
 *   A min-heap of size K is maintained while scanning all unread notifications.
 *   Any notification whose score exceeds the heap minimum displaces it.
 *   This avoids a full sort and runs in O(n log k) time with O(k) extra space.
 *
 * Priority score formula
 *   score = (typePriority × 1_000_000) + recencyBonus
 *   where typePriority: PLACEMENT=3, RESULT=2, EVENT=1
 *   and   recencyBonus: 0–999_999 (higher for newer notifications, capped at 30 days)
 */
@Slf4j
@Service
public class PriorityNotificationService {

    private static final int TOP_K = 10;
    private static final long MAX_AGE_SECONDS = 30L * 24 * 60 * 60; // 30 days
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_DATE_TIME;

    private final NotificationClient notificationClient;
    private final LoggerMiddleware logger;

    public PriorityNotificationService(NotificationClient notificationClient,
                                       LoggerMiddleware logger) {
        this.notificationClient = notificationClient;
        this.logger             = logger;
    }

    /**
     * Returns the top {@value #TOP_K} highest-priority unread notifications
     * for the specified recipient.
     *
     * @param recipientId target recipient identifier
     * @return response DTO containing ranked notifications and metadata
     */
    public TopPriorityNotificationsResponseDTO getTopPriorityNotifications(Long recipientId) {
        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                "Fetching top-priority notifications for recipient " + recipientId);

        try {
            List<NotificationDTO> unread =
                    notificationClient.fetchUnreadNotificationsByRecipient(recipientId);

            logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.SERVICE,
                    "Unread count for recipient " + recipientId + ": " + unread.size());

            List<PriorityNotificationDTO> ranked = unread.stream()
                    .map(this::attachPriorityScore)
                    .collect(Collectors.toList());

            List<PriorityNotificationDTO> topK = selectTopK(ranked, TOP_K);

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                    "Returning " + topK.size() + " top-priority notifications");

            return TopPriorityNotificationsResponseDTO.builder()
                    .status("success")
                    .message("Top priority notifications retrieved successfully")
                    .recipientId(recipientId)
                    .topNotifications(topK)
                    .totalUnreadCount(unread.size())
                    .returnedCount(topK.size())
                    .algorithmComplexity("Min-Heap Top-K — O(n log k), n=notifications, k=" + TOP_K)
                    .executionTimestamp(LocalDateTime.now().format(ISO_FMT))
                    .build();

        } catch (Exception ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.SERVICE,
                    "Failed to retrieve notifications: " + ex.getMessage());
            throw ex;
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /** Converts a raw notification into a scored DTO. */
    private PriorityNotificationDTO attachPriorityScore(NotificationDTO n) {
        NotificationType kind      = NotificationType.fromValue(n.getType());
        long             epochSec  = parseEpoch(n.getCreatedAt());
        int              recency   = recencyBonus(epochSec);
        int              score     = (kind.getPriority() * 1_000_000) + recency;

        return PriorityNotificationDTO.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .content(n.getContent())
                .isRead(n.getIsRead())
                .createdAt(n.getCreatedAt())
                .recipientId(n.getRecipientId())
                .typePriority(kind.getPriority())
                .createdAtEpoch(epochSec)
                .priorityScore(score)
                .build();
    }

    /**
     * Extracts the top-K notifications using a min-heap.
     * The heap always holds the K highest-scored items seen so far.
     */
    private List<PriorityNotificationDTO> selectTopK(List<PriorityNotificationDTO> items, int k) {
        if (items.isEmpty()) {
            return new ArrayList<>();
        }

        PriorityQueue<PriorityNotificationDTO> heap =
                new PriorityQueue<>(Comparator.comparingInt(PriorityNotificationDTO::getPriorityScore));

        for (PriorityNotificationDTO item : items) {
            if (heap.size() < k) {
                heap.offer(item);
            } else if (item.getPriorityScore() > heap.peek().getPriorityScore()) {
                heap.poll();
                heap.offer(item);
            }
        }

        // Drain heap and sort descending so the caller receives highest-first order
        List<PriorityNotificationDTO> result = new ArrayList<>(heap);
        result.sort(Comparator.comparingInt(PriorityNotificationDTO::getPriorityScore).reversed());
        return result;
    }

    /** Parses an ISO-8601 string to epoch seconds; falls back to now on failure. */
    private long parseEpoch(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return nowEpoch();
        }
        try {
            LocalDateTime dt = LocalDateTime.parse(timestamp, ISO_FMT);
            return dt.atZone(ZoneId.systemDefault()).toEpochSecond();
        } catch (Exception ex) {
            log.warn("Could not parse timestamp '{}', using current time", timestamp);
            return nowEpoch();
        }
    }

    /**
     * Computes a recency bonus in the range [0, 999_999].
     * Notifications created within the last 30 days receive a proportional bonus;
     * anything older than 30 days receives 0.
     */
    private int recencyBonus(long createdEpoch) {
        long ageSeconds = nowEpoch() - createdEpoch;
        if (ageSeconds >= MAX_AGE_SECONDS) {
            return 0;
        }
        long bonus = 999_999L - (ageSeconds * 999_999L / MAX_AGE_SECONDS);
        return (int) Math.max(0, Math.min(bonus, 999_999));
    }

    private long nowEpoch() {
        return System.currentTimeMillis() / 1000L;
    }
}
