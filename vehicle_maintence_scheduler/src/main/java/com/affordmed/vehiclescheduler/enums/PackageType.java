package com.affordmed.vehiclescheduler.enums;

/**
 * Enumeration for package/module types in the application.
 * Categorizes different layers and components of the application.
 */
public enum PackageType {
    /**
     * Controller layer - REST API endpoints.
     */
    CONTROLLER("controller"),

    /**
     * Service layer - business logic.
     */
    SERVICE("service"),

    /**
     * Repository/Client layer - data access and external integrations.
     */
    REPOSITORY("repository"),

    /**
     * Exception handler layer.
     */
    HANDLER("handler"),

    /**
     * Route/routing layer.
     */
    ROUTE("route");

    private final String value;

    PackageType(String value) {
        this.value = value;
    }

    /**
     * Gets the string value of the package type.
     *
     * @return the package type value
     */
    public String getValue() {
        return value;
    }

    /**
     * Resolves a PackageType from its string value.
     *
     * @param value the string value to resolve
     * @return the corresponding PackageType
     * @throws IllegalArgumentException if the value does not match any PackageType
     */
    public static PackageType fromValue(String value) {
        for (PackageType type : PackageType.values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid package type: " + value);
    }
}
