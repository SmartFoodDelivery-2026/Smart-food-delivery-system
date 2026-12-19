package com.smartdelivery.service;

import com.smartdelivery.domain.FoodCategory;

import java.util.List;

/**
 * Read-only view of a restaurant, with its profile and menu, for the user
 * interface.
 */
public record RestaurantInfo(String name, boolean open, double minOrderValue,
                             List<String> deliveryAreas, String cuisine,
                             String description, String imagePath,
                             FoodCategory category, double latitude,
                             double longitude, List<MenuItemInfo> menu) {

    public long availableItemCount() {
        return menu.stream().filter(MenuItemInfo::available).count();
    }
}
