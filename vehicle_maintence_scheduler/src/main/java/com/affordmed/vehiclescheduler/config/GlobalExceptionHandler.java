package com.affordmed.vehiclescheduler.config;

import com.affordmed.vehiclescheduler.dto.ErrorResponseDTO;
import com.affordmed.vehiclescheduler.dto.ValidationErrorDTO;
import com.affordmed.vehiclescheduler.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Global exception handler for REST controllers.
 * Provides centralized error handling and consistent error response formatting.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_DATE_TIME;

    /**
     * Handles ApiException thrown by services and clients.
     *
     * @param exception the ApiException
     * @param request the web request
     * @return error response with appropriate status code
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponseDTO> handleApiException(ApiException exception, WebRequest request) {
        log.error("API Exception occurred: {} - {}", exception.getErrorCode(), exception.getMessage(), exception);

        ErrorResponseDTO errorResponse = ErrorResponseDTO.builder()
                .status(exception.getStatusCode())
                .errorCode(exception.getErrorCode())
                .message(exception.getMessage())
                .timestamp(LocalDateTime.now().format(dateFormatter))
                .requestId(getRequestId(request))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.valueOf(exception.getStatusCode()));
    }

    /**
     * Handles validation errors from method argument validation.
     *
     * @param exception the MethodArgumentNotValidException
     * @param request the web request
     * @return error response with validation details
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidationException(MethodArgumentNotValidException exception, WebRequest request) {
        log.warn("Validation exception: {}", exception.getMessage());

        List<ValidationErrorDTO> validationErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> ValidationErrorDTO.builder()
                        .field(error.getField())
                        .rejectedValue(error.getRejectedValue())
                        .message(error.getDefaultMessage())
                        .code(error.getCode())
                        .build())
                .collect(Collectors.toList());

        ErrorResponseDTO errorResponse = ErrorResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("VALIDATION_ERROR")
                .message("Request validation failed")
                .validationErrors(validationErrors)
                .timestamp(LocalDateTime.now().format(dateFormatter))
                .requestId(getRequestId(request))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles IllegalArgumentException for invalid input.
     *
     * @param exception the IllegalArgumentException
     * @param request the web request
     * @return error response
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> handleIllegalArgumentException(IllegalArgumentException exception, WebRequest request) {
        log.error("Invalid argument: {}", exception.getMessage());

        ErrorResponseDTO errorResponse = ErrorResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("INVALID_INPUT")
                .message(exception.getMessage())
                .timestamp(LocalDateTime.now().format(dateFormatter))
                .requestId(getRequestId(request))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles generic exceptions.
     *
     * @param exception the exception
     * @param request the web request
     * @return error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGenericException(Exception exception, WebRequest request) {
        log.error("Unexpected exception occurred", exception);

        ErrorResponseDTO errorResponse = ErrorResponseDTO.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .errorCode("INTERNAL_SERVER_ERROR")
                .message("An unexpected error occurred")
                .details(exception.getMessage())
                .exception(exception.getClass().getSimpleName())
                .timestamp(LocalDateTime.now().format(dateFormatter))
                .requestId(getRequestId(request))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Extracts request ID from web request.
     *
     * @param request the web request
     * @return request ID or generated UUID
     */
    private String getRequestId(WebRequest request) {
        String requestId = request.getHeader("X-Request-ID");
        return requestId != null ? requestId : java.util.UUID.randomUUID().toString();
    }
}
