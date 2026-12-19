package com.smartdelivery.persistence;

import com.smartdelivery.domain.Restaurant;
import com.smartdelivery.domain.MenuItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RestaurantRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldSaveAndLoadRestaurants() throws IOException {

        Path file = tempDir.resolve("restaurants.json");

        RestaurantRepository repository =
                new RestaurantRepository(file);

        Restaurant restaurant1 = new Restaurant(
                "Pizza House",
                true,
                20.0,
                Set.of("Nablus", "Asira")
        );

        restaurant1.addMenuItem(
                new MenuItem("Pizza", 10.0, true)
        );

        restaurant1.addMenuItem(
                new MenuItem("Burger", 8.0, false)
        );

        Restaurant restaurant2 = new Restaurant(
                "Burger Place",
                false,
                15.0,
                Set.of("Nablus")
        );

        repository.saveAll(List.of(restaurant1, restaurant2));

        List<Restaurant> loaded = repository.findAll();

        assertEquals(2, loaded.size());

        assertEquals("Pizza House", loaded.get(0).getName());
        assertTrue(loaded.get(0).isOpen());
        assertEquals(20.0, loaded.get(0).getMinOrderValue());
        assertEquals(
                Set.of("Nablus", "Asira"),
                loaded.get(0).getDeliveryAreas()
        );

        assertEquals(2, loaded.get(0).getMenuItems().size());

        assertEquals("Pizza", loaded.get(0).getMenuItems().get(0).getName());
        assertEquals(10.0, loaded.get(0).getMenuItems().get(0).getPrice());
        assertTrue(loaded.get(0).getMenuItems().get(0).isAvailable());

        assertEquals("Burger", loaded.get(0).getMenuItems().get(1).getName());
        assertEquals(8.0, loaded.get(0).getMenuItems().get(1).getPrice());
        assertFalse(loaded.get(0).getMenuItems().get(1).isAvailable());

        assertEquals("Burger Place", loaded.get(1).getName());
        assertFalse(loaded.get(1).isOpen());
        assertEquals(15.0, loaded.get(1).getMinOrderValue());
        assertEquals(
                Set.of("Nablus"),
                loaded.get(1).getDeliveryAreas()
        );

        assertTrue(loaded.get(1).getMenuItems().isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenFileDoesNotExist()
            throws IOException {

        Path file = tempDir.resolve("missing.json");

        RestaurantRepository repository =
                new RestaurantRepository(file);

        List<Restaurant> result = repository.findAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldPreserveWeightedMenuItemsAndHandleNullMenuItems() throws IOException {
        Path file = tempDir.resolve("weighted.json");
        RestaurantRepository repository = new RestaurantRepository(file);

        Restaurant weighted = new Restaurant("Weighted", true, 10.0, Set.of("Nablus"));
        weighted.addMenuItem(new MenuItem("Steak", 45.0, true, 0.6));
        repository.saveAll(List.of(weighted));

        List<Restaurant> loaded = repository.findAll();
        assertEquals(0.6, loaded.get(0).getMenuItems().get(0).getWeight(), 0.001);

        Path nullMenuFile = tempDir.resolve("null-menu.json");
        JsonFileStorage storage = new JsonFileStorage();
        storage.writeList(nullMenuFile, List.of(
                new RestaurantRepository.RestaurantData("NoMenu", true, 5.0, Set.of("Nablus"), null)));

        List<Restaurant> loadedNullMenu = new RestaurantRepository(nullMenuFile).findAll();
        assertEquals(1, loadedNullMenu.size());
        assertTrue(loadedNullMenu.get(0).getMenuItems().isEmpty());
    }
}