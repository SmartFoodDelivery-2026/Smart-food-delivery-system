package com.smartdelivery.service;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void loginStripsUsernameWhitespaceAndRejectsInvalidCredentials() {
        AppServices services = ServiceTestHelper.newServices(tempDir);

        User loggedIn = services.accounts().login("  customer  ", "customer123");
        assertEquals("customer", loggedIn.getUsername());
        assertEquals(Role.CUSTOMER, loggedIn.getRole());

        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().login(null, "customer123"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().login("customer", "wrong"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().login("missing", "customer123"));
    }

    @Test
    void registerCustomerValidatesAndPersistsNewCustomer() {
        AppServices services = ServiceTestHelper.newServices(tempDir);

        User created = services.accounts().registerCustomer(
                "  Layla Ahmad  ", "  layla.a_1-2 ", "secret123");

        assertEquals("Layla Ahmad", created.getName());
        assertEquals("layla.a_1-2", created.getUsername());
        assertEquals(Role.CUSTOMER, created.getRole());

        AppServices reloaded = new AppServices(tempDir);
        User loggedIn = reloaded.accounts().login("layla.a_1-2", "secret123");
        assertEquals("Layla Ahmad", loggedIn.getName());
    }

    @Test
    void registerCustomerAcceptsMinimumAndMaximumUsernameLengthBoundaries() {
        AppServices services = ServiceTestHelper.newServices(tempDir);

        User minLen = services.accounts().registerCustomer("Min", "abc", "123456");
        assertEquals("abc", minLen.getUsername());

        String thirtyChars = "a".repeat(30);
        User maxLen = services.accounts().registerCustomer("Max", thirtyChars, "123456");
        assertEquals(thirtyChars, maxLen.getUsername());
    }

    @Test
    void registerCustomerRejectsInvalidInputsAndDuplicates() {
        AppServices services = ServiceTestHelper.newServices(tempDir);

        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer(null, "valid1", "123456"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("   ", "valid1", "123456"));

        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", null, "123456"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", "ab", "123456"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", "a".repeat(31), "123456"));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", "bad user!", "123456"));

        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", "valid2", null));
        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Name", "valid2", "12345"));

        assertThrows(IllegalArgumentException.class,
                () -> services.accounts().registerCustomer("Dup", "CUSTOMER", "123456"));
    }

    @Test
    void registerCustomerRollsBackUserWhenSaveFails() throws IOException {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        AccountService accountService = new AccountService(store);
        int initialCount = store.users.size();

        Path usersDir = tempDir.resolve("users.json");
        Files.deleteIfExists(usersDir);
        Files.createDirectories(usersDir);
        Files.writeString(usersDir.resolve("lock.txt"), "lock");

        assertThrows(StorageException.class,
                () -> accountService.registerCustomer("Sami", "sami99", "123456"));
        assertEquals(initialCount, store.users.size());
    }
}
