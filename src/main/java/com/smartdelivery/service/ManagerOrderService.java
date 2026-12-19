package com.smartdelivery.service;

import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Manager operations on all orders: search, details, status updates and
 * cancellation. The order lifecycle itself is enforced by the domain
 * {@link Order}.
 */
public class ManagerOrderService {

    private final DataStore store;

    ManagerOrderService(DataStore store) {
        this.store = store;
    }

    /**
     * Searches all orders, newest first.
     */
    public List<OrderSummary> searchOrders(User actor, OrderFilter filter) {
        store.authorization().requireManager(actor);

        return search(filter);
    }

    List<OrderSummary> search(OrderFilter filter) {
        List<OrderSummary> result = new ArrayList<>();

        for (OrderRecord record : store.orders) {
            OrderSummary summary = OrderMapper.toSummary(record, store);

            if (matches(summary, filter)) {
                result.add(summary);
            }
        }

        Collections.reverse(result);

        return result;
    }

    public OrderSummary getOrder(User actor, String orderId) {
        store.authorization().requireManager(actor);

        return OrderMapper.toSummary(store.findOrder(orderId), store);
    }

    /**
     * Returns the statuses an order can move to from its current status.
     * Cancelling is only possible while the order is still pending.
     */
    public static List<OrderStatus> nextStatuses(OrderStatus current) {
        switch (current) {
            case PENDING:
                return List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED);
            case CONFIRMED:
                return List.of(OrderStatus.PREPARING);
            case PREPARING:
                return List.of(OrderStatus.READY);
            case READY:
                return List.of(OrderStatus.OUT_FOR_DELIVERY);
            case OUT_FOR_DELIVERY:
                return List.of(OrderStatus.DELIVERED);
            default:
                return List.of();
        }
    }

    /**
     * Moves an order to its next status.
     *
     * @throws IllegalStateException if the move is not allowed
     */
    public OrderSummary updateStatus(User actor, String orderId, OrderStatus target) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);
        OrderStatus current = OrderStatus.valueOf(record.getStatus());

        if (!nextStatuses(current).contains(target)) {
            throw new IllegalStateException("An order that is " + current
                    + " cannot be changed to " + target);
        }

        if (target == OrderStatus.OUT_FOR_DELIVERY
                && record.getAssignedDriverId() == null) {
            throw new IllegalStateException(
                    "Assign a driver before sending the order out for delivery");
        }

        Order order = OrderMapper.toDomain(record);

        switch (target) {
            case CONFIRMED:
                order.confirm();
                break;
            case PREPARING:
                order.startPreparing();
                break;
            case READY:
                order.markReady();
                break;
            case OUT_FOR_DELIVERY:
                order.markOutForDelivery();
                break;
            case DELIVERED:
                order.markDelivered();
                break;
            default:
                store.orderService().cancelOrder(order);
        }

        record.setStatus(order.getStatus().name());
        store.syncDriverStatuses();
        store.saveOrders();
        store.saveDrivers();

        return OrderMapper.toSummary(record, store);
    }

    /**
     * Cancels an order. Only pending orders can be cancelled.
     *
     * @throws IllegalStateException if the order is no longer pending
     */
    public OrderSummary cancelOrder(User actor, String orderId) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);

        if (!OrderStatus.PENDING.name().equals(record.getStatus())) {
            throw new IllegalStateException(
                    "Only pending orders can be cancelled");
        }

        return updateStatus(actor, orderId, OrderStatus.CANCELLED);
    }

    private static boolean matches(OrderSummary order, OrderFilter filter) {
        if (filter == null) {
            return true;
        }

        if (filter.status() != null && order.status() != filter.status()) {
            return false;
        }

        if (filter.type() != null && order.type() != filter.type()) {
            return false;
        }

        if (filter.paid() != null && order.paid() != filter.paid()) {
            return false;
        }

        if (filter.text() == null || filter.text().isBlank()) {
            return true;
        }

        String needle = filter.text().strip().toLowerCase(Locale.ROOT);

        return contains(order.id(), needle)
                || contains(order.customerUsername(), needle)
                || contains(order.customerName(), needle)
                || contains(order.restaurantName(), needle)
                || contains(order.driverName(), needle)
                || contains(order.address(), needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
