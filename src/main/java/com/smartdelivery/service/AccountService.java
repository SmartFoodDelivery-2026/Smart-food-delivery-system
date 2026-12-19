package com.smartdelivery.service;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;

/**
 * Login and customer registration.
 */
public class AccountService {

    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 30;
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final DataStore store;
    private final AuthService authService;

    AccountService(DataStore store) {
        this.store = store;
        this.authService = new AuthService(store.users);
    }

    /**
     * Logs a user in.
     *
     * @param username the username
     * @param password the password
     * @return the authenticated user
     * @throws IllegalArgumentException if the credentials are wrong
     */
    public User login(String username, String password) {
        String name = username == null ? "" : username.strip();

        return authService.authenticate(name, password);
    }

    /**
     * Creates a new customer account.
     *
     * @param name     the customer's display name
     * @param username the login name; letters, digits, dot, dash, underscore
     * @param password the password; at least six characters
     * @return the new customer
     * @throws IllegalArgumentException if a value is invalid or the username
     *                                  is already taken
     */
    public User registerCustomer(String name, String username, String password) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Please enter your name");
        }

        String cleanUsername = username == null ? "" : username.strip();

        if (cleanUsername.length() < MIN_USERNAME_LENGTH
                || cleanUsername.length() > MAX_USERNAME_LENGTH
                || !cleanUsername.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException(
                    "Username must be 3-30 characters: letters, digits, . _ -");
        }

        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least 6 characters");
        }

        for (User existing : store.users) {
            if (existing.getUsername().equalsIgnoreCase(cleanUsername)) {
                throw new IllegalArgumentException("That username is already taken");
            }
        }

        User customer = new User(name.strip(), cleanUsername, password, Role.CUSTOMER);
        store.users.add(customer);

        try {
            store.saveUsers();
        } catch (StorageException e) {
            store.users.remove(customer);
            throw e;
        }

        return customer;
    }
}
