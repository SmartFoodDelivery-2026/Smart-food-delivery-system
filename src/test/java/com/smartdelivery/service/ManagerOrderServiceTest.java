package com.smartdelivery.service;

import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ManagerOrderServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void enforcesManagerAccessOnAllMethods() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerOrderService service = new ManagerOrderService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);

        for (User actor : new User[] {null, customer}) {
            assertThrows(AccessDeniedException.class, () -> service.searchOrders(actor, OrderFilter.none()));
            assertThrows(AccessDeniedException.class, () -> service.getOrder(actor, "ORD-0001"));
            assertThrows(AccessDeniedException.class, () -> service.updateStatus(actor, "ORD-0001", OrderStatus.CONFIRMED));
            assertThrows(AccessDeniedException.class, () -> service.cancelOrder(actor, "ORD-0001"));
        }
    }

    @Test
    void nextStatusesReturnsExpectedAllowedTransitionsForEveryStatus() {
        assertEquals(List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
                ManagerOrderService.nextStatuses(OrderStatus.PENDING));
        assertEquals(List.of(OrderStatus.PREPARING),
                ManagerOrderService.nextStatuses(OrderStatus.CONFIRMED));
        assertEquals(List.of(OrderStatus.READY),
                ManagerOrderService.nextStatuses(OrderStatus.PREPARING));
        assertEquals(List.of(OrderStatus.OUT_FOR_DELIVERY),
                ManagerOrderService.nextStatuses(OrderStatus.READY));
        assertEquals(List.of(OrderStatus.DELIVERED),
                ManagerOrderService.nextStatuses(OrderStatus.OUT_FOR_DELIVERY));
        assertEquals(List.of(), ManagerOrderService.nextStatuses(OrderStatus.DELIVERED));
        assertEquals(List.of(), ManagerOrderService.nextStatuses(OrderStatus.CANCELLED));
    }

    @Test
    void searchOrdersFiltersByStatusTypePaidAndSearchText() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerOrderService service = new ManagerOrderService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord first = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        first.setOrderType(OrderType.STANDARD.name());

        OrderRecord second = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "otherUser", "Burger Station", OrderStatus.READY.name());
        second.setOrderType(OrderType.EXPRESS.name());
        second.setExpressFee(5.0);
        second.setPaymentStatus("COMPLETED");
        second.setPaymentMethod("CASH");
        second.setPaymentAmount(61.0);
        second.setAssignedDriverId(store.drivers.get(0).getId()); // Omar Khalil

        store.orders.add(first);
        store.orders.add(second);

        assertEquals(2, service.searchOrders(manager, null).size());
        assertEquals("ORD-0002", service.searchOrders(manager, OrderFilter.none()).get(0).id());
        assertEquals(2, service.searchOrders(manager, new OrderFilter("   ", null, null, null)).size());

        assertEquals(1, service.searchOrders(manager,
                new OrderFilter(null, OrderStatus.READY, null, null)).size());
        assertEquals(1, service.searchOrders(manager,
                new OrderFilter(null, null, OrderType.EXPRESS, null)).size());
        assertEquals(1, service.searchOrders(manager,
                new OrderFilter(null, null, null, Boolean.TRUE)).size());
        assertEquals(1, service.searchOrders(manager,
                new OrderFilter(null, null, null, Boolean.FALSE)).size());

        assertEquals("ORD-0001", service.searchOrders(manager,
                new OrderFilter("ord-0001", null, null, null)).get(0).id());
        assertEquals("ORD-0001", service.searchOrders(manager,
                new OrderFilter("Test Customer", null, null, null)).get(0).id());
        assertEquals("ORD-0002", service.searchOrders(manager,
                new OrderFilter("otheruser", null, null, null)).get(0).id());
        assertEquals("ORD-0002", service.searchOrders(manager,
                new OrderFilter("burger station", null, null, null)).get(0).id());
        assertEquals("ORD-0002", service.searchOrders(manager,
                new OrderFilter("omar khalil", null, null, null)).get(0).id());
        assertEquals(2, service.searchOrders(manager,
                new OrderFilter("nablus", null, null, null)).size());
        assertTrue(service.searchOrders(manager,
                new OrderFilter("nonexistent", null, null, null)).isEmpty());

        assertEquals("ORD-0002", service.getOrder(manager, "ORD-0002").id());
        assertThrows(IllegalArgumentException.class, () -> service.getOrder(manager, "ORD-9999"));
    }

    @Test
    void updateStatusAdvancesOrderLifecycleRequiresDriverBeforeDeliveryAndReleasesDriver() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerOrderService service = new ManagerOrderService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        store.orders.add(record);
        store.saveOrders();

        assertThrows(IllegalStateException.class,
                () -> service.updateStatus(manager, "ORD-0001", OrderStatus.READY));

        assertEquals(OrderStatus.CONFIRMED,
                service.updateStatus(manager, "ORD-0001", OrderStatus.CONFIRMED).status());
        assertEquals(OrderStatus.PREPARING,
                service.updateStatus(manager, "ORD-0001", OrderStatus.PREPARING).status());
        assertEquals(OrderStatus.READY,
                service.updateStatus(manager, "ORD-0001", OrderStatus.READY).status());

        IllegalStateException noDriver = assertThrows(IllegalStateException.class,
                () -> service.updateStatus(manager, "ORD-0001", OrderStatus.OUT_FOR_DELIVERY));
        assertEquals("Assign a driver before sending the order out for delivery", noDriver.getMessage());

        record.setAssignedDriverId("D-101");
        store.syncDriverStatuses();
        assertEquals(DriverStatus.BUSY, store.findDriver("D-101").getStatus());

        assertEquals(OrderStatus.OUT_FOR_DELIVERY,
                service.updateStatus(manager, "ORD-0001", OrderStatus.OUT_FOR_DELIVERY).status());
        assertEquals(OrderStatus.DELIVERED,
                service.updateStatus(manager, "ORD-0001", OrderStatus.DELIVERED).status());

        assertEquals(DriverStatus.AVAILABLE, store.findDriver("D-101").getStatus());
        assertThrows(IllegalStateException.class,
                () -> service.updateStatus(manager, "ORD-0001", OrderStatus.CONFIRMED));
    }

    @Test
    void cancelOrderCancelsPendingOrderAndRejectsNonPendingOrder() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerOrderService service = new ManagerOrderService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord pending = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        pending.setAssignedDriverId("D-101");
        OrderRecord confirmed = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Italian House", OrderStatus.CONFIRMED.name());
        store.orders.add(pending);
        store.orders.add(confirmed);
        store.syncDriverStatuses();

        OrderSummary cancelled = service.cancelOrder(manager, "ORD-0001");
        assertEquals(OrderStatus.CANCELLED, cancelled.status());
        assertEquals(DriverStatus.AVAILABLE, store.findDriver("D-101").getStatus());

        assertThrows(IllegalStateException.class, () -> service.cancelOrder(manager, "ORD-0002"));
    }
}
