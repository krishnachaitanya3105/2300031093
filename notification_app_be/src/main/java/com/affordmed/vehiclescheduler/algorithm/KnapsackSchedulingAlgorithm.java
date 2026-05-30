package com.affordmed.vehiclescheduler.algorithm;

import com.affordmed.vehiclescheduler.dto.VehicleDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Solves the depot vehicle-scheduling problem as a 0/1 Knapsack via bottom-up
 * dynamic programming.
 *
 * Problem mapping
 *   knapsack capacity  → available mechanic-hours at a depot
 *   item weight        → serviceDuration of a vehicle (hours, ceiling-rounded)
 *   item value         → operationalImpactScore of a vehicle
 *
 * Complexity
 *   Time  : O(n × W)  — n vehicles, W = capacity in whole hours
 *   Space : O(n × W)  — full DP table kept for backtracking
 *
 * A greedy approach cannot guarantee the global optimum here because the
 * value-to-weight ratios of vehicles are not monotone; DP is required.
 */
@Slf4j
@Component
public class KnapsackSchedulingAlgorithm {

    /**
     * Returns the subset of {@code vehicles} that maximises total
     * {@code operationalImpactScore} without exceeding {@code capacityHours}.
     *
     * @param vehicles      candidate vehicles (must have non-null impact + duration)
     * @param capacityHours mechanic-hours available at the depot
     * @return optimal vehicle subset; empty list when input is invalid
     */
    public List<VehicleDTO> solveOptimalSchedule(List<VehicleDTO> vehicles, double capacityHours) {
        if (vehicles == null || vehicles.isEmpty() || capacityHours <= 0) {
            log.debug("Skipping knapsack — vehicles={}, capacity={}",
                    vehicles == null ? 0 : vehicles.size(), capacityHours);
            return new ArrayList<>();
        }

        for (VehicleDTO v : vehicles) {
            if (v.getOperationalImpactScore() == null || v.getServiceDuration() == null) {
                log.warn("Vehicle {} is missing required fields; aborting schedule for this depot", v.getId());
                return new ArrayList<>();
            }
        }

        int n = vehicles.size();
        int cap = (int) capacityHours;

        log.info("Running knapsack: {} vehicles, {} hour capacity", n, cap);

        // dp[i][w] = best impact achievable using the first i vehicles with w hours
        int[][] dp = new int[n + 1][cap + 1];

        for (int i = 1; i <= n; i++) {
            VehicleDTO v = vehicles.get(i - 1);
            int impact = v.getOperationalImpactScore();
            int hours  = (int) Math.ceil(v.getServiceDuration());

            for (int w = 0; w <= cap; w++) {
                // carry forward the best result without this vehicle
                dp[i][w] = dp[i - 1][w];
                // include this vehicle if it fits and improves the result
                if (hours <= w) {
                    int withVehicle = dp[i - 1][w - hours] + impact;
                    if (withVehicle > dp[i][w]) {
                        dp[i][w] = withVehicle;
                    }
                }
            }
        }

        List<VehicleDTO> chosen = reconstructSolution(vehicles, dp, cap);
        log.info("Knapsack done — selected {} / {} vehicles", chosen.size(), n);
        return chosen;
    }

    /**
     * Walks the DP table backwards to identify which vehicles were included
     * in the optimal solution.
     */
    private List<VehicleDTO> reconstructSolution(List<VehicleDTO> vehicles,
                                                  int[][] dp, int cap) {
        List<VehicleDTO> result = new ArrayList<>();
        int remaining = cap;

        for (int i = vehicles.size(); i > 0 && remaining > 0; i--) {
            // A change in value between row i and row i-1 means vehicle i was selected
            if (dp[i][remaining] != dp[i - 1][remaining]) {
                VehicleDTO picked = vehicles.get(i - 1);
                result.add(picked);
                remaining -= (int) Math.ceil(picked.getServiceDuration());
            }
        }
        return result;
    }

    /**
     * Sums the {@code operationalImpactScore} values of the given vehicles.
     *
     * @param vehicles list of vehicles
     * @return total impact score
     */
    public int totalImpact(List<VehicleDTO> vehicles) {
        return vehicles.stream().mapToInt(VehicleDTO::getOperationalImpactScore).sum();
    }

    /**
     * Sums the {@code serviceDuration} values of the given vehicles.
     *
     * @param vehicles list of vehicles
     * @return total service hours
     */
    public double totalHours(List<VehicleDTO> vehicles) {
        return vehicles.stream().mapToDouble(VehicleDTO::getServiceDuration).sum();
    }
}
