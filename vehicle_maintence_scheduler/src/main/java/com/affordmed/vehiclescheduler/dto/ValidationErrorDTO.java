package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object for field-level validation errors.
 * Used within error responses to detail specific validation failures.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationErrorDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Field name that failed validation.
     */
    @JsonProperty("field")
    private String field;

    /**
     * The rejected value.
     */
    @JsonProperty("rejectedValue")
    private Object rejectedValue;

    /**
     * Validation error message.
     */
    @JsonProperty("message")
    private String message;

    /**
     * Error code for this validation failure.
     */
    @JsonProperty("code")
    private String code;
}
