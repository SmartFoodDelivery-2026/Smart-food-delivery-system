package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * The customer's own orders with live status tracking and full details.
 */
public class MyOrdersView extends VBox {

    private final Shell shell;
    private final TableView<OrderSummary> table = Ui.table("You have not placed any orders yet.");
    private final StackPane details = new StackPane();

    public MyOrdersView(Shell shell, String selectOrderId) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        table.getColumns().add(Ui.column("Order", 70, OrderSummary::id));
        table.getColumns().add(Ui.column("Restaurant", 130, OrderSummary::restaurantName));
        table.getColumns().add(Ui.column("Type", 80, o -> o.type().getLabel()));
        table.getColumns().add(Ui.nodeColumn("Status", 120, o -> Ui.statusBadge(o.status())));
        table.getColumns().add(Ui.column("Total", 90, o -> Fmt.money(o.total())));
        table.setMinHeight(380);

        List<OrderSummary> orders = shell.services().customer().myOrders(shell.user());
        table.getItems().setAll(orders);

        table.getSelectionModel().selectedItemProperty().addListener((o, a, order) -> showDetails(order));

        VBox left = new VBox(10, table);
        left.setPrefWidth(540);
        left.setMinWidth(480);
        VBox.setVgrow(table, Priority.ALWAYS);

        HBox body = new HBox(18, left, details);
        HBox.setHgrow(details, Priority.ALWAYS);
        body.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(Ui.header("My Orders", "Follow your orders and see what you paid.",
                Ui.secondary("Refresh", Icons.REFRESH, () -> shell.goMyOrders(selected()))), body);

        if (orders.isEmpty()) {
            details.getChildren().setAll(Ui.card(Ui.emptyState(FoodCategory.PIZZA,
                    "No orders yet", "Your orders and their progress will appear here.")));
            return;
        }

        OrderSummary first = orders.stream().filter(o -> o.id().equals(selectOrderId))
                .findFirst().orElse(orders.get(0));
        table.getSelectionModel().select(first);
    }

    private String selected() {
        OrderSummary order = table.getSelectionModel().getSelectedItem();
        return order == null ? null : order.id();
    }

    private void showDetails(OrderSummary order) {
        if (order == null) {
            details.getChildren().clear();
            return;
        }

        // Re-read through the service so that the customer only sees their own order.
        OrderSummary fresh = shell.services().customer().myOrder(shell.user(), order.id());
        details.getChildren().setAll(OrderDetailsPanel.create(fresh, false));
    }
}
