package com.smartdelivery.service;

import com.smartdelivery.domain.Order;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Payment;
import com.smartdelivery.domain.PaymentMethod;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Manager operations on payments. Payment rules (no payment for a cancelled
 * order, one payment per order, amount equal to the order total) are enforced
 * by the existing {@link OrderService} and {@link Order}.
 */
public class PaymentManagementService {

    private final DataStore store;
    private final ManagerOrderService orderService;

    PaymentManagementService(DataStore store, ManagerOrderService orderService) {
        this.store = store;
        this.orderService = orderService;
    }

    /**
     * Lists orders with their payment information, newest first.
     *
     * @param filter which orders to show; null shows all
     * @param text   optional search text
     */
    public List<OrderSummary> listPayments(User actor, PaymentFilter filter,
                                           String text) {
        store.authorization().requireManager(actor);

        List<OrderSummary> result = new ArrayList<>();

        for (OrderSummary order : orderService.search(
                new OrderFilter(text, null, null, null))) {

            if (filter == PaymentFilter.PAID && !order.paid()) {
                continue;
            }

            if (filter == PaymentFilter.UNPAID
                    && (order.paid() || order.status() == OrderStatus.CANCELLED)) {
                continue;
            }

            result.add(order);
        }

        return result;
    }

    /**
     * Records a cash payment for the full order total.
     *
     * @throws IllegalStateException if the order is cancelled or already paid
     */
    public OrderSummary recordCashPayment(User actor, String orderId) {
        store.authorization().requireManager(actor);

        OrderRecord record = store.findOrder(orderId);
        Order order = OrderMapper.toDomain(record);

        // Rejects cancelled orders and a second payment.
        Payment payment = store.orderService()
                .processPayment(order, PaymentMethod.CASH);

        record.setPaymentMethod(payment.getMethod().name());
        record.setPaymentStatus(payment.getStatus().name());
        record.setPaymentAmount(payment.getAmount());
        record.setPaidAt(LocalDateTime.now().withNano(0).toString());
        store.saveOrders();

        return OrderMapper.toSummary(record, store);
    }
}
