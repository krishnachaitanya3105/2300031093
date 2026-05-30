package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * Data Transfer Object representing the complete scheduling response.
 * Contains schedules for all depots and overall metrics.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchedulingResponseDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Status of the scheduling operation ("success" or "error").
     */
    @JsonProperty("status")
    private String status;

    /**
     * Descriptive message about the scheduling result.
     */
    @JsonProperty("message")
    private String message;

    /**
     * List of depot schedules with vehicle assignments.
     */
    @JsonProperty("depotSchedules")
    private List<DepotScheduleDTO> depotSchedules;

    /**
     * Total number of depots processed.
     */
    @JsonProperty("totalDepots")
    private Integer totalDepots;

    /**
     * Total vehicles available for scheduling across all depots.
     */
    @JsonProperty("totalVehiclesAvailable")
    private Integer totalVehiclesAvailable;

    /**
     * Total vehicles successfully scheduled across all depots.
     */
    @JsonProperty("totalVehiclesScheduled")
    private Integer totalVehiclesScheduled;

    /**
     * Cumulative operational impact across all depots.
     */
    @JsonProperty("cumulativeOperationalImpact")
    private Integer cumulativeOperationalImpact;

    /**
     * Algorithm complexity explanation for transparency.
     */
    @JsonProperty("algorithmComplexity")
    private String algorithmComplexity;

    /**
     * Timestamp of the scheduling execution (ISO-8601 format).
     */
    @JsonProperty("executionTimestamp")
    private String executionTimestamp;
}
