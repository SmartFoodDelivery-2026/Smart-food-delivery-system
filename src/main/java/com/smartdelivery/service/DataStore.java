package com.smartdelivery.service;

import com.smartdelivery.domain.BicycleDriver;
import com.smartdelivery.domain.CarDriver;
import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.ElectricVehicleDriver;
import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.MenuItem;
import com.smartdelivery.domain.MotorcycleDriver;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Restaurant;
import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.DriverRepository;
import com.smartdelivery.persistence.OrderRecord;
import com.smartdelivery.persistence.OrderRepository;
import com.smartdelivery.persistence.RestaurantProfile;
import com.smartdelivery.persistence.RestaurantProfileRepository;
import com.smartdelivery.persistence.RestaurantRepository;
import com.smartdelivery.persistence.UserRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Holds the system data in memory and saves it through the repositories.
 *
 * <p>On first start it creates the default users, restaurants and drivers.
 * Orders saved by earlier versions are upgraded with an order number.</p>
 */
public class DataStore {

    /** Delivery price per kilometre; the same value the CLI uses. */
    public static final double COST_PER_KM = 2.0;

    /** Fixed express surcharge; the same value the CLI uses. */
    public static final double EXPRESS_FEE = 5.0;

    /** Default map position (Nablus) for restaurants without coordinates. */
    public static final double DEFAULT_LATITUDE = 32.2211;
    public static final double DEFAULT_LONGITUDE = 35.2544;

    private static final String ORDER_ID_PREFIX = "ORD-";
    private static final String NABLUS = "Nablus";

    private final Path dataDir;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final DriverRepository driverRepository;
    private final RestaurantProfileRepository profileRepository;

    final List<User> users;
    final List<Restaurant> restaurants;
    final List<OrderRecord> orders;
    final List<Driver> drivers;
    final Map<String, RestaurantProfile> profiles = new LinkedHashMap<>();

    private final OrderService orderService;
    private final AuthorizationService authorization;

    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    /**
     * Opens (and if needed creates) the data in the given folder.
     *
     * @param dataDir the folder holding the JSON files
     * @throws StorageException if the files cannot be read or written
     */
    public DataStore(Path dataDir) {
        this.dataDir = dataDir;
        this.userRepository = new UserRepository(dataDir.resolve("users.json"));
        this.restaurantRepository =
                new RestaurantRepository(dataDir.resolve("restaurants.json"));
        this.orderRepository = new OrderRepository(dataDir.resolve("orders.json"));
        this.driverRepository = new DriverRepository(dataDir.resolve("drivers.json"));
        this.profileRepository = new RestaurantProfileRepository(
                dataDir.resolve("restaurant-profiles.json"));

        this.users = new ArrayList<>(read(userRepository::findAll));
        this.restaurants = new ArrayList<>(read(restaurantRepository::findAll));
        this.orders = new ArrayList<>(read(orderRepository::findAll));
        this.drivers = new ArrayList<>(read(driverRepository::findAll));

        for (RestaurantProfile profile : read(profileRepository::findAll)) {
            profiles.put(profile.restaurantName, profile);
        }

        this.orderService = new OrderService(
                new NotificationService(),
                new DeliveryCostCalculator(COST_PER_KM));
        this.authorization = new AuthorizationService(users);

        seedDefaults();
        upgradeLegacyOrders();
        syncDriverStatuses();
    }

