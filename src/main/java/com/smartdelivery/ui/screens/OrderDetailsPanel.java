package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Shows everything about one order: status tracking, delivery details, items
 * and the price breakdown. Used by the customer and the manager screens.
 */
final class OrderDetailsPanel {

    private static final List<OrderStatus> STEPS = List.of(OrderStatus.PENDING,
            OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);

    private OrderDetailsPanel() {
    }

    static VBox create(OrderSummary order, boolean showCustomer) {
        HBox head = new HBox(10, new VBox(1, Ui.label(order.id(), "section-title"),
                Ui.label(order.restaurantName() + "  -  placed " + Fmt.dateTime(order.createdAt()),
                        "small-muted")), Ui.spacer(), Ui.statusBadge(order.status()));
        head.setAlignment(Pos.CENTER_LEFT);

        VBox box = Ui.card(head, tracker(order), new Separator(), info(order, showCustomer),
                new Separator(), items(order));
        box.setSpacing(14);
        return box;
    }

    private static Node tracker(OrderSummary order) {
        if (order.status() == OrderStatus.CANCELLED) {
            Label label = Ui.label("This order was cancelled.", "strong");
            label.setStyle("-fx-text-fill: #8F3E29;");
            return label;
        }

        int current = STEPS.indexOf(order.status());
        HBox row = new HBox();
        row.setAlignment(Pos.TOP_CENTER);

        for (int i = 0; i < STEPS.size(); i++) {
            Region dot = new Region();
            dot.setMinSize(16, 16);
            dot.setPrefSize(16, 16);
            dot.setMaxSize(16, 16);
            dot.getStyleClass().add(i < current || order.status() == OrderStatus.DELIVERED
                    ? "track-dot-done" : i == current ? "track-dot-now" : "track-dot");

            Label name = Ui.label(Fmt.status(STEPS.get(i)), i <= current ? "track-label-done"
                    : "track-label");
            VBox step = new VBox(5, dot, name);
            step.setAlignment(Pos.CENTER);
            step.setPrefWidth(96);
            row.getChildren().add(step);

            if (i < STEPS.size() - 1) {
                Region line = new Region();
                line.setPrefHeight(3);
                line.setMinHeight(3);
                line.setMaxHeight(3);
                line.getStyleClass().add(i < current ? "track-line-done" : "track-line");
                HBox.setHgrow(line, Priority.ALWAYS);
                StackPane holder = new StackPane(line);
                holder.setPadding(new Insets(6, 0, 0, 0));
                holder.setAlignment(Pos.TOP_CENTER);
                HBox.setHgrow(holder, Priority.ALWAYS);
                row.getChildren().add(holder);
            }
        }

        return row;
    }

    private static Node info(OrderSummary o, boolean showCustomer) {
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(8);
        grid.getColumnConstraints().addAll(new ColumnConstraints(120), new ColumnConstraints(),
                new ColumnConstraints(120), new ColumnConstraints());
        grid.getColumnConstraints().get(1).setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().get(3).setHgrow(Priority.ALWAYS);

        String type = o.type().getLabel();

        if (o.type() == OrderType.SCHEDULED) {
            type += " - " + Fmt.dateTime(o.scheduledFor());
        }

        int row = 0;
        row = add(grid, row, "Order type", type, "Distance", Fmt.number(o.distanceKm()) + " km");

        if (showCustomer) {
            row = add(grid, row, "Customer", o.customerName() + " (" + o.customerUsername() + ")",
                    "Restaurant", o.restaurantName());
        }

        row = add(grid, row, "Deliver to", o.address(), "Driver",
                o.driverName() == null ? "Not assigned yet" : o.driverName() + " (" + o.driverId() + ")");
        add(grid, row, "Payment", o.paid() ? "Paid (" + o.paymentMethod() + ") "
                + Fmt.dateTime(o.paidAt()) : o.status() == OrderStatus.CANCELLED
                ? "Not payable" : "Unpaid", "Weight", Fmt.weight(o.totalWeight()));
        return grid;
    }

    private static int add(GridPane grid, int row, String k1, String v1, String k2, String v2) {
        Label value1 = Ui.label(v1, "strong");
        value1.setWrapText(true);
        Label value2 = Ui.label(v2, "strong");
        value2.setWrapText(true);
        grid.addRow(row, Ui.label(k1, "small-muted"), value1, Ui.label(k2, "small-muted"), value2);
        return row + 1;
    }

    private static Node items(OrderSummary o) {
        VBox box = new VBox(8, Ui.section("Items"));

        for (OrderSummary.Line line : o.lines()) {
            HBox row = new HBox(10, Ui.label(line.quantity() + " x " + line.name()), Ui.spacer(),
                    Ui.label(line.subtotal() > 0 ? Fmt.money(line.subtotal()) : "", "muted"));
            box.getChildren().add(row);
        }

        double delivery = o.deliveryCost() - o.expressFee();
        box.getChildren().add(new Separator());
        box.getChildren().add(totalRow("Food total", o.foodTotal(), false));
        box.getChildren().add(totalRow("Delivery cost", delivery, false));

        if (o.expressFee() > 0) {
            box.getChildren().add(totalRow("Express fee", o.expressFee(), false));
        }

        box.getChildren().add(totalRow("Total", o.total(), true));
        return box;
    }

    private static HBox totalRow(String label, double amount, boolean big) {
        Label name = Ui.label(label, big ? "section-title" : "muted");
        Label value = Ui.label(Fmt.money(amount), big ? "section-title" : "price");
        HBox row = new HBox(10, name, Ui.spacer(), value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
