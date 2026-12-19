package com.smartdelivery.service;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;

import java.util.List;

/**
 * Role-based access control for the service layer.
 *
 * <p>Every operation that is restricted to a role calls one of the
 * {@code require...} methods first. The acting user is checked against the
 * registered users, so a user object that was not loaded from the system's
 * user list is rejected even if it claims the right role.</p>
 */
public class AuthorizationService {

    private final List<User> registeredUsers;

    public AuthorizationService(List<User> registeredUsers) {
        this.registeredUsers = registeredUsers;
    }

    public void requireManager(User actor) {
        require(actor, Role.MANAGER, "Manager access is required");
    }

    public void requireCustomer(User actor) {
        require(actor, Role.CUSTOMER, "Customer access is required");
    }

    private void require(User actor, Role role, String message) {
        if (actor == null) {
            throw new AccessDeniedException("You must be logged in");
        }

        if (actor.getRole() != role || !isRegistered(actor)) {
            throw new AccessDeniedException(message);
        }
    }

    private boolean isRegistered(User actor) {
        for (User user : registeredUsers) {
            if (user.getUsername().equals(actor.getUsername())
                    && user.getRole() == actor.getRole()
                    && user.getPasswordHash().equals(actor.getPasswordHash())) {
                return true;
            }
        }

        return false;
    }
}
