package com.smartdelivery.service;

/**
 * Which orders to show on the payments list.
 */
public enum PaymentFilter {
    ALL("All orders"),
    PAID("Paid"),
    UNPAID("Unpaid");

    private final String label;

    PaymentFilter(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
