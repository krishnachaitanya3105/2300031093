package com.affordmed.vehiclescheduler.client;

import com.affordmed.vehiclescheduler.dto.DepotDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.exception.ApiException;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;

/**
 * HTTP client for fetching depot data from the external Depots API.
 * Handles API communication, retry logic, and error handling.
 */
@Slf4j
@Component
public class DepotClient {

    private final WebClient webClient;
    private final ExternalApiProperties apiProperties;
    private final LoggerMiddleware loggerMiddleware;

    /**
     * Constructor with dependency injection.
     *
     * @param webClient configured WebClient
     * @param apiProperties external API configuration
     * @param loggerMiddleware logging middleware
     */
    public DepotClient(WebClient webClient, ExternalApiProperties apiProperties, LoggerMiddleware loggerMiddleware) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Fetches all depots from the external Depots API.
     * Includes retry logic and comprehensive error handling.
     *
     * @return list of depots
     * @throws ApiException if the API call fails after retries
     */
    public List<DepotDTO> fetchAllDepots() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY, 
                           "Fetching depots from external API");

        try {
            List<DepotDTO> depots = webClient.get()
                    .uri(apiProperties.getDepotsApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<DepotDTO>>() {})
                    .retryWhen(Retry.backoff(apiProperties.getRetryAttempts(), 
                                           Duration.ofMillis(apiProperties.getRetryDelayMs()))
                            .filter(throwable -> isRetryableError(throwable))
                            .doBeforeRetry(signal -> loggerMiddleware.log(StackType.BACKEND, LogLevel.WARN, 
                                                                        PackageType.REPOSITORY,
                                                                        "Retrying depots API, attempt: " + (signal.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                    .block();

            if (depots == null || depots.isEmpty()) {
                loggerMiddleware.log(StackType.BACKEND, LogLevel.WARN, PackageType.REPOSITORY,
                                   "No depots returned from API");
                throw new ApiException("No depots available", "DEPOTS_NOT_FOUND", HttpStatus.NOT_FOUND.value());
            }

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                               "Successfully fetched " + depots.size() + " depots");
            
            return depots;
        } catch (WebClientResponseException e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Depots API returned error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
            throw new ApiException("Failed to fetch depots: " + e.getMessage(),
                                 "DEPOTS_API_ERROR", e.getStatusCode().value(), e);
        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Failed to fetch depots: " + e.getMessage());
            throw new ApiException("Failed to fetch depots: " + e.getMessage(),
                                 "DEPOTS_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), e);
        }
    }

    /**
     * Determines if an error is retryable.
     * Network errors and 5xx HTTP errors are retryable, while 4xx errors are not.
     *
     * @param throwable the error to evaluate
     * @return true if the error should trigger a retry
     */
    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof WebClientResponseException.ServiceUnavailable ||
            throwable instanceof WebClientResponseException.BadGateway ||
            throwable instanceof WebClientResponseException.GatewayTimeout) {
            return true;
        }
        
        if (throwable instanceof java.util.concurrent.TimeoutException ||
            throwable instanceof java.io.IOException) {
            return true;
        }

        String message = throwable.getMessage() != null ? throwable.getMessage().toLowerCase() : "";
        return message.contains("timeout") || message.contains("connection refused") || 
               message.contains("connection reset");
    }
}
