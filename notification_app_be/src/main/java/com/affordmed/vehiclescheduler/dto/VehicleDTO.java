package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object representing a vehicle to be maintained.
 * Contains vehicle details and maintenance requirements.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Unique identifier of the vehicle.
     */
    @JsonProperty("id")
    private Long id;

    /**
     * Vehicle registration number or plate.
     */
    @JsonProperty("registrationNumber")
    private String registrationNumber;

    /**
     * Operational impact score - represents the business criticality of maintaining this vehicle.
     * Higher scores indicate more important vehicles for operations.
     */
    @JsonProperty("operationalImpactScore")
    private Integer operationalImpactScore;

    /**
     * Time in hours required to service this vehicle.
     */
    @JsonProperty("serviceDuration")
    private Double serviceDuration;

    /**
     * Associated depot ID where this vehicle should be maintained.
     */
    @JsonProperty("depotId")
    private Long depotId;

    /**
     * Current condition or status of the vehicle.
     */
    @JsonProperty("condition")
    private String condition;

    /**
     * Last maintenance date in ISO-8601 format.
     */
    @JsonProperty("lastMaintenanceDate")
    private String lastMaintenanceDate;
}
