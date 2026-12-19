package com.smartdelivery;

import com.smartdelivery.domain.*;
import com.smartdelivery.persistence.*;
import com.smartdelivery.service.AuthService;
import com.smartdelivery.service.MenuService;
import com.smartdelivery.service.RestaurantService;
import com.smartdelivery.service.OrderService;
import com.smartdelivery.service.DeliveryCostCalculator;
import com.smartdelivery.service.NotificationService;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

import java.util.logging.Logger;
import java.util.logging.Level;

import java.util.function.Function;

public class Main {
	
	private static final Logger logger =
	        Logger.getLogger(Main.class.getName());

    private static final double COST_PER_KM = 2.0;

    // Fixed Express surcharge in NIS; the customer cannot change it
    private static final double EXPRESS_FEE = 5.0;

    // Format used when the customer enters a scheduled delivery time
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                    .withResolverStyle(ResolverStyle.STRICT);

    // Order types the customer can choose from the CLI
    private enum CliOrderType {
        STANDARD,
        EXPRESS,
        SCHEDULED
    }

    public static void main(String[] args) {
    	main(args, OrderRepository::new);
    }

    static void main(
            String[] args,
            Function<Path, OrderRepository> orderRepositoryFactory) {


        try {
            UserRepository userRepository =
                    new UserRepository(Path.of("data/users.json"));

            RestaurantRepository restaurantRepository =
                    new RestaurantRepository(Path.of("data/restaurants.json"));

            OrderRepository orderRepository =
                    orderRepositoryFactory.apply(Path.of("data/orders.json"));
            
            List<User> users = userRepository.findAll();
            List<Restaurant> restaurants = restaurantRepository.findAll();
            List<OrderRecord> orders = orderRepository.findAll();

            if (users.isEmpty()) {

                users.add(new User(
                        "System Manager",
                        "manager",
                        "manager123",
                        Role.MANAGER
                ));

                users.add(new User(
                        "Test Customer",
                        "customer",
                        "customer123",
                        Role.CUSTOMER
                ));

                userRepository.saveAll(users);
            }

            if (restaurants.isEmpty()) {

                Restaurant restaurant1 = new Restaurant(
                        "Italian House",
                        true,
                        20.0,
                        Set.of("Nablus")
                );

                restaurant1.addMenuItem(
                        new MenuItem("Margherita Pizza", 25.0, true, 0.5)
                );

                restaurant1.addMenuItem(
                        new MenuItem("Pasta Alfredo", 30.0, true, 0.4)
                );

                restaurant1.addMenuItem(
                        new MenuItem("Lasagna", 35.0, false, 0.5)
                );

                Restaurant restaurant2 = new Restaurant(
                        "Burger Station",
                        true,
                        15.0,
                        Set.of("Nablus")
                );

                restaurant2.addMenuItem(
                        new MenuItem("Classic Burger", 22.0, true, 0.3)
                );

                restaurant2.addMenuItem(
                        new MenuItem("Cheese Burger", 26.0, true, 0.35)
                );

                restaurants.add(restaurant1);
                restaurants.add(restaurant2);

                restaurantRepository.saveAll(restaurants);
            }

            System.out.println("==================================");
            System.out.println(" Welcome to Smart Food Delivery ");
            System.out.println("==================================");

            System.out.println("Users loaded: " + users.size());
            System.out.println("Restaurants loaded: " + restaurants.size());
            System.out.println("Orders loaded: " + orders.size());

            Scanner scanner = new Scanner(System.in);
            AuthService authService = new AuthService(users);

            System.out.println("\n========== LOGIN ==========");

            System.out.print("Username: ");
            String username = scanner.nextLine();

            System.out.print("Password: ");
            String password = scanner.nextLine();

            User loggedInUser = authService.login(username, password);

            if (loggedInUser == null) {

                System.out.println("Invalid username or password!");

            } else {

                System.out.println(
                        "\nWelcome, " + loggedInUser.getName() + "!"
                );

                if (loggedInUser.getRole() == Role.MANAGER) {

                    System.out.println("You are logged in as MANAGER.");

                } else {

                    System.out.println("You are logged in as CUSTOMER.");

                    customerMenu(
                            scanner,
                            restaurants,
                            loggedInUser.getUsername(),
                            orders,
                            orderRepository
                    );
                }
            }

        } catch (IOException e) {

            System.out.println("Could not load system data.");
            logger.log(Level.SEVERE, "Could not load system data.", e);
            
        } catch (IllegalArgumentException e) {

            System.out.println("System data contains invalid values.");
            System.out.println("Error: " + e.getMessage());
        }
    }

