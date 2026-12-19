package com.smartdelivery.service;

import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.DriverType;

import java.util.List;

/**
 * Read-only view of a driver and the orders currently assigned to them.
 */
public record DriverSummary(String id, String name, DriverType type,
                            double limit, DriverStatus status,
                            double estimatedDeliveryTime, double latitude,
                            double longitude, List<String> currentOrderIds) {
}
