package com.affordmed.vehiclescheduler.service;

import com.affordmed.vehiclescheduler.algorithm.KnapsackSchedulingAlgorithm;
import com.affordmed.vehiclescheduler.client.DepotClient;
import com.affordmed.vehiclescheduler.client.VehicleClient;
import com.affordmed.vehiclescheduler.dto.DepotDTO;
import com.affordmed.vehiclescheduler.dto.DepotScheduleDTO;
import com.affordmed.vehiclescheduler.dto.ScheduledVehicleDTO;
import com.affordmed.vehiclescheduler.dto.SchedulingResponseDTO;
import com.affordmed.vehiclescheduler.dto.VehicleDTO;
import com.affordmed.vehiclescheduler.enums.LogLevel;
import com.affordmed.vehiclescheduler.enums.PackageType;
import com.affordmed.vehiclescheduler.enums.StackType;
import com.affordmed.vehiclescheduler.middleware.LoggerMiddleware;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for orchestrating vehicle scheduling operations.
 * Coordinates fetching depots and vehicles, applying the scheduling algorithm,
 * and preparing structured response data.
 */
@Slf4j
@Service
public class SchedulingService {

    private final DepotClient depotClient;
    private final VehicleClient vehicleClient;
    private final KnapsackSchedulingAlgorithm schedulingAlgorithm;
    private final LoggerMiddleware loggerMiddleware;
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_DATE_TIME;

    /**
     * Constructor with dependency injection.
     *
     * @param depotClient client for fetching depots
     * @param vehicleClient client for fetching vehicles
     * @param schedulingAlgorithm the scheduling algorithm implementation
     * @param loggerMiddleware logging middleware
     */
    public SchedulingService(DepotClient depotClient, VehicleClient vehicleClient,
                           KnapsackSchedulingAlgorithm schedulingAlgorithm,
                           LoggerMiddleware loggerMiddleware) {
        this.depotClient = depotClient;
        this.vehicleClient = vehicleClient;
        this.schedulingAlgorithm = schedulingAlgorithm;
        this.loggerMiddleware = loggerMiddleware;
    }

    /**
     * Executes the complete vehicle scheduling workflow.
     * Fetches depots and vehicles, calculates optimal schedules per depot,
     * and returns aggregated results.
     *
     * @return comprehensive scheduling response with depot schedules
     */
    public SchedulingResponseDTO executeScheduling() {
        loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                           "Starting vehicle scheduling workflow");

        try {
            // Fetch all depots and vehicles
            List<DepotDTO> depots = depotClient.fetchAllDepots();
            List<VehicleDTO> allVehicles = vehicleClient.fetchAllVehicles();

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                               "Fetched " + depots.size() + " depots and " + allVehicles.size() + " vehicles");

            // Calculate schedules for each depot
            List<DepotScheduleDTO> depotSchedules = new ArrayList<>();
            int totalScheduled = 0;
            int totalImpact = 0;

            for (DepotDTO depot : depots) {
                // Filter vehicles for this depot
                List<VehicleDTO> depotVehicles = allVehicles.stream()
                        .filter(v -> depot.getId().equals(v.getDepotId()))
                        .collect(Collectors.toList());

                if (!depotVehicles.isEmpty()) {
                    // Apply scheduling algorithm
                    List<VehicleDTO> optimizedSchedule = schedulingAlgorithm.solveOptimalSchedule(
                            depotVehicles, depot.getDailyMechanicHours());

                    // Build depot schedule DTO
                    DepotScheduleDTO depotSchedule = buildDepotScheduleDTO(depot, optimizedSchedule, depotVehicles);
                    depotSchedules.add(depotSchedule);

                    totalScheduled += optimizedSchedule.size();
                    totalImpact += schedulingAlgorithm.calculateTotalImpact(optimizedSchedule);

                    loggerMiddleware.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.SERVICE,
                                       "Depot " + depot.getName() + ": scheduled " + optimizedSchedule.size() +
                                       " of " + depotVehicles.size() + " vehicles, impact: " +
                                       schedulingAlgorithm.calculateTotalImpact(optimizedSchedule));
                }
            }

            loggerMiddleware.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                               "Scheduling complete: " + totalScheduled + " vehicles scheduled, " +
                               "total impact: " + totalImpact);

            // Build final response
            return SchedulingResponseDTO.builder()
                    .status("success")
                    .message("Vehicle scheduling completed successfully")
                    .depotSchedules(depotSchedules)
                    .totalDepots(depots.size())
                    .totalVehiclesAvailable(allVehicles.size())
                    .totalVehiclesScheduled(totalScheduled)
                    .cumulativeOperationalImpact(totalImpact)
                    .algorithmComplexity("0/1 Knapsack Dynamic Programming - O(n*W) where n=vehicles, W=capacity hours")
                    .executionTimestamp(LocalDateTime.now().format(dateFormatter))
                    .build();

        } catch (Exception e) {
            loggerMiddleware.log(StackType.BACKEND, LogLevel.ERROR, PackageType.SERVICE,
                               "Scheduling workflow failed: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Builds a DepotScheduleDTO from depot information and scheduled vehicles.
     * Calculates metrics like utilization percentage.
     *
     * @param depot the depot
     * @param scheduledVehicles the vehicles scheduled for this depot
     * @param allDepotVehicles all vehicles available for this depot
     * @return populated DepotScheduleDTO
     */
    private DepotScheduleDTO buildDepotScheduleDTO(DepotDTO depot, List<VehicleDTO> scheduledVehicles,
                                                   List<VehicleDTO> allDepotVehicles) {
        double totalHours = schedulingAlgorithm.calculateTotalHours(scheduledVehicles);
        int totalImpact = schedulingAlgorithm.calculateTotalImpact(scheduledVehicles);
        double utilizationPercentage = (totalHours / depot.getDailyMechanicHours()) * 100;

        List<ScheduledVehicleDTO> scheduledDTOs = scheduledVehicles.stream()
                .map(vehicle -> ScheduledVehicleDTO.builder()
                        .vehicleId(vehicle.getId())
                        .registrationNumber(vehicle.getRegistrationNumber())
                        .operationalImpactScore(vehicle.getOperationalImpactScore())
                        .serviceDuration(vehicle.getServiceDuration())
                        .impactContribution(vehicle.getOperationalImpactScore())
                        .build())
                .collect(Collectors.toList());

        return DepotScheduleDTO.builder()
                .depotId(depot.getId())
                .depotName(depot.getName())
                .availableMechanicHours(depot.getDailyMechanicHours())
                .scheduledVehicles(scheduledDTOs)
                .totalOperationalImpact(totalImpact)
                .totalServiceHours(totalHours)
                .utilizationPercentage(Math.min(utilizationPercentage, 100.0))
                .unscheduledVehiclesCount(allDepotVehicles.size() - scheduledVehicles.size())
                .build();
    }
}
