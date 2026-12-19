package com.smartdelivery.service;

/**
 * The kinds of order a customer can place.
 */
public enum OrderType {
    STANDARD("Standard"),
    EXPRESS("Express"),
    SCHEDULED("Scheduled");

    private final String label;

    OrderType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Reads a stored order type; orders saved by older versions have none.
     *
     * @param name the stored name, or null
     * @return the matching type, or STANDARD when missing or unknown
     */
    public static OrderType fromName(String name) {
        if (name == null) {
            return STANDARD;
        }

        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return STANDARD;
        }
    }
}
