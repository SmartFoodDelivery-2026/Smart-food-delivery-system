package com.smartdelivery.domain;

import java.util.*;

public class Restaurant {

    private String name;
    private boolean open;
    private double minOrderValue;
    private Set<String> deliveryAreas;
    private List<MenuItem> menuItems;

    public Restaurant(String name, boolean open, double min, Set<String> deliveryAreas) {
        if (name == null) {
            throw new IllegalArgumentException("Null Name");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("Blank Name");
        }
        this.name = name.strip();
        this.open = open;

        if (min < 0 || !Double.isFinite(min)) {
            throw new IllegalArgumentException("The Min Order Value is not correct");
        }
        minOrderValue = min;

        if (deliveryAreas == null) {
            throw new IllegalArgumentException("Null delivery Area");
        }
        if (deliveryAreas.isEmpty()) {
            throw new IllegalArgumentException("There is no delivery area");
        }

        Set<String> cleanAreas = new HashSet<>();

        for (String area : deliveryAreas) {
            if (area == null) {
                throw new IllegalArgumentException("There is a null area");
            }
            if (area.isBlank()) {
                throw new IllegalArgumentException("There is a Blank area");
            }

            cleanAreas.add(area.strip());
        }

        this.deliveryAreas = cleanAreas;
        this.menuItems = new ArrayList<>();
    }

    private static String validateName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Null Name");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("Blank Name");
        }
        return name.strip();
    }

    private static double validateMinOrderValue(double min) {
        if (min < 0 || !Double.isFinite(min)) {
            throw new IllegalArgumentException("The Min Order Value is not correct");
        }
        return min;
    }

    private static Set<String> cleanDeliveryAreas(Set<String> deliveryAreas) {
        if (deliveryAreas == null) {
            throw new IllegalArgumentException("Null delivery Area");
        }
        if (deliveryAreas.isEmpty()) {
            throw new IllegalArgumentException("There is no delivery area");
        }

        Set<String> cleanAreas = new HashSet<>();

        for (String area : deliveryAreas) {
            if (area == null) {
                throw new IllegalArgumentException("There is a null area");
            }
            if (area.isBlank()) {
                throw new IllegalArgumentException("There is a Blank area");
            }

            cleanAreas.add(area.strip());
        }

        return cleanAreas;
    }

    public String getName() {
        return name;
    }

    public boolean isOpen() {
        return open;
    }

    public double getMinOrderValue() {
        return minOrderValue;
    }

    public Set<String> getDeliveryAreas() {
        return Collections.unmodifiableSet(deliveryAreas);
    }

    public void addMenuItem(MenuItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Menu item cannot be null");
        }

        menuItems.add(item);
    }

    public List<MenuItem> getMenuItems() {
        return Collections.unmodifiableList(menuItems);
    }

    // Manager editing support

    public void rename(String newName) {
        this.name = validateName(newName);
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public void setMinOrderValue(double min) {
        this.minOrderValue = validateMinOrderValue(min);
    }

    public void setDeliveryAreas(Set<String> areas) {
        this.deliveryAreas = cleanDeliveryAreas(areas);
    }

    public void removeMenuItem(MenuItem item) {
        if (item == null || !menuItems.remove(item)) {
            throw new IllegalArgumentException("Menu item not found");
        }
    }

    public void replaceMenuItem(MenuItem oldItem, MenuItem newItem) {
        if (newItem == null) {
            throw new IllegalArgumentException("Menu item cannot be null");
        }

        int index = menuItems.indexOf(oldItem);

        if (index < 0) {
            throw new IllegalArgumentException("Menu item not found");
        }

        menuItems.set(index, newItem);
    }
}