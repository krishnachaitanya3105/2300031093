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
 * Orchestrates the end-to-end vehicle scheduling workflow.
 *
 * Steps performed:
 *   1. Retrieve all depots from the external API.
 *   2. Retrieve all vehicles from the external API.
 *   3. For each depot, filter its vehicles and run the knapsack algorithm.
 *   4. Aggregate per-depot results into a single response.
 */
@Slf4j
@Service
public class SchedulingService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_DATE_TIME;

    private final DepotClient depotClient;
    private final VehicleClient vehicleClient;
    private final KnapsackSchedulingAlgorithm algorithm;
    private final LoggerMiddleware logger;

    public SchedulingService(DepotClient depotClient,
                             VehicleClient vehicleClient,
                             KnapsackSchedulingAlgorithm algorithm,
                             LoggerMiddleware logger) {
        this.depotClient  = depotClient;
        this.vehicleClient = vehicleClient;
        this.algorithm    = algorithm;
        this.logger       = logger;
    }

    /**
     * Runs the full scheduling workflow and returns aggregated results.
     *
     * @return {@link SchedulingResponseDTO} with per-depot schedules and summary metrics
     */
    public SchedulingResponseDTO executeScheduling() {
        logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                "Vehicle scheduling workflow started");

        try {
            List<DepotDTO>   depots      = depotClient.fetchAllDepots();
            List<VehicleDTO> allVehicles = vehicleClient.fetchAllVehicles();

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                    "Data loaded — depots: " + depots.size() + ", vehicles: " + allVehicles.size());

            List<DepotScheduleDTO> schedules   = new ArrayList<>();
            int totalScheduled = 0;
            int totalImpact    = 0;

            for (DepotDTO depot : depots) {
                List<VehicleDTO> depotVehicles = allVehicles.stream()
                        .filter(v -> depot.getId().equals(v.getDepotId()))
                        .collect(Collectors.toList());

                if (depotVehicles.isEmpty()) {
                    continue;
                }

                List<VehicleDTO> selected = algorithm.solveOptimalSchedule(
                        depotVehicles, depot.getDailyMechanicHours());

                DepotScheduleDTO schedule = buildDepotSchedule(depot, selected, depotVehicles);
                schedules.add(schedule);

                totalScheduled += selected.size();
                totalImpact    += algorithm.totalImpact(selected);

                logger.log(StackType.BACKEND, LogLevel.DEBUG, PackageType.SERVICE,
                        "Depot [" + depot.getName() + "] — scheduled " + selected.size()
                        + "/" + depotVehicles.size() + " vehicles");
            }

            logger.log(StackType.BACKEND, LogLevel.INFO, PackageType.SERVICE,
                    "Scheduling complete — total scheduled: " + totalScheduled
                    + ", cumulative impact: " + totalImpact);

            return SchedulingResponseDTO.builder()
                    .status("success")
                    .message("Vehicle scheduling completed successfully")
                    .depotSchedules(schedules)
                    .totalDepots(depots.size())
                    .totalVehiclesAvailable(allVehicles.size())
                    .totalVehiclesScheduled(totalScheduled)
                    .cumulativeOperationalImpact(totalImpact)
                    .algorithmComplexity("0/1 Knapsack DP — O(n*W), n=vehicles, W=mechanic-hours capacity")
                    .executionTimestamp(LocalDateTime.now().format(ISO_FMT))
                    .build();

        } catch (Exception ex) {
            logger.log(StackType.BACKEND, LogLevel.ERROR, PackageType.SERVICE,
                    "Scheduling workflow failed: " + ex.getMessage());
            throw ex;
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private DepotScheduleDTO buildDepotSchedule(DepotDTO depot,
                                                 List<VehicleDTO> selected,
                                                 List<VehicleDTO> candidates) {
        double usedHours        = algorithm.totalHours(selected);
        int    achievedImpact   = algorithm.totalImpact(selected);
        double utilisation      = (usedHours / depot.getDailyMechanicHours()) * 100.0;

        List<ScheduledVehicleDTO> scheduledDTOs = selected.stream()
                .map(v -> ScheduledVehicleDTO.builder()
                        .vehicleId(v.getId())
                        .registrationNumber(v.getRegistrationNumber())
                        .operationalImpactScore(v.getOperationalImpactScore())
                        .serviceDuration(v.getServiceDuration())
                        .impactContribution(v.getOperationalImpactScore())
                        .build())
                .collect(Collectors.toList());

        return DepotScheduleDTO.builder()
                .depotId(depot.getId())
                .depotName(depot.getName())
                .availableMechanicHours(depot.getDailyMechanicHours())
                .scheduledVehicles(scheduledDTOs)
                .totalOperationalImpact(achievedImpact)
                .totalServiceHours(usedHours)
                .utilizationPercentage(Math.min(utilisation, 100.0))
                .unscheduledVehiclesCount(candidates.size() - selected.size())
                .build();
    }
}
