package com.smartdelivery.ui;

import javafx.application.Application;

/**
 * Entry point for starting the graphical application. It is separate from the
 * {@link Application} subclass so that the program also starts when JavaFX is
 * on the classpath instead of the module path.
 */
public final class AppLauncher {

    private AppLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(FoodDeliveryApp.class, args);
    }
}
