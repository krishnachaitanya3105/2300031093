package com.affordmed.vehiclescheduler.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for authentication.
 * Binds to "auth" section in application.yml.
 * Registered as a bean via @EnableConfigurationProperties in VehicleSchedulerApplication.
 */
@Data
@ConfigurationProperties(prefix = "auth")
public class AuthProperties {

    /**
     * Bearer token for authentication to external APIs.
     * Must be stored securely in application.yml and injected at runtime.
     */
    private String token;

    /**
     * Validates that the token is properly configured.
     *
     * @return true if token is configured and non-empty
     */
    public boolean isTokenConfigured() {
        return token != null && !token.trim().isEmpty();
    }
}
