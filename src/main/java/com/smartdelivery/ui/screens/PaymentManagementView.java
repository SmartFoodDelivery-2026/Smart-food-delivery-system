package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.OrderStatus;
import com.smartdelivery.service.DashboardStats;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.service.PaymentFilter;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Toast;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Manager screen for payments: paid and unpaid orders, order totals and
 * delivery costs, and recording cash payments.
 */
public class PaymentManagementView extends VBox {

    private final Shell shell;
    private final TableView<OrderSummary> table = Ui.table("No orders to show.");
    private final ComboBox<PaymentFilter> filter = new ComboBox<>();
    private final TextField search = new TextField();
    private final Label breakdown = Ui.label("Select an order to see its price breakdown.", "muted");
    private final Button pay = Ui.primary("Record cash payment", Icons.COIN, this::pay);
    private final HBox tiles = new HBox(16);

    public PaymentManagementView(Shell shell) {
        super(18);
        this.shell = shell;
        setPadding(new Insets(26, 32, 32, 32));

        filter.getItems().setAll(PaymentFilter.values());
        filter.setValue(PaymentFilter.ALL);
        filter.setConverter(new StringConverter<>() {
            @Override
            public String toString(PaymentFilter f) {
                return f == null ? "" : f.getLabel();
            }

            @Override
            public PaymentFilter fromString(String text) {
                return null;
            }
        });
        search.setPromptText("Search by order, customer, restaurant...");
        search.getStyleClass().add("search-field");
        search.setPrefWidth(340);
        filter.valueProperty().addListener((o, a, b) -> reload(selectedId()));
        search.textProperty().addListener((o, a, b) -> reload(selectedId()));

        table.getColumns().add(Ui.column("Order", 80, OrderSummary::id));
        table.getColumns().add(Ui.column("Customer", 130, OrderSummary::customerName));
        table.getColumns().add(Ui.column("Restaurant", 130, OrderSummary::restaurantName));
        table.getColumns().add(Ui.column("Food", 90, o -> Fmt.money(o.foodTotal())));
        table.getColumns().add(Ui.column("Delivery", 90, o -> Fmt.money(o.deliveryCost())));
        table.getColumns().add(Ui.column("Total", 100, o -> Fmt.money(o.total())));
        table.getColumns().add(Ui.nodeColumn("Payment", 100, o -> o.paid() ? Ui.badge("Paid", "badge-paid")
                : o.status() == OrderStatus.CANCELLED ? Ui.badge("Cancelled", "badge-cancelled")
                : Ui.badge("Unpaid", "badge-unpaid")));
        table.getColumns().add(Ui.column("Paid on", 140, o -> o.paid() ? Fmt.dateTime(o.paidAt()) : "-"));
        table.setMinHeight(380);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, order) -> select(order));
        pay.setDisable(true);

        HBox bar = new HBox(12, search, Ui.fieldLabel("SHOW"), filter, Ui.spacer(), pay);
        bar.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(Ui.header("Payments", "Track what has been paid and record cash payments.",
                Ui.secondary("Refresh", Icons.REFRESH, () -> reload(selectedId()))),
                tiles, bar, table, Ui.card(Ui.section("Selected order"), breakdown));
        reload(null);
    }

    private String selectedId() {
        OrderSummary order = table.getSelectionModel().getSelectedItem();
        return order == null ? null : order.id();
    }

    private void reload(String selectId) {
        DashboardStats stats = shell.services().dashboard().getStats(shell.user());
        long paid = shell.services().payments().listPayments(shell.user(), PaymentFilter.PAID, null).size();
        long unpaid = shell.services().payments().listPayments(shell.user(), PaymentFilter.UNPAID, null).size();

        tiles.getChildren().setAll(
                Ui.statTile(Icons.COIN, "Collected (completed payments)", Fmt.money(stats.revenue()), false),
                Ui.statTile(Icons.CLOCK, "Still to collect", Fmt.money(stats.outstanding()), true),
                Ui.statTile(Icons.CHECK, "Paid orders", String.valueOf(paid), false),
                Ui.statTile(Icons.ORDERS, "Unpaid orders", String.valueOf(unpaid), true));
        tiles.getChildren().forEach(t -> HBox.setHgrow(t, Priority.ALWAYS));
        tiles.getChildren().forEach(t -> ((HBox) t).setMaxWidth(Double.MAX_VALUE));

        var rows = shell.services().payments().listPayments(shell.user(), filter.getValue(), search.getText());
        table.getItems().setAll(rows);
        rows.stream().filter(o -> o.id().equals(selectId)).findFirst()
                .ifPresentOrElse(table.getSelectionModel()::select, () -> select(null));
    }

    private void select(OrderSummary order) {
        if (order == null) {
            pay.setDisable(true);
            breakdown.setText("Select an order to see its price breakdown.");
            return;
        }

        pay.setDisable(order.paid() || order.status() == OrderStatus.CANCELLED);
        breakdown.setText(order.id() + "  -  food " + Fmt.money(order.foodTotal()) + "  +  delivery "
                + Fmt.money(order.deliveryCost()) + "  =  total " + Fmt.money(order.total())
                + (order.paid() ? "   (paid in cash)" : order.status() == OrderStatus.CANCELLED
                ? "   (cancelled - not payable)" : "   (unpaid)"));
    }

    private void pay() {
        OrderSummary order = table.getSelectionModel().getSelectedItem();

        if (order == null) {
            throw new IllegalStateException("Select an order first");
        }

        if (Ui.confirm("Record cash payment", "Record " + Fmt.money(order.total())
                + " received in cash for " + order.id() + "?", "Record payment")) {
            shell.services().payments().recordCashPayment(shell.user(), order.id());
            reload(order.id());
            Toast.success("Payment of " + Fmt.money(order.total()) + " recorded for " + order.id());
        }
    }
}
