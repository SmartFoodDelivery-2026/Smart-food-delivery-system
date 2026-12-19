package com.smartdelivery.service;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthorizationServiceTest {

    private final User manager = User.restore("Manager", "mgr", "hash1", "salt1", Role.MANAGER);
    private final User customer = User.restore("Customer", "cust", "hash2", "salt2", Role.CUSTOMER);
    private final AuthorizationService auth = new AuthorizationService(List.of(manager, customer));

    @Test
    void requireManagerAllowsRegisteredManager() {
        assertDoesNotThrow(() -> auth.requireManager(manager));
    }

    @Test
    void requireCustomerAllowsRegisteredCustomer() {
        assertDoesNotThrow(() -> auth.requireCustomer(customer));
    }

    @Test
    void rejectsNullActor() {
        AccessDeniedException mEx = assertThrows(AccessDeniedException.class,
                () -> auth.requireManager(null));
        assertEquals("You must be logged in", mEx.getMessage());

        AccessDeniedException cEx = assertThrows(AccessDeniedException.class,
                () -> auth.requireCustomer(null));
        assertEquals("You must be logged in", cEx.getMessage());
    }

    @Test
    void rejectsWrongRole() {
        AccessDeniedException mEx = assertThrows(AccessDeniedException.class,
                () -> auth.requireManager(customer));
        assertEquals("Manager access is required", mEx.getMessage());

        AccessDeniedException cEx = assertThrows(AccessDeniedException.class,
                () -> auth.requireCustomer(manager));
        assertEquals("Customer access is required", cEx.getMessage());
    }

    @Test
    void rejectsUnregisteredOrSpoofedUsers() {
        User unknown = User.restore("Fake", "unknown", "hash1", "salt1", Role.MANAGER);
        User forgedRole = User.restore("Manager", "mgr", "hash1", "salt1", Role.CUSTOMER);
        User wrongPasswordHash = User.restore("Manager", "mgr", "differentHash", "salt1", Role.MANAGER);

        assertThrows(AccessDeniedException.class, () -> auth.requireManager(unknown));
        assertThrows(AccessDeniedException.class, () -> auth.requireCustomer(forgedRole));
        assertThrows(AccessDeniedException.class, () -> auth.requireManager(wrongPasswordHash));
    }
}
