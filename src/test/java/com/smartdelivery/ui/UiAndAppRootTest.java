package com.smartdelivery.ui;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.ServiceTestHelper;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class UiAndAppRootTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void cleanup() {
        FxTestHelper.onFx(() -> Toast.install(new StackPane()));
    }

    @Test
    void uiFactoriesCreateButtonsBadgesTablesEmptyStatesAndGuardErrors() {
        FxTestHelper.onFx(() -> {
            StackPane toastLayer = new StackPane();
            Toast.install(toastLayer);

            assertEquals("Title", Ui.title("Title").getText());
            assertEquals("Sub", Ui.subtitle("Sub").getText());
            assertEquals("Sec", Ui.section("Sec").getText());
            assertEquals("Lbl", ((Label) Ui.fieldLabel("Lbl")).getText());

            HBox header = Ui.header("H", "Sub", new Label("Action"));
            assertEquals(3, header.getChildren().size());

            AtomicInteger clicks = new AtomicInteger();
            Button primary = Ui.primary("Save", Icons.CHECK, clicks::incrementAndGet);
            Button gold = Ui.gold("Order", Icons.BAG, clicks::incrementAndGet);
            Button secondary = Ui.secondary("Plain", null, clicks::incrementAndGet);
            Button danger = Ui.danger("Delete", Icons.TRASH, clicks::incrementAndGet);
            Button link = Ui.link("Link", clicks::incrementAndGet);
            Tooltip tip = Ui.tip("Hint");
            assertEquals("Hint", tip.getText());
            assertNull(secondary.getGraphic());
            assertNotNull(primary.getGraphic());

            primary.fire();
            gold.fire();
            secondary.fire();
            danger.fire();
            link.fire();
            assertEquals(5, clicks.get());

            Ui.guard(() -> {
                throw new IllegalStateException("Expected error");
            });
            Ui.guard(() -> {
                throw new IllegalStateException("   ");
            });
            Ui.guard(() -> {
                throw new RuntimeException();
            });
            assertEquals(3, toastLayer.getChildren().size());

            assertTrue(Ui.statTile(Icons.COIN, "Revenue", "NIS 10", true).getChildren().size() == 2);
            assertTrue(Ui.statTile(Icons.ORDERS, "Orders", "5", false).getChildren().size() == 2);

            assertEquals("Delivered", Ui.statusBadge(OrderStatus.DELIVERED).getText());
            assertEquals("Yes", Ui.availabilityBadge(true, "Yes", "No").getText());
            assertEquals("No", Ui.availabilityBadge(false, "Yes", "No").getText());
            assertEquals("Tag", Ui.chip("Tag").getText());
            assertNotNull(Ui.emptyState(FoodCategory.PIZZA, "Empty", "Nothing here"));

            TableView<String> table = Ui.table("Nothing");
            TableColumn<String, String> textCol = Ui.column("Name", 100, s -> s.toUpperCase());
            TableColumn<String, Node> nodeCol = Ui.nodeColumn("Badge", 100, Ui::chip);
            table.getColumns().addAll(textCol, nodeCol);
            table.getItems().add("pizza");
            assertEquals("PIZZA", textCol.getCellData(0));
            assertEquals("pizza", ((Label) nodeCol.getCellData(0)).getText());

            @SuppressWarnings("unchecked")
            TableCell<String, Node> cell = (TableCell<String, Node>) nodeCol.getCellFactory().call(nodeCol);
            var updateItem = cell.getClass().getDeclaredMethod("updateItem", Node.class, boolean.class);
            updateItem.setAccessible(true);
            updateItem.invoke(cell, new Label("x"), false);
            assertNotNull(cell.getGraphic());
            updateItem.invoke(cell, null, true);
            assertNull(cell.getGraphic());
            return null;
        });
    }

    @Test
    void uiConfirmReturnsTrueOnConfirmAndFalseOnCancel() {
        AtomicBoolean confirmed = new AtomicBoolean(false);
        FxTestHelper.withDialog(
                () -> confirmed.set(Ui.confirm("Confirm?", "Proceed?", "Yes")),
                pane -> {
                    ButtonType yes = pane.getButtonTypes().stream()
                            .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                            .findFirst().orElseThrow();
                    ((Button) pane.lookupButton(yes)).fire();
                });
        assertTrue(confirmed.get());

        AtomicBoolean cancelled = new AtomicBoolean(true);
        FxTestHelper.withDialog(
                () -> cancelled.set(Ui.confirm("Confirm?", "Proceed?", "Yes")),
                pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
        assertFalse(cancelled.get());
    }

    @Test
    void appRootSwitchesBetweenLoginAndRoleShells() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);
        User manager = ServiceTestHelper.manager(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                AppRoot root = new AppRoot(stage, services);
                root.start();
                assertEquals("Smart Food Delivery", stage.getTitle());
                assertTrue(stage.isShowing());

                root.showShell(customer);
                assertNotNull(stage.getScene().getRoot());

                root.showShell(manager);
                root.showLogin();
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void foodDeliveryAppStartsAndHandlesStorageError() throws Exception {
        List<Path> dataFiles = List.of(
                Path.of("data/users.json"),
                Path.of("data/restaurants.json"),
                Path.of("data/orders.json"),
                Path.of("data/drivers.json"),
                Path.of("data/restaurant-profiles.json")
        );

        Map<Path, byte[]> backups = new LinkedHashMap<>();
        for (Path p : dataFiles) {
            backups.put(p, Files.exists(p) ? Files.readAllBytes(p) : null);
        }

        try {
            FxTestHelper.onFx(() -> {
                Stage stage = new Stage();
                try {
                    new FoodDeliveryApp().start(stage);
                    assertTrue(stage.isShowing());
                } finally {
                    stage.close();
                }
            });

            Files.createDirectories(Path.of("data"));
            Files.writeString(Path.of("data/orders.json"), "{ invalid json");

            FxTestHelper.withDialog(() -> {
                Stage stage = new Stage();
                try {
                    new FoodDeliveryApp().start(stage);
                    assertFalse(stage.isShowing());
                } finally {
                    stage.close();
                }
            }, pane -> ((Button) pane.lookupButton(ButtonType.OK)).fire());
        } finally {
            for (Map.Entry<Path, byte[]> entry : backups.entrySet()) {
                if (entry.getValue() == null) {
                    Files.deleteIfExists(entry.getKey());
                } else {
                    Files.createDirectories(entry.getKey().getParent());
                    Files.write(entry.getKey(), entry.getValue());
                }
            }
        }
    }
}
