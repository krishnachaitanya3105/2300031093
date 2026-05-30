package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * Data Transfer Object representing the optimal maintenance schedule for a depot.
 * Aggregates the scheduled vehicles and schedule metrics for a single depot.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepotScheduleDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Unique identifier of the depot.
     */
    @JsonProperty("depotId")
    private Long depotId;

    /**
     * Name of the depot.
     */
    @JsonProperty("depotName")
    private String depotName;

    /**
     * Available daily mechanic hours at this depot.
     */
    @JsonProperty("availableMechanicHours")
    private Double availableMechanicHours;

    /**
     * List of vehicles selected for maintenance at this depot.
     */
    @JsonProperty("scheduledVehicles")
    private List<ScheduledVehicleDTO> scheduledVehicles;

    /**
     * Total operational impact score achieved by this schedule.
     */
    @JsonProperty("totalOperationalImpact")
    private Integer totalOperationalImpact;

    /**
     * Total service hours required for all scheduled vehicles.
     */
    @JsonProperty("totalServiceHours")
    private Double totalServiceHours;

    /**
     * Utilization percentage of available mechanic hours.
     */
    @JsonProperty("utilizationPercentage")
    private Double utilizationPercentage;

    /**
     * Number of vehicles that could not be scheduled due to hour constraints.
     */
    @JsonProperty("unscheduledVehiclesCount")
    private Integer unscheduledVehiclesCount;
}
