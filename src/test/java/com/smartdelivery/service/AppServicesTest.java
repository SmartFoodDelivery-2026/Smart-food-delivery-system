package com.smartdelivery.service;

import com.smartdelivery.strategy.FastestDriverStrategy;
import com.smartdelivery.strategy.NearestDriverStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppServicesTest {

    @TempDir
    Path tempDir;

    @Test
    void initializesAllApplicationServices() {
        AppServices services = ServiceTestHelper.newServices(tempDir);

        assertNotNull(services.accounts());
        assertNotNull(services.customer());
        assertNotNull(services.dashboard());
        assertNotNull(services.restaurants());
        assertNotNull(services.orders());
        assertNotNull(services.drivers());
        assertNotNull(services.payments());
    }

    @Test
    void throwsStorageExceptionWhenDataDirectoryCannotBeRead() throws IOException {
        ServiceTestHelper.prepareDataDir(tempDir);
        Files.writeString(tempDir.resolve("users.json"), "not valid json");

        assertThrows(StorageException.class, () -> new AppServices(tempDir));
    }

    @Test
    void serviceEnumsAndFiltersExposeExpectedMetadata() {
        assertEquals("Standard", OrderType.STANDARD.getLabel());
        assertEquals("Express", OrderType.EXPRESS.getLabel());
        assertEquals("Scheduled", OrderType.SCHEDULED.getLabel());
        assertEquals(OrderType.STANDARD, OrderType.fromName(null));
        assertEquals(OrderType.STANDARD, OrderType.fromName("UNKNOWN"));
        assertEquals(OrderType.EXPRESS, OrderType.fromName("EXPRESS"));
        assertEquals(OrderType.SCHEDULED, OrderType.fromName("SCHEDULED"));

        assertEquals("All orders", PaymentFilter.ALL.getLabel());
        assertEquals("Paid", PaymentFilter.PAID.getLabel());
        assertEquals("Unpaid", PaymentFilter.UNPAID.getLabel());

        assertEquals("Nearest to restaurant", DriverSelectionMode.NEAREST.getLabel());
        assertEquals("Fastest delivery time", DriverSelectionMode.FASTEST.getLabel());
        assertInstanceOf(NearestDriverStrategy.class, DriverSelectionMode.NEAREST.createStrategy());
        assertInstanceOf(FastestDriverStrategy.class, DriverSelectionMode.FASTEST.createStrategy());

        OrderFilter empty = OrderFilter.none();
        assertNull(empty.text());
        assertNull(empty.status());
        assertNull(empty.type());
        assertNull(empty.paid());
    }
}
