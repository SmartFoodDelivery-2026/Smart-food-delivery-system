package com.smartdelivery.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.BooleanSupplier;

/**
 * A modal form. The dialog stays open and shows the message when the service
 * rejects the input, so the user can correct it.
 */
public final class FormDialog {

    private FormDialog() {
    }

    /**
     * Shows the form.
     *
     * @param title  the dialog title
     * @param okText the label of the confirm button
     * @param form   the form content
     * @param onOk   called when confirm is pressed; returns true when the
     *               input was accepted and the dialog may close
     * @return true if the input was accepted
     */
    public static boolean show(String title, String okText, Node form, BooleanSupplier onOk) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(title);

        Label error = Ui.label("", "small-muted");
        error.setStyle("-fx-text-fill: #A4492F; -fx-font-weight: bold;");
        error.setWrapText(true);
        error.setMaxWidth(420);
        error.setManaged(false);
        error.setVisible(false);

        VBox content = new VBox(12, form, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        dialog.getDialogPane().setContent(content);

        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ok);
        Ui.style(dialog);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ok);
        okButton.getStyleClass().add("btn-primary");
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (!onOk.getAsBoolean()) {
                    event.consume();
                }
            } catch (RuntimeException e) {
                error.setText(e.getMessage() == null ? "Invalid input" : e.getMessage());
                error.setManaged(true);
                error.setVisible(true);
                event.consume();
            }
        });

        return dialog.showAndWait().filter(button -> button == ok).isPresent();
    }
}