    // Customer menu
    private static void customerMenu(
            Scanner scanner,
            List<Restaurant> restaurants,
            String customerUsername,
            List<OrderRecord> orders,
            OrderRepository orderRepository) {

        RestaurantService restaurantService = new RestaurantService();
        MenuService menuService = new MenuService();

        boolean running = true;

        while (running) {

            System.out.println("\n========== CUSTOMER MENU ==========");
            System.out.println("1. Browse Restaurants");
            System.out.println("2. View Restaurant Menu");
            System.out.println("3. Place Standard Order");
            System.out.println("4. View My Previous Orders");
            System.out.println("5. Logout");
            System.out.println(
                    "6. Place Express Order (extra fee: " + EXPRESS_FEE + ")"
            );
            System.out.println("7. Place Scheduled Order");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {

                case "1":
                    browseRestaurants(restaurantService, restaurants);
                    break;

                case "2":
                    viewRestaurantMenu(
                            scanner,
                            restaurantService,
                            menuService,
                            restaurants
                    );
                    break;

                case "3":
                    placeOrder(
                            scanner,
                            restaurantService,
                            menuService,
                            restaurants,
                            customerUsername,
                            orders,
                            orderRepository,
                            CliOrderType.STANDARD
                    );
                    break;

                case "4":
                    viewMyPreviousOrders(customerUsername, orders);
                    break;

                case "5":
                    System.out.println("Logged out successfully.");
                    running = false;
                    break;

                case "6":
                    placeOrder(
                            scanner,
                            restaurantService,
                            menuService,
                            restaurants,
                            customerUsername,
                            orders,
                            orderRepository,
                            CliOrderType.EXPRESS
                    );
                    break;

                case "7":
                    placeOrder(
                            scanner,
                            restaurantService,
                            menuService,
                            restaurants,
                            customerUsername,
                            orders,
                            orderRepository,
                            CliOrderType.SCHEDULED
                    );
                    break;

                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    // Display open restaurants
    private static void browseRestaurants(
            RestaurantService restaurantService,
            List<Restaurant> restaurants) {

        List<Restaurant> openRestaurants =
                restaurantService.getOpenRestaurants(restaurants);

        System.out.println("\n========== AVAILABLE RESTAURANTS ==========");

        if (openRestaurants.isEmpty()) {
            System.out.println("No restaurants are currently open.");
            return;
        }

        for (int i = 0; i < openRestaurants.size(); i++) {

            Restaurant restaurant = openRestaurants.get(i);

            System.out.println(
                    (i + 1) + ". " + restaurant.getName()
                            + " | Minimum order: " + restaurant.getMinOrderValue()
            );
        }
    }

    // Select an open restaurant
    private static Restaurant selectRestaurant(
            Scanner scanner,
            RestaurantService restaurantService,
            List<Restaurant> restaurants) {

        List<Restaurant> openRestaurants =
                restaurantService.getOpenRestaurants(restaurants);

        if (openRestaurants.isEmpty()) {
            System.out.println("No restaurants are currently open.");
            return null;
        }

        System.out.println("\n========== SELECT RESTAURANT ==========");

        for (int i = 0; i < openRestaurants.size(); i++) {
            System.out.println(
                    (i + 1) + ". " + openRestaurants.get(i).getName()
            );
        }

        int selectedNumber = readIntInRange(
                scanner,
                "Choose a restaurant: ",
                1,
                openRestaurants.size()
        );

        return openRestaurants.get(selectedNumber - 1);
    }

    // Display available menu items
    private static void viewRestaurantMenu(
            Scanner scanner,
            RestaurantService restaurantService,
            MenuService menuService,
            List<Restaurant> restaurants) {

        Restaurant selectedRestaurant =
                selectRestaurant(scanner, restaurantService, restaurants);

        if (selectedRestaurant == null) {
            return;
        }

        List<MenuItem> availableItems =
                menuService.getAvailableItems(
                        selectedRestaurant.getMenuItems()
                );

        System.out.println(
                "\n========== " + selectedRestaurant.getName()
                        + " MENU =========="
        );

        if (availableItems.isEmpty()) {
            System.out.println("No menu items are currently available.");
            return;
        }

        for (int i = 0; i < availableItems.size(); i++) {

            MenuItem item = availableItems.get(i);

            System.out.println(
                    (i + 1) + ". " + item.getName()
                            + " | Price: " + item.getPrice()
            );
        }
    }

    // Place a standard, express or scheduled order
    private static void placeOrder(
            Scanner scanner,
            RestaurantService restaurantService,
            MenuService menuService,
            List<Restaurant> restaurants,
            String customerUsername,
            List<OrderRecord> orders,
            OrderRepository orderRepository,
            CliOrderType orderType) {

        Restaurant selectedRestaurant =
                selectRestaurant(scanner, restaurantService, restaurants);

        if (selectedRestaurant == null) {
            return;
        }

        List<MenuItem> availableItems =
                menuService.getAvailableItems(
                        selectedRestaurant.getMenuItems()
                );

        if (availableItems.isEmpty()) {
            System.out.println("No menu items are currently available.");
            return;
        }

        List<OrderItem> orderItems = new ArrayList<>();

        boolean addingItems = true;

        while (addingItems) {

            System.out.println(
                    "\n========== " + selectedRestaurant.getName()
                            + " MENU =========="
            );

            for (int i = 0; i < availableItems.size(); i++) {

                MenuItem item = availableItems.get(i);

                System.out.println(
                        (i + 1) + ". " + item.getName()
                                + " | Price: " + item.getPrice()
                );
            }

            System.out.println("0. Finish adding items");

            int itemNumber = readIntInRange(
                    scanner,
                    "Choose an item: ",
                    0,
                    availableItems.size()
            );

            if (itemNumber == 0) {
                addingItems = false;
                continue;
            }

            MenuItem selectedItem = availableItems.get(itemNumber - 1);

            int quantity = readIntInRange(
                    scanner,
                    "Enter quantity: ",
                    1,
                    Integer.MAX_VALUE
            );

            orderItems.add(new OrderItem(selectedItem, quantity));

            System.out.println("Item added to your order.");
        }

        if (orderItems.isEmpty()) {
            System.out.println("No items were added. Order cancelled.");
            return;
        }

        System.out.println("\n========== DELIVERY ADDRESS ==========");

        System.out.print("City: ");
        String city = scanner.nextLine();

        System.out.print("Area: ");
        String area = scanner.nextLine();

        System.out.print("Street: ");
        String street = scanner.nextLine();

        System.out.print("Additional details (optional): ");
        String details = scanner.nextLine();

        double distance = readPositiveDouble(
                scanner,
                "Enter delivery distance in kilometers: "
        );

        LocalDateTime scheduledTime = null;

        if (orderType == CliOrderType.SCHEDULED) {
            scheduledTime = readDateTime(
                    scanner,
                    "Enter scheduled delivery date and time "
                            + "(yyyy-MM-dd HH:mm): "
            );
        }

        try {

            Address address = new Address(
                    city,
                    area,
                    street,
                    details.isBlank() ? null : details
            );

            NotificationService notificationService =
                    new NotificationService();

            DeliveryCostCalculator deliveryCostCalculator =
                    new DeliveryCostCalculator(COST_PER_KM);

            OrderService orderService = new OrderService(
                    notificationService,
                    deliveryCostCalculator
            );

            Order order;

            switch (orderType) {

                case EXPRESS:
                    order = orderService.placeExpressOrder(
                            selectedRestaurant,
                            orderItems,
                            address,
                            distance,
                            EXPRESS_FEE
                    );
                    break;

                case SCHEDULED:
                    order = orderService.placeScheduledOrder(
                            selectedRestaurant,
                            orderItems,
                            address,
                            distance,
                            scheduledTime
                    );
                    break;

                default:
                    order = orderService.placeStandardOrder(
                            selectedRestaurant,
                            orderItems,
                            address,
                            distance
                    );
            }

            System.out.println("\n========== ORDER CONFIRMED ==========");

            System.out.println("Restaurant: " + selectedRestaurant.getName());

            System.out.println("\nYour items:");

            List<String> itemDescriptions = new ArrayList<>();
            List<OrderItemRecord> itemDetails = new ArrayList<>();

            for (OrderItem item : order.getItems()) {

                MenuItem menuItem = item.getMenuItem();

                String description =
                        menuItem.getName()
                                + " x " + item.getQuantity()
                                + " = " + item.getSubtotal();

                itemDescriptions.add(description);

                itemDetails.add(new OrderItemRecord(
                        menuItem.getName(),
                        menuItem.getPrice(),
                        item.getQuantity(),
                        menuItem.getWeight(),
                        item.getSubtotal()
                ));

                System.out.println(description);
            }

            System.out.println("\nFood total: " + order.getItemTotal());
            System.out.println("Delivery cost: " + order.getDeliveryCost());
            System.out.println("Total: " + order.getTotal());
            System.out.println("Total weight: " + order.getTotalWeight());
            System.out.println("Order status: " + order.getStatus());

            if (orderType == CliOrderType.EXPRESS) {

                System.out.println("Order type: EXPRESS");
                System.out.println(
                        "Express fee (included in delivery cost): "
                                + EXPRESS_FEE
                );

            } else if (orderType == CliOrderType.SCHEDULED) {

                System.out.println("Order type: SCHEDULED");
                System.out.println(
                        "Scheduled delivery: "
                                + scheduledTime.format(DATE_TIME_FORMAT)
                );
            }

            // Create a record for saving
            OrderRecord record = new OrderRecord(
                    customerUsername,
                    selectedRestaurant.getName(),
                    itemDescriptions,
                    address.getCity(),
                    address.getArea(),
                    address.getStreet(),
                    address.getDetails(),
                    order.getItemTotal(),
                    order.getDeliveryCost(),
                    order.getTotal(),
                    order.getTotalWeight(),
                    order.getStatus().toString()
            );

            record.setItemDetails(itemDetails);
            record.setOrderType(orderType.name());

            if (orderType == CliOrderType.EXPRESS) {
                record.setExpressFee(EXPRESS_FEE);
            } else if (orderType == CliOrderType.SCHEDULED) {
                record.setScheduledDeliveryTime(scheduledTime.toString());
            }

            // Save the order
            orders.add(record);

            try {
                orderRepository.saveAll(orders);
                System.out.println("\nOrder saved successfully.");

            } catch (IOException e) {
                orders.remove(record);
                System.out.println(
                        "\nWarning: Order was created but could not be saved."
                );
                logger.log(Level.SEVERE, "Order could not be saved.", e);
            }

        } catch (IllegalArgumentException e) {

            System.out.println("\nOrder rejected: " + e.getMessage());
        }
    }

    // Display only the logged-in customer's previous orders
    private static void viewMyPreviousOrders(
            String customerUsername,
            List<OrderRecord> orders) {

        System.out.println("\n========== MY PREVIOUS ORDERS ==========");

        int orderNumber = 0;

        for (OrderRecord order : orders) {

            if (customerUsername.equals(order.getCustomerUsername())) {

                orderNumber++;

                System.out.println("\nOrder #" + orderNumber);
                System.out.println("Restaurant: " + order.getRestaurantName());

                if (order.getOrderType() != null) {
                    System.out.println("Order type: " + order.getOrderType());
                }

                if (order.getExpressFee() != null) {
                    System.out.println(
                            "Express fee: " + order.getExpressFee()
                    );
                }

                if (order.getScheduledDeliveryTime() != null) {
                    System.out.println(
                            "Scheduled delivery: "
                                    + order.getScheduledDeliveryTime()
                    );
                }

                System.out.println("Items:");

                List<OrderItemRecord> itemDetails = order.getItemDetails();

                if (itemDetails != null && !itemDetails.isEmpty()) {

                    for (OrderItemRecord item : itemDetails) {
                        System.out.println(
                                " - " + item.getItemName()
                                        + " | Unit price: " + item.getUnitPrice()
                                        + " | Quantity: " + item.getQuantity()
                                        + " | Unit weight: " + item.getWeight()
                                        + " | Subtotal: " + item.getSubtotal()
                        );
                    }

                } else if (order.getItems() != null) {

                    // Support orders saved using the old record format.
                    for (String item : order.getItems()) {
                        System.out.println(" - " + item);
                    }
                }

                System.out.println("City: " + order.getCity());
                System.out.println("Area: " + order.getArea());
                System.out.println("Street: " + order.getStreet());

                if (order.getDetails() != null
                        && !order.getDetails().isBlank()) {
                    System.out.println("Details: " + order.getDetails());
                }

                System.out.println("Food total: " + order.getFoodTotal());
                System.out.println("Delivery cost: " + order.getDeliveryCost());
                System.out.println("Total: " + order.getTotal());
                System.out.println("Total weight: " + order.getTotalWeight());
                System.out.println("Status: " + order.getStatus());

                System.out.println("----------------------------------");
            }
        }

        if (orderNumber == 0) {
            System.out.println("You have no previous orders.");
        }
    }

    // Read an integer within a valid range
    private static int readIntInRange(
            Scanner scanner,
            String message,
            int min,
            int max) {

        while (true) {

            System.out.print(message);

            try {

                int number = Integer.parseInt(scanner.nextLine());

                if (number >= min && number <= max) {
                    return number;
                }

                System.out.println(
                        "Please enter a number between " + min + " and " + max
                );

            } catch (NumberFormatException e) {

                System.out.println("Please enter a valid number.");
            }
        }
    }

    // Read a delivery date and time in the format yyyy-MM-dd HH:mm
    private static LocalDateTime readDateTime(
            Scanner scanner,
            String message) {

        while (true) {

            System.out.print(message);

            try {

                return LocalDateTime.parse(
                        scanner.nextLine().trim(),
                        DATE_TIME_FORMAT
                );

            } catch (DateTimeParseException e) {

                System.out.println(
                        "Please enter a valid date and time "
                                + "in the format yyyy-MM-dd HH:mm."
                );
            }
        }
    }

    // Read a positive distance
    private static double readPositiveDouble(
            Scanner scanner,
            String message) {

        while (true) {

            System.out.print(message);

            try {

                double number = Double.parseDouble(scanner.nextLine());

                if (number > 0 && Double.isFinite(number)) {
                    return number;
                }

                System.out.println("Distance must be a positive number.");

            } catch (NumberFormatException e) {

                System.out.println("Please enter a valid number.");
            }
        }
    }
}