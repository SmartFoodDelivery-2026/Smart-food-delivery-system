package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.persistence.OrderRecord;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.OrderRequest;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.AppRoot;
import com.smartdelivery.ui.FxTestHelper;
import com.smartdelivery.ui.Shell;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CheckoutAndMyOrdersViewTest {

    @TempDir
    Path tempDir;

    private Object currentCenter(Shell shell) {
        return ((ScrollPane) ((BorderPane) shell.root()).getCenter()).getContent();
    }

    @Test
    void checkoutShowsEmptyStateWhenCartIsEmptyAndBrowseNavigates() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                CheckoutView emptyView = new CheckoutView(shell);
                assertNotNull(FxTestHelper.findLabelContaining(emptyView, "Your cart is empty"));

                FxTestHelper.findButton(emptyView, "Browse restaurants").fire();
                assertInstanceOf(RestaurantBrowseView.class, currentCenter(shell));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void checkoutSkipsCartItemsRemovedFromRestaurantMenu() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                shell.cart().add("Italian House", "Margherita Pizza", 1);
                services.restaurants().removeMenuItem(manager, "Italian House", "Margherita Pizza");

                CheckoutView view = new CheckoutView(shell);
                long integerSpinners = FxTestHelper.findAll(view, Spinner.class).stream()
                        .filter(spinner -> spinner.getValue() instanceof Integer).count();
                assertEquals(2, integerSpinners, "Only the delivery time controls should remain");
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void checkoutValidatesSwitchesOrderTypesUpdatesQuantitiesAndPlacesOrder() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                shell.cart().add("Italian House", "Margherita Pizza", 1);
                shell.cart().add("Italian House", "Pasta Alfredo", 1);

                CheckoutView view = new CheckoutView(shell);
                Button placeBtn = (Button) FxTestHelper.findButton(view, "Place order");
                assertTrue(placeBtn.isDisabled()); // area & street are blank

                List<TextField> fields = FxTestHelper.findAll(view, TextField.class);
                // fields: area, street, details (+ editable distance spinner editor)
                TextField area = fields.stream()
                        .filter(f -> "Area / neighbourhood".equals(f.getPromptText()))
                        .findFirst().orElseThrow();
                TextField street = fields.stream()
                        .filter(f -> "Street".equals(f.getPromptText()))
                        .findFirst().orElseThrow();
                area.setText("Rafidia");
                street.setText("University St");
                assertFalse(placeBtn.isDisabled());

                ToggleButton express = (ToggleButton) FxTestHelper.findButton(view, "Express (+NIS 5.00)");
                express.setSelected(true);
                assertNotNull(FxTestHelper.findLabelContaining(view, "Express fee"));

                ToggleButton scheduled = (ToggleButton) FxTestHelper.findButton(view, "Scheduled");
                scheduled.setSelected(true);
                DatePicker picker = FxTestHelper.findAll(view, DatePicker.class).get(0);
                picker.setValue(LocalDate.now().minusDays(1));
                assertTrue(placeBtn.isDisabled());
                picker.setValue(LocalDate.now().plusDays(1));
                assertFalse(placeBtn.isDisabled());

                ToggleButton standard = (ToggleButton) FxTestHelper.findButton(view, "Standard");
                standard.setSelected(true);
                assertNotNull(FxTestHelper.findLabelContaining(view, "Normal delivery, priced by distance."));

                // Increment item quantity spinner
                @SuppressWarnings("unchecked")
                Spinner<Integer> firstItemQty = FxTestHelper.findAll(view, Spinner.class).stream()
                        .filter(s -> s.getValue() instanceof Integer && ((Integer) s.getValue()) == 1)
                        .findFirst().orElseThrow();
                firstItemQty.getValueFactory().setValue(2);
                assertEquals(3, shell.cart().countProperty().get());

                // Remove one item via trash icon button (text == "")
                Button removeItem = FxTestHelper.findAll(view, Button.class).stream()
                        .filter(b -> "".equals(b.getText()) && b.getGraphic() != null)
                        .findFirst().orElseThrow();
                removeItem.fire();
                assertEquals(1, shell.cart().countProperty().get());

                // Place order on active view after refresh
                CheckoutView finalCheckout = (CheckoutView) currentCenter(shell);
                TextField finalArea = FxTestHelper.findAll(finalCheckout, TextField.class).stream()
                        .filter(f -> "Area / neighbourhood".equals(f.getPromptText()))
                        .findFirst().orElseThrow();
                TextField finalStreet = FxTestHelper.findAll(finalCheckout, TextField.class).stream()
                        .filter(f -> "Street".equals(f.getPromptText()))
                        .findFirst().orElseThrow();
                finalArea.setText("Rafidia");
                finalStreet.setText("University St");

                FxTestHelper.findButton(finalCheckout, "Place order").fire();
                assertTrue(shell.cart().isEmpty());
                assertInstanceOf(MyOrdersView.class, currentCenter(shell));
                assertEquals(1, services.customer().myOrders(customer).size());

                // Setting only item spinner to 0 transitions back to empty CheckoutView
                shell.cart().add("Italian House", "Margherita Pizza", 1);
                CheckoutView zeroQtyView = new CheckoutView(shell);
                @SuppressWarnings("unchecked")
                Spinner<Integer> singleQty = FxTestHelper.findAll(zeroQtyView, Spinner.class).stream()
                        .filter(s -> s.getValue() instanceof Integer && ((Integer) s.getValue()) == 1)
                        .findFirst().orElseThrow();
                singleQty.getValueFactory().setValue(0);
                assertTrue(shell.cart().isEmpty());
                assertInstanceOf(CheckoutView.class, currentCenter(shell));

                // Test Clear cart button and Add more items button
                shell.cart().add("Italian House", "Margherita Pizza", 1);
                CheckoutView forClear = new CheckoutView(shell);
                FxTestHelper.findButton(forClear, "Add more items").fire();
                assertInstanceOf(RestaurantMenuView.class, currentCenter(shell));

                CheckoutView clearView = new CheckoutView(shell);
                FxTestHelper.findButton(clearView, "Clear cart").fire();
                assertTrue(shell.cart().isEmpty());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void myOrdersAndOrderDetailsPanelRenderEmptyAndAllOrderStates() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, customer);
                MyOrdersView empty = new MyOrdersView(shell, null);
                assertNotNull(FxTestHelper.findLabelContaining(empty, "No orders yet"));

                OrderSummary express = services.customer().placeOrder(customer, new OrderRequest(
                        "Italian House",
                        List.of(new OrderRequest.CartLine("Margherita Pizza", 2)),
                        "Nablus", "Rafidia", "Main St", "Near gate", 3.0, OrderType.EXPRESS, null));
                OrderSummary scheduled = services.customer().placeOrder(customer, new OrderRequest(
                        "Italian House",
                        List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                        "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.SCHEDULED,
                        LocalDateTime.now().plusDays(1)));
                OrderSummary cancelled = services.customer().placeOrder(customer, new OrderRequest(
                        "Italian House",
                        List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                        "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.STANDARD, null));

                services.orders().cancelOrder(manager, cancelled.id());
                services.orders().updateStatus(manager, express.id(), OrderStatus.CONFIRMED);
                services.orders().updateStatus(manager, express.id(), OrderStatus.PREPARING);
                services.orders().updateStatus(manager, express.id(), OrderStatus.READY);
                services.drivers().assignDriver(manager, express.id(), "D-101");
                services.orders().updateStatus(manager, express.id(), OrderStatus.OUT_FOR_DELIVERY);
                services.orders().updateStatus(manager, express.id(), OrderStatus.DELIVERED);
                services.payments().recordCashPayment(manager, express.id());

                MyOrdersView populated = new MyOrdersView(shell, express.id());
                @SuppressWarnings("unchecked")
                TableView<OrderSummary> table = FxTestHelper.findAll(populated, TableView.class).get(0);
                assertEquals(3, table.getItems().size());
                assertEquals(express.id(), table.getSelectionModel().getSelectedItem().id());
                assertEquals("Express", table.getColumns().get(2).getCellData(2));
                assertNotNull(table.getColumns().get(3).getCellData(2));
                assertNotNull(table.getColumns().get(4).getCellData(2));
                assertNotNull(FxTestHelper.findLabelContaining(populated, "Express fee"));

                table.getSelectionModel().select(scheduled);
                assertNotNull(FxTestHelper.findLabelContaining(populated, "Scheduled"));

                table.getSelectionModel().select(cancelled);
                assertNotNull(FxTestHelper.findLabelContaining(populated, "This order was cancelled."));

                table.getSelectionModel().clearSelection();
                assertNull(table.getSelectionModel().getSelectedItem());
                assertFalse(FxTestHelper.findAll(populated, javafx.scene.control.Label.class).stream()
                        .anyMatch(label -> label.getText() != null && label.getText().contains("This order was cancelled.")));
                table.getSelectionModel().select(scheduled);

                FxTestHelper.findButton(populated, "Refresh").fire();
                assertInstanceOf(MyOrdersView.class, currentCenter(shell));

                // Also verify OrderDetailsPanel with showCustomer=true and legacy 0-subtotal line
                OrderSummary legacyLike = new OrderSummary(
                        "ORD-0099", "customer", "Test Customer", "Italian House",
                        OrderType.STANDARD, OrderStatus.READY, false, null, null,
                        25.0, 4.0, 0.0, 29.0, 0.0, 2.0, "2026-12-19T12:00:00", null,
                        null, null, "Street, Nablus",
                        List.of(new OrderSummary.Line("Legacy Pizza", 0, 1, 0)));
                VBox panel = OrderDetailsPanel.create(legacyLike, true);
                assertNotNull(FxTestHelper.findLabelContaining(panel, "Test Customer (customer)"));
                assertNotNull(FxTestHelper.findLabelContaining(panel, "Not assigned yet"));
            } finally {
                stage.close();
            }
        });
    }
}
