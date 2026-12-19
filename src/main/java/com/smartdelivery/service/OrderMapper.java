package com.smartdelivery.service;

import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.MenuItem;
import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderItem;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Payment;
import com.smartdelivery.domain.PaymentMethod;
import com.smartdelivery.persistence.OrderItemRecord;
import com.smartdelivery.persistence.OrderRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts saved orders to domain orders and to read-only summaries.
 *
 * <p>The domain {@link Order} owns the order lifecycle, payment and driver
 * rules. To apply those rules to a saved order, the order is rebuilt from its
 * record and brought to its saved status by calling the same domain methods
 * that moved it there originally.</p>
 */
final class OrderMapper {

    private static final double MINIMUM_DISTANCE_KM = 0.1;

    private OrderMapper() {
    }

    /**
     * Rebuilds the domain order that a record describes. The returned order
     * has no driver assigned; driver assignment is tracked by the record.
     */
    static Order toDomain(OrderRecord record) {
        Order order = new Order(toItems(record), record.getDeliveryCost());

        replayStatus(order, record.getStatus());

        if ("COMPLETED".equals(record.getPaymentStatus())
                && record.getPaymentAmount() != null) {
            Payment payment = new Payment(record.getPaymentAmount(),
                    PaymentMethod.valueOf(record.getPaymentMethod()));
            payment.completePayment();
            order.recordPayment(payment);
        }

        order.addObserver(new NotificationService());

        return order;
    }

    private static List<OrderItem> toItems(OrderRecord record) {
        List<OrderItem> items = new ArrayList<>();
        List<OrderItemRecord> details = record.getItemDetails();

        if (details != null) {
            for (OrderItemRecord detail : details) {
                MenuItem menuItem = detail.getWeight() > 0
                        ? new MenuItem(detail.getItemName(), detail.getUnitPrice(),
                                true, detail.getWeight())
                        : new MenuItem(detail.getItemName(), detail.getUnitPrice(), true);
                items.add(new OrderItem(menuItem, detail.getQuantity()));
            }
        }

        if (items.isEmpty()) {
            // Orders saved by the first version only kept text descriptions.
            double weight = record.getTotalWeight();
            MenuItem summary = weight > 0
                    ? new MenuItem("Order items", record.getFoodTotal(), true, weight)
                    : new MenuItem("Order items", record.getFoodTotal(), true);
            items.add(new OrderItem(summary, 1));
        }

        return items;
    }

    private static void replayStatus(Order order, String status) {
        OrderStatus target = OrderStatus.valueOf(status);

        if (target == OrderStatus.CANCELLED) {
            order.cancel();
            return;
        }

        if (target.ordinal() >= OrderStatus.CONFIRMED.ordinal()) {
            order.confirm();
        }
        if (target.ordinal() >= OrderStatus.PREPARING.ordinal()) {
            order.startPreparing();
        }
        if (target.ordinal() >= OrderStatus.READY.ordinal()) {
            order.markReady();
        }
        if (target.ordinal() >= OrderStatus.OUT_FOR_DELIVERY.ordinal()) {
            order.markOutForDelivery();
        }
        if (target.ordinal() >= OrderStatus.DELIVERED.ordinal()) {
            order.markDelivered();
        }
    }

    /**
     * Returns the delivery distance of an order, deriving it from the
     * delivery cost for orders saved before the distance was kept.
     */
    static double distanceOf(OrderRecord record) {
        if (record.getDistanceKm() != null && record.getDistanceKm() > 0) {
            return record.getDistanceKm();
        }

        double fee = record.getExpressFee() == null ? 0 : record.getExpressFee();
        double derived = (record.getDeliveryCost() - fee) / DataStore.COST_PER_KM;

        return Math.max(derived, MINIMUM_DISTANCE_KM);
    }

    static OrderSummary toSummary(OrderRecord record, DataStore store) {
        Driver driver = null;

        if (record.getAssignedDriverId() != null) {
            for (Driver candidate : store.drivers) {
                if (candidate.getId().equals(record.getAssignedDriverId())) {
                    driver = candidate;
                }
            }
        }

        List<OrderSummary.Line> lines = new ArrayList<>();

        if (record.getItemDetails() != null && !record.getItemDetails().isEmpty()) {
            for (OrderItemRecord item : record.getItemDetails()) {
                lines.add(new OrderSummary.Line(item.getItemName(),
                        item.getUnitPrice(), item.getQuantity(), item.getSubtotal()));
            }
        } else if (record.getItems() != null) {
            for (String text : record.getItems()) {
                lines.add(new OrderSummary.Line(text, 0, 1, 0));
            }
        }

        StringBuilder address = new StringBuilder();
        address.append(record.getStreet()).append(", ")
                .append(record.getArea()).append(", ").append(record.getCity());

        if (record.getDetails() != null && !record.getDetails().isBlank()) {
            address.append(" (").append(record.getDetails()).append(')');
        }

        return new OrderSummary(
                record.getId(),
                record.getCustomerUsername(),
                store.customerName(record.getCustomerUsername()),
                record.getRestaurantName(),
                OrderType.fromName(record.getOrderType()),
                OrderStatus.valueOf(record.getStatus()),
                "COMPLETED".equals(record.getPaymentStatus()),
                record.getPaymentMethod(),
                record.getPaidAt(),
                record.getFoodTotal(),
                record.getDeliveryCost(),
                record.getExpressFee() == null ? 0 : record.getExpressFee(),
                record.getTotal(),
                record.getTotalWeight(),
                distanceOf(record),
                record.getCreatedAt(),
                record.getScheduledDeliveryTime(),
                driver == null ? null : driver.getId(),
                driver == null ? null : driver.getName(),
                address.toString(),
                lines);
    }
}
