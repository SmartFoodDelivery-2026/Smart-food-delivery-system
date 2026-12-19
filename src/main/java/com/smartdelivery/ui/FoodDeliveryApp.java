package com.smartdelivery.ui;

import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.StorageException;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.nio.file.Path;

/**
 * The JavaFX application. It opens the system data (in the {@code data} folder,
 * the same one the command-line version uses) and shows the login screen.
 */
public class FoodDeliveryApp extends Application {

    @Override
    public void start(Stage stage) {
        AppServices services;

        try {
            services = new AppServices(Path.of("data"));
        } catch (StorageException e) {
            new Alert(Alert.AlertType.ERROR,
                    e.getMessage() + "\n" + e.getCause().getMessage()).showAndWait();
            return;
        }

        new AppRoot(stage, services).start();
    }
}
