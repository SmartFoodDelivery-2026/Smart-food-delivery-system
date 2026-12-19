package com.smartdelivery.service;

import java.util.Set;

/**
 * The values a manager enters when adding or editing a restaurant.
 */
public record RestaurantForm(String name, boolean open, double minOrderValue,
                             Set<String> deliveryAreas, String cuisine,
                             String description, String imagePath,
                             double latitude, double longitude) {
}
