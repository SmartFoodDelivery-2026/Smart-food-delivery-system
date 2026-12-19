package com.smartdelivery.service;

import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;

/**
 * Calculates the manager dashboard figures from the current data.
 */
public class DashboardService {

    private final DataStore store;

    DashboardService(DataStore store) {
        this.store = store;
    }

    public DashboardStats getStats(User actor) {
        store.authorization().requireManager(actor);

        int[] counts = new int[OrderStatus.values().length];
        double revenue = 0;
        double outstanding = 0;

        for (OrderRecord record : store.orders) {
            OrderStatus status = OrderStatus.valueOf(record.getStatus());
            counts[status.ordinal()]++;

            if (status == OrderStatus.CANCELLED) {
                continue;
            }

            if ("COMPLETED".equals(record.getPaymentStatus())
                    && record.getPaymentAmount() != null) {
                revenue += record.getPaymentAmount();
            } else {
                outstanding += record.getTotal();
            }
        }

        int customers = 0;

        for (User user : store.users) {
            if (user.getRole() == Role.CUSTOMER) {
                customers++;
            }
        }

        int available = 0;

        for (Driver driver : store.drivers) {
            if (driver.getStatus() == DriverStatus.AVAILABLE) {
                available++;
            }
        }

        return new DashboardStats(
                store.orders.size(),
                counts[OrderStatus.PENDING.ordinal()],
                counts[OrderStatus.CONFIRMED.ordinal()],
                counts[OrderStatus.PREPARING.ordinal()],
                counts[OrderStatus.READY.ordinal()],
                counts[OrderStatus.OUT_FOR_DELIVERY.ordinal()],
                counts[OrderStatus.DELIVERED.ordinal()],
                counts[OrderStatus.CANCELLED.ordinal()],
                customers, available, store.drivers.size(),
                revenue, outstanding);
    }
}
