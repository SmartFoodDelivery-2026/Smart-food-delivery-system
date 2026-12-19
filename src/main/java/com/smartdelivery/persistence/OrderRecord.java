
package com.smartdelivery.persistence;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the information of a completed or placed order.
 */
public class OrderRecord {

    private String customerUsername;
    private String restaurantName;

    // Kept for compatibility with existing saved records.
    private List<String> items;

    // Structured item details.
    private List<OrderItemRecord> itemDetails = new ArrayList<>();

    private String orderType;
    private String scheduledDeliveryTime;
    private Double expressFee;

    private String city;
    private String area;
    private String street;
    private String details;

    private double foodTotal;
    private double deliveryCost;
    private double total;
    private double totalWeight;

    private String status;

    // Additional fields for GUI, manager and payment features.
    // Optional to preserve compatibility with older saved orders.
    private String id;
    private String createdAt;
    private Double distanceKm;
    private String assignedDriverId;
    private String paymentMethod;
    private String paymentStatus;
    private Double paymentAmount;
    private String paidAt;

    public OrderRecord() {
    }

    /**
     * Original constructor, preserved for backward compatibility.
     */
    public OrderRecord(
            String customerUsername,
            String restaurantName,
            List<String> items,
            String city,
            String area,
            String street,
            String details,
            double foodTotal,
            double deliveryCost,
            double total,
            double totalWeight,
            String status) {

        this.customerUsername = customerUsername;
        this.restaurantName = restaurantName;
        this.items = items;
        this.city = city;
        this.area = area;
        this.street = street;
        this.details = details;
        this.foodTotal = foodTotal;
        this.deliveryCost = deliveryCost;
        this.total = total;
        this.totalWeight = totalWeight;
        this.status = status;
    }

    public String getCustomerUsername() {
        return customerUsername;
    }

    public void setCustomerUsername(String customerUsername) {
        this.customerUsername = customerUsername;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public void setRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
    }

    public List<String> getItems() {
        return items;
    }

    public void setItems(List<String> items) {
        this.items = items;
    }

    public List<OrderItemRecord> getItemDetails() {
        return itemDetails;
    }

    public void setItemDetails(List<OrderItemRecord> itemDetails) {
        this.itemDetails = itemDetails;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    public String getScheduledDeliveryTime() {
        return scheduledDeliveryTime;
    }

    public void setScheduledDeliveryTime(String scheduledDeliveryTime) {
        this.scheduledDeliveryTime = scheduledDeliveryTime;
    }

    public Double getExpressFee() {
        return expressFee;
    }

    public void setExpressFee(Double expressFee) {
        this.expressFee = expressFee;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public double getFoodTotal() {
        return foodTotal;
    }

    public void setFoodTotal(double foodTotal) {
        this.foodTotal = foodTotal;
    }

    public double getDeliveryCost() {
        return deliveryCost;
    }

    public void setDeliveryCost(double deliveryCost) {
        this.deliveryCost = deliveryCost;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public double getTotalWeight() {
        return totalWeight;
    }

    public void setTotalWeight(double totalWeight) {
        this.totalWeight = totalWeight;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getAssignedDriverId() {
        return assignedDriverId;
    }

    public void setAssignedDriverId(String assignedDriverId) {
        this.assignedDriverId = assignedDriverId;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Double getPaymentAmount() {
        return paymentAmount;
    }

    public void setPaymentAmount(Double paymentAmount) {
        this.paymentAmount = paymentAmount;
    }

    public String getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(String paidAt) {
        this.paidAt = paidAt;
    }
}
