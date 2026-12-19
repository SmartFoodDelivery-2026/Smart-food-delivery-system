package com.smartdelivery.service;

import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.PaymentMethod;
import com.smartdelivery.persistence.OrderItemRecord;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderMapperTest {

    @TempDir
    Path tempDir;

    @Test
    void toDomainRebuildsOrderWithWeightedAndWeightlessItemsAndReplayStatus() {
        OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.DELIVERED.name());
        record.setItemDetails(List.of(
                new OrderItemRecord("Pizza", 25.0, 2, 0.5, 50.0),
                new OrderItemRecord("Cola", 5.0, 1, 0.0, 5.0)
        ));
        record.setDeliveryCost(6.0);
        record.setPaymentStatus("COMPLETED");
        record.setPaymentMethod(PaymentMethod.CASH.name());
        record.setPaymentAmount(61.0);

        Order order = OrderMapper.toDomain(record);

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(2, order.getItems().size());
        assertEquals(55.0, order.getItemTotal(), 0.001);
        assertEquals(6.0, order.getDeliveryCost(), 0.001);
        assertEquals(61.0, order.getTotal(), 0.001);
        assertEquals(1.0, order.getTotalWeight(), 0.001);
        assertNotNull(order.getPayment());
        assertEquals(PaymentMethod.CASH, order.getPayment().getMethod());
        assertEquals(61.0, order.getPayment().getAmount(), 0.001);
    }

    @Test
    void toDomainSupportsAllIntermediateAndCancelledStatuses() {
        for (OrderStatus status : OrderStatus.values()) {
            OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                    "ORD-0002", "customer", "Italian House", status.name());
            Order order = OrderMapper.toDomain(record);
            assertEquals(status, order.getStatus());
            assertNull(order.getPayment());
        }
    }

    @Test
    void toDomainFallsBackToLegacySummaryItemWhenItemDetailsAreMissingOrEmpty() {
        OrderRecord withNullDetailsWithWeight = new OrderRecord(
                "customer", "Italian House", List.of("Legacy Pizza"),
                "Nablus", "Center", "Main St", null,
                30.0, 4.0, 34.0, 0.75, OrderStatus.PENDING.name());
        withNullDetailsWithWeight.setItemDetails(null);

        Order weighted = OrderMapper.toDomain(withNullDetailsWithWeight);
        assertEquals(1, weighted.getItems().size());
        assertEquals(30.0, weighted.getItemTotal(), 0.001);
        assertEquals(0.75, weighted.getTotalWeight(), 0.001);

        OrderRecord withEmptyDetailsZeroWeight = new OrderRecord(
                "customer", "Italian House", List.of("Legacy Soup"),
                "Nablus", "Center", "Main St", "",
                20.0, 2.0, 22.0, 0.0, OrderStatus.CONFIRMED.name());
        withEmptyDetailsZeroWeight.setItemDetails(List.of());
        withEmptyDetailsZeroWeight.setPaymentStatus("COMPLETED");
        withEmptyDetailsZeroWeight.setPaymentAmount(null);

        Order weightless = OrderMapper.toDomain(withEmptyDetailsZeroWeight);
        assertEquals(1, weightless.getItems().size());
        assertEquals(0.0, weightless.getTotalWeight(), 0.001);
        assertNull(weightless.getPayment());
    }

    @Test
    void distanceOfUsesExplicitDistanceOrDerivesAndClampsLegacyDistance() {
        OrderRecord explicit = new OrderRecord();
        explicit.setDistanceKm(7.5);
        assertEquals(7.5, OrderMapper.distanceOf(explicit), 0.001);

        OrderRecord derivedStandard = new OrderRecord();
        derivedStandard.setDistanceKm(0.0);
        derivedStandard.setDeliveryCost(8.0);
        derivedStandard.setExpressFee(null);
        assertEquals(4.0, OrderMapper.distanceOf(derivedStandard), 0.001);

        OrderRecord derivedExpress = new OrderRecord();
        derivedExpress.setDistanceKm(null);
        derivedExpress.setDeliveryCost(13.0);
        derivedExpress.setExpressFee(5.0);
        assertEquals(4.0, OrderMapper.distanceOf(derivedExpress), 0.001);

        OrderRecord clamped = new OrderRecord();
        clamped.setDistanceKm(null);
        clamped.setDeliveryCost(0.0);
        assertEquals(0.1, OrderMapper.distanceOf(clamped), 0.001);
    }

    @Test
    void toSummaryMapsDriverLinesAndAddressDetails() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        Driver driver = store.drivers.get(0);

        OrderRecord record = ServiceTestHelper.sampleOrderRecord(
                "ORD-0010", "customer", "Italian House", OrderStatus.READY.name());
        record.setAssignedDriverId(driver.getId());
        record.setOrderType(OrderType.EXPRESS.name());
        record.setExpressFee(5.0);
        record.setPaymentStatus("COMPLETED");
        record.setPaymentMethod("CASH");
        record.setPaidAt("2026-12-19T10:30:00");

        OrderSummary summary = OrderMapper.toSummary(record, store);

        assertEquals("ORD-0010", summary.id());
        assertEquals("Test Customer", summary.customerName());
        assertEquals(OrderType.EXPRESS, summary.type());
        assertEquals(OrderStatus.READY, summary.status());
        assertTrue(summary.paid());
        assertEquals("CASH", summary.paymentMethod());
        assertEquals(5.0, summary.expressFee(), 0.001);
        assertEquals(driver.getId(), summary.driverId());
        assertEquals(driver.getName(), summary.driverName());
        assertEquals("Main St, Rafidia, Nablus (Floor 2)", summary.address());
        assertEquals(1, summary.lines().size());
        assertEquals("Margherita Pizza", summary.lines().get(0).name());
        assertFalse(summary.isFinished());
    }

    @Test
    void toSummaryHandlesLegacyLinesUnknownDriverAndBlankDetails() {
        DataStore store = ServiceTestHelper.newStore(tempDir);

        OrderRecord legacy = new OrderRecord(
                "unknownUser", "Italian House", List.of("Pizza x 1 = 25.0"),
                "Nablus", "Center", "Street 1", "   ",
                25.0, 4.0, 29.0, 0.5, OrderStatus.CANCELLED.name());
        legacy.setId("ORD-0011");
        legacy.setAssignedDriverId("MISSING-DRIVER");
        legacy.setItemDetails(null);

        OrderSummary summary = OrderMapper.toSummary(legacy, store);

        assertNull(summary.driverId());
        assertNull(summary.driverName());
        assertEquals("unknownUser", summary.customerName());
        assertEquals("Street 1, Center, Nablus", summary.address());
        assertEquals(OrderType.STANDARD, summary.type());
        assertEquals(1, summary.lines().size());
        assertEquals("Pizza x 1 = 25.0", summary.lines().get(0).name());
        assertEquals(0.0, summary.lines().get(0).subtotal(), 0.001);
        assertTrue(summary.isFinished());

        OrderRecord emptyAll = new OrderRecord(
                "customer", "Italian House", null,
                "Nablus", "Center", "Street 1", null,
                25.0, 4.0, 29.0, 0.5, OrderStatus.DELIVERED.name());
        emptyAll.setId("ORD-0012");
        emptyAll.setItemDetails(List.of());
        OrderSummary emptySummary = OrderMapper.toSummary(emptyAll, store);
        assertTrue(emptySummary.lines().isEmpty());
        assertEquals("Street 1, Center, Nablus", emptySummary.address());
        assertTrue(emptySummary.isFinished());
    }
}
