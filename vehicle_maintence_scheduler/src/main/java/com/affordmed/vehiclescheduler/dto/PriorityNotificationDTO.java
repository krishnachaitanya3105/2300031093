package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * Data Transfer Object representing a notification with calculated priority metrics.
 * Used for sorting and displaying high-priority unread notifications.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriorityNotificationDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Unique identifier of the notification.
     */
    @JsonProperty("id")
    private Long id;

    /**
     * Type of notification (PLACEMENT, RESULT, EVENT).
     */
    @JsonProperty("type")
    private String type;

    /**
     * Title of the notification.
     */
    @JsonProperty("title")
    private String title;

    /**
     * Detailed content of the notification.
     */
    @JsonProperty("content")
    private String content;

    /**
     * Read status of the notification.
     */
    @JsonProperty("isRead")
    private Boolean isRead;

    /**
     * Creation timestamp.
     */
    @JsonProperty("createdAt")
    private String createdAt;

    /**
     * Calculated priority score for sorting (higher = more important).
     * Combines type priority with timestamp recency.
     */
    @JsonProperty("priorityScore")
    private Integer priorityScore;

    /**
     * Notification type priority tier (3=PLACEMENT, 2=RESULT, 1=EVENT).
     */
    @JsonProperty("typePriority")
    private Integer typePriority;

    /**
     * Timestamp as epoch seconds for internal comparison operations.
     */
    @JsonProperty("createdAtEpoch")
    private Long createdAtEpoch;

    /**
     * Recipient user ID.
     */
    @JsonProperty("recipientId")
    private Long recipientId;
}
