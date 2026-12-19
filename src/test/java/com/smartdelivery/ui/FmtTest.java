package com.smartdelivery.ui;

import com.smartdelivery.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FmtTest {

    @Test
    void formatsMoneyNumbersAndWeights() {
        assertEquals("NIS 0.00", Fmt.money(0));
        assertEquals("NIS 25.50", Fmt.money(25.5));

        assertEquals("5", Fmt.number(5.0));
        assertEquals("5.25", Fmt.number(5.25));

        assertEquals("-", Fmt.weight(0));
        assertEquals("-", Fmt.weight(-0.5));
        assertEquals("0.45 kg", Fmt.weight(0.45));
    }

    @Test
    void formatsIsoDatesAndFallsBackOnBlankOrInvalidInput() {
        assertEquals("-", Fmt.dateTime(null));
        assertEquals("-", Fmt.dateTime("   "));
        assertEquals("not-a-date", Fmt.dateTime("not-a-date"));
        assertEquals("19 Dec 2026, 14:30", Fmt.dateTime("2026-12-19T14:30:00"));
    }

    @Test
    void formatsEveryOrderStatusAndStyleClass() {
        assertEquals("Pending", Fmt.status(OrderStatus.PENDING));
        assertEquals("Confirmed", Fmt.status(OrderStatus.CONFIRMED));
        assertEquals("Preparing", Fmt.status(OrderStatus.PREPARING));
        assertEquals("Ready", Fmt.status(OrderStatus.READY));
        assertEquals("Out for delivery", Fmt.status(OrderStatus.OUT_FOR_DELIVERY));
        assertEquals("Delivered", Fmt.status(OrderStatus.DELIVERED));
        assertEquals("Cancelled", Fmt.status(OrderStatus.CANCELLED));

        assertEquals("badge-pending", Fmt.statusStyle(OrderStatus.PENDING));
        assertEquals("badge-confirmed", Fmt.statusStyle(OrderStatus.CONFIRMED));
        assertEquals("badge-preparing", Fmt.statusStyle(OrderStatus.PREPARING));
        assertEquals("badge-ready", Fmt.statusStyle(OrderStatus.READY));
        assertEquals("badge-out", Fmt.statusStyle(OrderStatus.OUT_FOR_DELIVERY));
        assertEquals("badge-delivered", Fmt.statusStyle(OrderStatus.DELIVERED));
        assertEquals("badge-cancelled", Fmt.statusStyle(OrderStatus.CANCELLED));
    }
}
