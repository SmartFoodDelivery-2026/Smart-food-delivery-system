package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.service.DashboardStats;
import com.smartdelivery.service.OrderFilter;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * The manager's overview. Every figure is calculated from the current data.
 */
public class ManagerDashboardView extends VBox {

    public ManagerDashboardView(Shell shell) {
        super(18);
        setPadding(new Insets(26, 32, 32, 32));

        DashboardStats stats = shell.services().dashboard().getStats(shell.user());

        HBox tiles = new HBox(16,
                Ui.statTile(Icons.ORDERS, "Total orders", String.valueOf(stats.totalOrders()), false),
                Ui.statTile(Icons.USERS, "Registered customers", String.valueOf(stats.registeredCustomers()), false),
                Ui.statTile(Icons.BIKE, "Available drivers",
                        stats.availableDrivers() + " of " + stats.totalDrivers(), true),
                Ui.statTile(Icons.COIN, "Revenue (completed payments)", Fmt.money(stats.revenue()), true));
        tiles.getChildren().forEach(t -> HBox.setHgrow(t, Priority.ALWAYS));
        tiles.getChildren().forEach(t -> ((HBox) t).setMaxWidth(Double.MAX_VALUE));

        HBox pipeline = new HBox(10,
                cell(OrderStatus.PENDING, stats.pending()),
                cell(OrderStatus.CONFIRMED, stats.confirmed()),
                cell(OrderStatus.PREPARING, stats.preparing()),
                cell(OrderStatus.READY, stats.ready()),
                cell(OrderStatus.OUT_FOR_DELIVERY, stats.outForDelivery()),
                cell(OrderStatus.DELIVERED, stats.delivered()),
                cell(OrderStatus.CANCELLED, stats.cancelled()));
        pipeline.getChildren().forEach(c -> HBox.setHgrow(c, Priority.ALWAYS));

        HBox lower = new HBox(18, recentOrders(shell), quickActions(shell, stats));
        lower.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(
                Ui.header("Dashboard", "A live view of orders, drivers and payments.",
                        Ui.secondary("Refresh", Icons.REFRESH, shell::goDashboard)),
                tiles, Ui.section("Orders by status"), pipeline, lower);
    }

    private static VBox cell(OrderStatus status, int count) {
        VBox box = new VBox(6, Ui.label(String.valueOf(count), "stat-value"), Ui.statusBadge(status));
        box.getStyleClass().add("pipeline-cell");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private Node recentOrders(Shell shell) {
        List<OrderSummary> recent = shell.services().orders()
                .searchOrders(shell.user(), OrderFilter.none()).stream().limit(6).toList();

        TableView<OrderSummary> table = Ui.table("No orders have been placed yet.");
        table.getColumns().add(Ui.column("Order", 70, OrderSummary::id));
        table.getColumns().add(Ui.column("Customer", 110, OrderSummary::customerName));
        table.getColumns().add(Ui.column("Restaurant", 120, OrderSummary::restaurantName));
        table.getColumns().add(Ui.nodeColumn("Status", 120, o -> Ui.statusBadge(o.status())));
        table.getColumns().add(Ui.column("Total", 90, o -> Fmt.money(o.total())));
        table.getItems().setAll(recent);
        table.setPrefHeight(300);
        table.setMinHeight(300);

        VBox card = Ui.card(new HBox(Ui.section("Recent orders"), Ui.spacer(),
                Ui.link("View all orders", shell::goOrders)), table);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Node quickActions(Shell shell, DashboardStats stats) {
        FlowPane buttons = new FlowPane(10, 10,
                Ui.primary("Manage orders", Icons.ORDERS, shell::goOrders),
                Ui.secondary("Assign drivers", Icons.BIKE, shell::goDrivers),
                Ui.secondary("Record payments", Icons.CARD, shell::goPayments),
                Ui.secondary("Restaurants", Icons.RESTAURANT, shell::goRestaurantAdmin),
                Ui.secondary("Edit menus", Icons.MENU, () -> shell.goMenus(null)));

        VBox card = Ui.card(Ui.section("Needs your attention"),
                Ui.label(stats.pending() + " pending order(s) waiting to be confirmed", "muted"),
                Ui.label(Fmt.money(stats.outstanding()) + " still to be collected", "muted"),
                Ui.label(stats.outForDelivery() + " order(s) out for delivery", "muted"),
                Ui.section("Quick actions"), buttons);
        card.setPrefWidth(360);
        card.setMinWidth(360);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        return card;
    }
}
