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

class DriverManagementServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void enforcesManagerAccessOnAllMethods() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DriverManagementService service = new DriverManagementService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);

        for (User actor : new User[] {null, customer}) {
            assertThrows(AccessDeniedException.class, () -> service.listDrivers(actor));
            assertThrows(AccessDeniedException.class, () -> service.eligibleDrivers(actor, "ORD-0001"));
            assertThrows(AccessDeniedException.class, () -> service.assignDriver(actor, "ORD-0001", "D-101"));
            assertThrows(AccessDeniedException.class, () -> service.reassignDriver(actor, "ORD-0001", "D-102"));
            assertThrows(AccessDeniedException.class, () -> service.assignSmart(actor, "ORD-0001", DriverSelectionMode.NEAREST));
        }
    }

    @Test
    void listDriversIncludesActiveOrderIdsOnlyAndEligibleDriversRespectsVehicleLimits() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DriverManagementService service = new DriverManagementService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord activeLong = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.READY.name());
        activeLong.setDistanceKm(10.0); // exceeds D-101 bicycle max distance of 4 km
        activeLong.setAssignedDriverId("D-102");

        OrderRecord finished = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Italian House", OrderStatus.DELIVERED.name());
        finished.setAssignedDriverId("D-102");

        OrderRecord otherAssigned = ServiceTestHelper.sampleOrderRecord(
                "ORD-0003", "customer", "Italian House", OrderStatus.CONFIRMED.name());
        otherAssigned.setAssignedDriverId("D-103");

        store.orders.add(activeLong);
        store.orders.add(finished);
        store.orders.add(otherAssigned);
        store.syncDriverStatuses();

        List<DriverSummary> all = service.listDrivers(manager);
        assertEquals(6, all.size());
        DriverSummary lina = all.stream().filter(d -> d.id().equals("D-102")).findFirst().orElseThrow();
        assertEquals(DriverStatus.BUSY, lina.status());
        assertEquals(List.of("ORD-0001"), lina.currentOrderIds());

        OrderRecord newLongOrder = ServiceTestHelper.sampleOrderRecord(
                "ORD-0004", "customer", "Italian House", OrderStatus.PENDING.name());
        newLongOrder.setDistanceKm(10.0);
        store.orders.add(newLongOrder);

        List<DriverSummary> eligible = service.eligibleDrivers(manager, "ORD-0004");
        assertFalse(eligible.stream().anyMatch(d -> d.id().equals("D-101"))); // distance > 4 km
        assertFalse(eligible.stream().anyMatch(d -> d.id().equals("D-102"))); // busy
        assertFalse(eligible.stream().anyMatch(d -> d.id().equals("D-103"))); // busy
        assertTrue(eligible.stream().anyMatch(d -> d.id().equals("D-104")));
    }

    @Test
    void assignAndReassignDriverPersistChangesAndEnforceRules() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DriverManagementService service = new DriverManagementService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        record.setDistanceKm(3.0);
        store.orders.add(record);
        store.saveOrders();

        assertThrows(IllegalStateException.class,
                () -> service.reassignDriver(manager, "ORD-0001", "D-101"));

        OrderSummary assigned = service.assignDriver(manager, "ORD-0001", "D-101");
        assertEquals("D-101", assigned.driverId());
        assertEquals(DriverStatus.BUSY, store.findDriver("D-101").getStatus());

        assertThrows(IllegalStateException.class,
                () -> service.assignDriver(manager, "ORD-0001", "D-102"));
        assertThrows(IllegalStateException.class,
                () -> service.reassignDriver(manager, "ORD-0001", "D-101"));

        OrderSummary reassigned = service.reassignDriver(manager, "ORD-0001", "D-102");
        assertEquals("D-102", reassigned.driverId());
        assertEquals(DriverStatus.AVAILABLE, store.findDriver("D-101").getStatus());
        assertEquals(DriverStatus.BUSY, store.findDriver("D-102").getStatus());

        record.setStatus(OrderStatus.OUT_FOR_DELIVERY.name());
        assertThrows(IllegalStateException.class,
                () -> service.reassignDriver(manager, "ORD-0001", "D-103"));
    }

    @Test
    void assignSmartHandlesNearestFastestReassignmentAndFailures() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        DriverManagementService service = new DriverManagementService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.READY.name());
        record.setDistanceKm(3.0);
        store.orders.add(record);
        store.saveOrders();

        assertThrows(IllegalArgumentException.class,
                () -> service.assignSmart(manager, "ORD-0001", null));

        OrderSummary nearest = service.assignSmart(manager, "ORD-0001", DriverSelectionMode.NEAREST);
        assertNotNull(nearest.driverId());
        String firstDriver = nearest.driverId();

        OrderSummary reassigned = service.assignSmart(manager, "ORD-0001", DriverSelectionMode.FASTEST);
        assertNotNull(reassigned.driverId());
        assertNotEquals(firstDriver, reassigned.driverId());
        assertEquals(DriverStatus.AVAILABLE, store.findDriver(firstDriver).getStatus());

        record.setStatus(OrderStatus.DELIVERED.name());
        assertThrows(IllegalStateException.class,
                () -> service.assignSmart(manager, "ORD-0001", DriverSelectionMode.NEAREST));

        OrderRecord tooFar = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Italian House", OrderStatus.PENDING.name());
        tooFar.setDistanceKm(500.0);
        store.orders.add(tooFar);
        store.drivers.forEach(d -> d.setStatus(DriverStatus.BUSY));
        assertThrows(IllegalStateException.class,
                () -> service.assignSmart(manager, "ORD-0002", DriverSelectionMode.NEAREST));
    }
}
