package com.smartdelivery.service;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void getStatsRequiresManagerRole() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DashboardService service = new DashboardService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);

        assertThrows(AccessDeniedException.class, () -> service.getStats(null));
        assertThrows(AccessDeniedException.class, () -> service.getStats(customer));
    }

    @Test
    void getStatsReturnsZeroOrderCountsWhenNoOrdersExist() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DashboardService service = new DashboardService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        DashboardStats stats = service.getStats(manager);

        assertEquals(0, stats.totalOrders());
        assertEquals(0, stats.pending());
        assertEquals(0, stats.confirmed());
        assertEquals(0, stats.preparing());
        assertEquals(0, stats.ready());
        assertEquals(0, stats.outForDelivery());
        assertEquals(0, stats.delivered());
        assertEquals(0, stats.cancelled());
        assertEquals(1, stats.registeredCustomers());
        assertEquals(6, stats.availableDrivers());
        assertEquals(6, stats.totalDrivers());
        assertEquals(0.0, stats.revenue(), 0.001);
        assertEquals(0.0, stats.outstanding(), 0.001);
    }

    @Test
    void getStatsCountsAllStatusesRevenueOutstandingAndDrivers() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DashboardService service = new DashboardService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord pending = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        pending.setTotal(40.0);

        OrderRecord confirmed = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Italian House", OrderStatus.CONFIRMED.name());
        confirmed.setTotal(50.0);
        confirmed.setPaymentStatus("COMPLETED");
        confirmed.setPaymentAmount(50.0);

        OrderRecord preparing = ServiceTestHelper.sampleOrderRecord(
                "ORD-0003", "customer", "Italian House", OrderStatus.PREPARING.name());
        preparing.setTotal(30.0);
        preparing.setPaymentStatus("COMPLETED");
        preparing.setPaymentAmount(null); // missing amount counts as outstanding

        OrderRecord ready = ServiceTestHelper.sampleOrderRecord(
                "ORD-0004", "customer", "Italian House", OrderStatus.READY.name());
        ready.setTotal(20.0);

        OrderRecord out = ServiceTestHelper.sampleOrderRecord(
                "ORD-0005", "customer", "Italian House", OrderStatus.OUT_FOR_DELIVERY.name());
        out.setTotal(60.0);
        out.setAssignedDriverId(store.drivers.get(0).getId());

        OrderRecord delivered = ServiceTestHelper.sampleOrderRecord(
                "ORD-0006", "customer", "Italian House", OrderStatus.DELIVERED.name());
        delivered.setTotal(70.0);
        delivered.setPaymentStatus("COMPLETED");
        delivered.setPaymentAmount(70.0);

        OrderRecord cancelled = ServiceTestHelper.sampleOrderRecord(
                "ORD-0007", "customer", "Italian House", OrderStatus.CANCELLED.name());
        cancelled.setTotal(99.0);

        store.orders.add(pending);
        store.orders.add(confirmed);
        store.orders.add(preparing);
        store.orders.add(ready);
        store.orders.add(out);
        store.orders.add(delivered);
        store.orders.add(cancelled);
        store.syncDriverStatuses();

        DashboardStats stats = service.getStats(manager);

        assertEquals(7, stats.totalOrders());
        assertEquals(1, stats.pending());
        assertEquals(1, stats.confirmed());
        assertEquals(1, stats.preparing());
        assertEquals(1, stats.ready());
        assertEquals(1, stats.outForDelivery());
        assertEquals(1, stats.delivered());
        assertEquals(1, stats.cancelled());
        assertEquals(1, stats.registeredCustomers());
        assertEquals(5, stats.availableDrivers());
        assertEquals(6, stats.totalDrivers());
        assertEquals(120.0, stats.revenue(), 0.001);
        assertEquals(150.0, stats.outstanding(), 0.001);
    }
}
