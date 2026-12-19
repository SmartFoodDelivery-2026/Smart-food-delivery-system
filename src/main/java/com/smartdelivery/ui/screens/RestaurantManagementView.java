package com.smartdelivery.ui.screens;

import com.smartdelivery.service.RestaurantForm;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.service.DataStore;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Manager screen to view, add and edit restaurants and to open or close them.
 */
public class RestaurantManagementView extends VBox {

    private final Shell shell;
    private final TableView<RestaurantInfo> table = Ui.table("No restaurants yet. Add the first one.");
    private final Button edit;
    private final Button toggle;
    private final Button menu;

    public RestaurantManagementView(Shell shell) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        table.getColumns().add(Ui.nodeColumn("Restaurant", 220, r -> {
            HBox box = new HBox(10, FoodArt.thumbnail(r.category(), 34), Ui.label(r.name(), "strong"));
            box.setAlignment(Pos.CENTER_LEFT);
            return box;
        }));
        table.getColumns().add(Ui.column("Cuisine", 120,
                r -> r.cuisine() == null || r.cuisine().isBlank() ? r.category().getLabel() : r.cuisine()));
        table.getColumns().add(Ui.nodeColumn("Status", 110,
                r -> Ui.availabilityBadge(r.open(), "Active", "Inactive")));
        table.getColumns().add(Ui.column("Min. order", 90, r -> Fmt.money(r.minOrderValue())));
        table.getColumns().add(Ui.column("Delivers to", 140, r -> String.join(", ", r.deliveryAreas())));
        table.getColumns().add(Ui.column("Menu items", 90,
                r -> r.availableItemCount() + " / " + r.menu().size() + " available"));
        table.setMinHeight(420);

