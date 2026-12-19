package com.smartdelivery.service;

import com.smartdelivery.domain.Address;
import com.smartdelivery.domain.MenuItem;
import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderItem;
import com.smartdelivery.domain.Restaurant;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderItemRecord;
import com.smartdelivery.persistence.OrderRecord;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What a customer can do: browse restaurants, see menus, place Standard,
 * Express and Scheduled orders, and follow their own orders.
 */
public class CustomerService {

    private final DataStore store;
    private final RestaurantService restaurantService = new RestaurantService();

    CustomerService(DataStore store) {
        this.store = store;
    }

    /**
     * Lists the restaurants that are currently open.
     */
    public List<RestaurantInfo> browseRestaurants(User actor) {
        store.authorization().requireCustomer(actor);

        List<RestaurantInfo> result = new ArrayList<>();

        for (Restaurant restaurant : restaurantService.getOpenRestaurants(store.restaurants)) {
            result.add(store.describe(restaurant));
        }

        return result;
    }

    /**
     * Returns one open restaurant with its full menu, including items that
     * are currently unavailable.
     */
    public RestaurantInfo getRestaurant(User actor, String restaurantName) {
        store.authorization().requireCustomer(actor);

        Restaurant restaurant = store.findRestaurant(restaurantName);

        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException("This restaurant is currently closed");
        }

        return store.describe(restaurant);
    }

    /**
     * Calculates the price of an order without placing it. Rule violations
     * (area not covered, minimum order, past scheduled time, ...) are reported
     * in the returned quote rather than thrown.
     */
    public OrderQuote quote(User actor, OrderRequest request) {
        store.authorization().requireCustomer(actor);

        double food = 0;
        double minimum = 0;

        try {
            Restaurant restaurant = store.findRestaurant(request.restaurantName());
            minimum = restaurant.getMinOrderValue();
            List<OrderItem> items = toItems(restaurant, request);

            for (OrderItem item : items) {
                food += item.getSubtotal();
            }

            Order order = build(restaurant, items, request);

            return new OrderQuote(true, null, order.getItemTotal(),
                    order.getDeliveryCost(), feeOf(request.type()), order.getTotal(),
                    order.getTotalWeight(), minimum);

        } catch (IllegalArgumentException e) {
            double delivery = deliveryEstimate(request.distanceKm());

            return new OrderQuote(false, e.getMessage(), food, delivery,
                    feeOf(request.type()), food + delivery
                            + (delivery > 0 ? feeOf(request.type()) : 0),
                    0, minimum);
        }
    }

    /**
     * Places an order for the logged-in customer and saves it.
     *
     * @throws IllegalArgumentException if the order breaks a rule
     */
    public OrderSummary placeOrder(User actor, OrderRequest request) {
        store.authorization().requireCustomer(actor);

        Restaurant restaurant = store.findRestaurant(request.restaurantName());
        List<OrderItem> items = toItems(restaurant, request);
        Order order = build(restaurant, items, request);

        OrderRecord record = toRecord(actor, restaurant, order, request);

        store.orders.add(record);

        try {
            store.saveOrders();
        } catch (StorageException e) {
            store.orders.remove(record);
            throw e;
        }

        return OrderMapper.toSummary(record, store);
    }

    /**
     * Lists the logged-in customer's own orders, newest first.
     */
    public List<OrderSummary> myOrders(User actor) {
        store.authorization().requireCustomer(actor);

        List<OrderSummary> result = new ArrayList<>();

        for (OrderRecord record : store.orders) {
            if (actor.getUsername().equals(record.getCustomerUsername())) {
                result.add(OrderMapper.toSummary(record, store));
            }
        }

        Collections.reverse(result);

        return result;
    }

    /**
     * Returns one of the logged-in customer's orders.
     *
     * @throws AccessDeniedException if the order belongs to someone else
     */
    public OrderSummary myOrder(User actor, String orderId) {
        store.authorization().requireCustomer(actor);

        OrderRecord record = store.findOrder(orderId);

        if (!actor.getUsername().equals(record.getCustomerUsername())) {
            throw new AccessDeniedException("You can only view your own orders");
        }

        return OrderMapper.toSummary(record, store);
    }

    // ------------------------------------------------------------- helpers

    private static double feeOf(OrderType type) {
        return type == OrderType.EXPRESS ? DataStore.EXPRESS_FEE : 0;
    }

    private static double deliveryEstimate(double distance) {
        return distance > 0 && Double.isFinite(distance)
                ? distance * DataStore.COST_PER_KM : 0;
    }

    private List<OrderItem> toItems(Restaurant restaurant, OrderRequest request) {
        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException("This restaurant is currently closed");
        }

        if (request.lines() == null || request.lines().isEmpty()) {
            throw new IllegalArgumentException("Add at least one item to your order");
        }

        List<OrderItem> items = new ArrayList<>();

        for (OrderRequest.CartLine line : request.lines()) {
            MenuItem menuItem = store.findMenuItem(restaurant, line.itemName());
            items.add(new OrderItem(menuItem, line.quantity()));
        }

        return items;
    }

    /** Builds the domain order with the existing order rules. */
    private Order build(Restaurant restaurant, List<OrderItem> items,
                        OrderRequest request) {

        double distance = request.distanceKm();

        if (distance <= 0 || !Double.isFinite(distance)) {
            throw new IllegalArgumentException("Distance must be a positive number");
        }

        Address address = new Address(request.city(), request.area(),
                request.street(),
                request.details() == null || request.details().isBlank()
                        ? null : request.details());

        OrderType type = request.type() == null ? OrderType.STANDARD : request.type();

        switch (type) {
            case EXPRESS:
                return store.orderService().placeExpressOrder(
                        restaurant, items, address, distance, DataStore.EXPRESS_FEE);
            case SCHEDULED:
                return store.orderService().placeScheduledOrder(
                        restaurant, items, address, distance, request.scheduledTime());
            default:
                return store.orderService().placeStandardOrder(
                        restaurant, items, address, distance);
        }
    }

    private OrderRecord toRecord(User actor, Restaurant restaurant, Order order,
                                 OrderRequest request) {

        List<String> descriptions = new ArrayList<>();
        List<OrderItemRecord> details = new ArrayList<>();

        for (OrderItem item : order.getItems()) {
            MenuItem menuItem = item.getMenuItem();

            descriptions.add(menuItem.getName() + " x " + item.getQuantity()
                    + " = " + item.getSubtotal());

            details.add(new OrderItemRecord(menuItem.getName(), menuItem.getPrice(),
                    item.getQuantity(), menuItem.getWeight(), item.getSubtotal()));
        }

        OrderRecord record = new OrderRecord(
                actor.getUsername(),
                restaurant.getName(),
                descriptions,
                request.city().strip(),
                request.area().strip(),
                request.street().strip(),
                request.details() == null || request.details().isBlank()
                        ? null : request.details().strip(),
                order.getItemTotal(),
                order.getDeliveryCost(),
                order.getTotal(),
                order.getTotalWeight(),
                order.getStatus().toString());

        OrderType type = request.type() == null ? OrderType.STANDARD : request.type();

        record.setItemDetails(details);
        record.setOrderType(type.name());
        record.setId(store.nextOrderId());
        record.setCreatedAt(LocalDateTime.now().withNano(0).toString());
        record.setDistanceKm(request.distanceKm());

        if (type == OrderType.EXPRESS) {
            record.setExpressFee(DataStore.EXPRESS_FEE);
        } else if (type == OrderType.SCHEDULED) {
            record.setScheduledDeliveryTime(request.scheduledTime().toString());
        }

        return record;
    }
}
