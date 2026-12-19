package com.smartdelivery.ui;

import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.ui.screens.LoginView;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Owns the window: shows either the login screen or the main shell, and the
 * notification layer on top of them.
 */
public final class AppRoot {

    private final Stage stage;
    private final AppServices services;
    private final StackPane screenLayer = new StackPane();
    private final StackPane window = new StackPane(screenLayer);

    public AppRoot(Stage stage, AppServices services) {
        this.stage = stage;
        this.services = services;

        Scene scene = new Scene(window, 1280, 820);
        scene.getStylesheets().add(getClass().getResource(Theme.STYLESHEET).toExternalForm());
        window.getStyleClass().add("app-bg");
        Toast.install(window);

        stage.setTitle("Smart Food Delivery");
        stage.setMinWidth(1200);
        stage.setMinHeight(700);
        stage.setScene(scene);
    }

    public void start() {
        showLogin();
        stage.show();
    }

    public void showLogin() {
        setScreen(new LoginView(services, this::showShell));
    }

    public void showShell(User user) {
        setScreen(new Shell(this, services, user).root());
    }

    private void setScreen(Node node) {
        screenLayer.getChildren().setAll(node);
    }
}
