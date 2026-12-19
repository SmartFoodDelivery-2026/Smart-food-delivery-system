package com.smartdelivery;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartdelivery.persistence.OrderRecord;
import com.smartdelivery.persistence.OrderRepository;

import java.io.IOException;
import java.util.List;
import java.util.function.Function;

class MainTest {

    private InputStream originalIn;
    private PrintStream originalOut;

    private byte[] usersBackup;
    private byte[] restaurantsBackup;
    private byte[] ordersBackup;

    private final Path usersFile = Path.of("data/users.json");
    private final Path restaurantsFile = Path.of("data/restaurants.json");
    private final Path ordersFile = Path.of("data/orders.json");

    @BeforeEach
    void saveOriginalData() throws Exception {

        originalIn = System.in;
        originalOut = System.out;

        usersBackup = backupFile(usersFile);
        restaurantsBackup = backupFile(restaurantsFile);
        ordersBackup = backupFile(ordersFile);
    }

    @AfterEach
    void restoreOriginalData() throws Exception {

        System.setIn(originalIn);
        System.setOut(originalOut);

        restoreFile(usersFile, usersBackup);
        restoreFile(restaurantsFile, restaurantsBackup);
        restoreFile(ordersFile, ordersBackup);
    }

    private byte[] backupFile(Path path) throws Exception {

        if (Files.exists(path)) {
            return Files.readAllBytes(path);
        }

        return null;
    }

    private void restoreFile(Path path, byte[] backup) throws Exception {

        if (backup == null) {
            Files.deleteIfExists(path);
        } else {
            Files.createDirectories(path.getParent());
            Files.write(path, backup);
        }
    }

    private String runMain(String input) throws Exception {

    	return runMain(input, OrderRepository::new);
    }

