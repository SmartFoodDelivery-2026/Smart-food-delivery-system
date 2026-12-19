package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.MenuItemInfo;
import com.smartdelivery.service.OrderRequest;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.service.PaymentFilter;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.AppRoot;
import com.smartdelivery.ui.FxTestHelper;
import com.smartdelivery.ui.Shell;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ManagerAdminViewsTest {

    @TempDir
    Path tempDir;

    private Object currentCenter(Shell shell) {
        return ((ScrollPane) ((BorderPane) shell.root()).getCenter()).getContent();
    }

    @Test
    void restaurantManagementAddsEditsTogglesAndNavigatesToMenus() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);
                RestaurantManagementView view = new RestaurantManagementView(shell);

                @SuppressWarnings("unchecked")
                TableView<RestaurantInfo> table = FxTestHelper.findAll(view, TableView.class).get(0);
                assertEquals(5, table.getItems().size());
                assertTrue(FxTestHelper.findButton(view, "Edit").isDisabled());

                // Add restaurant with invalid number first, then fix
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Add restaurant").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            List<TextField> fields = FxTestHelper.findAll(content, TextField.class);
                            TextField name = fields.get(0);
                            TextField cuisine = fields.get(1);
                            TextField minOrder = fields.get(2);
                            TextField areas = fields.get(3);
                            TextArea desc = FxTestHelper.findAll(content, TextArea.class).get(0);

                            name.setText("Falafel Corner");
                            cuisine.setText("Middle Eastern");
                            desc.setText("Crispy falafel");
                            minOrder.setText("abc");
                            // A trailing empty entry is ignored when the list is parsed.
                            areas.setText("Nablus, ");

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            Button okBtn = (Button) pane.lookupButton(ok);

                            okBtn.fire();
                            Label err = (Label) content.getChildren().get(1);
                            assertTrue(err.isVisible());
                            assertEquals("Minimum order must be a number", err.getText());

                            minOrder.setText("12.5");
                            okBtn.fire();
                        });

                assertEquals(6, table.getItems().size());
                assertEquals("Falafel Corner", table.getSelectionModel().getSelectedItem().name());
                assertEquals(List.of("Nablus"),
                        table.getSelectionModel().getSelectedItem().deliveryAreas());

                // Edit selected restaurant & click Remove photo
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Edit").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            FxTestHelper.findButton(content, "Remove photo").fire();
                            TextArea desc = FxTestHelper.findAll(content, TextArea.class).get(0);
                            desc.setText("Updated description");

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertEquals("Updated description",
                        services.restaurants().getRestaurant(manager, "Falafel Corner").description());

                // Deactivate -> cancel first, then confirm, then Activate
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Deactivate").fire(),
                        pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                assertTrue(services.restaurants().getRestaurant(manager, "Falafel Corner").open());

                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Deactivate").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertFalse(services.restaurants().getRestaurant(manager, "Falafel Corner").open());

                FxTestHelper.findButton(view, "Activate").fire();
                assertTrue(services.restaurants().getRestaurant(manager, "Falafel Corner").open());

                // Cancel add/edit dialogs & verify cell renderers (including null/blank cuisine)
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Add restaurant").fire(),
                        pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                services.restaurants().addRestaurant(manager, new com.smartdelivery.service.RestaurantForm(
                        "No Cuisine Grill", false, 5.0, java.util.Set.of("Nablus"),
                        null, null, null, 32.2, 35.2));
                table.getSelectionModel().selectLast();
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Edit").fire(),
                        pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                for (int r = 0; r < table.getItems().size(); r++) {
                    for (int c = 0; c < table.getColumns().size(); c++) {
                        assertNotNull(table.getColumns().get(c).getCellData(r));
                    }
                }
                table.getSelectionModel().selectFirst();

                FxTestHelper.findButton(view, "Manage menu").fire();
                assertInstanceOf(MenuManagementView.class, currentCenter(shell));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void menuManagementAddsEditsTogglesAndRemovesItems() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);
                MenuManagementView view = new MenuManagementView(shell, "Italian House");

                @SuppressWarnings("unchecked")
                TableView<MenuItemInfo> table = FxTestHelper.findAll(view, TableView.class).get(0);
                assertEquals(3, table.getItems().size());
                assertTrue(FxTestHelper.findButton(view, "Edit").isDisabled());

                // Add item with explicit category and weight
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Add item").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            List<TextField> fields = FxTestHelper.findAll(content, TextField.class);
                            fields.get(0).setText("Bruschetta");
                            fields.get(1).setText("16");
                            fields.get(2).setText("0.25");
                            @SuppressWarnings("unchecked")
                            ComboBox<String> cat = FxTestHelper.findAll(content, ComboBox.class).get(0);
                            cat.setValue(FoodCategory.SALAD.getLabel());
                            CheckBox avail = FxTestHelper.findAll(content, CheckBox.class).get(0);
                            avail.setSelected(true);

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertEquals(4, table.getItems().size());

                // Select Bruschetta -> Edit without weight & auto category
                table.getSelectionModel().selectLast();
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Edit").fire(),
                        pane -> {
                            VBox content = (VBox) pane.getContent();
                            List<TextField> fields = FxTestHelper.findAll(content, TextField.class);
                            fields.get(0).setText("Garlic Bread");
                            fields.get(1).setText("14");
                            fields.get(2).setText("");

                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertTrue(table.getItems().stream().anyMatch(i -> i.name().equals("Garlic Bread")));

                // Toggle availability twice (unavailable then back to available)
                table.getSelectionModel().selectLast();
                FxTestHelper.findButton(view, "Change availability").fire();
                assertFalse(table.getItems().get(3).available());
                table.getSelectionModel().selectLast();
                FxTestHelper.findButton(view, "Change availability").fire();
                assertTrue(table.getItems().get(3).available());

                for (int r = 0; r < table.getItems().size(); r++) {
                    for (int c = 0; c < table.getColumns().size(); c++) {
                        assertNotNull(table.getColumns().get(c).getCellData(r));
                    }
                }

                // Remove -> Cancel then OK
                table.getSelectionModel().selectLast();
                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Remove").fire(),
                        pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
                assertEquals(4, table.getItems().size());

                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Remove").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertEquals(3, table.getItems().size());

                // Switch restaurant in picker
                @SuppressWarnings("unchecked")
                ComboBox<String> picker = FxTestHelper.findAll(view, ComboBox.class).get(0);
                picker.setValue("Sweet Corner");
                assertNotNull(FxTestHelper.findLabelContaining(view, "Inactive - hidden from customers"));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void menuEditFormReflectsUnavailableItemState() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        services.restaurants().setItemAvailable(manager, "Italian House", "Margherita Pizza", false);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);
                MenuManagementView view = new MenuManagementView(shell, "Italian House");
                @SuppressWarnings("unchecked")
                TableView<MenuItemInfo> table = FxTestHelper.findAll(view, TableView.class).get(0);
                table.getSelectionModel().select(table.getItems().stream()
                        .filter(item -> item.name().equals("Margherita Pizza")).findFirst().orElseThrow());

                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(view, "Edit").fire(),
                        pane -> {
                            CheckBox available = FxTestHelper.findAll(pane.getContent(), CheckBox.class).get(0);
                            assertFalse(available.isSelected());
                            ((Button) pane.lookupButton(ButtonType.CANCEL)).fire();
                        });
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void driverAndPaymentManagementViewsHandleAssignmentsAndPayments() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);
        User customer = ServiceTestHelper.customer(services);

        OrderSummary activeOrder = services.customer().placeOrder(customer, new OrderRequest(
                "Italian House",
                List.of(new OrderRequest.CartLine("Margherita Pizza", 1)),
                "Nablus", "Rafidia", "Main St", null, 2.0, OrderType.STANDARD, null));
        OrderSummary cancelledOrder = services.customer().placeOrder(customer, new OrderRequest(
                "Burger Station",
                List.of(new OrderRequest.CartLine("Classic Burger", 1)),
                "Nablus", "Center", "Main St", null, 2.0, OrderType.STANDARD, null));
        services.orders().cancelOrder(manager, cancelledOrder.id());

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                Shell shell = new Shell(new AppRoot(stage, services), services, manager);

                // DriverManagementView
                DriverManagementView driverView = new DriverManagementView(shell);
                @SuppressWarnings("unchecked")
                List<TableView<?>> driverTables = (List<TableView<?>>) (List<?>) FxTestHelper.findAll(driverView, TableView.class);
                assertEquals(6, driverTables.get(0).getItems().size());
                assertEquals(1, driverTables.get(1).getItems().size());
                assertTrue(FxTestHelper.findButton(driverView, "Assign driver").isDisabled());

                driverTables.get(1).getSelectionModel().selectFirst();
                assertFalse(FxTestHelper.findButton(driverView, "Assign driver").isDisabled());

                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(driverView, "Assign driver").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertNotNull(services.orders().getOrder(manager, activeOrder.id()).driverId());
                assertInstanceOf(DriverManagementView.class, currentCenter(shell));

                // Re-open DriverManagementView to verify busy driver assignment display & Reassign label
                DriverManagementView refreshedDriverView = new DriverManagementView(shell);
                @SuppressWarnings("unchecked")
                TableView<?> refreshedDrivers = FxTestHelper.findAll(refreshedDriverView, TableView.class).get(0);
                for (int r = 0; r < refreshedDrivers.getItems().size(); r++) {
                    for (int c = 0; c < refreshedDrivers.getColumns().size(); c++) {
                        assertNotNull(refreshedDrivers.getColumns().get(c).getCellData(r));
                    }
                }
                @SuppressWarnings("unchecked")
                TableView<OrderSummary> activeTable = (TableView<OrderSummary>) FxTestHelper.findAll(refreshedDriverView, TableView.class).get(1);
                for (int c = 0; c < activeTable.getColumns().size(); c++) {
                    assertNotNull(activeTable.getColumns().get(c).getCellData(0));
                }
                activeTable.getSelectionModel().selectFirst();
                assertNotNull(FxTestHelper.findButton(refreshedDriverView, "Reassign driver"));
                FxTestHelper.findButton(refreshedDriverView, "Refresh").fire();

                OrderSummary unassigned = services.customer().placeOrder(customer, new OrderRequest(
                        "Burger Station",
                        List.of(new OrderRequest.CartLine("Classic Burger", 1)),
                        "Nablus", "Center", "Main St", null, 2.0, OrderType.STANDARD, null));
                DriverManagementView withUnassigned = new DriverManagementView(shell);
                @SuppressWarnings("unchecked")
                TableView<OrderSummary> activeWithUnassigned = (TableView<OrderSummary>) FxTestHelper.findAll(withUnassigned, TableView.class).get(1);
                for (int r = 0; r < activeWithUnassigned.getItems().size(); r++) {
                    assertNotNull(activeWithUnassigned.getColumns().get(5).getCellData(r));
                }
                assertNotNull(unassigned);

                // PaymentManagementView
                PaymentManagementView paymentView = new PaymentManagementView(shell);
                @SuppressWarnings("unchecked")
                TableView<OrderSummary> payTable = FxTestHelper.findAll(paymentView, TableView.class).get(0);
                @SuppressWarnings("unchecked")
                ComboBox<PaymentFilter> filterBox = FxTestHelper.findAll(paymentView, ComboBox.class).get(0);
                TextField search = FxTestHelper.findAll(paymentView, TextField.class).get(0);

                assertEquals("", filterBox.getConverter().toString(null));
                assertNull(filterBox.getConverter().fromString("x"));
                assertEquals(3, payTable.getItems().size());
                // Evaluate columns for unpaid and cancelled rows
                for (int r = 0; r < payTable.getItems().size(); r++) {
                    for (int c = 0; c < payTable.getColumns().size(); c++) {
                        assertNotNull(payTable.getColumns().get(c).getCellData(r));
                    }
                }

                // Select cancelled order -> pay disabled & breakdown notes cancelled
                payTable.getSelectionModel().select(
                        payTable.getItems().stream().filter(o -> o.id().equals(cancelledOrder.id())).findFirst().orElseThrow());
                assertTrue(FxTestHelper.findButton(paymentView, "Record cash payment").isDisabled());
                assertNotNull(FxTestHelper.findLabelContaining(paymentView, "cancelled - not payable"));

                // Select active unpaid order -> pay enabled
                payTable.getSelectionModel().select(
                        payTable.getItems().stream().filter(o -> o.id().equals(activeOrder.id())).findFirst().orElseThrow());
                assertFalse(FxTestHelper.findButton(paymentView, "Record cash payment").isDisabled());
                assertNotNull(FxTestHelper.findLabelContaining(paymentView, "(unpaid)"));

                FxTestHelper.withDialog(
                        () -> FxTestHelper.findButton(paymentView, "Record cash payment").fire(),
                        pane -> {
                            ButtonType ok = pane.getButtonTypes().stream()
                                    .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                    .findFirst().orElseThrow();
                            ((Button) pane.lookupButton(ok)).fire();
                        });
                assertNotNull(FxTestHelper.findLabelContaining(paymentView, "(paid in cash)"));

                filterBox.setValue(PaymentFilter.PAID);
                assertEquals(1, payTable.getItems().size());
                for (int c = 0; c < payTable.getColumns().size(); c++) {
                    assertNotNull(payTable.getColumns().get(c).getCellData(0));
                }
                filterBox.setValue(PaymentFilter.UNPAID);
                assertEquals(1, payTable.getItems().size());
                filterBox.setValue(PaymentFilter.ALL);
                search.setText(activeOrder.id());
                assertEquals(1, payTable.getItems().size());
                FxTestHelper.findButton(paymentView, "Refresh").fire();
            } finally {
                stage.close();
            }
        });
    }
}
