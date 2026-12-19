package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.DriverSelectionMode;
import com.smartdelivery.service.DriverSummary;
import com.smartdelivery.service.OrderRequest;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.AppRoot;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.FxTestHelper;
import com.smartdelivery.ui.Shell;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ManagerDashboardAndOrderViewsTest {

    @TempDir
    Path tempDir;

    private Object currentCenter(Shell shell) {
        return ((ScrollPane) ((BorderPane) shell.root()).getCenter()).getContent();
    }

    @Test
    void managerDashboardDisplaysStatsAndQuickActionNavigationWorks() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);

        services.customer().placeOrder(customer, new OrderRequest(
                "Italian House",
                List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.STANDARD, null));

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);
                ManagerDashboardView dash = new ManagerDashboardView(shell);

                assertNotNull(FxTestHelper.findLabelContaining(dash, "1 pending order(s)"));
                @SuppressWarnings("unchecked")
                TableView<OrderSummary> recentTable = FxTestHelper.findAll(dash, TableView.class).get(0);
                assertEquals(1, recentTable.getItems().size());
                assertEquals("ORD-0001", recentTable.getItems().get(0).id());
                assertNotNull(recentTable.getColumns().get(3).getCellData(0));
                assertEquals("NIS 29.00", recentTable.getColumns().get(4).getCellData(0));

                FxTestHelper.findButton(dash, "Manage orders").fire();
                assertInstanceOf(OrderManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "Assign drivers").fire();
                assertInstanceOf(DriverManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "Record payments").fire();
                assertInstanceOf(PaymentManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "Restaurants").fire();
                assertInstanceOf(RestaurantManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "Edit menus").fire();
                assertInstanceOf(MenuManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "View all orders").fire();
                assertInstanceOf(OrderManagementView.class, currentCenter(shell));

                FxTestHelper.findButton(dash, "Refresh").fire();
                assertInstanceOf(ManagerDashboardView.class, currentCenter(shell));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void orderManagementFiltersAdvancesCancelsAssignsDriverAndRecordsPayment() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);

        OrderSummary first = services.customer().placeOrder(customer, new OrderRequest(
                "Italian House",
                List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.STANDARD, null));
        OrderSummary second = services.customer().placeOrder(customer, new OrderRequest(
                "Burger Station",
                List.of(new OrderRequest.CartLine("Classic Burger", 1)),
                "Nablus", "Center", "Street 2", null, 3.0, OrderType.EXPRESS, null));

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);
                OrderManagementView view = new OrderManagementView(shell);

                @SuppressWarnings("unchecked")
                TableView<OrderSummary> table = FxTestHelper.findAll(view, TableView.class).get(0);
                assertEquals(2, table.getItems().size());

                TextField search = FxTestHelper.findAll(view, TextField.class).get(0);
                @SuppressWarnings("unchecked")
                List<ComboBox<String>> combos = (List<ComboBox<String>>) (List<?>) FxTestHelper.findAll(view, ComboBox.class);
                ComboBox<String> statusBox = combos.get(0);
                ComboBox<String> typeBox = combos.get(1);
                ComboBox<String> paymentBox = combos.get(2);

                search.setText("Burger");
                assertEquals(1, table.getItems().size());
                statusBox.setValue(Fmt.status(OrderStatus.PENDING));
                typeBox.setValue(OrderType.EXPRESS.getLabel());
                paymentBox.setValue("Unpaid");
                assertEquals(1, table.getItems().size());

                paymentBox.setValue("Paid");
                assertEquals(0, table.getItems().size());

                FxTestHelper.findButton(view, "Clear filters").fire();
                assertEquals(2, table.getItems().size());

                // Select first order -> advance through lifecycle + assign/reassign driver + pay
                table.getSelectionModel().select(
                        table.getItems().stream().filter(o -> o.id().equals(first.id())).findFirst().orElseThrow());

                FxTestHelper.findButton(view, "Mark as Confirmed").fire();
                FxTestHelper.findButton(view, "Mark as Preparing").fire();
                FxTestHelper.findButton(view, "Mark as Ready").fire();

                // Assign driver manually (testing validation error when null first, then choosing driver)
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Assign driver").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            RadioButton manual = (RadioButton) FxTestHelper.findButton(content, "Choose a driver");
                            manual.setSelected(true);

                            @SuppressWarnings("unchecked")
                            List<ComboBox<?>> dlgCombos = (List<ComboBox<?>>) (List<?>) FxTestHelper.findAll(content, ComboBox.class);
                            @SuppressWarnings("unchecked")
                            ComboBox<DriverSelectionMode> strategyCombo = (ComboBox<DriverSelectionMode>) dlgCombos.get(0);
                            @SuppressWarnings("unchecked")
                            ComboBox<DriverSummary> driverCombo = (ComboBox<DriverSummary>) dlgCombos.get(1);

                            assertEquals("", strategyCombo.getConverter().toString(null));
                            assertNull(strategyCombo.getConverter().fromString("x"));
                            assertEquals("", driverCombo.getConverter().toString(null));
                            assertNull(driverCombo.getConverter().fromString("x"));

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            Button okBtn = (Button) pane.lookupButton(ok);

                            okBtn.fire(); // validation error: Choose a driver first
                            Label err = (Label) content.getChildren().get(1);
                            assertTrue(err.isVisible());

                            driverCombo.getSelectionModel().selectFirst();
                            okBtn.fire();
                        });

                // Reassign driver using smart selection (FASTEST)
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Reassign driver").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            @SuppressWarnings("unchecked")
                            ComboBox<DriverSelectionMode> strategyCombo = (ComboBox<DriverSelectionMode>) FxTestHelper.findAll(content, ComboBox.class).get(0);
                            strategyCombo.setValue(DriverSelectionMode.FASTEST);

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });

                // Reassign driver manually again
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Reassign driver").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            ((RadioButton) FxTestHelper.findButton(content, "Choose a driver")).setSelected(true);
                            @SuppressWarnings("unchecked")
                            ComboBox<DriverSummary> driverCombo = (ComboBox<DriverSummary>) FxTestHelper.findAll(content, ComboBox.class).get(1);
                            driverCombo.getSelectionModel().selectFirst();

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });

                FxTestHelper.findButton(view, "Mark as Out for delivery").fire();
                FxTestHelper.findButton(view, "Mark as Delivered").fire();
                assertTrue(FxTestHelper.findButton(view, "No further steps").isDisabled());

                // Record cash payment
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Record cash payment").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertTrue(services.orders().getOrder(manager, first.id()).paid());

                // Select second pending order and cancel it
                table.getSelectionModel().select(
                        table.getItems().stream().filter(o -> o.id().equals(second.id())).findFirst().orElseThrow());
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Cancel order").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertEquals(OrderStatus.CANCELLED, services.orders().getOrder(manager, second.id()).status());

                // Verify table column cell factories across Paid, Cancelled, and Unpaid rows
                for (int r = 0; r < table.getItems().size(); r++) {
                    assertNotNull(table.getColumns().get(3).getCellData(r));
                    assertNotNull(table.getColumns().get(4).getCellData(r));
                    assertNotNull(table.getColumns().get(5).getCellData(r));
                    assertNotNull(table.getColumns().get(6).getCellData(r));
                }

                FxTestHelper.findButton(view, "Refresh").fire();
            } finally {
                stage.close();
            }
        });
    }
}
