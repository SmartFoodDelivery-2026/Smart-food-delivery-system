package com.smartdelivery.service;

import com.smartdelivery.domain.OrderStatus;

import java.util.List;

/**
 * Read-only view of an order for the user interface.
 */
public record OrderSummary(String id, String customerUsername,
                           String customerName, String restaurantName,
                           OrderType type, OrderStatus status, boolean paid,
                           String paymentMethod, String paidAt,
                           double foodTotal, double deliveryCost,
                           double expressFee, double total,
                           double totalWeight, double distanceKm,
                           String createdAt, String scheduledFor,
                           String driverId, String driverName,
                           String address, List<Line> lines) {

    /**
     * One item of an order.
     */
    public record Line(String name, double unitPrice, int quantity,
                       double subtotal) {
    }

    public boolean isFinished() {
        return status == OrderStatus.DELIVERED
                || status == OrderStatus.CANCELLED;
    }
}
