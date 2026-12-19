package com.smartdelivery.service;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomerServiceTest {

    @TempDir
    Path tempDir;

    private static OrderRequest standardRequest(String restaurant, List<OrderRequest.CartLine> lines,
                                                String city, String details, double distance) {
        return new OrderRequest(restaurant, lines, city, "Rafidia", "Main St",
                details, distance, OrderType.STANDARD, null);
    }

    @Test
    void enforcesCustomerAccessOnAllOperations() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        CustomerService service = new CustomerService(store);
        User manager = ServiceTestHelper.defaultManager(store);
        OrderRequest req = standardRequest("Italian House",
                List.of(new OrderRequest.CartLine("Margherita Pizza", 1)), "Nablus", null, 3.0);

        for (User actor : new User[] {null, manager}) {
            assertThrows(AccessDeniedException.class, () -> service.browseRestaurants(actor));
            assertThrows(AccessDeniedException.class, () -> service.getRestaurant(actor, "Italian House"));
            assertThrows(AccessDeniedException.class, () -> service.quote(actor, req));
            assertThrows(AccessDeniedException.class, () -> service.placeOrder(actor, req));
            assertThrows(AccessDeniedException.class, () -> service.myOrders(actor));
            assertThrows(AccessDeniedException.class, () -> service.myOrder(actor, "ORD-0001"));
        }
    }

    @Test
    void browseRestaurantsReturnsOnlyOpenRestaurants() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        List<RestaurantInfo> open = services.customer().browseRestaurants(customer);

        assertEquals(4, open.size());
        assertTrue(open.stream().allMatch(RestaurantInfo::open));
        assertFalse(open.stream().anyMatch(r -> r.name().equals("Sweet Corner")));
    }

    @Test
    void getRestaurantReturnsFullMenuAndRejectsClosedOrUnknownRestaurant() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        RestaurantInfo italian = services.customer().getRestaurant(customer, "Italian House");
        assertEquals(3, italian.menu().size());
        assertEquals(2, italian.availableItemCount());

        IllegalArgumentException closed = assertThrows(IllegalArgumentException.class,
                () -> services.customer().getRestaurant(customer, "Sweet Corner"));
        assertEquals("This restaurant is currently closed", closed.getMessage());

        assertThrows(IllegalArgumentException.class,
                () -> services.customer().getRestaurant(customer, "Does Not Exist"));
    }

    @Test
    void quoteCalculatesValidStandardExpressAndScheduledOrders() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);
        List<OrderRequest.CartLine> lines = List.of(
                new OrderRequest.CartLine("Margherita Pizza", 1)); // 25.0, min 20.0

        OrderQuote standard = services.customer().quote(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", "   ", 3.0, OrderType.STANDARD, null));
        assertTrue(standard.valid());
        assertNull(standard.problem());
        assertEquals(25.0, standard.foodTotal(), 0.001);
        assertEquals(6.0, standard.deliveryCost(), 0.001);
        assertEquals(0.0, standard.expressFee(), 0.001);
        assertEquals(31.0, standard.total(), 0.001);
        assertEquals(0.5, standard.totalWeight(), 0.001);
        assertEquals(20.0, standard.minimumOrder(), 0.001);

        OrderQuote express = services.customer().quote(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", "Floor 1", 3.0, OrderType.EXPRESS, null));
        assertTrue(express.valid());
        assertEquals(5.0, express.expressFee(), 0.001);
        assertEquals(11.0, express.deliveryCost(), 0.001);
        assertEquals(36.0, express.total(), 0.001);

        OrderQuote scheduled = services.customer().quote(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", null, 2.0, OrderType.SCHEDULED,
                        LocalDateTime.now().plusDays(1)));
        assertTrue(scheduled.valid());
        assertEquals(0.0, scheduled.expressFee(), 0.001);
        assertEquals(29.0, scheduled.total(), 0.001);

        OrderQuote nullType = services.customer().quote(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", null, 2.0, null, null));
        assertTrue(nullType.valid());
        assertEquals(0.0, nullType.expressFee(), 0.001);
    }

    @Test
    void quoteReportsRuleViolationsWithoutThrowing() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);
        List<OrderRequest.CartLine> validLines = List.of(
                new OrderRequest.CartLine("Margherita Pizza", 1));

        OrderQuote closed = services.customer().quote(customer,
                standardRequest("Sweet Corner", List.of(new OrderRequest.CartLine("Knafeh", 1)),
                        "Nablus", null, 2.0));
        assertFalse(closed.valid());
        assertEquals("This restaurant is currently closed", closed.problem());

        OrderQuote nullLines = services.customer().quote(customer,
                standardRequest("Italian House", null, "Nablus", null, 2.0));
        assertFalse(nullLines.valid());
        assertEquals("Add at least one item to your order", nullLines.problem());

        OrderQuote emptyLines = services.customer().quote(customer,
                standardRequest("Italian House", List.of(), "Nablus", null, 2.0));
        assertFalse(emptyLines.valid());

        OrderQuote badDistanceExpress = services.customer().quote(customer,
                new OrderRequest("Italian House", validLines, "Nablus", "Rafidia",
                        "Main St", null, 0.0, OrderType.EXPRESS, null));
        assertFalse(badDistanceExpress.valid());
        assertEquals("Distance must be a positive number", badDistanceExpress.problem());
        assertEquals(0.0, badDistanceExpress.deliveryCost(), 0.001);
        assertEquals(25.0, badDistanceExpress.total(), 0.001);

        OrderQuote infiniteDistance = services.customer().quote(customer,
                standardRequest("Italian House", validLines, "Nablus", null, Double.POSITIVE_INFINITY));
        assertFalse(infiniteDistance.valid());
        assertEquals(0.0, infiniteDistance.deliveryCost(), 0.001);

        OrderQuote uncoveredExpress = services.customer().quote(customer,
                new OrderRequest("Italian House", validLines, "Jenin", "Center",
                        "Main St", null, 3.0, OrderType.EXPRESS, null));
        assertFalse(uncoveredExpress.valid());
        assertEquals(6.0, uncoveredExpress.deliveryCost(), 0.001);
        assertEquals(36.0, uncoveredExpress.total(), 0.001);

        OrderQuote belowMin = services.customer().quote(customer,
                standardRequest("Italian House",
                        List.of(new OrderRequest.CartLine("Margherita Pizza", 0)),
                        "Nablus", null, 2.0));
        assertFalse(belowMin.valid());

        OrderQuote pastSchedule = services.customer().quote(customer,
                new OrderRequest("Italian House", validLines, "Nablus", "Rafidia",
                        "Main St", null, 2.0, OrderType.SCHEDULED,
                        LocalDateTime.now().minusHours(1)));
        assertFalse(pastSchedule.valid());
    }

    @Test
    void placeOrderPersistsStandardExpressScheduledAndMyOrders() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);
        List<OrderRequest.CartLine> lines = List.of(
                new OrderRequest.CartLine("Margherita Pizza", 1));

        OrderSummary s1 = services.customer().placeOrder(customer,
                new OrderRequest("Italian House", lines, " Nablus ", " Rafidia ",
                        " Main St ", "  ", 2.0, null, null));
        assertEquals("ORD-0001", s1.id());
        assertEquals(OrderType.STANDARD, s1.type());
        assertEquals("Main St, Rafidia, Nablus", s1.address());

        OrderSummary s2 = services.customer().placeOrder(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", " Apt 4 ", 2.0, OrderType.EXPRESS, null));
        assertEquals("ORD-0002", s2.id());
        assertEquals(OrderType.EXPRESS, s2.type());
        assertEquals(5.0, s2.expressFee(), 0.001);
        assertEquals("Main St, Rafidia, Nablus (Apt 4)", s2.address());

        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1).withNano(0);
        OrderSummary s3 = services.customer().placeOrder(customer,
                new OrderRequest("Italian House", lines, "Nablus", "Rafidia",
                        "Main St", null, 2.0, OrderType.SCHEDULED, tomorrow));
        assertEquals("ORD-0003", s3.id());
        assertEquals(OrderType.SCHEDULED, s3.type());
        assertEquals(tomorrow.toString(), s3.scheduledFor());

        AppServices reloaded = new AppServices(tempDir);
        List<OrderSummary> mine = reloaded.customer().myOrders(customer);
        assertEquals(3, mine.size());
        assertEquals("ORD-0003", mine.get(0).id());
        assertEquals("ORD-0001", mine.get(2).id());
        assertEquals(OrderStatus.PENDING, reloaded.customer().myOrder(customer, "ORD-0002").status());
    }

    @Test
    void myOrdersAndMyOrderRestrictVisibilityToOwner() {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        User other = User.restore("Other", "other", "hash", "salt", Role.CUSTOMER);
        store.users.add(other);
        store.saveUsers();

        OrderRecord ownRecord = ServiceTestHelper.sampleOrderRecord(
                "ORD-0001", "customer", "Italian House", OrderStatus.PENDING.name());
        OrderRecord otherRecord = ServiceTestHelper.sampleOrderRecord(
                "ORD-0002", "other", "Italian House", OrderStatus.PENDING.name());
        store.orders.add(ownRecord);
        store.orders.add(otherRecord);
        store.saveOrders();

        CustomerService service = new CustomerService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);

        List<OrderSummary> mine = service.myOrders(customer);
        assertEquals(1, mine.size());
        assertEquals("ORD-0001", mine.get(0).id());

        assertEquals("ORD-0001", service.myOrder(customer, "ORD-0001").id());
        assertThrows(AccessDeniedException.class, () -> service.myOrder(customer, "ORD-0002"));
        assertThrows(IllegalArgumentException.class, () -> service.myOrder(customer, "ORD-9999"));
    }

    @Test
    void placeOrderRollsBackInMemoryRecordWhenSaveFails() throws IOException {
        DataStore store = ServiceTestHelper.newStore(tempDir);
        CustomerService service = new CustomerService(store);
        User customer = ServiceTestHelper.defaultCustomer(store);

        Path ordersDir = tempDir.resolve("orders.json");
        Files.deleteIfExists(ordersDir);
        Files.createDirectories(ordersDir);
        Files.writeString(ordersDir.resolve("lock.txt"), "lock");

        OrderRequest req = standardRequest("Italian House",
                List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                "Nablus", null, 2.0);

        assertThrows(StorageException.class, () -> service.placeOrder(customer, req));
        assertTrue(store.orders.isEmpty());
    }
}
