package com.affordmed.vehiclescheduler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Data Transfer Object representing a vehicle depot.
 * Depots are maintenance facilities that service vehicles.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepotDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * Unique identifier of the depot.
     */
    @JsonProperty("id")
    private Long id;

    /**
     * Name of the depot facility.
     */
    @JsonProperty("name")
    private String name;

    /**
     * Geographic location of the depot.
     */
    @JsonProperty("location")
    private String location;

    /**
     * Daily available mechanic hours for maintenance work.
     */
    @JsonProperty("dailyMechanicHours")
    private Double dailyMechanicHours;

    /**
     * Maximum vehicle capacity for the depot.
     */
    @JsonProperty("maxCapacity")
    private Integer maxCapacity;

    /**
     * Status of the depot (e.g., "active", "inactive").
     */
    @JsonProperty("status")
    private String status;
}
