package com.affordmed.vehiclescheduler.enums;

/**
 * Enumeration for logging severity levels.
 * Defines the severity or priority of log messages.
 */
public enum LogLevel {
    /**
     * Debug level - detailed information for debugging purposes.
     */
    DEBUG("debug"),

    /**
     * Info level - general informational messages.
     */
    INFO("info"),

    /**
     * Warning level - warning messages for potentially harmful situations.
     */
    WARN("warn"),

    /**
     * Error level - error messages for failure events.
     */
    ERROR("error"),

    /**
     * Fatal level - critical errors that may cause application shutdown.
     */
    FATAL("fatal");

    private final String value;

    LogLevel(String value) {
        this.value = value;
    }

    /**
     * Gets the string value of the log level.
     *
     * @return the log level value
     */
    public String getValue() {
        return value;
    }

    /**
     * Resolves a LogLevel from its string value.
     *
     * @param value the string value to resolve
     * @return the corresponding LogLevel
     * @throws IllegalArgumentException if the value does not match any LogLevel
     */
    public static LogLevel fromValue(String value) {
        for (LogLevel level : LogLevel.values()) {
            if (level.value.equalsIgnoreCase(value)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Invalid log level: " + value);
    }
}
