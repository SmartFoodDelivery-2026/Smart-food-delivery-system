package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.service.MenuItemInfo;
import com.smartdelivery.service.OrderQuote;
import com.smartdelivery.service.OrderRequest;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Toast;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Order creation: review the cart, enter delivery details, choose Standard,
 * Express or Scheduled, see the price and place the order. The price and all
 * rules come from the customer service.
 */
public class CheckoutView extends VBox {

    private final Shell shell;
    private RestaurantInfo restaurant;

    private final VBox itemsBox = new VBox(8);
    private final ComboBox<String> city = new ComboBox<>();
    private final TextField area = new TextField();
    private final TextField street = new TextField();
    private final TextField details = new TextField();
    private final Spinner<Double> distance = new Spinner<>(0.5, 100.0, 3.0, 0.5);
    private final ToggleGroup typeGroup = new ToggleGroup();
    private final DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
    private final Spinner<Integer> hour = new Spinner<>(0, 23, 12);
    private final Spinner<Integer> minute = new Spinner<>(0, 59, 0, 5);
    private final HBox scheduleRow = new HBox(10);
    private final VBox summaryBox = new VBox(8);
    private final Button placeButton;

    public CheckoutView(Shell shell) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        placeButton = Ui.gold("Place order", Icons.CHECK, this::placeOrder);
        placeButton.setMaxWidth(Double.MAX_VALUE);

        if (shell.cart().isEmpty()) {
            getChildren().addAll(Ui.header("Checkout", "Review your order and choose how to receive it."),
                    Ui.card(Ui.emptyState(FoodCategory.OTHER, "Your cart is empty",
                            "Choose a restaurant and add some dishes first."),
                            Ui.primary("Browse restaurants", Icons.RESTAURANT, shell::goRestaurants)));
            return;
        }

        restaurant = shell.services().customer().getRestaurant(shell.user(),
                shell.cart().getRestaurantName());

        city.getItems().setAll(restaurant.deliveryAreas());
        city.getSelectionModel().selectFirst();
        distance.setEditable(true);
        date.setEditable(false);
        hour.setPrefWidth(76);
        minute.setPrefWidth(76);
        area.setPromptText("Area / neighbourhood");
        street.setPromptText("Street");
        details.setPromptText("Building, floor, notes (optional)");

        VBox left = new VBox(16, itemsCard(), deliveryCard(), typeCard());
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox right = Ui.card(Ui.section("Order summary"), summaryBox, placeButton,
                Ui.secondary("Clear cart", Icons.TRASH, () -> {
                    shell.cart().clear();
                    shell.goCheckout();
                }));
        right.setPrefWidth(330);
        right.setMinWidth(330);
        right.setMaxHeight(VBox.USE_PREF_SIZE);

        HBox body = new HBox(18, left, right);
        body.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(Ui.header("Checkout", "Review your order and choose how to receive it.",
                Ui.secondary("Add more items", Icons.PLUS, () -> shell.goMenu(restaurant.name()))), body);

        for (javafx.beans.value.ObservableValue<?> value : new javafx.beans.value.ObservableValue<?>[] {
                city.valueProperty(), area.textProperty(), street.textProperty(),
                details.textProperty(), distance.valueProperty(), typeGroup.selectedToggleProperty(),
                date.valueProperty(), hour.valueProperty(), minute.valueProperty()}) {
            value.addListener((o, a, b) -> refreshQuote());
        }