    private static <T> T read(IoSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IOException e) {
            throw new StorageException("Could not load system data", e);
        }
    }

    private static void write(IoRunnable action) {
        try {
            action.run();
        } catch (IOException e) {
            throw new StorageException("Could not save system data", e);
        }
    }

    private interface IoRunnable {
        void run() throws IOException;
    }

    // ---------------------------------------------------------------- access

    public Path getDataDir() {
        return dataDir;
    }

    OrderService orderService() {
        return orderService;
    }

    AuthorizationService authorization() {
        return authorization;
    }

    Restaurant findRestaurant(String name) {
        for (Restaurant restaurant : restaurants) {
            if (restaurant.getName().equalsIgnoreCase(name == null ? "" : name.strip())) {
                return restaurant;
            }
        }

        throw new IllegalArgumentException("Restaurant not found: " + name);
    }

    MenuItem findMenuItem(Restaurant restaurant, String itemName) {
        for (MenuItem item : restaurant.getMenuItems()) {
            if (item.getName().equalsIgnoreCase(itemName == null ? "" : itemName.strip())) {
                return item;
            }
        }

        throw new IllegalArgumentException("Menu item not found: " + itemName);
    }

    OrderRecord findOrder(String id) {
        for (OrderRecord record : orders) {
            if (record.getId() != null && record.getId().equals(id)) {
                return record;
            }
        }

        throw new IllegalArgumentException("Order not found: " + id);
    }

    Driver findDriver(String id) {
        for (Driver driver : drivers) {
            if (driver.getId().equals(id)) {
                return driver;
            }
        }

        throw new IllegalArgumentException("Driver not found: " + id);
    }

    /**
     * Returns the profile of a restaurant, creating a default one if needed.
     */
    RestaurantProfile profileFor(String restaurantName) {
        return profiles.computeIfAbsent(restaurantName, name -> {
            RestaurantProfile profile = new RestaurantProfile(name);
            profile.latitude = DEFAULT_LATITUDE;
            profile.longitude = DEFAULT_LONGITUDE;
            return profile;
        });
    }

    String customerName(String username) {
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                return user.getName();
            }
        }

        return username;
    }

    String nextOrderId() {
        int max = 0;

        for (OrderRecord record : orders) {
            if (record.getId() != null && record.getId().startsWith(ORDER_ID_PREFIX)) {
                try {
                    max = Math.max(max,
                            Integer.parseInt(record.getId().substring(ORDER_ID_PREFIX.length())));
                } catch (NumberFormatException e) {
                    // an id in a different format; ignore it when counting
                }
            }
        }

        return String.format("%s%04d", ORDER_ID_PREFIX, max + 1);
    }

    // ------------------------------------------------------------ describing

    RestaurantInfo describe(Restaurant restaurant) {
        RestaurantProfile profile = profileFor(restaurant.getName());
        List<MenuItemInfo> menu = new ArrayList<>();
        Map<FoodCategory, Integer> counts = new LinkedHashMap<>();

        for (MenuItem item : restaurant.getMenuItems()) {
            FoodCategory category = categoryOf(profile, item.getName());
            counts.merge(category, 1, Integer::sum);
            menu.add(new MenuItemInfo(item.getName(), item.getPrice(),
                    item.isAvailable(), item.getWeight(), category));
        }

        List<String> areas = new ArrayList<>(restaurant.getDeliveryAreas());
        areas.sort(String.CASE_INSENSITIVE_ORDER);

        FoodCategory category = FoodCategory.detect(profile.cuisine);

        if (category == FoodCategory.OTHER) {
            category = FoodCategory.detect(restaurant.getName());
        }

        if (category == FoodCategory.OTHER) {
            int best = 0;

            for (Map.Entry<FoodCategory, Integer> entry : counts.entrySet()) {
                if (entry.getValue() > best && entry.getKey() != FoodCategory.OTHER) {
                    best = entry.getValue();
                    category = entry.getKey();
                }
            }
        }

        return new RestaurantInfo(restaurant.getName(), restaurant.isOpen(),
                restaurant.getMinOrderValue(), areas, profile.cuisine,
                profile.description, profile.imagePath, category,
                profile.latitude, profile.longitude, menu);
    }

    private static FoodCategory categoryOf(RestaurantProfile profile, String itemName) {
        FoodCategory chosen = FoodCategory.fromName(profile.itemCategories.get(itemName));
        return chosen != null ? chosen : FoodCategory.detect(itemName);
    }

    // ---------------------------------------------------------------- saving

    void saveUsers() {
        write(() -> userRepository.saveAll(users));
    }

    void saveRestaurants() {
        write(() -> {
            restaurantRepository.saveAll(restaurants);
            profileRepository.saveAll(new ArrayList<>(profiles.values()));
        });
    }

    void saveOrders() {
        write(() -> orderRepository.saveAll(orders));
    }

    void saveDrivers() {
        write(() -> driverRepository.saveAll(drivers));
    }

    /**
     * Makes each driver's status match the orders: a driver is BUSY while
     * assigned to an order that is not yet delivered or cancelled.
     */
    void syncDriverStatuses() {
        Set<String> busy = new HashSet<>();

        for (OrderRecord record : orders) {
            if (record.getAssignedDriverId() != null && !isFinished(record)) {
                busy.add(record.getAssignedDriverId());
            }
        }

        for (Driver driver : drivers) {
            driver.setStatus(busy.contains(driver.getId())
                    ? DriverStatus.BUSY : DriverStatus.AVAILABLE);
        }
    }

    static boolean isFinished(OrderRecord record) {
        return OrderStatus.DELIVERED.name().equals(record.getStatus())
                || OrderStatus.CANCELLED.name().equals(record.getStatus());
    }

    // --------------------------------------------------------- first start

    private void seedDefaults() {
        if (users.isEmpty()) {
            users.add(new User("System Manager", "manager", "manager123", Role.MANAGER));
            users.add(new User("Test Customer", "customer", "customer123", Role.CUSTOMER));
            saveUsers();
        }

        if (restaurants.isEmpty()) {
            seedRestaurants();
            saveRestaurants();
        }

        if (drivers.isEmpty()) {
            seedDrivers();
            saveDrivers();
        }
    }

    private void seedRestaurants() {
        Restaurant italian = new Restaurant("Italian House", true, 20.0, Set.of(NABLUS));
        italian.addMenuItem(new MenuItem("Margherita Pizza", 25.0, true, 0.5));
        italian.addMenuItem(new MenuItem("Pasta Alfredo", 30.0, true, 0.4));
        italian.addMenuItem(new MenuItem("Lasagna", 35.0, false, 0.5));
        addSeed(italian, "Italian", "Wood-fired pizza and fresh pasta.");

        Restaurant burger = new Restaurant("Burger Station", true, 15.0, Set.of(NABLUS));
        burger.addMenuItem(new MenuItem("Classic Burger", 22.0, true, 0.3));
        burger.addMenuItem(new MenuItem("Cheese Burger", 26.0, true, 0.35));
        burger.addMenuItem(new MenuItem("Fresh Lemonade", 9.0, true, 0.4));
        addSeed(burger, "American burgers", "Juicy burgers, grilled to order.");

        Restaurant shawarma = new Restaurant("Shawarma Palace", true, 15.0, Set.of(NABLUS));
        shawarma.addMenuItem(new MenuItem("Chicken Shawarma Wrap", 18.0, true, 0.45));
        shawarma.addMenuItem(new MenuItem("Beef Shawarma Wrap", 20.0, true, 0.45));
        shawarma.addMenuItem(new MenuItem("Falafel Wrap", 12.0, true, 0.35));
        shawarma.addMenuItem(new MenuItem("Mixed Grill Plate", 45.0, true, 1.2));
        addSeed(shawarma, "Middle Eastern", "Street-food classics and grills.");

        Restaurant green = new Restaurant("Green Bowl", true, 18.0, Set.of(NABLUS));
        green.addMenuItem(new MenuItem("Garden Salad", 21.0, true, 0.4));
        green.addMenuItem(new MenuItem("Buddha Bowl", 29.0, true, 0.55));
        green.addMenuItem(new MenuItem("Green Smoothie", 14.0, true, 0.4));
        addSeed(green, "Healthy salads", "Fresh bowls, salads and smoothies.");

        Restaurant sweet = new Restaurant("Sweet Corner", false, 10.0, Set.of(NABLUS));
        sweet.addMenuItem(new MenuItem("Knafeh", 20.0, true, 0.35));
        sweet.addMenuItem(new MenuItem("Chocolate Cake", 18.0, true, 0.3));
        sweet.addMenuItem(new MenuItem("Ice Cream Cup", 10.0, true, 0.25));
        addSeed(sweet, "Desserts", "Traditional and modern sweets.");
    }

    private void addSeed(Restaurant restaurant, String cuisine, String description) {
        restaurants.add(restaurant);
        RestaurantProfile profile = profileFor(restaurant.getName());
        profile.cuisine = cuisine;
        profile.description = description;
    }

    private void seedDrivers() {
        drivers.add(new BicycleDriver(
                "D-101", "Omar Khalil", 32.2230, 35.2610, 12, 4));
        drivers.add(new MotorcycleDriver(
                "D-102", "Lina Haddad", 32.2170, 35.2580, 9, 15));
        drivers.add(new CarDriver(
                "D-103", "Sami Nasser", 32.2290, 35.2480, 14, 25));
        drivers.add(new ElectricVehicleDriver(
                "D-104", "Rana Awad", 32.2205, 35.2500, 10, 20));
        drivers.add(new Driver(
                "D-105", "Yousef Daoud", 32.2250, 35.2530, 11));
        drivers.add(new MotorcycleDriver(
                "D-106", "Mariam Saleh", 32.2140, 35.2490, 8, 10));
    }

    /** Gives orders saved before order numbers existed a number. */
    private void upgradeLegacyOrders() {
        boolean changed = false;

        for (OrderRecord record : orders) {
            if (record.getId() == null) {
                record.setId(nextOrderId());
                changed = true;
            }
        }

        if (changed) {
            saveOrders();
        }
    }
}
