package com.smartdelivery.service;

/**
 * The price of an order before it is placed. When {@code valid} is false,
 * {@code problem} explains which rule the order breaks.
 */
public record OrderQuote(boolean valid, String problem, double foodTotal,
                         double deliveryCost, double expressFee, double total,
                         double totalWeight, double minimumOrder) {
}
