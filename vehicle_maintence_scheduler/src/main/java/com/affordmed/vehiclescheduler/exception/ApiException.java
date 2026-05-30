package com.affordmed.vehiclescheduler.exception;

/**
 * Custom exception for API-related errors.
 * Wraps errors from external API calls and internal validation failures.
 */
public class ApiException extends RuntimeException {

    private final String errorCode;
    private final int statusCode;

    /**
     * Constructs an ApiException with error details.
     *
     * @param message the error message
     * @param errorCode a unique error code for categorization
     * @param statusCode the HTTP status code
     */
    public ApiException(String message, String errorCode, int statusCode) {
        super(message);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }

    /**
     * Constructs an ApiException with cause.
     *
     * @param message the error message
     * @param errorCode a unique error code for categorization
     * @param statusCode the HTTP status code
     * @param cause the underlying cause
     */
    public ApiException(String message, String errorCode, int statusCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.statusCode = statusCode;
    }

    /**
     * Gets the error code.
     *
     * @return the error code
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * Gets the HTTP status code.
     *
     * @return the HTTP status code
     */
    public int getStatusCode() {
        return statusCode;
    }
}
