package com.smartdelivery.ui;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.ui.screens.CheckoutView;
import com.smartdelivery.ui.screens.CustomerDashboardView;
import com.smartdelivery.ui.screens.DriverManagementView;
import com.smartdelivery.ui.screens.ManagerDashboardView;
import com.smartdelivery.ui.screens.MenuManagementView;
import com.smartdelivery.ui.screens.MyOrdersView;
import com.smartdelivery.ui.screens.OrderManagementView;
import com.smartdelivery.ui.screens.PaymentManagementView;
import com.smartdelivery.ui.screens.RestaurantBrowseView;
import com.smartdelivery.ui.screens.RestaurantManagementView;
import com.smartdelivery.ui.screens.RestaurantMenuView;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The main window after login: a top navigation bar whose entries depend on
 * the user's role, and the page area below it.
 *
 * <p>Hiding navigation is only a convenience. The services check the user's
 * role on every call.</p>
 */
public final class Shell {

    private final AppRoot app;
    private final AppServices services;
    private final User user;
    private final CartState cart = new CartState();
    private final BorderPane root = new BorderPane();
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Map<String, ToggleButton> navButtons = new LinkedHashMap<>();

    public Shell(AppRoot app, AppServices services, User user) {
        this.app = app;
        this.services = services;
        this.user = user;

        root.setTop(buildTopBar());

        if (isManager()) {
            goDashboard();
        } else {
            goHome();
        }
    }

    public Node root() {
        return root;
    }

    public AppServices services() {
        return services;
    }

    public User user() {
        return user;
    }

    public CartState cart() {
        return cart;
    }

    public boolean isManager() {
        return user.getRole() == Role.MANAGER;
    }

    // -------------------------------------------------------- top bar

    private Node buildTopBar() {
        HBox bar = new HBox(6);
        bar.getStyleClass().add("top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        HBox brandIcon = new HBox(Icons.of(Icons.CHEF, 22, Theme.DEEP_GREEN));
        brandIcon.setStyle("-fx-background-color: #D8A66A; -fx-background-radius: 12; -fx-padding: 7;");
        brandIcon.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        VBox brandText = new VBox(0, Ui.label("Smart Food Delivery", "brand-name"),
                Ui.label(isManager() ? "Restaurant management" : "Fresh food, delivered",
                        "brand-sub"));
        HBox brand = new HBox(10, brandIcon, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 14, 0, 0));
        bar.getChildren().add(brand);

        if (isManager()) {
            addNav(bar, "DASHBOARD", "Dashboard", Icons.CHART, this::goDashboard);
            addNav(bar, "RESTAURANTS", "Restaurants", Icons.RESTAURANT, this::goRestaurantAdmin);
            addNav(bar, "MENUS", "Menus", Icons.MENU, () -> goMenus(null));
            addNav(bar, "ORDERS", "Orders", Icons.ORDERS, this::goOrders);
            addNav(bar, "DRIVERS", "Drivers", Icons.BIKE, this::goDrivers);
            addNav(bar, "PAYMENTS", "Payments", Icons.CARD, this::goPayments);
        } else {
            addNav(bar, "HOME", "Home", Icons.HOME, this::goHome);
            addNav(bar, "RESTAURANTS", "Restaurants", Icons.RESTAURANT, this::goRestaurants);
            addNav(bar, "ORDERS", "My Orders", Icons.ORDERS, () -> goMyOrders(null));
        }

        bar.getChildren().add(Ui.spacer());

        if (!isManager()) {
            Button cartButton = new Button();
            cartButton.getStyleClass().add("cart-pill");
            cartButton.setGraphic(Icons.of(Icons.BAG, 18, Theme.DEEP_GREEN));
            cartButton.textProperty().bind(cart.countProperty().asString("Cart (%d)"));
            cartButton.setOnAction(e -> goCheckout());
            bar.getChildren().add(cartButton);
        }

        Label name = Ui.label(user.getName(), "user-chip-name");
        Label role = Ui.label(isManager() ? "MANAGER" : "CUSTOMER", "user-chip-role");
        HBox chip = new HBox(8, Icons.of(Icons.USER, 18, Color.WHITE), new VBox(0, name, role));
        chip.getStyleClass().add("user-chip");
        chip.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        chip.setAlignment(Pos.CENTER_LEFT);
        HBox.setMargin(chip, new Insets(0, 0, 0, 10));

        Button logout = new Button("Log out");
        logout.getStyleClass().add("logout-button");
        logout.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        logout.setGraphic(Icons.of(Icons.LOGOUT, 16, Color.web("#DCE6D9")));
        logout.setOnAction(e -> app.showLogin());

        bar.getChildren().addAll(chip, logout);
        return bar;
    }

    private void addNav(HBox bar, String key, String text, String icon, Runnable go) {
        ToggleButton button = new ToggleButton(text);
        button.getStyleClass().add("nav-button");
        button.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        button.setToggleGroup(navGroup);
        button.setGraphic(Icons.of(icon, 17, Color.web("#DCE6D9")));
        button.selectedProperty().addListener((obs, was, selected) ->
                Icons.recolor(button.getGraphic(),
                        selected ? Theme.DEEP_GREEN : Color.web("#DCE6D9")));
        button.setOnAction(e -> {
            if (!button.isSelected()) {
                button.setSelected(true);
            }
            go.run();
        });
        navButtons.put(key, button);
        bar.getChildren().add(button);
    }

    // ------------------------------------------------------- page area

    /** Shows a page and highlights its navigation entry. */
    public void show(String navKey, Node page) {
        ToggleButton button = navButtons.get(navKey);

        if (button != null) {
            button.setSelected(true);
        }

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPannable(false);
        root.setCenter(scroll);
    }

    // ----------------------------------------------- customer navigation

    public void goHome() {
        show("HOME", new CustomerDashboardView(this));
    }

    public void goRestaurants() {
        show("RESTAURANTS", new RestaurantBrowseView(this));
    }

    public void goMenu(String restaurantName) {
        show("RESTAURANTS", new RestaurantMenuView(this, restaurantName));
    }

    public void goCheckout() {
        show("RESTAURANTS", new CheckoutView(this));
    }

    public void goMyOrders(String selectOrderId) {
        show("ORDERS", new MyOrdersView(this, selectOrderId));
    }

    // ----------------------------------------------- manager navigation

    public void goDashboard() {
        show("DASHBOARD", new ManagerDashboardView(this));
    }

    public void goRestaurantAdmin() {
        show("RESTAURANTS", new RestaurantManagementView(this));
    }

    public void goMenus(String restaurantName) {
        show("MENUS", new MenuManagementView(this, restaurantName));
    }

    public void goOrders() {
        show("ORDERS", new OrderManagementView(this));
    }

    public void goDrivers() {
        show("DRIVERS", new DriverManagementView(this));
    }

    public void goPayments() {
        show("PAYMENTS", new PaymentManagementView(this));
    }
}
