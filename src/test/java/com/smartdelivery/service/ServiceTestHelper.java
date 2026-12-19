package com.smartdelivery.service;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderItemRecord;
import com.smartdelivery.persistence.OrderRecord;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

/**
 * Shared fixture support for service and UI tests. Seeds one temporary data
 * directory once per JVM (avoiding repeated PBKDF2 hashing overhead) and copies
 * its JSON files into each test's isolated {@code @TempDir}.
 */
public final class ServiceTestHelper {

    private static Path templateDir;

    private ServiceTestHelper() {
    }

    public static synchronized Path prepareDataDir(Path targetDir) {
        try {
            if (templateDir == null) {
                templateDir = Files.createTempDirectory("smartdelivery-template-");
                templateDir.toFile().deleteOnExit();
                new DataStore(templateDir);
            }

            Files.createDirectories(targetDir);
            try (Stream<Path> files = Files.list(templateDir)) {
                for (Path file : files.toList()) {
                    if (Files.isRegularFile(file)) {
                        Files.copy(file, targetDir.resolve(file.getFileName()),
                                StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            return targetDir;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static DataStore newStore(Path tempDir) {
        return new DataStore(prepareDataDir(tempDir));
    }

    public static AppServices newServices(Path tempDir) {
        return new AppServices(prepareDataDir(tempDir));
    }

    public static User manager(AppServices services) {
        return services.accounts().login("manager", "manager123");
    }

    public static User customer(AppServices services) {
        return services.accounts().login("customer", "customer123");
    }

    public static User defaultManager(DataStore store) {
        return store.users.stream()
                .filter(u -> u.getRole() == Role.MANAGER)
                .findFirst()
                .orElseThrow();
    }

    public static User defaultCustomer(DataStore store) {
        return store.users.stream()
                .filter(u -> u.getRole() == Role.CUSTOMER)
                .findFirst()
                .orElseThrow();
    }

    public static OrderRecord sampleOrderRecord(String id, String customerUsername,
                                                String restaurantName, String status) {
        OrderRecord record = new OrderRecord(
                customerUsername,
                restaurantName,
                List.of("Margherita Pizza x 2 = 50.0"),
                "Nablus",
                "Rafidia",
                "Main St",
                "Floor 2",
                50.0,
                6.0,
                56.0,
                1.0,
                status
        );
        record.setId(id);
        record.setOrderType(OrderType.STANDARD.name());
        record.setDistanceKm(3.0);
        record.setCreatedAt("2026-12-19T10:00:00");
        record.setItemDetails(List.of(
                new OrderItemRecord("Margherita Pizza", 25.0, 2, 0.5, 50.0)
        ));
        return record;
    }
}