        renderItems();
        refreshQuote();
    }

    // ---------------------------------------------------------- cards

    private Node itemsCard() {
        HBox title = new HBox(12, FoodArt.thumbnail(restaurant.category(), 44),
                new VBox(1, Ui.section(restaurant.name()),
                        Ui.label("Minimum order " + Fmt.money(restaurant.minOrderValue()), "small-muted")));
        title.setAlignment(Pos.CENTER_LEFT);
        return Ui.card(title, itemsBox);
    }

    private void renderItems() {
        itemsBox.getChildren().clear();

        for (var line : shell.cart().lines()) {
            MenuItemInfo item = restaurant.menu().stream()
                    .filter(i -> i.name().equals(line.itemName())).findFirst().orElse(null);

            if (item == null) {
                continue;
            }

            Spinner<Integer> quantity = new Spinner<>(0, 50, line.quantity());
            quantity.setPrefWidth(78);
            quantity.valueProperty().addListener((o, a, b) -> {
                shell.cart().setQuantity(item.name(), b);

                if (shell.cart().isEmpty()) {
                    shell.goCheckout();
                } else {
                    refreshQuote();
                }
            });

            HBox row = new HBox(12, FoodArt.thumbnail(item.category(), 44),
                    new VBox(2, Ui.label(item.name(), "strong"),
                            Ui.label(Fmt.money(item.price()) + " each", "small-muted")),
                    Ui.spacer(), quantity,
                    Ui.secondary("", Icons.TRASH, () -> {
                        shell.cart().setQuantity(item.name(), 0);
                        shell.goCheckout();
                    }));
            row.setAlignment(Pos.CENTER_LEFT);
            itemsBox.getChildren().add(row);
        }
    }

    private Node deliveryCard() {
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        city.setMaxWidth(Double.MAX_VALUE);
        distance.setMaxWidth(Double.MAX_VALUE);

        form.add(Ui.fieldLabel("CITY"), 0, 0);
        form.add(city, 0, 1);
        form.add(Ui.fieldLabel("AREA"), 1, 0);
        form.add(area, 1, 1);
        form.add(Ui.fieldLabel("STREET"), 0, 2);
        form.add(street, 0, 3);
        form.add(Ui.fieldLabel("DELIVERY DISTANCE (KM)"), 1, 2);
        form.add(distance, 1, 3);
        form.add(Ui.fieldLabel("ADDITIONAL DETAILS"), 0, 4, 2, 1);
        form.add(details, 0, 5, 2, 1);

        for (int i = 0; i < 2; i++) {
            var column = new javafx.scene.layout.ColumnConstraints();
            column.setPercentWidth(50);
            form.getColumnConstraints().add(column);
        }

        return Ui.card(Ui.section("Delivery details"), form);
    }

    private Node typeCard() {
        ToggleButton standard = segment("Standard", OrderType.STANDARD, "segment-first");
        ToggleButton express = segment("Express (+" + Fmt.money(com.smartdelivery.service.DataStore.EXPRESS_FEE) + ")",
                OrderType.EXPRESS, "segment-mid");
        ToggleButton scheduled = segment("Scheduled", OrderType.SCHEDULED, "segment-last");
        standard.setSelected(true);

        Label hint = Ui.label("", "small-muted");
        typeGroup.selectedToggleProperty().addListener((o, a, b) -> {
            OrderType type = selectedType();
            scheduleRow.setVisible(type == OrderType.SCHEDULED);
            scheduleRow.setManaged(type == OrderType.SCHEDULED);
            hint.setText(switch (type) {
                case EXPRESS -> "Priority delivery for a fixed extra fee.";
                case SCHEDULED -> "Choose the date and time you want it delivered.";
                default -> "Normal delivery, priced by distance.";
            });
        });
        hint.setText("Normal delivery, priced by distance.");

        scheduleRow.getChildren().setAll(Icons.of(Icons.CLOCK, 18, com.smartdelivery.ui.Theme.DEEP_GREEN),
                date, Ui.label("at"), hour, Ui.label(":"), minute);
        scheduleRow.setAlignment(Pos.CENTER_LEFT);
        scheduleRow.setVisible(false);
        scheduleRow.setManaged(false);

        return Ui.card(Ui.section("How do you want it?"), new HBox(0, standard, express, scheduled),
                hint, scheduleRow);
    }

    private ToggleButton segment(String text, OrderType type, String position) {
        ToggleButton button = new ToggleButton(text);
        button.getStyleClass().addAll("segment", position);
        button.setUserData(type);
        button.setToggleGroup(typeGroup);
        return button;
    }

    // -------------------------------------------------------- pricing

    private OrderType selectedType() {
        return typeGroup.getSelectedToggle() == null ? OrderType.STANDARD
                : (OrderType) typeGroup.getSelectedToggle().getUserData();
    }

    private OrderRequest buildRequest() {
        LocalDateTime when = selectedType() == OrderType.SCHEDULED && date.getValue() != null
                ? LocalDateTime.of(date.getValue(), LocalTime.of(hour.getValue(), minute.getValue()))
                : null;

        return new OrderRequest(restaurant.name(), shell.cart().lines(), city.getValue(),
                area.getText(), street.getText(), details.getText(),
                distance.getValue() == null ? 0 : distance.getValue(), selectedType(), when);
    }

    private void refreshQuote() {
        OrderQuote quote = shell.services().customer().quote(shell.user(), buildRequest());
        summaryBox.getChildren().clear();

        summaryBox.getChildren().add(row("Food total", Fmt.money(quote.foodTotal()), false));
        summaryBox.getChildren().add(row("Delivery", Fmt.money(quote.deliveryCost() - quote.expressFee()), false));

        if (quote.expressFee() > 0) {
            summaryBox.getChildren().add(row("Express fee", Fmt.money(quote.expressFee()), false));
        }

        summaryBox.getChildren().add(row("Total", Fmt.money(quote.total()), true));

        if (!quote.valid()) {
            Label problem = Ui.label(quote.problem(), "strong");
            problem.setStyle("-fx-text-fill: #A4492F;");
            problem.setWrapText(true);
            summaryBox.getChildren().add(problem);
        }

        placeButton.setDisable(!quote.valid());
    }

    private static HBox row(String name, String value, boolean big) {
        HBox box = new HBox(10, Ui.label(name, big ? "section-title" : "muted"), Ui.spacer(),
                Ui.label(value, big ? "section-title" : "price"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private void placeOrder() {
        OrderSummary order = shell.services().customer().placeOrder(shell.user(), buildRequest());
        shell.cart().clear();
        Toast.success("Order " + order.id() + " placed. Total " + Fmt.money(order.total()));
        shell.goMyOrders(order.id());
    }
}
