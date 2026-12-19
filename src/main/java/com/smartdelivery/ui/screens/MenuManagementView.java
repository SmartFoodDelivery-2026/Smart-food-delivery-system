package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.service.MenuItemForm;
import com.smartdelivery.service.MenuItemInfo;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.FormDialog;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Toast;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Manager screen to view and edit a restaurant's menu: add, edit, remove and
 * change the availability of items.
 */
public class MenuManagementView extends VBox {

    private static final String AUTO = "Detect automatically";

    private final Shell shell;
    private final ComboBox<String> restaurantBox = new ComboBox<>();
    private final TableView<MenuItemInfo> table = Ui.table("This menu has no items yet.");
    private final Label status = Ui.label("", "muted");
    private final Button edit;
    private final Button toggle;
    private final Button remove;
    private RestaurantInfo current;

    public MenuManagementView(Shell shell, String restaurantName) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        List<RestaurantInfo> all = shell.services().restaurants().listRestaurants(shell.user());
        all.forEach(r -> restaurantBox.getItems().add(r.name()));
        restaurantBox.setPrefWidth(260);

        table.getColumns().add(Ui.nodeColumn("Item", 240, i -> {
            HBox box = new HBox(10, FoodArt.thumbnail(i.category(), 34), Ui.label(i.name(), "strong"));
            box.setAlignment(Pos.CENTER_LEFT);
            return box;
        }));
        table.getColumns().add(Ui.column("Category", 120, i -> i.category().getLabel()));
        table.getColumns().add(Ui.column("Price", 100, i -> Fmt.money(i.price())));
        table.getColumns().add(Ui.column("Weight", 90, i -> Fmt.weight(i.weight())));
        table.getColumns().add(Ui.nodeColumn("Availability", 120,
                i -> Ui.availabilityBadge(i.available(), "Available", "Unavailable")));
        table.setMinHeight(400);

        Button add = Ui.primary("Add item", Icons.PLUS, () -> showForm(null));
        edit = Ui.secondary("Edit", Icons.EDIT, () -> showForm(selected()));
        toggle = Ui.secondary("Change availability", Icons.POWER, this::toggleAvailability);
        remove = Ui.danger("Remove", Icons.TRASH, this::removeSelected);

        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateButtons());

        HBox picker = new HBox(12, Ui.fieldLabel("RESTAURANT"), restaurantBox, status);
        picker.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(
                Ui.header("Menus", "Manage the dishes, prices and availability of each restaurant.", add),
                picker, new HBox(10, edit, toggle, remove), table);

        restaurantBox.valueProperty().addListener((o, a, name) -> {
            if (name != null) {
                load(name);
            }
        });

        if (all.isEmpty()) {
            add.setDisable(true);
        } else {
            restaurantBox.setValue(restaurantName != null ? restaurantName : all.get(0).name());
        }

        updateButtons();
    }

    private void load(String name) {
        current = shell.services().restaurants().getRestaurant(shell.user(), name);
        table.getItems().setAll(current.menu());
        status.setText(current.open() ? "Active - customers can order" : "Inactive - hidden from customers");
        updateButtons();
    }

    private MenuItemInfo selected() {
        MenuItemInfo item = table.getSelectionModel().getSelectedItem();

        if (item == null) {
            throw new IllegalStateException("Select a menu item first");
        }

        return item;
    }

    private void updateButtons() {
        boolean none = table.getSelectionModel().getSelectedItem() == null;
        edit.setDisable(none);
        toggle.setDisable(none);
        remove.setDisable(none);
    }

    private void toggleAvailability() {
        MenuItemInfo item = selected();
        shell.services().restaurants().setItemAvailable(shell.user(), current.name(),
                item.name(), !item.available());
        load(current.name());
        Toast.success(item.name() + (item.available() ? " is now unavailable" : " is now available"));
    }

    private void removeSelected() {
        MenuItemInfo item = selected();

        if (Ui.confirm("Remove " + item.name() + "?",
                "The item is removed from the menu. Existing orders keep their records.", "Remove")) {
            shell.services().restaurants().removeMenuItem(shell.user(), current.name(), item.name());
            load(current.name());
            Toast.success(item.name() + " removed");
        }
    }

    private void showForm(MenuItemInfo existing) {
        TextField name = new TextField(existing == null ? "" : existing.name());
        TextField price = new TextField(existing == null ? "" : Fmt.number(existing.price()));
        TextField weight = new TextField(existing == null || existing.weight() <= 0 ? "" : Fmt.number(existing.weight()));
        weight.setPromptText("optional");
        ComboBox<String> category = new ComboBox<>();
        category.getItems().add(AUTO);
        for (FoodCategory c : FoodCategory.values()) {
            category.getItems().add(c.getLabel());
        }
        category.setValue(existing == null ? AUTO : existing.category().getLabel());
        category.setMaxWidth(Double.MAX_VALUE);
        CheckBox available = new CheckBox("Available for ordering");
        available.setSelected(existing == null || existing.available());

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(6);
        form.getColumnConstraints().addAll(new ColumnConstraints(200), new ColumnConstraints(200));
        form.add(Ui.fieldLabel("NAME"), 0, 0, 2, 1);
        form.add(name, 0, 1, 2, 1);
        form.add(Ui.fieldLabel("PRICE (NIS)"), 0, 2);
        form.add(price, 0, 3);
        form.add(Ui.fieldLabel("WEIGHT (KG)"), 1, 2);
        form.add(weight, 1, 3);
        form.add(Ui.fieldLabel("CATEGORY (PICTURE)"), 0, 4, 2, 1);
        form.add(category, 0, 5, 2, 1);
        form.add(available, 0, 6, 2, 1);

        FormDialog.show(existing == null ? "Add menu item" : "Edit " + existing.name(), "Save", form, () -> {
            FoodCategory chosen = null;

            for (FoodCategory c : FoodCategory.values()) {
                if (c.getLabel().equals(category.getValue())) {
                    chosen = c;
                }
            }

            double kg = weight.getText().isBlank() ? 0 : RestaurantManagementView.number(weight, "Weight");
            MenuItemForm values = new MenuItemForm(name.getText(),
                    RestaurantManagementView.number(price, "Price"), available.isSelected(), kg, chosen);

            if (existing == null) {
                shell.services().restaurants().addMenuItem(shell.user(), current.name(), values);
            } else {
                shell.services().restaurants().updateMenuItem(shell.user(), current.name(),
                        existing.name(), values);
            }

            load(current.name());
            Toast.success(existing == null ? "Item added" : "Item updated");
            return true;
        });
    }
}
