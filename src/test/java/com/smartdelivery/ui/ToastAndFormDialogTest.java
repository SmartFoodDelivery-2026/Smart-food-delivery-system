package com.smartdelivery.ui;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ToastAndFormDialogTest {

    @AfterEach
    void resetToastHost() {
        FxTestHelper.onFx(() -> Toast.install(new StackPane()));
    }

    @Test
    void toastIgnoresMessagesWithoutHostAndRendersSuccessAndErrorWithHost() {
        FxTestHelper.onFx(() -> {
            Toast.install(null);
            assertDoesNotThrow(() -> Toast.success("ignored"));
            assertDoesNotThrow(() -> Toast.error("ignored"));

            StackPane layer = new StackPane();
            Toast.install(layer);

            Toast.success("Saved!");
            Toast.error("Failed!");

            assertEquals(2, layer.getChildren().size());
            assertTrue(layer.getChildren().get(0).getStyleClass().contains("toast-ok"));
            assertTrue(layer.getChildren().get(1).getStyleClass().contains("toast-error"));
        });
    }

    @Test
    void formDialogHandlesAcceptedValidationFalseExceptionAndCancel() {
        AtomicBoolean accepted = new AtomicBoolean(false);
        FxTestHelper.withDialog(
                () -> accepted.set(FormDialog.show("Edit Item", "Save", new Label("Field"), () -> true)),
                pane -> {
                    ButtonType ok = pane.getButtonTypes().stream()
                            .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                            .findFirst().orElseThrow();
                    ((Button) pane.lookupButton(ok)).fire();
                });
        assertTrue(accepted.get());

        AtomicInteger attempts = new AtomicInteger(0);
        AtomicBoolean recovered = new AtomicBoolean(false);
        FxTestHelper.withDialog(
                () -> recovered.set(FormDialog.show("Validate", "Save", new Label("Field"), () -> {
                    int n = attempts.incrementAndGet();
                    if (n == 1) {
                        return false;
                    }
                    if (n == 2) {
                        throw new IllegalArgumentException("Bad value");
                    }
                    if (n == 3) {
                        throw new IllegalStateException();
                    }
                    return true;
                })),
                pane -> {
                    ButtonType ok = pane.getButtonTypes().stream()
                            .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                            .findFirst().orElseThrow();
                    Button okBtn = (Button) pane.lookupButton(ok);

                    okBtn.fire(); // returns false -> stays open
                    assertTrue(pane.getScene().getWindow().isShowing());

                    okBtn.fire(); // throws "Bad value"
                    VBox content = (VBox) pane.getContent();
                    Label err = (Label) content.getChildren().get(1);
                    assertTrue(err.isVisible());
                    assertEquals("Bad value", err.getText());

                    okBtn.fire(); // throws null-message exception
                    assertEquals("Invalid input", err.getText());

                    okBtn.fire(); // returns true -> closes
                });
        assertTrue(recovered.get());
        assertEquals(4, attempts.get());

        AtomicBoolean cancelled = new AtomicBoolean(true);
        FxTestHelper.withDialog(
                () -> cancelled.set(FormDialog.show("Cancel Test", "Save", new Label("Field"), () -> true)),
                pane -> ((Button) pane.lookupButton(ButtonType.CANCEL)).fire());
        assertFalse(cancelled.get());
    }
}
