package com.affordmed.vehiclescheduler.controller;

import com.affordmed.vehiclescheduler.dto.SchedulingResponseDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import com.affordmed.vehiclescheduler.service.SchedulingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that exposes vehicle scheduling endpoints.
 *
 * Base path: /api/scheduling
 *
 * Endpoints:
 *   GET /optimize  - runs the knapsack scheduling algorithm across all depots
 *   GET /health    - liveness probe for this controller
 */
@Slf4j
@RestController
@RequestMapping("/scheduling")
public class SchedulingController {

    private final SchedulingService schedulingService;
    private final LoggerMiddleware loggerMiddleware;

    public SchedulingController(SchedulingService schedulingService,
                                LoggerMiddleware loggerMiddleware) {
        this.schedulingService = schedulingService;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Triggers the full scheduling workflow.
     * Fetches depots and vehicles from the external API, applies the 0/1 Knapsack
     * DP algorithm per depot, and returns the aggregated schedule.
     *
     * @return HTTP 200 with a {@link SchedulingResponseDTO} on success
     */
    @GetMapping("/optimize")
    public ResponseEntity<SchedulingResponseDTO> optimizeSchedule() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                "Scheduling optimization request received");

        SchedulingResponseDTO result = schedulingService.executeScheduling();

        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.CONTROLLER,
                "Scheduling optimization completed — depots processed: " + result.getTotalDepots());

        return ResponseEntity.ok(result);
    }

    /**
     * Liveness probe for the scheduling subsystem.
     *
     * @return HTTP 200 with a plain-text status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.CONTROLLER,
                "Scheduling health check");
        return ResponseEntity.ok("Scheduling service is operational");
    }
}
