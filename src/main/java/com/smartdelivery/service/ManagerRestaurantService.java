package com.smartdelivery.service;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.MenuItem;
import com.smartdelivery.domain.Restaurant;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import com.smartdelivery.persistence.RestaurantProfile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Manager operations on restaurants and their menus.
 */
public class ManagerRestaurantService {

    private final DataStore store;

    ManagerRestaurantService(DataStore store) {
        this.store = store;
    }

    // ----------------------------------------------------------- restaurants

    public List<RestaurantInfo> listRestaurants(User actor) {
        store.authorization().requireManager(actor);

        List<RestaurantInfo> result = new ArrayList<>();

        for (Restaurant restaurant : store.restaurants) {
            result.add(store.describe(restaurant));
        }

        return result;
    }

    public RestaurantInfo getRestaurant(User actor, String name) {
        store.authorization().requireManager(actor);

        return store.describe(store.findRestaurant(name));
    }

    public RestaurantInfo addRestaurant(User actor, RestaurantForm form) {
        store.authorization().requireManager(actor);

        requireUniqueRestaurantName(form.name(), null);
        validateCoordinates(form.latitude(), form.longitude());

        Restaurant restaurant = new Restaurant(form.name(), form.open(),
                form.minOrderValue(), form.deliveryAreas());

        store.restaurants.add(restaurant);
        applyProfile(store.profileFor(restaurant.getName()), form);
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    /**
     * Edits a restaurant. If the name changes, the restaurant's existing
     * orders are renamed with it so that they stay linked.
     */
    public RestaurantInfo updateRestaurant(User actor, String currentName,
                                           RestaurantForm form) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(currentName);
        String oldName = restaurant.getName();

        requireUniqueRestaurantName(form.name(), restaurant);
        validateCoordinates(form.latitude(), form.longitude());

        // Validate every value first, so a bad value changes nothing.
        new Restaurant(form.name(), form.open(), form.minOrderValue(),
                form.deliveryAreas());

        restaurant.rename(form.name());
        restaurant.setOpen(form.open());
        restaurant.setMinOrderValue(form.minOrderValue());
        restaurant.setDeliveryAreas(form.deliveryAreas());

        RestaurantProfile profile = store.profileFor(oldName);
        String newName = restaurant.getName();

        if (!newName.equals(oldName)) {
            store.profiles.remove(oldName);
            profile.restaurantName = newName;
            store.profiles.put(newName, profile);

            for (OrderRecord record : store.orders) {
                if (oldName.equals(record.getRestaurantName())) {
                    record.setRestaurantName(newName);
                }
            }

            store.saveOrders();
        }

        applyProfile(profile, form);
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    /**
     * Activates (opens) or deactivates (closes) a restaurant. Customers only
     * see and order from active restaurants.
     */
    public RestaurantInfo setRestaurantOpen(User actor, String name, boolean open) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(name);
        restaurant.setOpen(open);
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    /**
     * Copies a picture chosen by the manager into the data folder and returns
     * the saved path, to be used as the restaurant's photo.
     */
    public String importImage(User actor, Path source) {
        store.authorization().requireManager(actor);

        String fileName = source.getFileName().toString();
        String lower = fileName.toLowerCase(Locale.ROOT);

        if (!(lower.endsWith(".png") || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg") || lower.endsWith(".gif"))) {
            throw new IllegalArgumentException("Please choose a PNG, JPG or GIF image");
        }

        try {
            Path folder = store.getDataDir().resolve("images");
            Files.createDirectories(folder);

            Path target = folder.resolve(System.currentTimeMillis() + "-"
                    + fileName.replaceAll("[^A-Za-z0-9._-]", "_"));
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);

            return target.toAbsolutePath().toString();

        } catch (IOException e) {
            throw new StorageException("Could not copy the image", e);
        }
    }

    // ----------------------------------------------------------------- menu

    public RestaurantInfo addMenuItem(User actor, String restaurantName,
                                      MenuItemForm form) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(restaurantName);
        requireUniqueItemName(restaurant, form.name(), null);

        MenuItem item = createItem(form);

        restaurant.addMenuItem(item);
        applyCategory(restaurant.getName(), item.getName(), form.category());
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    public RestaurantInfo updateMenuItem(User actor, String restaurantName,
                                         String currentItemName, MenuItemForm form) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(restaurantName);
        MenuItem current = store.findMenuItem(restaurant, currentItemName);

        requireUniqueItemName(restaurant, form.name(), current);

        MenuItem replacement = createItem(form);

        restaurant.replaceMenuItem(current, replacement);

        store.profileFor(restaurant.getName()).itemCategories.remove(current.getName());
        applyCategory(restaurant.getName(), replacement.getName(), form.category());
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    public RestaurantInfo removeMenuItem(User actor, String restaurantName,
                                         String itemName) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(restaurantName);
        MenuItem item = store.findMenuItem(restaurant, itemName);

        restaurant.removeMenuItem(item);
        store.profileFor(restaurant.getName()).itemCategories.remove(item.getName());
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    public RestaurantInfo setItemAvailable(User actor, String restaurantName,
                                           String itemName, boolean available) {
        store.authorization().requireManager(actor);

        Restaurant restaurant = store.findRestaurant(restaurantName);
        MenuItem current = store.findMenuItem(restaurant, itemName);

        MenuItem replacement = current.getWeight() > 0
                ? new MenuItem(current.getName(), current.getPrice(), available,
                        current.getWeight())
                : new MenuItem(current.getName(), current.getPrice(), available);

        restaurant.replaceMenuItem(current, replacement);
        store.saveRestaurants();

        return store.describe(restaurant);
    }

    // -------------------------------------------------------------- helpers

    private static MenuItem createItem(MenuItemForm form) {
        if (form.weight() < 0 || !Double.isFinite(form.weight())) {
            throw new IllegalArgumentException("Weight cannot be negative");
        }

        return form.weight() > 0
                ? new MenuItem(form.name(), form.price(), form.available(), form.weight())
                : new MenuItem(form.name(), form.price(), form.available());
    }

    private void applyCategory(String restaurantName, String itemName,
                               FoodCategory category) {
        RestaurantProfile profile = store.profileFor(restaurantName);

        if (category == null) {
            profile.itemCategories.remove(itemName);
        } else {
            profile.itemCategories.put(itemName, category.name());
        }
    }

    private static void applyProfile(RestaurantProfile profile, RestaurantForm form) {
        profile.cuisine = form.cuisine() == null ? null : form.cuisine().strip();
        profile.description =
                form.description() == null ? null : form.description().strip();
        profile.imagePath = form.imagePath() == null || form.imagePath().isBlank()
                ? null : form.imagePath();
        profile.latitude = form.latitude();
        profile.longitude = form.longitude();
    }

    private static void validateCoordinates(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90 || !Double.isFinite(latitude)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }

        if (longitude < -180 || longitude > 180 || !Double.isFinite(longitude)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
    }

    private void requireUniqueRestaurantName(String name, Restaurant ignore) {
        if (name == null) {
            return;
        }

        for (Restaurant other : store.restaurants) {
            if (other != ignore && other.getName().equalsIgnoreCase(name.strip())) {
                throw new IllegalArgumentException(
                        "A restaurant with this name already exists");
            }
        }
    }

    private static void requireUniqueItemName(Restaurant restaurant, String name,
                                              MenuItem ignore) {
        if (name == null) {
            return;
        }

        for (MenuItem other : restaurant.getMenuItems()) {
            if (other != ignore && other.getName().equalsIgnoreCase(name.strip())) {
                throw new IllegalArgumentException(
                        "This restaurant already has an item with this name");
            }
        }
    }
}
