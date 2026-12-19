package com.smartdelivery.service;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.OrderStatus;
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

class ManagerRestaurantServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void enforcesManagerAccessOnAllMethods() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerRestaurantService service = new ManagerRestaurantService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);
        RestaurantForm form = new RestaurantForm("New", true, 10.0, Set.of("Nablus"),
                "Pizza", "Desc", null, 32.2, 35.2);
        MenuItemForm itemForm = new MenuItemForm("Item", 10.0, true, 0.2, FoodCategory.PIZZA);

        for (User actor : new User[] {null, customer}) {
            assertThrows(AccessDeniedException.class, () -> service.listRestaurants(actor));
            assertThrows(AccessDeniedException.class, () -> service.getRestaurant(actor, "Italian House"));
            assertThrows(AccessDeniedException.class, () -> service.addRestaurant(actor, form));
            assertThrows(AccessDeniedException.class, () -> service.updateRestaurant(actor, "Italian House", form));
            assertThrows(AccessDeniedException.class, () -> service.setRestaurantOpen(actor, "Italian House", false));
            assertThrows(AccessDeniedException.class, () -> service.importImage(actor, tempDir.resolve("a.png")));
            assertThrows(AccessDeniedException.class, () -> service.addMenuItem(actor, "Italian House", itemForm));
            assertThrows(AccessDeniedException.class, () -> service.updateMenuItem(actor, "Italian House", "Pasta Alfredo", itemForm));
            assertThrows(AccessDeniedException.class, () -> service.removeMenuItem(actor, "Italian House", "Pasta Alfredo"));
            assertThrows(AccessDeniedException.class, () -> service.setItemAvailable(actor, "Italian House", "Pasta Alfredo", false));
        }
    }

    @Test
    void listAndGetRestaurantsIncludeClosedRestaurants() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        List<RestaurantInfo> all = services.restaurants().listRestaurants(manager);
        assertEquals(5, all.size());
        assertFalse(services.restaurants().getRestaurant(manager, "Sweet Corner").open());
    }

    @Test
    void addRestaurantValidatesPersistsAndRejectsDuplicatesOrInvalidCoordinates() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        RestaurantInfo created = services.restaurants().addRestaurant(manager,
                new RestaurantForm("  Spice Hub ", true, 15.0, Set.of("Nablus", "Ramallah"),
                        "  Grill ", "  Charcoal grill  ", "   ", 32.22, 35.25));
        assertEquals("Spice Hub", created.name());
        assertEquals("Grill", created.cuisine());
        assertEquals("Charcoal grill", created.description());
        assertNull(created.imagePath());

        RestaurantInfo nullsProfile = services.restaurants().addRestaurant(manager,
                new RestaurantForm("Plain Bistro", false, 0.0, Set.of("Nablus"),
                        null, null, "/tmp/img.png", -90.0, 180.0));
        assertNull(nullsProfile.cuisine());
        assertNull(nullsProfile.description());
        assertEquals("/tmp/img.png", nullsProfile.imagePath());

        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addRestaurant(manager,
                new RestaurantForm("italian house", true, 10.0, Set.of("Nablus"),
                        null, null, null, 32.2, 35.2)));

        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addRestaurant(manager,
                new RestaurantForm(null, true, 10.0, Set.of("Nablus"),
                        null, null, null, 32.2, 35.2)));

        for (double badLat : new double[] {-90.1, 90.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> services.restaurants().addRestaurant(manager,
                    new RestaurantForm("LatTest", true, 10.0, Set.of("Nablus"),
                            null, null, null, badLat, 35.2)));
        }

        for (double badLon : new double[] {-180.1, 180.1, Double.NaN, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> services.restaurants().addRestaurant(manager,
                    new RestaurantForm("LonTest", true, 10.0, Set.of("Nablus"),
                            null, null, null, 32.2, badLon)));
        }
    }

    @Test
    void updateRestaurantRenamesLinkedOrdersAndPreservesStateOnValidationFailure() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        ManagerRestaurantService service = new ManagerRestaurantService(store);
        User manager = ServiceTestHelper.defaultManager(store);

        OrderRecord italianOrder = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        OrderRecord burgerOrder = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "customer", "Burger Station", OrderStatus.PENDING.name());
        store.orders.add(italianOrder);
        store.orders.add(burgerOrder);
        store.saveOrders();

        RestaurantInfo updatedSameName = service.updateRestaurant(manager, "Italian House",
                new RestaurantForm("Italian House", true, 25.0, Set.of("Nablus", "Jenin"),
                        "Italian", "Updated desc", null, 32.23, 35.26));
        assertEquals(25.0, updatedSameName.minOrderValue(), 0.001);
        assertEquals("Italian House", store.findOrder("ORD-0001").getRestaurantName());

        RestaurantInfo renamed = service.updateRestaurant(manager, "Italian House",
                new RestaurantForm("Roma Kitchen", false, 30.0, Set.of("Nablus"),
                        "Pasta", "New desc", "photo.png", 32.25, 35.27));
        assertEquals("Roma Kitchen", renamed.name());
        assertFalse(renamed.open());
        assertEquals("photo.png", renamed.imagePath());
        assertEquals("Roma Kitchen", store.findOrder("ORD-0001").getRestaurantName());
        assertEquals("Burger Station", store.findOrder("ORD-0002").getRestaurantName());

        assertThrows(IllegalArgumentException.class, () -> service.updateRestaurant(manager, "Roma Kitchen",
                new RestaurantForm("Burger Station", true, 10.0, Set.of("Nablus"),
                        null, null, null, 32.2, 35.2)));

        assertThrows(IllegalArgumentException.class, () -> service.updateRestaurant(manager, "Roma Kitchen",
                new RestaurantForm("  ", true, 10.0, Set.of("Nablus"),
                        null, null, null, 32.2, 35.2)));
        assertEquals("Roma Kitchen", service.getRestaurant(manager, "Roma Kitchen").name());
    }

    @Test
    void setRestaurantOpenTogglesAndPersists() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        RestaurantInfo closed = services.restaurants().setRestaurantOpen(manager, "Italian House", false);
        assertFalse(closed.open());

        AppServices reloaded = new AppServices(tempDir);
        assertFalse(reloaded.restaurants().getRestaurant(manager, "Italian House").open());
    }

    @Test
    void importImageAcceptsSupportedFormatsAndRejectsUnsupportedOrMissingFiles() throws IOException {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        for (String ext : List.of("png", "jpg", "jpeg", "gif", "PNG")) {
            Path src = tempDir.resolve("my photo." + ext);
            Files.writeString(src, "image-bytes");
            String imported = services.restaurants().importImage(manager, src);
            assertTrue(Files.exists(Path.of(imported)));
            assertTrue(imported.endsWith("." + ext));
        }

        Path badExt = tempDir.resolve("notes.txt");
        Files.writeString(badExt, "text");
        assertThrows(IllegalArgumentException.class,
                () -> services.restaurants().importImage(manager, badExt));

        Path missing = tempDir.resolve("missing.png");
        assertThrows(StorageException.class,
                () -> services.restaurants().importImage(manager, missing));
    }

    @Test
    void menuItemCrudOperationsValidateAndPersist() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        RestaurantInfo addedWeighted = services.restaurants().addMenuItem(manager, "Italian House",
                new MenuItemForm("Tiramisu", 18.0, true, 0.25, FoodCategory.DESSERT));
        MenuItemInfo tiramisu = addedWeighted.menu().stream()
                .filter(i -> i.name().equals("Tiramisu")).findFirst().orElseThrow();
        assertEquals(FoodCategory.DESSERT, tiramisu.category());
        assertEquals(0.25, tiramisu.weight(), 0.001);

        RestaurantInfo addedWeightless = services.restaurants().addMenuItem(manager, "Italian House",
                new MenuItemForm("Espresso", 8.0, true, 0.0, null));
        MenuItemInfo espresso = addedWeightless.menu().stream()
                .filter(i -> i.name().equals("Espresso")).findFirst().orElseThrow();
        assertEquals(0.0, espresso.weight(), 0.001);
        assertEquals(FoodCategory.OTHER, espresso.category());

        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addMenuItem(
                manager, "Italian House",
                new MenuItemForm("tiramisu", 18.0, true, 0.2, null)));
        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addMenuItem(
                manager, "Italian House",
                new MenuItemForm(null, 18.0, true, 0.2, null)));
        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addMenuItem(
                manager, "Italian House",
                new MenuItemForm("BadWeight", 18.0, true, -1.0, null)));
        assertThrows(IllegalArgumentException.class, () -> services.restaurants().addMenuItem(
                manager, "Italian House",
                new MenuItemForm("NaNWeight", 18.0, true, Double.NaN, null)));

        RestaurantInfo updated = services.restaurants().updateMenuItem(manager, "Italian House",
                "Tiramisu", new MenuItemForm("Classic Tiramisu", 20.0, false, 0.0, null));
        MenuItemInfo renamed = updated.menu().stream()
                .filter(i -> i.name().equals("Classic Tiramisu")).findFirst().orElseThrow();
        assertEquals(20.0, renamed.price(), 0.001);
        assertFalse(renamed.available());
        assertEquals(0.0, renamed.weight(), 0.001);

        assertThrows(IllegalArgumentException.class, () -> services.restaurants().updateMenuItem(
                manager, "Italian House", "Classic Tiramisu",
                new MenuItemForm("Pasta Alfredo", 20.0, true, 0.2, null)));

        RestaurantInfo toggledWeighted = services.restaurants().setItemAvailable(
                manager, "Italian House", "Pasta Alfredo", false);
        assertFalse(toggledWeighted.menu().stream()
                .filter(i -> i.name().equals("Pasta Alfredo")).findFirst().orElseThrow().available());

        RestaurantInfo toggledWeightless = services.restaurants().setItemAvailable(
                manager, "Italian House", "Espresso", false);
        assertFalse(toggledWeightless.menu().stream()
                .filter(i -> i.name().equals("Espresso")).findFirst().orElseThrow().available());

        RestaurantInfo removed = services.restaurants().removeMenuItem(
                manager, "Italian House", "Classic Tiramisu");
        assertFalse(removed.menu().stream().anyMatch(i -> i.name().equals("Classic Tiramisu")));
        assertThrows(IllegalArgumentException.class, () -> services.restaurants().removeMenuItem(
                manager, "Italian House", "Classic Tiramisu"));
    }
}
