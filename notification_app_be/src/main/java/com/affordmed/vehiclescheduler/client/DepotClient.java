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
 * Retrieves depot records from the external evaluation service.
 * Applies exponential-backoff retry for transient failures.
 */
@Slf4j
@Component
public class DepotClient {

    private final WebClient webClient;
    private final ExternalApiProperties apiProps;
    private final LoggerMiddleware logger;

    public DepotClient(WebClient webClient,
                       ExternalApiProperties apiProps,
                       LoggerMiddleware logger) {
        this.webClient = webClient;
        this.apiProps  = apiProps;
        this.logger    = logger;
    }

    /**
     * Fetches the complete list of depots.
     *
     * @return non-empty list of depots
     * @throws ApiException when the API returns an error or no depots are found
     */
    public List<DepotDTO> fetchAllDepots() {
        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Requesting depots from external API");

        try {
            List<DepotDTO> depots = webClient.get()
                    .uri(apiProps.getDepotsApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<DepotDTO>>() {})
                    .retryWhen(Retry.backoff(apiProps.getRetryAttempts(),
                                    Duration.ofMillis(apiProps.getRetryDelayMs()))
                            .filter(this::isTransient)
                            .doBeforeRetry(sig -> logger.log(StackType.BACKEND, LogLevel.WARN,
                                    PackageType.REPOSITORY,
                                    "Retrying depots API — attempt " + (sig.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                    .block();

            if (depots == null || depots.isEmpty()) {
                logger.log(StackType.BACKEND, LogLevel.WARN, PackageType.REPOSITORY,
                        "Depots API returned an empty list");
                throw new ApiException("No depots found", "DEPOTS_EMPTY",
                        HttpStatus.NOT_FOUND.value());
            }

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                    "Depots loaded: " + depots.size());
            return depots;

        } catch (WebClientResponseException ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Depots API error " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString());
            throw new ApiException("Depots API error: " + ex.getMessage(),
                    "DEPOTS_API_ERROR", ex.getStatusCode().value(), ex);

        } catch (ApiException ex) {
            throw ex;

        } catch (Exception ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Unexpected error fetching depots: " + ex.getMessage());
            throw new ApiException("Could not fetch depots: " + ex.getMessage(),
                    "DEPOTS_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), ex);
        }
    }

    private boolean isTransient(Throwable t) {
        if (t instanceof WebClientResponseException.ServiceUnavailable
                || t instanceof WebClientResponseException.BadGateway
                || t instanceof WebClientResponseException.GatewayTimeout) {
            return true;
        }
        if (t instanceof java.util.concurrent.TimeoutException
                || t instanceof java.io.IOException) {
            return true;
        }
        String msg = t.getMessage() != null ? t.getMessage().toLowerCase() : "";
        return msg.contains("timeout") || msg.contains("connection refused")
                || msg.contains("connection reset");
    }
}
