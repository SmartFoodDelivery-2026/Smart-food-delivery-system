package com.smartdelivery.ui.screens;

import com.smartdelivery.service.DriverSelectionMode;
import com.smartdelivery.service.DriverSummary;
import com.smartdelivery.service.OrderSummary;
import com.smartdelivery.ui.FormDialog;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Ui;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.List;

/**
 * Lets the manager give an order a driver, or replace its driver, either with
 * the smart driver selection or by choosing from the drivers who are free and
 * able to deliver this order.
 */
final class AssignDriverDialog {

    private AssignDriverDialog() {
    }

    /** Shows the dialog; returns true if the driver was assigned. */
    static boolean show(Shell shell, OrderSummary order) {
        boolean reassign = order.driverId() != null;
        List<DriverSummary> eligible = shell.services().drivers().eligibleDrivers(shell.user(), order.id());

        ToggleGroup group = new ToggleGroup();
        RadioButton smart = new RadioButton("Smart selection");
        smart.setToggleGroup(group);
        smart.setSelected(true);
        RadioButton manual = new RadioButton("Choose a driver");
        manual.setToggleGroup(group);

        ComboBox<DriverSelectionMode> strategy = new ComboBox<>();
        strategy.getItems().setAll(DriverSelectionMode.values());
        strategy.setValue(DriverSelectionMode.NEAREST);
        strategy.setConverter(new StringConverter<>() {
            @Override
            public String toString(DriverSelectionMode mode) {
                return mode == null ? "" : mode.getLabel();
            }

            @Override
            public DriverSelectionMode fromString(String text) {
                return null;
            }
        });
        strategy.setMaxWidth(Double.MAX_VALUE);

        ComboBox<DriverSummary> drivers = new ComboBox<>();
        drivers.getItems().setAll(eligible.stream()
                .filter(d -> !d.id().equals(order.driverId())).toList());
        drivers.setPromptText(drivers.getItems().isEmpty() ? "No free driver can take this order" : "Select a driver");
        drivers.setMaxWidth(Double.MAX_VALUE);
        drivers.setConverter(new StringConverter<>() {
            @Override
            public String toString(DriverSummary d) {
                return d == null ? "" : d.name() + " - " + d.type().getLabel() + " - "
                        + Math.round(d.estimatedDeliveryTime()) + " min";
            }

            @Override
            public DriverSummary fromString(String text) {
                return null;
            }
        });
        drivers.disableProperty().bind(manual.selectedProperty().not());
        strategy.disableProperty().bind(smart.selectedProperty().not());

        Label info = Ui.label(reassign ? "Currently assigned to " + order.driverName()
                + ". The new driver replaces them." : "Only drivers who are free and whose vehicle "
                + "can deliver this order are offered.", "muted");
        info.setWrapText(true);
        info.setMaxWidth(380);

        VBox form = new VBox(8, info, smart, strategy, manual, drivers);

        return FormDialog.show((reassign ? "Reassign driver - " : "Assign driver - ") + order.id(),
                reassign ? "Reassign" : "Assign", form, () -> {
                    if (smart.isSelected()) {
                        shell.services().drivers().assignSmart(shell.user(), order.id(), strategy.getValue());
                    } else {
                        DriverSummary chosen = drivers.getValue();

                        if (chosen == null) {
                            throw new IllegalArgumentException("Choose a driver first");
                        }

                        if (reassign) {
                            shell.services().drivers().reassignDriver(shell.user(), order.id(), chosen.id());
                        } else {
                            shell.services().drivers().assignDriver(shell.user(), order.id(), chosen.id());
                        }
                    }

                    return true;
                });
    }
}
