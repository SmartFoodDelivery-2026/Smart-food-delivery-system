package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.service.ManagerOrderService;
import com.smartdelivery.service.OrderFilter;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.OrderType;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Toast;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Manager screen for all orders: search, filter, view details, move an order
 * through its lifecycle, cancel, assign a driver and record payment.
 */
public class OrderManagementView extends VBox {

    private static final String ALL = "All";

    private final Shell shell;
    private final TextField search = new TextField();
    private final ComboBox<String> status = new ComboBox<>();
    private final ComboBox<String> type = new ComboBox<>();
    private final ComboBox<String> payment = new ComboBox<>();
    private final TableView<OrderSummary> table = Ui.table("No orders match these filters.");
    private final StackPane details = new StackPane();
    private final Button advance = Ui.primary("Advance", Icons.CHECK, this::advance);
    private final Button cancel = Ui.danger("Cancel order", Icons.CLOSE, this::cancel);
    private final Button driver = Ui.secondary("Assign driver", Icons.BIKE, this::assignDriver);
    private final Button pay = Ui.secondary("Record cash payment", Icons.CARD, this::pay);

    public OrderManagementView(Shell shell) {
        super(16);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        search.setPromptText("Search by order, customer, restaurant, driver, address...");
        search.getStyleClass().add("search-field");
        search.setPrefWidth(360);
        status.getItems().add(ALL);
        for (OrderStatus s : OrderStatus.values()) {
            status.getItems().add(Fmt.status(s));
        }
        type.getItems().add(ALL);
        for (OrderType t : OrderType.values()) {
            type.getItems().add(t.getLabel());
        }
        payment.getItems().addAll(ALL, "Paid", "Unpaid");
        status.setValue(ALL);
        type.setValue(ALL);
        payment.setValue(ALL);

        search.textProperty().addListener((o, a, b) -> reload(selectedId()));
        status.valueProperty().addListener((o, a, b) -> reload(selectedId()));
        type.valueProperty().addListener((o, a, b) -> reload(selectedId()));
        payment.valueProperty().addListener((o, a, b) -> reload(selectedId()));

        Button clear = Ui.secondary("Clear filters", Icons.CLOSE, () -> {
            search.clear();
            status.setValue(ALL);
            type.setValue(ALL);
            payment.setValue(ALL);
        });

        HBox filters = new HBox(10, search, Ui.fieldLabel("STATUS"), status, Ui.fieldLabel("TYPE"), type,
                Ui.fieldLabel("PAYMENT"), payment, clear);
        filters.setAlignment(Pos.CENTER_LEFT);

        table.getColumns().add(Ui.column("Order", 72, OrderSummary::id));
        table.getColumns().add(Ui.column("Customer", 100, OrderSummary::customerName));
        table.getColumns().add(Ui.column("Restaurant", 110, OrderSummary::restaurantName));
        table.getColumns().add(Ui.column("Type", 78, o -> o.type().getLabel()));
        table.getColumns().add(Ui.nodeColumn("Status", 150, o -> Ui.statusBadge(o.status())));
        table.getColumns().add(Ui.nodeColumn("Payment", 80, o -> o.paid() ? Ui.badge("Paid", "badge-paid")
                : o.status() == OrderStatus.CANCELLED ? Ui.badge("-", "badge-off") : Ui.badge("Unpaid", "badge-unpaid")));
        table.getColumns().add(Ui.column("Total", 90, o -> Fmt.money(o.total())));
        table.setMinHeight(480);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> showDetails(b));

        VBox left = new VBox(10, table);
        left.setPrefWidth(740);
        left.setMinWidth(680);
        VBox.setVgrow(table, Priority.ALWAYS);

        details.setMinWidth(400);
        HBox body = new HBox(18, left, details);
        HBox.setHgrow(details, Priority.ALWAYS);
        body.setAlignment(Pos.TOP_LEFT);