        edit = Ui.secondary("Edit", Icons.EDIT, this::editSelected);
        toggle = Ui.secondary("Deactivate", Icons.POWER, this::toggleSelected);
        menu = Ui.secondary("Manage menu", Icons.MENU, () -> shell.goMenus(selected().name()));

        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateButtons());

        getChildren().addAll(
                Ui.header("Restaurants", "Add restaurants, edit their details and choose which are open for orders.",
                        Ui.primary("Add restaurant", Icons.PLUS, this::add)),
                new HBox(10, edit, toggle, menu), table);
        reload(null);
    }

    private RestaurantInfo selected() {
        RestaurantInfo info = table.getSelectionModel().getSelectedItem();

        if (info == null) {
            throw new IllegalStateException("Select a restaurant first");
        }

        return info;
    }

    private void reload(String selectName) {
        table.getItems().setAll(shell.services().restaurants().listRestaurants(shell.user()));

        if (selectName != null) {
            table.getItems().stream().filter(r -> r.name().equals(selectName)).findFirst()
                    .ifPresent(table.getSelectionModel()::select);
        }

        updateButtons();
    }

    private void updateButtons() {
        RestaurantInfo info = table.getSelectionModel().getSelectedItem();
        edit.setDisable(info == null);
        toggle.setDisable(info == null);
        menu.setDisable(info == null);
        toggle.setText(info != null && !info.open() ? "Activate" : "Deactivate");
    }

    private void add() {
        if (showForm(null)) {
            Toast.success("Restaurant added");
        }
    }

    private void editSelected() {
        if (showForm(selected())) {
            Toast.success("Restaurant updated");
        }
    }

    private void toggleSelected() {
        RestaurantInfo info = selected();
        boolean open = !info.open();

        if (!open && !Ui.confirm("Deactivate " + info.name() + "?",
                "Customers will no longer see this restaurant or be able to order from it.",
                "Deactivate")) {
            return;
        }

        shell.services().restaurants().setRestaurantOpen(shell.user(), info.name(), open);
        reload(info.name());
        Toast.success(info.name() + (open ? " is now active" : " is now inactive"));
    }

    /** Shows the add/edit form; returns true if a restaurant was saved. */
    private boolean showForm(RestaurantInfo existing) {
        TextField name = new TextField(existing == null ? "" : existing.name());
        TextField cuisine = new TextField(existing == null || existing.cuisine() == null ? "" : existing.cuisine());
        TextArea description = new TextArea(existing == null || existing.description() == null ? "" : existing.description());
        description.setPrefRowCount(2);
        description.setWrapText(true);
        TextField minOrder = new TextField(existing == null ? "20" : Fmt.number(existing.minOrderValue()));
        TextField areas = new TextField(existing == null ? "Nablus" : String.join(", ", existing.deliveryAreas()));
        TextField latitude = new TextField(String.valueOf(existing == null ? DataStore.DEFAULT_LATITUDE : existing.latitude()));
        TextField longitude = new TextField(String.valueOf(existing == null ? DataStore.DEFAULT_LONGITUDE : existing.longitude()));
        CheckBox open = new CheckBox("Active (open for orders)");
        open.setSelected(existing == null || existing.open());

        String[] image = {existing == null ? null : existing.imagePath()};
        Label imageName = Ui.label(image[0] == null ? "Illustration for the cuisine is used"
                : new File(image[0]).getName(), "small-muted");
        Button choose = Ui.secondary("Choose photo", Icons.IMAGE, () -> {
            File file = new FileChooser().showOpenDialog(getScene().getWindow());

            if (file != null) {
                image[0] = shell.services().restaurants().importImage(shell.user(), file.toPath());
                imageName.setText(file.getName());
            }
        });
        Button clear = Ui.secondary("Remove photo", Icons.CLOSE, () -> {
            image[0] = null;
            imageName.setText("Illustration for the cuisine is used");
        });

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(6);
        form.getColumnConstraints().addAll(new ColumnConstraints(200), new ColumnConstraints(200));
        form.add(Ui.fieldLabel("NAME"), 0, 0);
        form.add(name, 0, 1);
        form.add(Ui.fieldLabel("CUISINE"), 1, 0);
        form.add(cuisine, 1, 1);
        form.add(Ui.fieldLabel("DESCRIPTION"), 0, 2, 2, 1);
        form.add(description, 0, 3, 2, 1);
        form.add(Ui.fieldLabel("MINIMUM ORDER (NIS)"), 0, 4);
        form.add(minOrder, 0, 5);
        form.add(Ui.fieldLabel("DELIVERY CITIES (COMMA SEPARATED)"), 1, 4);
        form.add(areas, 1, 5);
        form.add(Ui.fieldLabel("LATITUDE"), 0, 6);
        form.add(latitude, 0, 7);
        form.add(Ui.fieldLabel("LONGITUDE"), 1, 6);
        form.add(longitude, 1, 7);
        form.add(new HBox(10, choose, clear), 0, 8, 2, 1);
        form.add(imageName, 0, 9, 2, 1);
        form.add(open, 0, 10, 2, 1);

        boolean[] saved = {false};

        FormDialog.show(existing == null ? "Add restaurant" : "Edit " + existing.name(), "Save", form, () -> {
            Set<String> cities = Arrays.stream(areas.getText().split(",")).map(String::strip)
                    .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
            RestaurantForm values = new RestaurantForm(name.getText(), open.isSelected(),
                    number(minOrder, "Minimum order"), cities, cuisine.getText(),
                    description.getText(), image[0], number(latitude, "Latitude"),
                    number(longitude, "Longitude"));

            RestaurantInfo result = existing == null
                    ? shell.services().restaurants().addRestaurant(shell.user(), values)
                    : shell.services().restaurants().updateRestaurant(shell.user(), existing.name(), values);

            saved[0] = true;
            reload(result.name());
            return true;
        });

        return saved[0];
    }

    static double number(TextField field, String what) {
        try {
            return Double.parseDouble(field.getText().strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(what + " must be a number");
        }
    }
}
