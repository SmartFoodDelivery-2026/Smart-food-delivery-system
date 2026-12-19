package com.smartdelivery.persistence;

import java.util.HashMap;
import java.util.Map;

/**
 * Presentation and location details of a restaurant that the core
 * {@code Restaurant} model does not hold: cuisine, description, photo, map
 * position (used by the driver selection strategies) and menu item categories.
 */
public class RestaurantProfile {

    public String restaurantName;
    public String cuisine;
    public String description;
    public String imagePath;
    public double latitude;
    public double longitude;
    public Map<String, String> itemCategories = new HashMap<>();

    public RestaurantProfile() {
    }

    public RestaurantProfile(String restaurantName) {
        this.restaurantName = restaurantName;
    }
}
