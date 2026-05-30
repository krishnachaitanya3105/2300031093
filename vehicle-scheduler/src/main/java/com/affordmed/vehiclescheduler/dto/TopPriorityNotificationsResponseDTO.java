package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * Data Transfer Object representing the response for top priority notifications.
 * Contains the highest priority unread notifications for a recipient.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopPriorityNotificationsResponseDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Status of the operation ("success" or "error").
     */
    @JsonProperty("status")
    private String status;

    /**
     * Descriptive message about the operation.
     */
    @JsonProperty("message")
    private String message;

    /**
     * Recipient user ID for which notifications were fetched.
     */
    @JsonProperty("recipientId")
    private Long recipientId;

    /**
     * List of top 10 priority unread notifications.
     */
    @JsonProperty("topNotifications")
    private List<PriorityNotificationDTO> topNotifications;

    /**
     * Total count of unread notifications for this recipient.
     */
    @JsonProperty("totalUnreadCount")
    private Integer totalUnreadCount;

    /**
     * Number of notifications returned (max 10).
     */
    @JsonProperty("returnedCount")
    private Integer returnedCount;

    /**
     * Algorithm complexity explanation for transparency.
     */
    @JsonProperty("algorithmComplexity")
    private String algorithmComplexity;

    /**
     * Timestamp of when the top notifications were fetched (ISO-8601 format).
     */
    @JsonProperty("executionTimestamp")
    private String executionTimestamp;
}
