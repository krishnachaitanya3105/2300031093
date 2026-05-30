package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object representing a notification.
 * Fetched from external notifications API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDTO implements Serializable {
    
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
     * Whether the notification has been read.
     */
    @JsonProperty("isRead")
    private Boolean isRead;

    /**
     * Recipient user ID.
     */
    @JsonProperty("recipientId")
    private Long recipientId;

    /**
     * Creation timestamp (ISO-8601 format).
     */
    @JsonProperty("createdAt")
    private String createdAt;

    /**
     * Last update timestamp (ISO-8601 format).
     */
    @JsonProperty("updatedAt")
    private String updatedAt;
}
