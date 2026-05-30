package com.affordmed.vehiclescheduler.controller;

import com.affordmed.vehiclescheduler.dto.SchedulingResponseDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.service.SchedulingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for vehicle scheduling endpoints.
 * Exposes APIs to trigger and retrieve vehicle scheduling operations.
 */
@Slf4j
@RestController
@RequestMapping("/scheduling")
public class SchedulingController {

    private final SchedulingService schedulingService;
    private final LoggerMiddleware loggerMiddleware;

    /**
     * Constructor with dependency injection.
     *
     * @param schedulingService the scheduling service
     * @param loggerMiddleware logging middleware
     */
    public SchedulingController(SchedulingService schedulingService, LoggerMiddleware loggerMiddleware) {
        this.schedulingService = schedulingService;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Executes the vehicle scheduling workflow.
     * Fetches depots and vehicles, applies the knapsack algorithm,
     * and returns the optimized schedule.
     *
     * @return scheduling response containing depot schedules and metrics
     */
    @GetMapping("/optimize")
    public ResponseEntity<SchedulingResponseDTO> optimizeSchedule() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                           "Received request to optimize vehicle schedule");

        try {
            SchedulingResponseDTO response = schedulingService.executeScheduling();

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                               "Vehicle scheduling completed successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.CONTROLLER,
                               "Failed to optimize schedule: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Health check endpoint for the scheduling service.
     * Returns a simple success response.
     *
     * @return HTTP 200 OK with status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.CONTROLLER,
                           "Scheduling service health check");
        return ResponseEntity.ok("Scheduling service is healthy");
    }
}
