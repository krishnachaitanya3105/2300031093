package com.affordmed.vehiclescheduler.middleware;

import com.affordmed.vehiclescheduler.dto.LogRequestDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Reusable logging middleware for submitting logs to external logging service.
 * Handles retries, timeouts, and ensures logging failures don't crash the application.
 * All operations are non-blocking and gracefully handle failures.
 */
@Slf4j
@Component
public class LoggerMiddleware {

    private final WebClient webClient;
    private final ExternalApiProperties apiProperties;
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_DATE_TIME;

    /**
     * Constructor with dependency injection.
     *
     * @param webClient configured WebClient for HTTP calls
     * @param apiProperties external API configuration
     */
    public LoggerMiddleware(WebClient webClient, ExternalApiProperties apiProperties) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
    }

    /**
     * Asynchronously logs a message to the external logging service.
     * This method never blocks or throws exceptions - failures are logged and ignored.
     *
     * @param stack the application stack (e.g., "backend")
     * @param level the log severity level
     * @param packageType the package/module category
     * @param message the log message content
     */
    public void log(StackType stack, LogLevel level, PackageType packageType, String message) {
        logWithContext(stack, level, packageType, message, null);
    }

    /**
     * Asynchronously logs a message with optional context to the external logging service.
     * This method never blocks or throws exceptions - failures are logged and ignored.
     *
     * @param stack the application stack (e.g., "backend")
     * @param level the log severity level
     * @param packageType the package/module category
     * @param message the log message content
     * @param context optional additional context data
     */
    public void logWithContext(StackType stack, LogLevel level, PackageType packageType, String message, Object context) {
        if (stack == null || level == null || packageType == null || message == null || message.trim().isEmpty()) {
            log.warn("Invalid logging parameters: stack={}, level={}, packageType={}, message={}", 
                     stack, level, packageType, message);
            return;
        }

        LogRequestDTO logRequest = LogRequestDTO.builder()
                .stack(stack.getValue())
                .level(level.getValue())
                .packageName(packageType.getValue())
                .message(message)
                .context(context)
                .timestamp(LocalDateTime.now().format(dateFormatter))
                .build();

        sendLogAsync(logRequest);
    }

    /**
     * Sends the log request to the external logging API asynchronously with retry logic.
     * Failures are gracefully handled and logged without affecting application flow.
     *
     * @param logRequest the log request to send
     */
    private void sendLogAsync(LogRequestDTO logRequest) {
        webClient.post()
                .uri(apiProperties.getLoggingApiUrl())
                .bodyValue(logRequest)
                .retrieve()
                .toBodilessEntity()
                .retryWhen(Retry.backoff(apiProperties.getRetryAttempts(), Duration.ofMillis(apiProperties.getRetryDelayMs()))
                        .filter(throwable -> isRetryableError(throwable))
                        .doBeforeRetry(signal -> log.debug("Retrying logging request, attempt: {}", signal.totalRetries() + 1)))
                .timeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                .subscribe(
                        response -> log.debug("Log successfully submitted: {} - {}", logRequest.getLevel(), logRequest.getMessage()),
                        error -> log.warn("Failed to submit log after retries: {} - Error: {}", logRequest.getLevel(), error.getMessage()),
                        () -> log.trace("Log submission completed")
                );
    }

    /**
     * Determines if an error is retryable.
     * Network timeouts and 5xx errors are retryable, while 4xx errors are not.
     *
     * @param throwable the error to evaluate
     * @return true if the error should trigger a retry
     */
    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof java.util.concurrent.TimeoutException) {
            return true;
        }
        String message = throwable.getMessage() != null ? throwable.getMessage().toLowerCase() : "";
        return message.contains("timeout") || message.contains("connection") || message.contains("503") || message.contains("502");
    }
}