    private String runMain(
            String input,
            Function<Path, OrderRepository> repositoryFactory)
            throws Exception {

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        System.setIn(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)
        ));

        System.setOut(new PrintStream(
                output, true, StandardCharsets.UTF_8
        ));

        Main.main(new String[]{}, repositoryFactory);

        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void displaysErrorForInvalidLogin() throws Exception {

        String result = runMain(
                "invalid-user\ninvalid-password\n"
        );

        assertTrue(result.contains(
                "Invalid username or password!"
        ));
    }

    @Test
    void logsInSuccessfullyAsManager() throws Exception {

        String result = runMain(
                "manager\nmanager123\n"
        );

        assertTrue(result.contains("Welcome, System Manager!"));
        assertTrue(result.contains("You are logged in as MANAGER."));
    }

    @Test
    void logsInAsCustomerAndLogsOutSuccessfully() throws Exception {

        String result = runMain(
                "customer\ncustomer123\n5\n"
        );

        assertTrue(result.contains("You are logged in as CUSTOMER."));
        assertTrue(result.contains("CUSTOMER MENU"));
        assertTrue(result.contains("Logged out successfully."));
    }

    @Test
    void browsesRestaurantsSuccessfully() throws Exception {

        String result = runMain(
                "customer\ncustomer123\n1\n5\n"
        );

        assertTrue(result.contains("AVAILABLE RESTAURANTS"));
        assertTrue(result.contains("Logged out successfully."));
    }

    @Test
    void selectsRestaurantAndViewsItsMenu() throws Exception {

        String result = runMain(
                "customer\ncustomer123\n2\nabc\n99\n1\n5\n"
        );

        assertTrue(result.contains("SELECT RESTAURANT"));
        assertTrue(result.contains("Please enter a valid number."));
        assertTrue(result.contains(" MENU =========="));
        assertTrue(result.contains("Logged out successfully."));
    }

    @Test
    void placesOrderAndViewsPreviousOrders() throws Exception {

        String input =
                "customer\n" +
                "customer123\n" +
                "3\n" +
                "1\n" +
                "1\n" +
                "1\n" +
                "0\n" +
                "Nablus\n" +
                "Rafidia\n" +
                "Main Street\n" +
                "\n" +
                "0\n" +
                "abc\n" +
                "5\n" +
                "4\n" +
                "5\n";

        String result = runMain(input);

        assertTrue(result.contains("ORDER CONFIRMED"));
        assertTrue(result.contains("Order saved successfully."));
        assertTrue(result.contains("Distance must be a positive number."));
        assertTrue(result.contains("Please enter a valid number."));
        assertTrue(result.contains("MY PREVIOUS ORDERS"));
        assertTrue(result.contains("Logged out successfully."));
    }

    // =========================
    // Order types in the CLI
    // =========================

    private static final DateTimeFormatter INPUT_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    private String readOrdersFile() throws Exception {

        if (Files.exists(ordersFile)) {
            return Files.readString(ordersFile, StandardCharsets.UTF_8);
        }

        return "";
    }

    private int countOccurrences(String text, String part) {

        int count = 0;
        int index = text.indexOf(part);

        while (index >= 0) {
            count++;
            index = text.indexOf(part, index + part.length());
        }

        return count;
    }

    // Menu option, then restaurant 1, item 1, quantity 1, finish items,
    // address, no details, and a 5 km distance.
    private String orderInput(String menuOption) {

        return "customer\n" +
                "customer123\n" +
                menuOption + "\n" +
                "1\n" +
                "1\n" +
                "1\n" +
                "0\n" +
                "Nablus\n" +
                "Rafidia\n" +
                "Main Street\n" +
                "\n" +
                "5\n";
    }

    @Test
    void customerMenuOffersAllThreeOrderTypes() throws Exception {

        String result = runMain("customer\ncustomer123\n5\n");

        assertTrue(result.contains("Place Standard Order"));
        assertTrue(result.contains("Place Express Order"));
        assertTrue(result.contains("Place Scheduled Order"));
    }

    @Test
    void standardOrderIsSavedWithStandardType() throws Exception {

        String key = "\"orderType\" : \"STANDARD\"";
        int before = countOccurrences(readOrdersFile(), key);

        String result = runMain(orderInput("3") + "5\n");

        assertTrue(result.contains("ORDER CONFIRMED"));
        assertTrue(result.contains("Order saved successfully."));
        assertEquals(before + 1,
                countOccurrences(readOrdersFile(), key));
    }

    @Test
    void expressOrderUsesFixedFeeAndIsSaved() throws Exception {

        String typeKey = "\"orderType\" : \"EXPRESS\"";
        String feeKey = "\"expressFee\" : 5.0";

        String savedBefore = readOrdersFile();

        String result = runMain(orderInput("6") + "5\n");

        assertTrue(result.contains("ORDER CONFIRMED"));
        assertTrue(result.contains("Order type: EXPRESS"));
        assertTrue(result.contains(
                "Express fee (included in delivery cost): 5.0"));
        assertTrue(result.contains("Order saved successfully."));

        String savedAfter = readOrdersFile();

        assertEquals(countOccurrences(savedBefore, typeKey) + 1,
                countOccurrences(savedAfter, typeKey));
        assertEquals(countOccurrences(savedBefore, feeKey) + 1,
                countOccurrences(savedAfter, feeKey));
    }

    @Test
    void scheduledOrderWithFutureTimeIsSaved() throws Exception {

        LocalDateTime future = LocalDateTime.now()
                .plusDays(1).withSecond(0).withNano(0);

        String typeKey = "\"orderType\" : \"SCHEDULED\"";
        String timeKey = "\"scheduledDeliveryTime\" : \""
                + future + "\"";

        String savedBefore = readOrdersFile();

        String result = runMain(
                orderInput("7") + future.format(INPUT_FORMAT) + "\n5\n"
        );

        assertTrue(result.contains("ORDER CONFIRMED"));
        assertTrue(result.contains("Order type: SCHEDULED"));
        assertTrue(result.contains(
                "Scheduled delivery: " + future.format(INPUT_FORMAT)));
        assertTrue(result.contains("Order saved successfully."));

        String savedAfter = readOrdersFile();

        assertEquals(countOccurrences(savedBefore, typeKey) + 1,
                countOccurrences(savedAfter, typeKey));
        assertEquals(countOccurrences(savedBefore, timeKey) + 1,
                countOccurrences(savedAfter, timeKey));
    }

    @Test
    void scheduledOrderWithPastTimeIsRejectedAndNotSaved()
            throws Exception {

        String typeKey = "\"orderType\" : \"SCHEDULED\"";
        int before = countOccurrences(readOrdersFile(), typeKey);

        String result = runMain(
                orderInput("7") + "2020-01-01 10:00\n5\n"
        );

        assertTrue(result.contains("Order rejected"));
        assertTrue(result.contains(
                "Scheduled delivery time must be in the future"));
        assertTrue(!result.contains("Order saved successfully."));
        assertEquals(before,
                countOccurrences(readOrdersFile(), typeKey));
    }

    @Test
    void scheduledOrderAsksAgainForInvalidDateFormat() throws Exception {

        LocalDateTime future = LocalDateTime.now()
                .plusDays(1).withSecond(0).withNano(0);

        String result = runMain(
                orderInput("7")
                        + "tomorrow\n"
                        + "2026-02-30 10:00\n"
                        + future.format(INPUT_FORMAT) + "\n"
                        + "5\n"
        );

        assertTrue(result.contains(
                "Please enter a valid date and time"));
        assertTrue(result.contains("Order saved successfully."));
    }
    
    
    @Test
    void handlesIOExceptionWhenSavingOrder() throws Exception {

        String result = runMain(
                orderInput("3") + "5\n",
                path -> new OrderRepository(path) {

                    @Override
                    public void saveAll(List<OrderRecord> orders)
                            throws IOException {

                        throw new IOException(
                                "Simulated failure while saving order"
                        );
                    }
                }
        );

        assertTrue(result.contains(
                "ORDER CONFIRMED"
        ));

        assertTrue(result.contains(
                "Warning: Order was created but could not be saved."
        ));

        assertTrue(!result.contains(
                "Order saved successfully."
        ));
    }
    
    
    @Test
    void mainEntryPointRunsSuccessfully() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        System.setIn(new ByteArrayInputStream(
                "invalid-user\ninvalid-password\n"
                        .getBytes(StandardCharsets.UTF_8)
        ));

        System.setOut(new PrintStream(
                output, true, StandardCharsets.UTF_8
        ));

        Main.main(new String[]{});

        String result = output.toString(StandardCharsets.UTF_8);

        assertTrue(result.contains("Invalid username or password!"));
    }

    @Test
    void seedsDefaultUsersAndRestaurantsWhenFilesDoNotExist() throws Exception {
        Files.deleteIfExists(usersFile);
        Files.deleteIfExists(restaurantsFile);
        Files.deleteIfExists(ordersFile);

        String result = runMain("customer\ncustomer123\n99\n5\n");

        assertTrue(result.contains("Users loaded: 2"));
        assertTrue(result.contains("Restaurants loaded: 2"));
        assertTrue(result.contains("Invalid option. Please try again."));
        assertTrue(result.contains("Logged out successfully."));
    }

    @Test
    void handlesNoOrdersLegacyOrderDetailsAndEmptyCartInCli() throws Exception {
        Files.deleteIfExists(ordersFile);
        String emptyOrdersResult = runMain("customer\ncustomer123\n4\n3\n1\n0\n5\n");
        assertTrue(emptyOrdersResult.contains("You have no previous orders."));
        assertTrue(emptyOrdersResult.contains("No items were added. Order cancelled."));

        OrderRecord legacy = new OrderRecord(
                "customer", "Italian House", List.of("Pizza x 1 = 25.0"),
                "Nablus", "Rafidia", "Main", "Near gate",
                25.0, 4.0, 29.0, 0.5, "PENDING");
        legacy.setItemDetails(null);
        legacy.setScheduledDeliveryTime("2026-12-20T12:00");
        new OrderRepository(ordersFile).saveAll(List.of(legacy));

        String legacyResult = runMain("customer\ncustomer123\n4\n5\n");
        assertTrue(legacyResult.contains("Scheduled delivery: 2026-12-20T12:00"));
        assertTrue(legacyResult.contains("Pizza x 1 = 25.0"));
        assertTrue(legacyResult.contains("Details: Near gate"));
    }

    @Test
    void handlesNoOpenRestaurantsAndNoAvailableMenuItemsInCli() throws Exception {
        com.smartdelivery.domain.Restaurant closed = new com.smartdelivery.domain.Restaurant(
                "Closed Place", false, 10, java.util.Set.of("Nablus"));
        new com.smartdelivery.persistence.RestaurantRepository(restaurantsFile).saveAll(List.of(closed));

        String noOpen = runMain("customer\ncustomer123\n1\n2\n3\n5\n");
        assertTrue(noOpen.contains("No restaurants are currently open."));

        com.smartdelivery.domain.Restaurant noItems = new com.smartdelivery.domain.Restaurant(
                "Empty Menu", true, 10, java.util.Set.of("Nablus"));
        noItems.addMenuItem(new com.smartdelivery.domain.MenuItem("Hidden", 10, false));
        new com.smartdelivery.persistence.RestaurantRepository(restaurantsFile).saveAll(List.of(noItems));

        String emptyMenu = runMain("customer\ncustomer123\n2\n1\n3\n1\n5\n");
        assertTrue(emptyMenu.contains("No menu items are currently available."));
    }

    @Test
    void handlesIOExceptionAndInvalidDataWhenLoadingSystemData() throws Exception {
        String ioError = runMain("", path -> new OrderRepository(path) {
            @Override
            public List<OrderRecord> findAll() throws IOException {
                throw new IOException("Simulated load failure");
            }
        });
        assertTrue(ioError.contains("Could not load system data."));

        Files.writeString(restaurantsFile, "[ { \"name\": \"  \", \"open\": true, \"minOrderValue\": 10, \"deliveryAreas\": [\"Nablus\"] } ]");
        String invalidData = runMain("");
        assertTrue(invalidData.contains("System data contains invalid values."));
    }
    
}