package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object for logging requests sent to external logging API.
 * Represents the structure of log messages submitted to the centralized logging service.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogRequestDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * The application stack where the log originates (e.g., "backend").
     */
    @JsonProperty("stack")
    private String stack;

    /**
     * The severity level of the log (e.g., "debug", "info", "warn", "error", "fatal").
     */
    @JsonProperty("level")
    private String level;

    /**
     * The package or module category (e.g., "controller", "service", "repository").
     */
    @JsonProperty("packageName")
    private String packageName;

    /**
     * The log message content.
     */
    @JsonProperty("message")
    private String message;

    /**
     * Optional additional context for the log entry.
     */
    @JsonProperty("context")
    private Object context;

    /**
     * Timestamp of when the log was created (ISO-8601 format).
     */
    @JsonProperty("timestamp")
    private String timestamp;
}
