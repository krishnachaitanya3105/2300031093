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
 * Retrieves vehicle records from the external evaluation service.
 * Applies exponential-backoff retry for transient failures.
 */
@Slf4j
@Component
public class VehicleClient {

    private final WebClient webClient;
    private final ExternalApiProperties apiProps;
    private final LoggerMiddleware logger;

    public VehicleClient(WebClient webClient,
                         ExternalApiProperties apiProps,
                         LoggerMiddleware logger) {
        this.webClient = webClient;
        this.apiProps  = apiProps;
        this.logger    = logger;
    }

    /**
     * Fetches the complete list of vehicles from the external API.
     *
     * @return non-empty list of vehicles
     * @throws ApiException when the API returns an error or no vehicles are found
     */
    public List<VehicleDTO> fetchAllVehicles() {
        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Requesting vehicles from external API");

        try {
            List<VehicleDTO> vehicles = webClient.get()
                    .uri(apiProps.getVehiclesApiUrl())
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<VehicleDTO>>() {})
                    .retryWhen(Retry.backoff(apiProps.getRetryAttempts(),
                                    Duration.ofMillis(apiProps.getRetryDelayMs()))
                            .filter(this::isTransient)
                            .doBeforeRetry(sig -> logger.log(StackType.BACKEND, LogLevel.WARN,
                                    PackageType.REPOSITORY,
                                    "Retrying vehicles API — attempt " + (sig.totalRetries() + 1))))
                    .timeout(Duration.ofSeconds(apiProps.getTimeoutSeconds()))
                    .block();

            if (vehicles == null || vehicles.isEmpty()) {
                logger.log(StackType.BACKEND, LogLevel.WARN, PackageType.REPOSITORY,
                        "Vehicles API returned an empty list");
                throw new ApiException("No vehicles found", "VEHICLES_EMPTY",
                        HttpStatus.NOT_FOUND.value());
            }

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                    "Vehicles loaded: " + vehicles.size());
            return vehicles;

        } catch (WebClientResponseException ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Vehicles API error " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString());
            throw new ApiException("Vehicles API error: " + ex.getMessage(),
                    "VEHICLES_API_ERROR", ex.getStatusCode().value(), ex);

        } catch (ApiException ex) {
            throw ex;

        } catch (Exception ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.REPOSITORY,
                    "Unexpected error fetching vehicles: " + ex.getMessage());
            throw new ApiException("Could not fetch vehicles: " + ex.getMessage(),
                    "VEHICLES_FETCH_FAILED", HttpStatus.SERVICE_UNAVAILABLE.value(), ex);
        }
    }

    /**
     * Returns only the vehicles assigned to a specific depot.
     *
     * @param depotId target depot identifier
     * @return filtered list (may be empty if no vehicles are assigned to that depot)
     */
    public List<VehicleDTO> fetchVehiclesByDepot(Long depotId) {
        logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.REPOSITORY,
                "Filtering vehicles for depot " + depotId);

        List<VehicleDTO> all = fetchAllVehicles();
        List<VehicleDTO> filtered = all.stream()
                .filter(v -> depotId.equals(v.getDepotId()))
                .toList();

        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.REPOSITORY,
                "Vehicles for depot " + depotId + ": " + filtered.size());
        return filtered;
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
