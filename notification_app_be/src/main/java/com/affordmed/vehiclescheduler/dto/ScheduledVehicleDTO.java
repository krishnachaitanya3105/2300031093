package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object representing a vehicle selected for the optimal schedule.
 * Includes the vehicle details and its contribution to the overall schedule metrics.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduledVehicleDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Unique identifier of the vehicle.
     */
    @JsonProperty("vehicleId")
    private Long vehicleId;

    /**
     * Vehicle registration number or plate.
     */
    @JsonProperty("registrationNumber")
    private String registrationNumber;

    /**
     * Operational impact score of the vehicle.
     */
    @JsonProperty("operationalImpactScore")
    private Integer operationalImpactScore;

    /**
     * Service duration in hours for this vehicle.
     */
    @JsonProperty("serviceDuration")
    private Double serviceDuration;

    /**
     * Contribution of this vehicle to the total operational impact.
     */
    @JsonProperty("impactContribution")
    private Integer impactContribution;
}
