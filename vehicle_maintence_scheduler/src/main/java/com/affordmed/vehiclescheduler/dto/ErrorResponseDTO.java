package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * Data Transfer Object for standardized error responses.
 * Provides consistent error information to API clients.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * HTTP status code.
     */
    @JsonProperty("status")
    private Integer status;

    /**
     * Unique error code for categorization.
     */
    @JsonProperty("errorCode")
    private String errorCode;

    /**
     * Human-readable error message.
     */
    @JsonProperty("message")
    private String message;

    /**
     * Detailed description of the error.
     */
    @JsonProperty("details")
    private String details;

    /**
     * List of validation errors (if applicable).
     */
    @JsonProperty("validationErrors")
    private List<ValidationErrorDTO> validationErrors;

    /**
     * Timestamp of the error (ISO-8601 format).
     */
    @JsonProperty("timestamp")
    private String timestamp;

    /**
     * Unique request ID for tracking.
     */
    @JsonProperty("requestId")
    private String requestId;

    /**
     * Inner exception details (for debugging in development).
     */
    @JsonProperty("exception")
    private String exception;
}
