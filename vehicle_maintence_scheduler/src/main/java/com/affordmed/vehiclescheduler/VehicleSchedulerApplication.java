package com.affordmed.vehiclescheduler;

import com.affordmed.vehiclescheduler.properties.AuthProperties;
import com.affordmed.vehiclescheduler.properties.ExternalApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Main application entry point for the AffordMed Vehicle Scheduler backend service.
 *
 * <p>This service implements:
 * <ul>
 *   <li>Part 1  – Logging Middleware (external logging API integration)</li>
 *   <li>Part 2  – Vehicle Scheduling (0/1 Knapsack DP algorithm per depot)</li>
 *   <li>Part 8  – Priority Inbox (min-heap top-10 unread notifications)</li>
 * </ul>
 *
 * <p>All external data is fetched live from the AffordMed Evaluation Service.
 * No database is used; no responses are hardcoded.
 */
@SpringBootApplication
@EnableConfigurationProperties({AuthProperties.class, ExternalApiProperties.class})
public class VehicleSchedulerApplication {

    /**
     * Application entry point.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(VehicleSchedulerApplication.class, args);
    }
}
