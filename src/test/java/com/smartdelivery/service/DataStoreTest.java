
package com.smartdelivery.service;

import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.MenuItem;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Restaurant;
import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DataStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void constructorCreatesDefaultData() {
        DataStore store = new DataStore(tempDir);

        assertNotNull(store);
        assertEquals(2, store.users.size());
        assertEquals(5, store.restaurants.size());
        assertEquals(6, store.drivers.size());
    }

    @Test
    void constructorLoadsPreviouslySavedData() {
        DataStore first = new DataStore(tempDir);
        DataStore second = new DataStore(tempDir);

        assertEquals(first.users.size(), second.users.size());
        assertEquals(first.restaurants.size(), second.restaurants.size());
        assertEquals(first.drivers.size(), second.drivers.size());
    }

    @Test
    void getDataDirReturnsConfiguredDirectory() {
        DataStore store = new DataStore(tempDir);
        assertEquals(tempDir, store.getDataDir());
    }

    @Test
    void findRestaurantIgnoresCaseAndWhitespace() {
        DataStore store = new DataStore(tempDir);
        assertEquals("Italian House",
                store.findRestaurant("  italian house  ").getName());
    }

    @Test
    void findRestaurantThrowsWhenMissing() {
        DataStore store = new DataStore(tempDir);
        assertThrows(IllegalArgumentException.class,
                () -> store.findRestaurant("Unknown Restaurant"));
    }

    @Test
    void findRestaurantHandlesNull() {
        DataStore store = new DataStore(tempDir);
        assertThrows(IllegalArgumentException.class,
                () -> store.findRestaurant(null));
    }

    @Test
    void findMenuItemIgnoresCaseAndWhitespace() {
        DataStore store = new DataStore(tempDir);
        Restaurant restaurant = store.findRestaurant("Italian House");

        assertNotNull(store.findMenuItem(restaurant, "  margherita pizza "));
    }

    @Test
    void findMenuItemThrowsWhenMissing() {
        DataStore store = new DataStore(tempDir);
        Restaurant restaurant = store.findRestaurant("Italian House");

        assertThrows(IllegalArgumentException.class,
                () -> store.findMenuItem(restaurant, "Unknown Item"));
    }

    @Test
    void findMenuItemHandlesNull() {
        DataStore store = new DataStore(tempDir);
        Restaurant restaurant = store.findRestaurant("Italian House");

        assertThrows(IllegalArgumentException.class,
                () -> store.findMenuItem(restaurant, null));
    }

    @Test
    void profileForCreatesDefaultProfile() {
        DataStore store = new DataStore(tempDir);

        var profile = store.profileFor("New Restaurant");

        assertNotNull(profile);
        assertEquals(DataStore.DEFAULT_LATITUDE, profile.latitude);
        assertEquals(DataStore.DEFAULT_LONGITUDE, profile.longitude);
        assertSame(profile, store.profileFor("New Restaurant"));
    }

    @Test
    void customerNameReturnsKnownCustomerName() {
        DataStore store = new DataStore(tempDir);
        assertEquals("Test Customer", store.customerName("customer"));
    }

    @Test
    void customerNameReturnsUsernameWhenUnknown() {
        DataStore store = new DataStore(tempDir);
        assertEquals("unknown", store.customerName("unknown"));
    }

    @Test
    void findOrderReturnsMatchingOrder() {
        DataStore store = new DataStore(tempDir);
        OrderRecord record = new OrderRecord();
        record.setId("ORD-0001");
        store.orders.add(record);

        assertSame(record, store.findOrder("ORD-0001"));
    }

    @Test
    void findOrderThrowsWhenIdDoesNotExist() {
        DataStore store = new DataStore(tempDir);

        assertThrows(IllegalArgumentException.class,
                () -> store.findOrder("ORD-9999"));
    }

    @Test
    void findOrderSkipsRecordsWithNullIds() {
        DataStore store = new DataStore(tempDir);
        store.orders.add(new OrderRecord());

        assertThrows(IllegalArgumentException.class,
                () -> store.findOrder("ORD-0001"));
    }

    @Test
    void findDriverReturnsMatchingDriver() {
        DataStore store = new DataStore(tempDir);
        Driver driver = store.drivers.get(0);

        assertSame(driver, store.findDriver(driver.getId()));
    }

    @Test
    void findDriverThrowsWhenMissing() {
        DataStore store = new DataStore(tempDir);

        assertThrows(IllegalArgumentException.class,
                () -> store.findDriver("UNKNOWN"));
    }

    @Test
    void nextOrderIdStartsAtOne() {
        DataStore store = new DataStore(tempDir);
        assertEquals("ORD-0001", store.nextOrderId());
    }

    @Test
    void nextOrderIdUsesHighestValidNumber() {
        DataStore store = new DataStore(tempDir);

        OrderRecord first = new OrderRecord();
        first.setId("ORD-0003");

        OrderRecord second = new OrderRecord();
        second.setId("ORD-0012");

        store.orders.add(first);
        store.orders.add(second);

        assertEquals("ORD-0013", store.nextOrderId());
    }

    @Test
    void nextOrderIdIgnoresInvalidAndNullIds() {
        DataStore store = new DataStore(tempDir);

        OrderRecord invalid = new OrderRecord();
        invalid.setId("ORD-ABC");

        OrderRecord unrelated = new OrderRecord();
        unrelated.setId("OLD-100");

        OrderRecord missing = new OrderRecord();

        store.orders.add(invalid);
        store.orders.add(unrelated);
        store.orders.add(missing);

        assertEquals("ORD-0001", store.nextOrderId());
    }

    @Test
    void syncDriverStatusesMarksUnassignedDriversAvailable() {
        DataStore store = new DataStore(tempDir);

        store.syncDriverStatuses();

        for (Driver driver : store.drivers) {
            assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        }
    }

    @Test
    void syncDriverStatusesMarksDriverWithActiveOrderBusy() {
        DataStore store = new DataStore(tempDir);
        Driver driver = store.drivers.get(0);

        OrderRecord record = new OrderRecord();
        record.setAssignedDriverId(driver.getId());
        record.setStatus(OrderStatus.PENDING.name());
        store.orders.add(record);

        store.syncDriverStatuses();

        assertEquals(DriverStatus.BUSY, driver.getStatus());
    }

    @Test
    void syncDriverStatusesKeepsDriverAvailableForFinishedOrder() {
        DataStore store = new DataStore(tempDir);
        Driver driver = store.drivers.get(0);

        OrderRecord delivered = new OrderRecord();
        delivered.setAssignedDriverId(driver.getId());
        delivered.setStatus(OrderStatus.DELIVERED.name());
        store.orders.add(delivered);

        store.syncDriverStatuses();

        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
    }

    @Test
    void isFinishedRecognizesDeliveredAndCancelledOrders() {
        OrderRecord delivered = new OrderRecord();
        delivered.setStatus(OrderStatus.DELIVERED.name());

        OrderRecord cancelled = new OrderRecord();
        cancelled.setStatus(OrderStatus.CANCELLED.name());

        OrderRecord pending = new OrderRecord();
        pending.setStatus(OrderStatus.PENDING.name());

        assertTrue(DataStore.isFinished(delivered));
        assertTrue(DataStore.isFinished(cancelled));
        assertFalse(DataStore.isFinished(pending));
    }

    @Test
    void saveOrdersPersistsOrders() {
        DataStore store = new DataStore(tempDir);

        OrderRecord record = new OrderRecord();
        record.setId("ORD-0042");
        store.orders.add(record);

        assertDoesNotThrow(store::saveOrders);

        DataStore reloaded = new DataStore(tempDir);
        assertNotNull(reloaded.findOrder("ORD-0042"));
    }

    @Test
    void upgradeLegacyOrdersAssignsMissingOrderId() {
        DataStore first = new DataStore(tempDir);

        OrderRecord legacy = new OrderRecord();
        legacy.setStatus(OrderStatus.PENDING.name());
        first.orders.add(legacy);
        first.saveOrders();

        DataStore reloaded = new DataStore(tempDir);

        assertEquals(1, reloaded.orders.size());
        assertEquals("ORD-0001", reloaded.orders.get(0).getId());
    }

    @Test
    void orderServiceAndAuthorizationAreInitialized() {
        DataStore store = new DataStore(tempDir);

        assertNotNull(store.orderService());
        assertNotNull(store.authorization());
    }

    @Test
    void describeReturnsRestaurantInformation() {
        DataStore store = new DataStore(tempDir);
        Restaurant restaurant = store.findRestaurant("Italian House");

        RestaurantInfo info = store.describe(restaurant);

        assertNotNull(info);
        assertEquals(FoodCategory.PASTA, info.category());
        assertEquals(List.of("Nablus"), info.deliveryAreas());
    }

    @Test
    void findOrderThrowsWhenOtherOrdersExistWithNonMatchingIds() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        OrderRecord existing = new OrderRecord();
        existing.setId("ORD-0001");
        store.orders.add(existing);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> store.findOrder("ORD-0002"));
        assertTrue(ex.getMessage().contains("ORD-0002"));
    }

    @Test
    void readErrorThrowsStorageExceptionWhenDataFileContainsInvalidJson() throws IOException {
        ServiceTestHelper.prepareDataDir(tempDir);
        Files.writeString(tempDir.resolve("orders.json"), "{ broken json");

        StorageException ex = assertThrows(StorageException.class,
                () -> new DataStore(tempDir));
        assertEquals("Could not load system data", ex.getMessage());
        assertInstanceOf(IOException.class, ex.getCause());
    }

    @Test
    void writeErrorThrowsStorageExceptionWhenSaveFails() throws IOException {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        Path ordersDir = tempDir.resolve("orders.json");
        Files.deleteIfExists(ordersDir);
        Files.createDirectories(ordersDir);
        Files.writeString(ordersDir.resolve("blocker.txt"), "lock");

        StorageException ex = assertThrows(StorageException.class, store::saveOrders);
        assertEquals("Could not save system data", ex.getMessage());
        assertInstanceOf(IOException.class, ex.getCause());
    }

    @Test
    void saveUsersRestaurantsAndDriversPersistAcrossReloads() {
        DataStore store = ServiceTestHelper.newStore(tempDir);

        User extra = User.restore("Extra Customer", "extra", "hash", "salt", Role.CUSTOMER);
        store.users.add(extra);
        store.saveUsers();

        Restaurant added = new Restaurant("Taco Place", true, 15.0, Set.of("Nablus", "Ramallah"));
        added.addMenuItem(new MenuItem("Taco", 12.0, true, 0.2));
        store.restaurants.add(added);
        store.profileFor("Taco Place").cuisine = "Mexican";
        store.saveRestaurants();

        store.drivers.get(0).setStatus(DriverStatus.BUSY);
        store.saveDrivers();

        DataStore reloaded = new DataStore(tempDir);
        assertEquals("Extra Customer", reloaded.customerName("extra"));
        assertEquals("Taco Place", reloaded.findRestaurant("Taco Place").getName());
        assertEquals("Mexican", reloaded.profileFor("Taco Place").cuisine);
        assertEquals(6, reloaded.drivers.size());
        assertEquals(DriverStatus.AVAILABLE, reloaded.drivers.get(0).getStatus());
    }

    @Test
    void upgradeLegacyOrdersPreservesNumberedOrdersAndIncrementsFromMax() {
        DataStore store = ServiceTestHelper.newStore(tempDir);

        OrderRecord numbered = new OrderRecord();
        numbered.setId("ORD-0005");
        numbered.setStatus(OrderStatus.DELIVERED.name());

        OrderRecord legacy = new OrderRecord();
        legacy.setStatus(OrderStatus.PENDING.name());

        store.orders.add(numbered);
        store.orders.add(legacy);
        store.saveOrders();

        DataStore reloaded = new DataStore(tempDir);
        assertEquals("ORD-0005", reloaded.orders.get(0).getId());
        assertEquals("ORD-0006", reloaded.orders.get(1).getId());
    }

    @Test
    void syncDriverStatusesHandlesActiveCancelledAndDeliveredOrders() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        Driver d1 = store.drivers.get(0);
        Driver d2 = store.drivers.get(1);
        Driver d3 = store.drivers.get(2);

        OrderRecord active = new OrderRecord();
        active.setId("ORD-0001");
        active.setAssignedDriverId(d1.getId());
        active.setStatus(OrderStatus.OUT_FOR_DELIVERY.name());

        OrderRecord cancelled = new OrderRecord();
        cancelled.setId("ORD-0002");
        cancelled.setAssignedDriverId(d2.getId());
        cancelled.setStatus(OrderStatus.CANCELLED.name());

        OrderRecord unassigned = new OrderRecord();
        unassigned.setId("ORD-0003");
        unassigned.setStatus(OrderStatus.PENDING.name());

        store.orders.add(active);
        store.orders.add(cancelled);
        store.orders.add(unassigned);

        store.syncDriverStatuses();

        assertEquals(DriverStatus.BUSY, store.findDriver(d1.getId()).getStatus());
        assertEquals(DriverStatus.AVAILABLE, store.findDriver(d2.getId()).getStatus());
        assertEquals(DriverStatus.AVAILABLE, store.findDriver(d3.getId()).getStatus());
    }

    @Test
    void describeDetectsCategoryFromNameMenuMajorityAndExplicitItemCategory() {
        DataStore store = ServiceTestHelper.newStore(tempDir);

        Restaurant named = new Restaurant("Burger Kingdom", true, 10.0, Set.of("Ramallah", "Nablus"));
        named.addMenuItem(new MenuItem("House Special", 20.0, true));
        store.profileFor("Burger Kingdom").cuisine = "Fusion";
        store.profileFor("Burger Kingdom").itemCategories.put("House Special", FoodCategory.GRILL.name());

        RestaurantInfo namedInfo = store.describe(named);
        assertEquals(FoodCategory.BURGER, namedInfo.category());
        assertEquals(List.of("Nablus", "Ramallah"), namedInfo.deliveryAreas());
        assertEquals(FoodCategory.GRILL, namedInfo.menu().get(0).category());

        Restaurant byItems = new Restaurant("Al Diwan", true, 10.0, Set.of("Nablus"));
        byItems.addMenuItem(new MenuItem("Mystery 1", 10.0, true));
        byItems.addMenuItem(new MenuItem("Mystery 2", 10.0, true));
        byItems.addMenuItem(new MenuItem("Mystery 3", 10.0, true));
        byItems.addMenuItem(new MenuItem("Garden Salad", 15.0, true));
        byItems.addMenuItem(new MenuItem("Caesar Salad", 18.0, true));
        byItems.addMenuItem(new MenuItem("Fresh Juice", 8.0, true));
        store.profileFor("Al Diwan").cuisine = "Local";

        RestaurantInfo byItemsInfo = store.describe(byItems);
        assertEquals(FoodCategory.SALAD, byItemsInfo.category());

        Restaurant unknown = new Restaurant("Mystery Kitchen", true, 10.0, Set.of("Nablus"));
        unknown.addMenuItem(new MenuItem("Daily Dish", 12.0, true));
        RestaurantInfo unknownInfo = store.describe(unknown);
        assertEquals(FoodCategory.OTHER, unknownInfo.category());
    }
}
