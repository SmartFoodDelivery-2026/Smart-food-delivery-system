package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.DriverType;
import com.smartdelivery.service.DriverSummary;
import com.smartdelivery.service.OrderFilter;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Toast;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Manager screen for drivers: who is available, who is delivering what, and
 * assigning or reassigning drivers to orders.
 */
public class DriverManagementView extends VBox {

    private final Shell shell;
    private final TableView<OrderSummary> orders = Ui.table("There are no active orders.");
    private final Button assign = Ui.primary("Assign driver", Icons.BIKE, this::assign);

    public DriverManagementView(Shell shell) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        List<DriverSummary> drivers = shell.services().drivers().listDrivers(shell.user());
        long free = drivers.stream().filter(d -> d.status() == DriverStatus.AVAILABLE).count();

        HBox tiles = new HBox(16,
                Ui.statTile(Icons.BIKE, "Drivers", String.valueOf(drivers.size()), false),
                Ui.statTile(Icons.CHECK, "Available", String.valueOf(free), false),
                Ui.statTile(Icons.CLOCK, "Busy delivering", String.valueOf(drivers.size() - free), true));
        tiles.getChildren().forEach(t -> HBox.setHgrow(t, Priority.ALWAYS));
        tiles.getChildren().forEach(t -> ((HBox) t).setMaxWidth(Double.MAX_VALUE));

        TableView<DriverSummary> driverTable = Ui.table("No drivers.");
        driverTable.getColumns().add(Ui.column("Driver", 140, DriverSummary::name));
        driverTable.getColumns().add(Ui.column("ID", 70, DriverSummary::id));
        driverTable.getColumns().add(Ui.column("Vehicle", 120, d -> d.type().getLabel()));
        driverTable.getColumns().add(Ui.column("Limit", 170, DriverManagementView::limit));
        driverTable.getColumns().add(Ui.column("Avg. time", 80, d -> Math.round(d.estimatedDeliveryTime()) + " min"));
        driverTable.getColumns().add(Ui.nodeColumn("Availability", 110, d -> d.status() == DriverStatus.AVAILABLE
                ? Ui.badge("Available", "badge-ok") : Ui.badge("Busy", "badge-pending")));
        driverTable.getColumns().add(Ui.column("Current assignment", 150,
                d -> d.currentOrderIds().isEmpty() ? "-" : String.join(", ", d.currentOrderIds())));
        driverTable.getItems().setAll(drivers);
        driverTable.setPrefHeight(300);
        driverTable.setMinHeight(300);

        orders.getColumns().add(Ui.column("Order", 80, OrderSummary::id));
        orders.getColumns().add(Ui.column("Restaurant", 130, OrderSummary::restaurantName));
        orders.getColumns().add(Ui.column("Distance", 80, o -> Fmt.number(o.distanceKm()) + " km"));
        orders.getColumns().add(Ui.column("Weight", 80, o -> Fmt.weight(o.totalWeight())));
        orders.getColumns().add(Ui.nodeColumn("Status", 120, o -> Ui.statusBadge(o.status())));
        orders.getColumns().add(Ui.column("Driver", 130, o -> o.driverName() == null ? "Not assigned" : o.driverName()));
        orders.setPrefHeight(260);
        orders.setMinHeight(260);
        orders.getSelectionModel().selectedItemProperty().addListener((o, a, order) -> {
            assign.setDisable(order == null);
            assign.setText(order != null && order.driverId() != null ? "Reassign driver" : "Assign driver");
        });
        assign.setDisable(true);
        reloadOrders(null);

        getChildren().addAll(
                Ui.header("Drivers", "See availability and current deliveries, and assign drivers to orders.",
                        Ui.secondary("Refresh", Icons.REFRESH, shell::goDrivers)),
                tiles, Ui.card(Ui.section("Drivers"), driverTable),
                Ui.card(new HBox(Ui.section("Active orders"), Ui.spacer(), assign), orders));
    }

    private static String limit(DriverSummary d) {
        return d.type() == DriverType.PLAIN ? "No vehicle limit"
                : d.type().limitLabel() + ": " + Fmt.number(d.limit());
    }

    private void reloadOrders(String selectId) {
        List<OrderSummary> active = shell.services().orders().searchOrders(shell.user(), OrderFilter.none())
                .stream().filter(o -> !o.isFinished()).toList();
        orders.getItems().setAll(active);
        active.stream().filter(o -> o.id().equals(selectId)).findFirst()
                .ifPresent(orders.getSelectionModel()::select);
    }

    private void assign() {
        OrderSummary order = orders.getSelectionModel().getSelectedItem();

        if (order == null) {
            throw new IllegalStateException("Select an order first");
        }

        if (AssignDriverDialog.show(shell, order)) {
            Toast.success("Driver assigned to " + order.id());
            shell.goDrivers();
        }
    }
}
