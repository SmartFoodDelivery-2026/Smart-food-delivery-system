package com.smartdelivery.service;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaymentManagementServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void enforcesManagerAccessOnAllMethods() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        PaymentManagementService service = new PaymentManagementService(store, new ManagerOrderService(store));
        User customer = ServiceTestHelper.defaultCustomer(store);

        for (User actor : new User[] {null, customer}) {
            assertThrows(AccessDeniedException.class,
                    () -> service.listPayments(actor, PaymentFilter.ALL, null));
            assertThrows(AccessDeniedException.class,
                    () -> service.recordCashPayment(actor, "ORD-0001"));
        }
    }

    @Test
    void listPaymentsFiltersAllPaidUnpaidExcludingCancelledAndByText() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        PaymentManagementService service = new PaymentManagementService(store, new ManagerOrderService(store));
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord unpaid = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());

        OrderRecord paid = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Burger Station", OrderStatus.DELIVERED.name());
        paid.setPaymentStatus("COMPLETED");
        paid.setPaymentMethod("CASH");
        paid.setPaymentAmount(56.0);
        paid.setPaidAt("2026-12-19T11:00:00");

        OrderRecord cancelled = ServiceTestHelper.sampleOrderRecord(
                "ORD-0003", "customer", "Green Bowl", OrderStatus.CANCELLED.name());

        store.orders.add(unpaid);
        store.orders.add(paid);
        store.orders.add(cancelled);

        assertEquals(3, service.listPayments(manager, PaymentFilter.ALL, null).size());
        assertEquals(3, service.listPayments(manager, null, null).size());

        List<OrderSummary> paidList = service.listPayments(manager, PaymentFilter.PAID, null);
        assertEquals(1, paidList.size());
        assertEquals("ORD-0002", paidList.get(0).id());

        List<OrderSummary> unpaidList = service.listPayments(manager, PaymentFilter.UNPAID, null);
        assertEquals(1, unpaidList.size());
        assertEquals("ORD-0001", unpaidList.get(0).id());

        assertEquals(1, service.listPayments(manager, PaymentFilter.ALL, "burger").size());
    }

    @Test
    void recordCashPaymentPersistsPaymentAndRejectsDuplicateOrCancelledOrders() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        PaymentManagementService service = new PaymentManagementService(store, new ManagerOrderService(store));
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord unpaid = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.CONFIRMED.name());
        OrderRecord cancelled = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Italian House", OrderStatus.CANCELLED.name());
        store.orders.add(unpaid);
        store.orders.add(cancelled);
        store.saveOrders();

        OrderSummary paidSummary = service.recordCashPayment(manager, "ORD-0001");
        assertTrue(paidSummary.paid());
        assertEquals("CASH", paidSummary.paymentMethod());
        assertNotNull(paidSummary.paidAt());

        DataStore reloaded = new DataStore(tempDir);
        OrderRecord persisted = reloaded.findOrder("ORD-0001");
        assertEquals("COMPLETED", persisted.getPaymentStatus());
        assertEquals(56.0, persisted.getPaymentAmount(), 0.001);

        assertThrows(IllegalStateException.class, () -> service.recordCashPayment(manager, "ORD-0001"));
        assertThrows(IllegalStateException.class, () -> service.recordCashPayment(manager, "ORD-0002"));
        assertThrows(IllegalArgumentException.class, () -> service.recordCashPayment(manager, "ORD-9999"));
    }
}
