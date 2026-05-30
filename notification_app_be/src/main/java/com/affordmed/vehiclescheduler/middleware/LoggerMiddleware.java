package com.affordmed.vehiclescheduler.middleware;

import com.affordmed.vehiclescheduler.dto.LogRequestDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Sends structured log entries to the external evaluation logging service.
 *
 * Design decisions:
 *   - All HTTP calls are fire-and-forget (non-blocking subscribe).
 *   - Failures are swallowed after retries so logging never disrupts business logic.
 *   - Retries are limited to transient network/5xx errors; 4xx errors are not retried.
 */
@Slf4j
@Component
public class LoggerMiddleware {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_DATE_TIME;

    private final WebClient webClient;
    private final ExternalApiProperties apiProps;

    public LoggerMiddleware(WebClient webClient, ExternalApiProperties apiProps) {
        this.webClient = webClient;
        this.apiProps  = apiProps;
    }

    /**
     * Asynchronously ships a log entry to the external logging API.
     * Never throws; failures are silently absorbed after retries.
     *
     * @param stack       originating stack layer
     * @param level       severity level
     * @param packageType application module category
     * @param message     human-readable log text
     */
    public void log(StackType stack, LogLevel level, PackageType packageType, String message) {
        submitLog(stack, level, packageType, message, null);
    }

    /**
     * Variant of {@link #log} that attaches an optional context object.
     *
     * @param stack       originating stack layer
     * @param level       severity level
     * @param packageType application module category
     * @param message     human-readable log text
     * @param context     arbitrary context payload (serialised as JSON)
     */
    public void logWithContext(StackType stack, LogLevel level, PackageType packageType,
                               String message, Object context) {
        submitLog(stack, level, packageType, message, context);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void submitLog(StackType stack, LogLevel level, PackageType packageType,
                           String message, Object context) {
        if (stack == null || level == null || packageType == null
                || message == null || message.isBlank()) {
            log.warn("Skipping log — invalid parameters: stack={}, level={}, pkg={}, msg={}",
                    stack, level, packageType, message);
            return;
        }

        LogRequestDTO payload = LogRequestDTO.builder()
                .stack(stack.getValue())
                .level(level.getValue())
                .packageName(packageType.getValue())
                .message(message)
                .context(context)
                .timestamp(LocalDateTime.now().format(ISO_FMT))
                .build();

        dispatchAsync(payload);
    }

    private void dispatchAsync(LogRequestDTO payload) {
        webClient.post()
                .uri(apiProps.getLoggingApiUrl())
                .bodyValue(payload)
                .retrieve()
                .toBodilessEntity()
                .retryWhen(Retry.backoff(apiProps.getRetryAttempts(),
                                Duration.ofMillis(apiProps.getRetryDelayMs()))
                        .filter(this::isTransientError)
                        .doBeforeRetry(sig -> log.debug("Retrying log dispatch, attempt {}",
                                sig.totalRetries() + 1)))
                .timeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                .subscribe(
                        ok  -> log.trace("Log dispatched: [{}] {}", payload.getLevel(), payload.getMessage()),
                        err -> log.warn("Log dispatch failed after retries: {}", err.getMessage())
                );
    }

    private boolean isTransientError(Throwable t) {
        if (t instanceof java.util.concurrent.TimeoutException) {
            return true;
        }
        String msg = t.getMessage() != null ? t.getMessage().toLowerCase() : "";
        return msg.contains("timeout")
                || msg.contains("connection")
                || msg.contains("503")
                || msg.contains("502");
    }
}
