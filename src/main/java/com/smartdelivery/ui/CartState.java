package com.smartdelivery.ui;

import com.smartdelivery.service.OrderRequest;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The customer's cart. It holds the items chosen from one restaurant until the
 * order is placed. It only remembers choices; prices and rules are applied by
 * the services when the order is quoted or placed.
 */
public class CartState {

    private String restaurantName;
    private final Map<String, Integer> quantities = new LinkedHashMap<>();
    private final IntegerProperty count = new SimpleIntegerProperty();

    public IntegerProperty countProperty() {
        return count;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public boolean isEmpty() {
        return quantities.isEmpty();
    }

    /**
     * Whether adding from the given restaurant would replace the current cart.
     */
    public boolean conflictsWith(String restaurant) {
        return !quantities.isEmpty() && !restaurant.equals(restaurantName);
    }

    public void add(String restaurant, String itemName, int quantity) {
        if (conflictsWith(restaurant)) {
            clear();
        }

        restaurantName = restaurant;
        quantities.merge(itemName, quantity, Integer::sum);
        refresh();
    }

    public void setQuantity(String itemName, int quantity) {
        if (quantity <= 0) {
            quantities.remove(itemName);
        } else {
            quantities.put(itemName, quantity);
        }

        refresh();
    }

    public void clear() {
        quantities.clear();
        restaurantName = null;
        refresh();
    }

    public int quantityOf(String itemName) {
        return quantities.getOrDefault(itemName, 0);
    }

    public List<OrderRequest.CartLine> lines() {
        List<OrderRequest.CartLine> lines = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            lines.add(new OrderRequest.CartLine(entry.getKey(), entry.getValue()));
        }

        return lines;
    }

    private void refresh() {
        int total = 0;

        for (int quantity : quantities.values()) {
            total += quantity;
        }

        count.set(total);
    }
}
