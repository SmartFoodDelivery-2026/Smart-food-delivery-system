package com.smartdelivery.service;

import com.smartdelivery.domain.FoodCategory;

/**
 * Read-only view of a menu item for the user interface.
 */
public record MenuItemInfo(String name, double price, boolean available,
                           double weight, FoodCategory category) {
}
