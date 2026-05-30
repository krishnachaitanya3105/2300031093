package com.affordmed.vehiclescheduler.algorithm;

import com.affordmed.vehiclescheduler.dto.VehicleDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of 0/1 Knapsack Dynamic Programming algorithm for vehicle scheduling.
 * Solves the vehicle scheduling problem: given a capacity (mechanic hours) and vehicles with impact scores
 * and duration requirements, find the optimal subset that maximizes impact within capacity constraints.
 *
 * TIME COMPLEXITY: O(n * W) where n = number of vehicles, W = capacity (mechanic hours)
 * SPACE COMPLEXITY: O(n * W) for the DP table
 *
 * This algorithm is ideal for vehicle scheduling because:
 * 1. Each vehicle is either scheduled or not (0/1 constraint)
 * 2. We need to maximize operational impact
 * 3. We have a hard constraint on mechanic hours
 * 4. Greedy approaches don't guarantee optimal solutions
 */
@Slf4j
@Component
public class KnapsackSchedulingAlgorithm {

    /**
     * Solves the vehicle scheduling problem using 0/1 Knapsack Dynamic Programming.
     * Finds the optimal subset of vehicles that maximizes operational impact within available mechanic hours.
     *
     * @param vehicles list of vehicles with impact scores and service durations
     * @param capacityHours available mechanic hours (capacity constraint)
     * @return list of vehicle IDs selected for the optimal schedule
     */
    public List<VehicleDTO> solveOptimalSchedule(List<VehicleDTO> vehicles, double capacityHours) {
        if (vehicles == null || vehicles.isEmpty() || capacityHours <= 0) {
            log.debug("No vehicles to schedule or invalid capacity: vehicles={}, capacity={}", 
                      vehicles != null ? vehicles.size() : 0, capacityHours);
            return new ArrayList<>();
        }

        int n = vehicles.size();
        int capacity = (int) capacityHours;

        // Validate all vehicles have required fields
        for (VehicleDTO vehicle : vehicles) {
            if (vehicle.getOperationalImpactScore() == null || vehicle.getServiceDuration() == null) {
                log.warn("Vehicle {} missing impact score or service duration", vehicle.getId());
                return new ArrayList<>();
            }
        }

        log.info("Starting knapsack algorithm: {} vehicles, capacity: {} hours", n, capacity);

        // DP table: dp[i][w] = max impact using first i vehicles with w hours available
        int[][] dpTable = new int[n + 1][capacity + 1];

        // Fill the DP table
        for (int i = 1; i <= n; i++) {
            VehicleDTO currentVehicle = vehicles.get(i - 1);
            int impactScore = currentVehicle.getOperationalImpactScore();
            int vehicleHours = (int) Math.ceil(currentVehicle.getServiceDuration());

            for (int w = 0; w <= capacity; w++) {
                // Option 1: Don't include this vehicle
                dpTable[i][w] = dpTable[i - 1][w];

                // Option 2: Include this vehicle if it fits
                if (vehicleHours <= w) {
                    int includeValue = dpTable[i - 1][w - vehicleHours] + impactScore;
                    dpTable[i][w] = Math.max(dpTable[i][w], includeValue);
                }
            }
        }

        // Backtrack to find which vehicles were selected
        List<VehicleDTO> selectedVehicles = backtrackSelection(vehicles, dpTable, capacity);
        
        log.info("Knapsack algorithm completed. Selected {} vehicles from {} total", 
                 selectedVehicles.size(), n);
        
        return selectedVehicles;
    }

    /**
     * Backtracks through the DP table to determine which vehicles were selected in the optimal solution.
     * This reconstructs the actual schedule from the DP results.
     *
     * @param vehicles original list of vehicles
     * @param dpTable the completed DP table
     * @param capacity the capacity constraint
     * @return list of selected vehicles in the optimal schedule
     */
    private List<VehicleDTO> backtrackSelection(List<VehicleDTO> vehicles, int[][] dpTable, int capacity) {
        List<VehicleDTO> selected = new ArrayList<>();
        int n = vehicles.size();
        int w = capacity;

        // Start from bottom-right of DP table and work backwards
        for (int i = n; i > 0 && w > 0; i--) {
            // If the value came from including this vehicle (not from row above)
            if (dpTable[i][w] != dpTable[i - 1][w]) {
                VehicleDTO vehicle = vehicles.get(i - 1);
                selected.add(vehicle);
                w -= (int) Math.ceil(vehicle.getServiceDuration());
            }
        }

        return selected;
    }

    /**
     * Calculates the total operational impact for a given set of vehicles.
     *
     * @param vehicles the vehicles to calculate impact for
     * @return total operational impact score
     */
    public int calculateTotalImpact(List<VehicleDTO> vehicles) {
        return vehicles.stream()
                .mapToInt(VehicleDTO::getOperationalImpactScore)
                .sum();
    }

    /**
     * Calculates the total service hours required for a given set of vehicles.
     *
     * @param vehicles the vehicles to calculate hours for
     * @return total service hours (rounded up)
     */
    public double calculateTotalHours(List<VehicleDTO> vehicles) {
        return vehicles.stream()
                .mapToDouble(VehicleDTO::getServiceDuration)
                .sum();
    }
}
