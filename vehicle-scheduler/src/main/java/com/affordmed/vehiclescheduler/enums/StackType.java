package com.affordmed.vehiclescheduler.enums;

/**
 * Enumeration for application stack types in logging.
 * Defines the operational environment or component where logging originates.
 */
public enum StackType {
    /**
     * Backend service stack.
     */
    BACKEND("backend");

    private final String value;

    StackType(String value) {
        this.value = value;
    }

    /**
     * Gets the string value of the stack type.
     *
     * @return the stack type value
     */
    public String getValue() {
        return value;
    }

    /**
     * Resolves a StackType from its string value.
     *
     * @param value the string value to resolve
     * @return the corresponding StackType
     * @throws IllegalArgumentException if the value does not match any StackType
     */
    public static StackType fromValue(String value) {
        for (StackType type : StackType.values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid stack type: " + value);
    }
}
