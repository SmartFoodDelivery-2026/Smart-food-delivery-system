package com.smartdelivery.ui.screens;

import com.smartdelivery.service.MenuItemInfo;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Theme;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * A restaurant's menu with prices and availability, where the customer adds
 * items to the cart.
 */
public class RestaurantMenuView extends VBox {

    private final Shell shell;
    private final RestaurantInfo restaurant;
    private final VBox cartBox = new VBox(8);

    public RestaurantMenuView(Shell shell, String restaurantName) {
        super(18);
        this.shell = shell;
        this.restaurant = shell.services().customer().getRestaurant(shell.user(), restaurantName);
        setPadding(new Insets(26, 32, 32, 32));

        VBox menu = new VBox(10, Ui.section("Menu"));

        for (MenuItemInfo item : restaurant.menu()) {
            menu.getChildren().add(itemRow(item));
        }

        if (restaurant.menu().isEmpty()) {
            menu.getChildren().add(Ui.label("This restaurant has no menu items yet.", "muted"));
        }

        VBox menuCard = Ui.card(menu);
        HBox.setHgrow(menuCard, Priority.ALWAYS);

        VBox cartCard = Ui.card(Ui.section("Your cart"), cartBox);
        cartCard.setPrefWidth(300);
        cartCard.setMinWidth(300);
        cartCard.setMaxHeight(VBox.USE_PREF_SIZE);

        HBox body = new HBox(18, menuCard, cartCard);
        body.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(
                Ui.secondary("Back to restaurants", Icons.BACK, shell::goRestaurants),
                banner(), body);

        shell.cart().countProperty().addListener((o, a, b) -> renderCart());
        renderCart();
    }

    private Node banner() {
        Label name = Ui.label(restaurant.name(), "hero-title");
        Label cuisine = Ui.label(restaurant.cuisine() == null ? restaurant.category().getLabel()
                : restaurant.cuisine(), "hero-text");
        Label description = Ui.label(restaurant.description() == null ? ""
                : restaurant.description(), "hero-text");
        description.setWrapText(true);

        FlowPane chips = new FlowPane(8, 8,
                Ui.chip("Minimum order " + Fmt.money(restaurant.minOrderValue())),
                Ui.chip("Delivers to " + String.join(", ", restaurant.deliveryAreas())));

        VBox texts = new VBox(6, name, cuisine, description, chips);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox hero = new HBox(22, FoodArt.rounded(
                FoodArt.cover(restaurant.imagePath(), restaurant.category(), 200, 130), 20), texts);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        return hero;
    }

    private Node itemRow(MenuItemInfo item) {
        Label name = Ui.label(item.name(), "strong");
        HBox meta = new HBox(6, Ui.chip(item.category().getLabel()));

        if (item.weight() > 0) {
            meta.getChildren().add(Ui.chip(Fmt.weight(item.weight())));
        }

        VBox texts = new VBox(3, name, meta);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Spinner<Integer> quantity = new Spinner<>(1, 20, 1);
        quantity.setPrefWidth(78);
        quantity.setDisable(!item.available());

        Button add = Ui.primary("Add", Icons.PLUS, () -> addToCart(item, quantity.getValue()));
        add.setDisable(!item.available());

        HBox row = new HBox(14, FoodArt.thumbnail(item.category(), 64), texts,
                Ui.availabilityBadge(item.available(), "Available", "Unavailable"),
                Ui.label(Fmt.money(item.price()), "price"), quantity, add);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("card-flat");
        return row;
    }

    private void addToCart(MenuItemInfo item, int quantity) {
        if (shell.cart().conflictsWith(restaurant.name())
                && !Ui.confirm("Start a new cart?", "Your cart has items from "
                        + shell.cart().getRestaurantName() + ". Adding this item will clear it.",
                "Start new cart")) {
            return;
        }

        shell.cart().add(restaurant.name(), item.name(), quantity);
        com.smartdelivery.ui.Toast.success(quantity + " x " + item.name() + " added to your cart");
    }

    private void renderCart() {
        cartBox.getChildren().clear();

        boolean mine = restaurant.name().equals(shell.cart().getRestaurantName());

        if (shell.cart().isEmpty() || !mine) {
            cartBox.getChildren().add(Ui.label(shell.cart().isEmpty() ? "Your cart is empty."
                    : "Your cart holds items from " + shell.cart().getRestaurantName() + ".", "muted"));

            if (!shell.cart().isEmpty()) {
                cartBox.getChildren().add(Ui.secondary("Go to cart", Icons.BAG, shell::goCheckout));
            }

            return;
        }

        double subtotal = 0;

        for (var line : shell.cart().lines()) {
            MenuItemInfo item = restaurant.menu().stream()
                    .filter(i -> i.name().equals(line.itemName())).findFirst().orElse(null);

            if (item == null) {
                continue;
            }

            subtotal += item.price() * line.quantity();
            HBox row = new HBox(8, Ui.label(line.quantity() + " x " + item.name()), Ui.spacer(),
                    Ui.label(Fmt.money(item.price() * line.quantity()), "price"));
            row.setAlignment(Pos.CENTER_LEFT);
            cartBox.getChildren().add(row);
        }

        HBox total = new HBox(Ui.label("Items subtotal", "strong"), Ui.spacer(),
                Ui.label(Fmt.money(subtotal), "price"));
        Label note = Ui.label("Delivery cost is added at checkout.", "small-muted");

        Button checkout = Ui.gold("Checkout", Icons.BAG, shell::goCheckout);
        checkout.setMaxWidth(Double.MAX_VALUE);

        cartBox.getChildren().addAll(total, note, checkout);
    }
}
