package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.OrderRequest;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.AppRoot;
import com.smartdelivery.ui.FxTestHelper;
import com.smartdelivery.ui.Shell;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CustomerDashboardAndBrowseTest {

    @TempDir
    Path tempDir;

    private Object currentCenter(Shell shell) {
        return ((ScrollPane) ((BorderPane) shell.root()).getCenter()).getContent();
    }

    @Test
    void customerDashboardShowsEmptyAndActiveOrderStatesAndNavigates() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                CustomerDashboardView emptyView = new CustomerDashboardView(shell);
                assertNotNull(FxTestHelper.findLabelContaining(emptyView, "Hungry, Test?"));
                assertNotNull(FxTestHelper.findLabelContaining(emptyView, "Nothing in progress"));

                OrderSummary placed = services.customer().placeOrder(customer, new OrderRequest(
                        "Italian House",
                        List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                        "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.STANDARD, null));

                CustomerDashboardView withOrder = new CustomerDashboardView(shell);
                assertNotNull(FxTestHelper.findLabelContaining(withOrder, "Italian House"));
                FxTestHelper.findButton(withOrder, "Track").fire();
                assertInstanceOf(MyOrdersView.class, currentCenter(shell));

                FxTestHelper.findButton(withOrder, "Browse restaurants").fire();
                assertInstanceOf(RestaurantBrowseView.class, currentCenter(shell));

                FxTestHelper.findButton(withOrder, "See all").fire();
                assertInstanceOf(RestaurantBrowseView.class, currentCenter(shell));

                FxTestHelper.findButton(withOrder, "My orders").fire();
                assertInstanceOf(MyOrdersView.class, currentCenter(shell));
                assertNotNull(placed);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void customerDashboardAndBrowseHandleNoOpenRestaurants() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);
        for (RestaurantInfo info : services.restaurants().listRestaurants(manager)) {
            if (info.open()) {
                services.restaurants().setRestaurantOpen(manager, info.name(), false);
            }
        }

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                CustomerDashboardView dash = new CustomerDashboardView(shell);
                assertNotNull(FxTestHelper.findLabelContaining(dash, "No restaurants are open right now"));

                RestaurantBrowseView browse = new RestaurantBrowseView(shell);
                assertNotNull(FxTestHelper.findLabelContaining(browse, "No restaurants are open right now"));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void restaurantBrowseFiltersBySearchAndCuisineAndCardOpensMenu() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                RestaurantBrowseView view = new RestaurantBrowseView(shell);

                TextField search = FxTestHelper.findAll(view, TextField.class).get(0);
                @SuppressWarnings("unchecked")
                ComboBox<String> cuisine = FxTestHelper.findAll(view, ComboBox.class).get(0);

                // Match by dish name
                search.setText("Falafel");
                assertNotNull(FxTestHelper.findLabelContaining(view, "Shawarma Palace"));

                // Match by cuisine string
                search.setText("Healthy");
                assertNotNull(FxTestHelper.findLabelContaining(view, "Green Bowl"));

                // No match
                search.setText("SushiXYZ");
                assertNotNull(FxTestHelper.findLabelContaining(view, "No restaurants match your search"));

                // Clear search & pick cuisine filter
                search.setText("");
                cuisine.setValue("Pasta");
                assertNotNull(FxTestHelper.findLabelContaining(view, "Italian House"));

                FxTestHelper.findButton(view, "View menu").fire();
                assertInstanceOf(RestaurantMenuView.class, currentCenter(shell));

                // Test RestaurantCard null cuisine/description and click handler
                AtomicInteger cardClicks = new AtomicInteger();
                RestaurantInfo bare = new RestaurantInfo("Bare Cafe", true, 10.0,
                        List.of("Nablus"), null, null, null, FoodCategory.DRINK,
                        32.2, 35.2, List.of());
                VBox card = RestaurantCard.create(bare, cardClicks::incrementAndGet);
                assertNotNull(FxTestHelper.findLabelContaining(card, "Drinks"));
                card.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                        MouseButton.PRIMARY, 1, false, false, false, false,
                        true, false, false, false, false, false, null));
                assertEquals(1, cardClicks.get());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void restaurantMenuAddsItemsHandlesRestaurantConflictAndShowsEmptyMenu() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);
        services.restaurants().addRestaurant(manager, new com.smartdelivery.service.RestaurantForm(
                "Empty Bistro", true, 10.0, java.util.Set.of("Nablus"),
                "Other", "Empty", null, 32.2, 35.2));

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);

                RestaurantMenuView emptyMenu = new RestaurantMenuView(shell, "Empty Bistro");
                assertNotNull(FxTestHelper.findLabelContaining(emptyMenu, "no menu items yet"));

                RestaurantMenuView italian = new RestaurantMenuView(shell, "Italian House");
                List<Button> addButtons = FxTestHelper.findAll(italian, Button.class).stream()
                        .filter(b -> "Add".equals(b.getText())).toList();
                assertEquals(3, addButtons.size());
                assertFalse(addButtons.get(0).isDisabled());
                assertTrue(addButtons.get(2).isDisabled()); // Lasagna unavailable

                addButtons.get(0).fire();
                assertEquals(1, shell.cart().countProperty().get());
                assertNotNull(FxTestHelper.findLabelContaining(italian, "Items subtotal"));

                RestaurantMenuView burger = new RestaurantMenuView(shell, "Burger Station");
                assertNotNull(FxTestHelper.findLabelContaining(burger, "holds items from Italian House"));
                FxTestHelper.findButton(burger, "Go to cart").fire();
                assertInstanceOf(CheckoutView.class, currentCenter(shell));

                // Conflict dialog: Cancel keeps Italian House
                Button burgerAdd = FxTestHelper.findAll(burger, Button.class).stream()
                        .filter(b -> "Add".equals(b.getText())).findFirst().orElseThrow();
                FxTestHelper.withDialog(burgerAdd::fire,
                        pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                assertEquals("Italian House", shell.cart().getRestaurantName());

                // Conflict dialog: OK switches to Burger Station
                FxTestHelper.withDialog(burgerAdd::fire, pane -> {
                    ButtonType ok = pane.getButtonTypes().stream()
                            .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                            .findFirst().orElseThrow();
                    ((Button) pane.lookupButton(ok)).fire();
                });
                assertEquals("Burger Station", shell.cart().getRestaurantName());

                FxTestHelper.findButton(burger, "Checkout").fire();
                assertInstanceOf(CheckoutView.class, currentCenter(shell));
            } finally {
                stage.close();
            }
        });
    }
}
