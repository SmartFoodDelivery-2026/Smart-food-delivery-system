package com.smartdelivery.ui;

import com.smartdelivery.domain.OrderStatus;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Optional;
import java.util.function.Function;

/**
 * Small building blocks shared by all screens. Nothing here contains business
 * rules; error messages come from the services.
 */
public final class Ui {

    private Ui() {
    }

    // ------------------------------------------------------------- text

    public static Label label(String text, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        return label;
    }

    public static Label title(String text) {
        return label(text, "page-title");
    }

    public static Label subtitle(String text) {
        Label label = label(text, "page-subtitle");
        label.setWrapText(true);
        return label;
    }

    public static Label section(String text) {
        return label(text, "section-title");
    }

    public static Node fieldLabel(String text) {
        return label(text, "field-label");
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    /** A page header: title and subtitle on the left, actions on the right. */
    public static HBox header(String title, String subtitle, Node... actions) {
        VBox texts = new VBox(2, title(title), subtitle(subtitle));
        HBox box = new HBox(12, texts, spacer());
        box.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(actions);
        return box;
    }

    // ---------------------------------------------------------- buttons

    public static Button primary(String text, String icon, Runnable action) {
        return button(text, icon, "btn-primary", Color.WHITE, action);
    }

    public static Button gold(String text, String icon, Runnable action) {
        return button(text, icon, "btn-gold", Theme.DEEP_GREEN, action);
    }

    public static Button secondary(String text, String icon, Runnable action) {
        return button(text, icon, "btn-secondary", Theme.DEEP_GREEN, action);
    }

    public static Button danger(String text, String icon, Runnable action) {
        return button(text, icon, "btn-danger", Color.web("#A4492F"), action);
    }

    private static Button button(String text, String icon, String style, Color iconColor,
                                 Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(style);

        if (icon != null) {
            button.setGraphic(Icons.of(icon, 16, iconColor));
        }

        button.setOnAction(e -> guard(action));
        return button;
    }

    public static Button link(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("link-button");
        button.setOnAction(e -> guard(action));
        return button;
    }

    public static Tooltip tip(String text) {
        return new Tooltip(text);
    }

    // ------------------------------------------------------------ cards

    public static VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.getStyleClass().add("card");
        return box;
    }

    /** A dashboard figure: icon, value and caption. */
    public static HBox statTile(String icon, String caption, String value, boolean gold) {
        Node iconNode = Icons.of(icon, 22, gold ? Color.web("#9C6B28") : Theme.DEEP_GREEN);
        HBox iconBox = new HBox(iconNode);
        iconBox.getStyleClass().add(gold ? "stat-icon-bg-gold" : "stat-icon-bg");
        iconBox.setAlignment(Pos.CENTER);
        iconBox.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);

        VBox texts = new VBox(1, label(value, "stat-value"), label(caption, "stat-label"));
        HBox tile = new HBox(14, iconBox, texts);
        tile.getStyleClass().add("stat-tile");
        tile.setAlignment(Pos.CENTER_LEFT);
        return tile;
    }

    // ----------------------------------------------------------- badges

    public static Label badge(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", style);
        return label;
    }

    public static Label statusBadge(OrderStatus status) {
        return badge(Fmt.status(status), Fmt.statusStyle(status));
    }

    public static Label availabilityBadge(boolean available, String yes, String no) {
        return available ? badge(yes, "badge-ok") : badge(no, "badge-off");
    }

    public static Label chip(String text) {
        return label(text, "chip");
    }

    // ----------------------------------------------------------- tables

    public static <T> TableColumn<T, String> column(String title, double width,
                                                    Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(c -> new SimpleObjectProperty<>(value.apply(c.getValue())));
        return column;
    }

    public static <T> TableColumn<T, Node> nodeColumn(String title, double width,
                                                      Function<T, Node> node) {
        TableColumn<T, Node> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(c -> new SimpleObjectProperty<>(node.apply(c.getValue())));
        column.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(Node item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : item);
            }
        });
        return column;
    }

    public static <T> TableView<T> table(String emptyText) {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(label(emptyText, "muted"));
        return table;
    }

    // ----------------------------------------------------- empty states

    /** A friendly message with an illustration, for lists with nothing in them. */
    public static Node emptyState(com.smartdelivery.domain.FoodCategory art, String title,
                                  String text) {
        VBox box = new VBox(10, FoodArt.rounded(FoodArt.canvas(art, 150, 110), 55),
                label(title, "section-title"), subtitle(text));
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36));
        return box;
    }

    // ---------------------------------------------------------- dialogs

    /**
     * Runs a user action. Rule violations and access errors raised by the
     * services are shown as a notification instead of crashing the screen.
     */
    public static void guard(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            String message = e.getMessage();
            Toast.error(message == null || message.isBlank()
                    ? "Something went wrong (" + e.getClass().getSimpleName() + ")" : message);
        }
    }

    public static boolean confirm(String title, String message, String yesText) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        Label text = new Label(message);
        text.setWrapText(true);
        text.setMaxWidth(380);
        text.setPadding(new Insets(8, 4, 8, 4));
        dialog.getDialogPane().setContent(text);
        ButtonType yes = new ButtonType(yesText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, yes);
        style(dialog);

        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == yes;
    }

    public static void style(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(
                Ui.class.getResource(Theme.STYLESHEET).toExternalForm());
        dialog.getDialogPane().setPadding(new Insets(6));
    }
}
