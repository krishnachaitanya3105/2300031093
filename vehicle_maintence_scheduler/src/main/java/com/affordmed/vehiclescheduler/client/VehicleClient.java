package com.affordmed.vehiclescheduler.client;

import com.affordmed.vehiclescheduler.dto.VehicleDTO;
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
 * HTTP client for fetching vehicle data from the external Vehicles API.
 * Handles API communication, retry logic, filtering, and error handling.
 */
@Slf4j
@Component
public class VehicleClient {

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
    public VehicleClient(WebClient webClient, ExternalApiProperties apiProperties, LoggerMiddleware loggerMiddleware) {
        this.webClient = webClient;
        this.apiProperties = apiProperties;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Fetches all vehicles from the external Vehicles API.
     * Includes retry logic and comprehensive error handling.
     *
     * @return list of all vehicles
     * @throws ApiException if the API call fails after retries
     */
    public List<VehicleDTO> fetchAllVehicles() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                           "Fetching vehicles from external API");

        try {
            List<VehicleDTO> vehicles = webClient.get()
                    .uri(apiProperties.getVehiclesApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<VehicleDTO>>() {})
                    .retryWhen(Retry.backoff(apiProperties.getRetryAttempts(),
                                           Duration.ofMillis(apiProperties.getRetryDelayMs()))
                            .filter(throwable -> isRetryableError(throwable))
                            .doBeforeRetry(signal -> loggerMiddleware.log(StackType.BACKEND, LogLevel.WARN,
                                                                        PackageType.REPOSITORY,
                                                                        "Retrying vehicles API, attempt: " + (signal.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProperties.getTimeoutSeconds()))
                    .block();

            if (vehicles == null || vehicles.isEmpty()) {
                loggerMiddleware.log(StackType.BACKEND, LogLevel.WARN, PackageType.REPOSITORY,
                                   "No vehicles returned from API");
                throw new ApiException("No vehicles available", "VEHICLES_NOT_FOUND", HttpStatus.NOT_FOUND.value());
            }

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                               "Successfully fetched " + vehicles.size() + " vehicles");

            return vehicles;
        } catch (WebClientResponseException e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Vehicles API returned error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
            throw new ApiException("Failed to fetch vehicles: " + e.getMessage(),
                                 "VEHICLES_API_ERROR", e.getStatusCode().value(), e);
        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                               "Failed to fetch vehicles: " + e.getMessage());
            throw new ApiException("Failed to fetch vehicles: " + e.getMessage(),
                                 "VEHICLES_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), e);
        }
    }

    /**
     * Fetches vehicles for a specific depot.
     * Filters the complete vehicle list to those assigned to the given depot.
     *
     * @param depotId the ID of the depot
     * @return list of vehicles assigned to the depot
     * @throws ApiException if the API call fails
     */
    public List<VehicleDTO> fetchVehiclesByDepot(Long depotId) {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                           "Fetching vehicles for depot: " + depotId);

        List<VehicleDTO> allVehicles = fetchAllVehicles();
        
        List<VehicleDTO> depotVehicles = allVehicles.stream()
                .filter(vehicle -> depotId.equals(vehicle.getDepotId()))
                .toList();

        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                           "Found " + depotVehicles.size() + " vehicles for depot " + depotId);

        return depotVehicles;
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
