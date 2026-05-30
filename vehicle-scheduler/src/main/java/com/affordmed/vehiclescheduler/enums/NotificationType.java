package com.affordmed.vehiclescheduler.enums;

/**
 * Enumeration for notification types with priority ordering.
 * Defines the hierarchy for prioritizing notifications.
 */
public enum NotificationType {
    /**
     * Placement notification - highest priority.
     */
    PLACEMENT(3),

    /**
     * Result notification - medium priority.
     */
    RESULT(2),

    /**
     * Event notification - lowest priority.
     */
    EVENT(1);

    private final int priority;

    NotificationType(int priority) {
        this.priority = priority;
    }

    /**
     * Gets the priority value of the notification type.
     * Higher values indicate higher priority.
     *
     * @return the priority value
     */
    public int getPriority() {
        return priority;
    }

    /**
     * Resolves a NotificationType from its string value (case-insensitive).
     * Unknown types gracefully degrade to {@link #EVENT} (lowest priority)
     * rather than crashing the application when live API data introduces
     * an unexpected notification category.
     *
     * @param value the string value to resolve
     * @return the corresponding NotificationType, or EVENT as a safe default
     */
    public static NotificationType fromValue(String value) {
        if (value == null || value.isBlank()) {
            return EVENT;
        }
        for (NotificationType type : NotificationType.values()) {
            if (type.name().equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        // Degrade to EVENT rather than throwing — keeps the service resilient
        // when the API introduces new type values we haven't modelled yet.
        return EVENT;
    }
}
