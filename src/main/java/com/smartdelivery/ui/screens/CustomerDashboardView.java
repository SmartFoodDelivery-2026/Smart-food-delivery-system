package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * The customer's home page: a welcome banner, a summary of their orders and
 * some restaurants to start with.
 */
public class CustomerDashboardView extends VBox {

    public CustomerDashboardView(Shell shell) {
        super(20);
        setPadding(new Insets(26, 32, 32, 32));

        List<OrderSummary> orders = shell.services().customer().myOrders(shell.user());
        List<RestaurantInfo> restaurants = shell.services().customer().browseRestaurants(shell.user());

        long active = orders.stream().filter(o -> !o.isFinished()).count();
        double spent = orders.stream().filter(o -> o.status() != OrderStatus.CANCELLED)
                .mapToDouble(OrderSummary::total).sum();

        getChildren().addAll(
                hero(shell),
                stats(orders.size(), active, spent, restaurants.size()),
                activeOrders(shell, orders),
                featured(shell, restaurants));
    }

    private Node hero(Shell shell) {
        String first = shell.user().getName().split(" ")[0];
        Label title = Ui.label("Hungry, " + first + "?", "hero-title");
        Label text = Ui.label("Pick a restaurant, choose your favourites and we will bring "
                + "them to your door.", "hero-text");
        text.setWrapText(true);
        text.setMaxWidth(430);
        text.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);

        HBox buttons = new HBox(10,
                Ui.gold("Browse restaurants", Icons.RESTAURANT, shell::goRestaurants),
                Ui.secondary("My orders", Icons.ORDERS, () -> shell.goMyOrders(null)));

        VBox left = new VBox(12, title, text, buttons);
        left.setAlignment(Pos.CENTER_LEFT);

        HBox art = new HBox(12,
                FoodArt.rounded(FoodArt.canvas(FoodCategory.PIZZA, 150, 130), 22),
                FoodArt.rounded(FoodArt.canvas(FoodCategory.BURGER, 150, 130), 22),
                FoodArt.rounded(FoodArt.canvas(FoodCategory.SALAD, 150, 130), 22));
        art.setAlignment(Pos.CENTER_RIGHT);

        HBox hero = new HBox(left, Ui.spacer(), art);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        return hero;
    }

    private Node stats(int total, long active, double spent, int open) {
        HBox row = new HBox(16,
                Ui.statTile(Icons.ORDERS, "Orders placed", String.valueOf(total), false),
                Ui.statTile(Icons.BIKE, "On the way / in progress", String.valueOf(active), true),
                Ui.statTile(Icons.COIN, "Total spent", Fmt.money(spent), false),
                Ui.statTile(Icons.RESTAURANT, "Restaurants open now", String.valueOf(open), true));

        for (Node tile : row.getChildren()) {
            HBox.setHgrow(tile, Priority.ALWAYS);
            ((HBox) tile).setMaxWidth(Double.MAX_VALUE);
        }

        return row;
    }

    private Node activeOrders(Shell shell, List<OrderSummary> orders) {
        VBox box = new VBox(10, Ui.section("Your active orders"));
        List<OrderSummary> active = orders.stream().filter(o -> !o.isFinished()).limit(4).toList();

        if (active.isEmpty()) {
            box.getChildren().add(Ui.label("Nothing in progress. Hungry? Pick a restaurant "
                    + "below.", "muted"));
        }

        for (OrderSummary order : active) {
            HBox row = new HBox(12,
                    Icons.of(Icons.BAG, 20, com.smartdelivery.ui.Theme.DEEP_GREEN),
                    new VBox(1, Ui.label(order.restaurantName(), "strong"),
                            Ui.label(order.id() + "  -  " + order.type().getLabel(), "small-muted")),
                    Ui.spacer(), Ui.statusBadge(order.status()),
                    Ui.label(Fmt.money(order.total()), "price"),
                    Ui.link("Track", () -> shell.goMyOrders(order.id())));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card-flat");
            box.getChildren().add(row);
        }

        return box;
    }

    private Node featured(Shell shell, List<RestaurantInfo> restaurants) {
        VBox box = new VBox(10, new HBox(Ui.section("Restaurants for you"), Ui.spacer(),
                Ui.link("See all", shell::goRestaurants)));

        if (restaurants.isEmpty()) {
            box.getChildren().add(Ui.emptyState(FoodCategory.OTHER,
                    "No restaurants are open right now", "Please check back soon."));
            return box;
        }

        FlowPane cards = new FlowPane(18, 18);

        for (RestaurantInfo info : restaurants.stream().limit(4).toList()) {
            cards.getChildren().add(RestaurantCard.create(info, () -> shell.goMenu(info.name())));
        }

        box.getChildren().add(cards);
        return box;
    }
}
