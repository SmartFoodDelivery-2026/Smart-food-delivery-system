package com.smartdelivery.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything a customer enters to place an order.
 */
public record OrderRequest(String restaurantName, List<CartLine> lines,
                           String city, String area, String street,
                           String details, double distanceKm, OrderType type,
                           LocalDateTime scheduledTime) {

    /**
     * One line of the customer's cart.
     */
    public record CartLine(String itemName, int quantity) {
    }
}
