package com.affordmed.vehiclescheduler.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for external APIs.
 * Binds to "external-api" section in application.yml.
 * Registered as a bean via @EnableConfigurationProperties in VehicleSchedulerApplication.
 */
@Data
@ConfigurationProperties(prefix = "external-api")
public class ExternalApiProperties {

    /**
     * Base URL for all external API endpoints.
     */
    private String baseUrl;

    /**
     * Endpoint path for logging API.
     */
    private String loggingApi;

    /**
     * Endpoint path for depots API.
     */
    private String depotsApi;

    /**
     * Endpoint path for vehicles API.
     */
    private String vehiclesApi;

    /**
     * Endpoint path for notifications API.
     */
    private String notificationsApi;

    /**
     * HTTP request timeout in seconds.
     */
    private Integer timeoutSeconds;

    /**
     * Number of retry attempts for failed API calls.
     */
    private Integer retryAttempts;

    /**
     * Delay in milliseconds between retry attempts.
     */
    private Integer retryDelayMs;

    /**
     * Gets the complete URL for logging API.
     *
     * @return the full logging API URL
     */
    public String getLoggingApiUrl() {
        return baseUrl + loggingApi;
    }

    /**
     * Gets the complete URL for depots API.
     *
     * @return the full depots API URL
     */
    public String getDepotsApiUrl() {
        return baseUrl + depotsApi;
    }

    /**
     * Gets the complete URL for vehicles API.
     *
     * @return the full vehicles API URL
     */
    public String getVehiclesApiUrl() {
        return baseUrl + vehiclesApi;
    }

    /**
     * Gets the complete URL for notifications API.
     *
     * @return the full notifications API URL
     */
    public String getNotificationsApiUrl() {
        return baseUrl + notificationsApi;
    }
}
