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
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Centralised exception handler for all REST controllers.
 * Converts exceptions into a consistent {@link ErrorResponseDTO} structure.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_DATE_TIME;

    /** Handles domain-level API errors raised by clients and services. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponseDTO> onApiException(ApiException ex, WebRequest req) {
        log.error("ApiException [{}]: {}", ex.getErrorCode(), ex.getMessage(), ex);

        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .status(ex.getStatusCode())
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(now())
                .requestId(requestId(req))
                .build();

        return ResponseEntity.status(ex.getStatusCode()).body(body);
    }

    /** Handles Bean Validation failures on request bodies and path variables. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> onValidation(MethodArgumentNotValidException ex,
                                                          WebRequest req) {
        log.warn("Validation failure: {}", ex.getMessage());

        List<ValidationErrorDTO> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> ValidationErrorDTO.builder()
                        .field(fe.getField())
                        .rejectedValue(fe.getRejectedValue())
                        .message(fe.getDefaultMessage())
                        .code(fe.getCode())
                        .build())
                .collect(Collectors.toList());

        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("VALIDATION_FAILED")
                .message("One or more request fields are invalid")
                .validationErrors(fieldErrors)
                .timestamp(now())
                .requestId(requestId(req))
                .build();

        return ResponseEntity.badRequest().body(body);
    }

    /** Handles bad-argument errors from service/algorithm layers. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> onIllegalArgument(IllegalArgumentException ex,
                                                               WebRequest req) {
        log.error("Illegal argument: {}", ex.getMessage());

        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("INVALID_ARGUMENT")
                .message(ex.getMessage())
                .timestamp(now())
                .requestId(requestId(req))
                .build();

        return ResponseEntity.badRequest().body(body);
    }

    /** Catch-all handler for any unhandled runtime exception. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> onUnexpected(Exception ex, WebRequest req) {
        log.error("Unhandled exception", ex);

        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .errorCode("INTERNAL_ERROR")
                .message("An unexpected error occurred. Please try again later.")
                .details(ex.getMessage())
                .exception(ex.getClass().getSimpleName())
                .timestamp(now())
                .requestId(requestId(req))
                .build();

        return ResponseEntity.internalServerError().body(body);
    }

    // -------------------------------------------------------------------------

    private String now() {
        return LocalDateTime.now().format(ISO_FMT);
    }

    private String requestId(WebRequest req) {
        String id = req.getHeader("X-Request-ID");
        return id != null ? id : UUID.randomUUID().toString();
    }
}