        getChildren().addAll(Ui.header("Orders", "Search, track and manage every order.",
                Ui.secondary("Refresh", Icons.REFRESH, () -> reload(selectedId()))), filters, body);
        reload(null);
    }

    private String selectedId() {
        OrderSummary order = table.getSelectionModel().getSelectedItem();
        return order == null ? null : order.id();
    }

    private OrderSummary selected() {
        OrderSummary order = table.getSelectionModel().getSelectedItem();

        if (order == null) {
            throw new IllegalStateException("Select an order first");
        }

        return order;
    }

    private OrderFilter filter() {
        OrderStatus wantedStatus = null;
        OrderType wantedType = null;

        for (OrderStatus s : OrderStatus.values()) {
            if (Fmt.status(s).equals(status.getValue())) {
                wantedStatus = s;
            }
        }

        for (OrderType t : OrderType.values()) {
            if (t.getLabel().equals(type.getValue())) {
                wantedType = t;
            }
        }

        Boolean paid = "Paid".equals(payment.getValue()) ? Boolean.TRUE
                : "Unpaid".equals(payment.getValue()) ? Boolean.FALSE : null;

        return new OrderFilter(search.getText(), wantedStatus, wantedType, paid);
    }

    private void reload(String selectId) {
        List<OrderSummary> orders = shell.services().orders().searchOrders(shell.user(), filter());
        table.getItems().setAll(orders);
        orders.stream().filter(o -> o.id().equals(selectId)).findFirst()
                .ifPresentOrElse(table.getSelectionModel()::select, () -> showDetails(null));
    }

    private void showDetails(OrderSummary order) {
        if (order == null) {
            details.getChildren().setAll(Ui.card(Ui.emptyState(com.smartdelivery.domain.FoodCategory.OTHER,
                    "Select an order", "Its details and actions will appear here.")));
            return;
        }

        OrderSummary fresh = shell.services().orders().getOrder(shell.user(), order.id());
        List<OrderStatus> next = ManagerOrderService.nextStatuses(fresh.status());
        OrderStatus forward = next.stream().filter(s -> s != OrderStatus.CANCELLED).findFirst().orElse(null);

        advance.setText(forward == null ? "No further steps" : "Mark as " + Fmt.status(forward));
        advance.setDisable(forward == null);
        cancel.setDisable(!next.contains(OrderStatus.CANCELLED));
        driver.setText(fresh.driverId() == null ? "Assign driver" : "Reassign driver");
        driver.setDisable(fresh.isFinished());
        pay.setDisable(fresh.paid() || fresh.status() == OrderStatus.CANCELLED);

        FlowPane actions = new FlowPane(8, 8, advance, cancel, driver, pay);
        details.getChildren().setAll(new VBox(12, Ui.card(Ui.section("Actions"), actions),
                OrderDetailsPanel.create(fresh, true)));
    }

    private void advance() {
        OrderSummary order = selected();
        OrderStatus forward = ManagerOrderService.nextStatuses(order.status()).stream()
                .filter(s -> s != OrderStatus.CANCELLED).findFirst()
                .orElseThrow(() -> new IllegalStateException("This order cannot move forward"));

        shell.services().orders().updateStatus(shell.user(), order.id(), forward);
        reload(order.id());
        Toast.success(order.id() + " is now " + Fmt.status(forward));
    }

    private void cancel() {
        OrderSummary order = selected();

        if (Ui.confirm("Cancel " + order.id() + "?", "Only pending orders can be cancelled. "
                + "This cannot be undone.", "Cancel order")) {
            shell.services().orders().cancelOrder(shell.user(), order.id());
            reload(order.id());
            Toast.success(order.id() + " cancelled");
        }
    }

    private void assignDriver() {
        OrderSummary order = selected();

        if (AssignDriverDialog.show(shell, order)) {
            reload(order.id());
            Toast.success("Driver assigned to " + order.id());
        }
    }

    private void pay() {
        OrderSummary order = selected();

        if (Ui.confirm("Record cash payment", "Record " + Fmt.money(order.total())
                + " received in cash for " + order.id() + "?", "Record payment")) {
            shell.services().payments().recordCashPayment(shell.user(), order.id());
            reload(order.id());
            Toast.success("Payment recorded for " + order.id());
        }
    }
}
