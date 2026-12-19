package com.smartdelivery.service;

import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.DriverType;
import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import com.smartdelivery.persistence.RestaurantProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Manager operations on drivers: availability, current assignments, and
 * assigning or reassigning drivers to orders.
 *
 * <p>Whether a driver can take an order (vehicle distance, weight and range
 * limits, availability) is decided by the existing domain classes and the
 * smart driver selection strategies.</p>
 */
public class DriverManagementService {

    /** A driver can only be replaced before the order leaves the restaurant. */
    private static final Set<OrderStatus> REASSIGNABLE = Set.of(
            OrderStatus.PENDING, OrderStatus.CONFIRMED,
            OrderStatus.PREPARING, OrderStatus.READY);

    private final DataStore store;

    DriverManagementService(DataStore store) {
        this.store = store;
    }

    public List<DriverSummary> listDrivers(User actor) {
        store.authorization().requireManager(actor);

        List<DriverSummary> result = new ArrayList<>();

        for (Driver driver : store.drivers) {
            result.add(describe(driver));
        }

        return result;
    }

    /**
     * Lists the drivers who are free and whose vehicle can deliver the given
     * order.
     */
    public List<DriverSummary> eligibleDrivers(User actor, String orderId) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);
        Order order = OrderMapper.toDomain(record);
        double distance = OrderMapper.distanceOf(record);

        List<DriverSummary> result = new ArrayList<>();

        for (Driver driver : store.drivers) {
            if (driver.getStatus() == DriverStatus.AVAILABLE
                    && driver.canHandleDelivery(order, distance)) {
                result.add(describe(driver));
            }
        }

        return result;
    }

    /**
     * Assigns a chosen driver to an order that has no driver yet.
     *
     * @throws IllegalStateException if the order already has a driver or the
     *                               driver cannot take the order
     */
    public OrderSummary assignDriver(User actor, String orderId, String driverId) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);

        if (record.getAssignedDriverId() != null) {
            throw new IllegalStateException(
                    "Order already has a driver; use Reassign instead");
        }

        return applyManualAssignment(record, driverId);
    }

    /**
     * Replaces the driver of an order that has not left the restaurant yet.
     */
    public OrderSummary reassignDriver(User actor, String orderId, String driverId) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);

        if (record.getAssignedDriverId() == null) {
            throw new IllegalStateException(
                    "This order has no driver yet; use Assign instead");
        }

        requireReassignable(record);

        if (record.getAssignedDriverId().equals(driverId)) {
            throw new IllegalStateException(
                    "This driver is already assigned to the order");
        }

        return applyManualAssignment(record, driverId);
    }

    /**
     * Lets the smart driver selection pick the driver. For an order that
     * already has a driver, the busy current driver is skipped, so this
     * reassigns the order to the best other driver.
     *
     * @throws IllegalStateException if no free driver can take the order
     */
    public OrderSummary assignSmart(User actor, String orderId,
                                    DriverSelectionMode mode) {
        store.authorization().requireManager(actor);

        if (mode == null) {
            throw new IllegalArgumentException("Choose a selection strategy");
        }

        OrderRecord record = store.findOrder(orderId);

        if (record.getAssignedDriverId() != null) {
            requireReassignable(record);
        }

        Order order = OrderMapper.toDomain(record);
        RestaurantProfile profile = store.profileFor(record.getRestaurantName());

        Driver selected = store.orderService().assignDriverUsingStrategy(
                order, store.drivers, profile.latitude, profile.longitude,
                OrderMapper.distanceOf(record), mode.createStrategy());

        return saveAssignment(record, selected);
    }

    // -------------------------------------------------------------- helpers

    private OrderSummary applyManualAssignment(OrderRecord record, String driverId) {
        Driver driver = store.findDriver(driverId);
        Order order = OrderMapper.toDomain(record);

        // The domain order checks availability, status and vehicle limits.
        store.orderService().assignDriver(order, driver, OrderMapper.distanceOf(record));

        return saveAssignment(record, driver);
    }

    private OrderSummary saveAssignment(OrderRecord record, Driver driver) {
        record.setAssignedDriverId(driver.getId());
        store.syncDriverStatuses();
        store.saveOrders();
        store.saveDrivers();

        return OrderMapper.toSummary(record, store);
    }

    private static void requireReassignable(OrderRecord record) {
        OrderStatus status = OrderStatus.valueOf(record.getStatus());

        if (!REASSIGNABLE.contains(status)) {
            throw new IllegalStateException(
                    "The driver cannot be changed while the order is " + status);
        }
    }

    private DriverSummary describe(Driver driver) {
        List<String> orderIds = new ArrayList<>();

        for (OrderRecord record : store.orders) {
            if (driver.getId().equals(record.getAssignedDriverId())
                    && !DataStore.isFinished(record)) {
                orderIds.add(record.getId());
            }
        }

        return new DriverSummary(driver.getId(), driver.getName(),
                DriverType.of(driver), DriverType.limitOf(driver),
                driver.getStatus(), driver.getEstimatedDeliveryTime(),
                driver.getLatitude(), driver.getLongitude(), orderIds);
    }
}
