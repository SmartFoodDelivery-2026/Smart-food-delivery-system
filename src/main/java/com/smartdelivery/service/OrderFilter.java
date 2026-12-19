package com.smartdelivery.service;

import com.smartdelivery.domain.OrderStatus;

/**
 * Criteria for searching orders. Any field may be null or blank, which means
 * "do not filter on this".
 */
public record OrderFilter(String text, OrderStatus status, OrderType type,
                          Boolean paid) {

    public static OrderFilter none() {
        return new OrderFilter(null, null, null, null);
    }
}
