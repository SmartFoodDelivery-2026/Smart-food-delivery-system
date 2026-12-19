package com.smartdelivery.service;

import java.nio.file.Path;

/**
 * Creates and exposes all application services over one data folder. The user
 * interface talks only to this class and the services it returns.
 */
public class AppServices {

    private final DataStore store;
    private final AccountService accounts;
    private final CustomerService customer;
    private final DashboardService dashboard;
    private final ManagerRestaurantService restaurants;
    private final ManagerOrderService orders;
    private final DriverManagementService drivers;
    private final PaymentManagementService payments;

    /**
     * Opens the system data in the given folder.
     *
     * @param dataDir the folder that holds the JSON data files
     * @throws StorageException if the data cannot be read or created
     */
    public AppServices(Path dataDir) {
        this.store = new DataStore(dataDir);
        this.accounts = new AccountService(store);
        this.customer = new CustomerService(store);
        this.dashboard = new DashboardService(store);
        this.restaurants = new ManagerRestaurantService(store);
        this.orders = new ManagerOrderService(store);
        this.drivers = new DriverManagementService(store);
        this.payments = new PaymentManagementService(store, orders);
    }

    public AccountService accounts() {
        return accounts;
    }

    public CustomerService customer() {
        return customer;
    }

    public DashboardService dashboard() {
        return dashboard;
    }

    public ManagerRestaurantService restaurants() {
        return restaurants;
    }

    public ManagerOrderService orders() {
        return orders;
    }

    public DriverManagementService drivers() {
        return drivers;
    }

    public PaymentManagementService payments() {
        return payments;
    }
}
