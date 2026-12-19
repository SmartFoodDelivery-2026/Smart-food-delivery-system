package com.smartdelivery.service;

/**
 * Figures shown on the manager dashboard. Every value is calculated from the
 * current system data.
 */
public record DashboardStats(int totalOrders, int pending, int confirmed,
                             int preparing, int ready, int outForDelivery,
                             int delivered, int cancelled,
                             int registeredCustomers, int availableDrivers,
                             int totalDrivers, double revenue,
                             double outstanding) {
}
