package com.smartdelivery.ui;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * Short notification messages that appear at the bottom of the window.
 */
public final class Toast {

    private static StackPane host;

    private Toast() {
    }

    /** Sets the layer on which toasts are shown. */
    public static void install(StackPane layer) {
        host = layer;
    }

    public static void success(String message) {
        show(message, "toast-ok", Icons.CHECK);
    }

    public static void error(String message) {
        show(message, "toast-error", Icons.CLOSE);
    }

    private static void show(String message, String style, String icon) {
        if (host == null) {
            return;
        }

        Label text = new Label(message);
        text.getStyleClass().add("toast-text");
        text.setWrapText(true);
        text.setMaxWidth(520);

        HBox box = new HBox(10, Icons.of(icon, 18, Color.WHITE), text);
        box.getStyleClass().addAll("toast", style);
        box.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        StackPane.setAlignment(box, Pos.BOTTOM_CENTER);
        StackPane.setMargin(box, new Insets(0, 0, 28, 0));

        host.getChildren().add(box);

        FadeTransition in = new FadeTransition(Duration.millis(180), box);
        in.setFromValue(0);
        in.setToValue(1);
        in.play();

        PauseTransition wait = new PauseTransition(Duration.seconds(isError(style) ? 4.5 : 2.6));
        wait.setOnFinished(e -> {
            FadeTransition out = new FadeTransition(Duration.millis(300), box);
            out.setToValue(0);
            out.setOnFinished(done -> host.getChildren().remove(box));
            out.play();
        });
        wait.play();
    }

    private static boolean isError(String style) {
        return "toast-error".equals(style);
    }
}
