package com.smartdelivery.service;

import com.smartdelivery.strategy.DriverSelectionStrategy;
import com.smartdelivery.strategy.FastestDriverStrategy;
import com.smartdelivery.strategy.NearestDriverStrategy;

/**
 * The smart driver selection strategies a manager can choose from.
 */
public enum DriverSelectionMode {
    NEAREST("Nearest to restaurant") {
        @Override
        DriverSelectionStrategy createStrategy() {
            return new NearestDriverStrategy();
        }
    },
    FASTEST("Fastest delivery time") {
        @Override
        DriverSelectionStrategy createStrategy() {
            return new FastestDriverStrategy();
        }
    };

    private final String label;

    DriverSelectionMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    abstract DriverSelectionStrategy createStrategy();
}
