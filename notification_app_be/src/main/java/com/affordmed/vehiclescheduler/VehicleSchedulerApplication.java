package com.affordmed.vehiclescheduler;

import com.affordmed.vehiclescheduler.properties.AuthProperties;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Entry point for the Vehicle Scheduler backend service.
 *
 * Responsibilities:
 *   - Logging middleware integration with external evaluation service
 *   - Optimal vehicle scheduling via 0/1 Knapsack DP per depot
 *   - Priority inbox: top-10 unread notifications via min-heap selection
 *
 * All data is fetched live from the AffordMed Evaluation Service.
 * No local database; no hardcoded response payloads.
 */
@SpringBootApplication
@EnableConfigurationProperties({AuthProperties.class, ExternalApiProperties.class})
public class VehicleSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(VehicleSchedulerApplication.class, args);
    }
}
