package com.smartdelivery.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    @Test
    void createsPendingPaymentAndTransitionsToCompletedOrFailed() {
        Payment completed = new Payment(45.5, PaymentMethod.CASH);
        assertEquals(45.5, completed.getAmount(), 0.001);
        assertEquals(PaymentMethod.CASH, completed.getMethod());
        assertEquals(PaymentStatus.PENDING, completed.getStatus());

        completed.completePayment();
        assertEquals(PaymentStatus.COMPLETED, completed.getStatus());
        assertThrows(IllegalStateException.class, completed::completePayment);
        assertThrows(IllegalStateException.class, completed::failPayment);

        Payment failed = new Payment(20.0, PaymentMethod.CASH);
        failed.failPayment();
        assertEquals(PaymentStatus.FAILED, failed.getStatus());
        assertThrows(IllegalStateException.class, failed::failPayment);
        assertThrows(IllegalStateException.class, failed::completePayment);
    }

    @Test
    void rejectsInvalidAmountOrNullMethod() {
        assertThrows(IllegalArgumentException.class, () -> new Payment(0, PaymentMethod.CASH));
        assertThrows(IllegalArgumentException.class, () -> new Payment(-1, PaymentMethod.CASH));
        assertThrows(IllegalArgumentException.class, () -> new Payment(Double.NaN, PaymentMethod.CASH));
        assertThrows(IllegalArgumentException.class, () -> new Payment(Double.POSITIVE_INFINITY, PaymentMethod.CASH));
        assertThrows(IllegalArgumentException.class, () -> new Payment(10, null));
    }
}
