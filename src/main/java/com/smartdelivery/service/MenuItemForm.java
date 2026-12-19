package com.smartdelivery.service;

import com.smartdelivery.domain.FoodCategory;

/**
 * The values a manager enters when adding or editing a menu item. A weight of
 * zero means that the weight is not specified.
 */
public record MenuItemForm(String name, double price, boolean available,
                           double weight, FoodCategory category) {
}
