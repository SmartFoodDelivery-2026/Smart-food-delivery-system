package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.FormDialog;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Theme;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

/**
 * The login screen, with customer registration.
 */
public class LoginView extends HBox {

    private final AppServices services;
    private final Consumer<User> onLogin;
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label error = Ui.label("", "strong");

    public LoginView(AppServices services, Consumer<User> onLogin) {
        this.services = services;
        this.onLogin = onLogin;

        VBox brand = brandPanel();
        HBox.setHgrow(brand, Priority.ALWAYS);
        getChildren().addAll(brand, formPanel());
    }

    private VBox brandPanel() {
        VBox panel = new VBox(22);
        panel.getStyleClass().add("login-left");
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(40));
        panel.setPrefWidth(560);

        GridPane collage = new GridPane();
        collage.setHgap(14);
        collage.setVgap(14);
        collage.setAlignment(Pos.CENTER);
        collage.add(FoodArt.rounded(FoodArt.canvas(FoodCategory.PIZZA, 190, 150), 26), 0, 0);
        collage.add(FoodArt.rounded(FoodArt.canvas(FoodCategory.BURGER, 190, 150), 26), 1, 0);
        collage.add(FoodArt.rounded(FoodArt.canvas(FoodCategory.SALAD, 190, 150), 26), 0, 1);
        collage.add(FoodArt.rounded(FoodArt.canvas(FoodCategory.DESSERT, 190, 150), 26), 1, 1);

        HBox logo = new HBox(12, Icons.of(Icons.CHEF, 30, Theme.GOLD),
                Ui.label("Smart Food Delivery", "hero-title"));
        logo.setAlignment(Pos.CENTER);

        Label tagline = Ui.label("Your favourite restaurants, delivered to your door.", "hero-text");
        tagline.setWrapText(true);

        HBox perks = new HBox(18,
                perk(Icons.UTENSILS, "Local restaurants"),
                perk(Icons.BIKE, "Fast delivery"),
                perk(Icons.BAG, "Easy ordering"));
        perks.setAlignment(Pos.CENTER);

        panel.getChildren().addAll(collage, logo, tagline, perks);
        return panel;
    }

    private HBox perk(String icon, String text) {
        HBox box = new HBox(7, Icons.of(icon, 16, Theme.GOLD), Ui.label(text, "hero-text"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private StackPane formPanel() {
        username.setPromptText("Username");
        password.setPromptText("Password");
        username.setOnAction(e -> password.requestFocus());
        password.setOnAction(e -> login());

        error.setStyle("-fx-text-fill: #A4492F;");
        error.setWrapText(true);

        Button signIn = Ui.primary("Sign in", Icons.LOGOUT, this::login);
        signIn.setMaxWidth(Double.MAX_VALUE);

        HBox register = new HBox(4, Ui.label("New customer?", "muted"),
                Ui.link("Create an account", this::register));
        register.setAlignment(Pos.CENTER);

        Label hint = Ui.label("Demo accounts: manager / manager123  -  customer / customer123",
                "small-muted");
        hint.setWrapText(true);
        hint.setAlignment(Pos.CENTER);
        hint.setMaxWidth(Double.MAX_VALUE);

        VBox card = Ui.card(
                Ui.title("Welcome back"),
                Ui.subtitle("Sign in to order food or manage your restaurants."),
                Ui.fieldLabel("USERNAME"), username,
                Ui.fieldLabel("PASSWORD"), password,
                error, signIn, register, hint);
        card.setMaxWidth(400);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        card.setPadding(new Insets(30));
        card.setSpacing(10);

        StackPane holder = new StackPane(card);
        holder.setPrefWidth(720);
        HBox.setHgrow(holder, Priority.ALWAYS);
        return holder;
    }

    private void login() {
        try {
            User user = services.accounts().login(username.getText(), password.getText());
            onLogin.accept(user);
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
            password.clear();
        }
    }

    private void register() {
        TextField name = new TextField();
        TextField newUsername = new TextField();
        PasswordField newPassword = new PasswordField();
        PasswordField confirm = new PasswordField();

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        form.getColumnConstraints().add(new ColumnConstraints(110));
        form.getColumnConstraints().add(new ColumnConstraints(250));
        form.addRow(0, Ui.fieldLabel("FULL NAME"), name);
        form.addRow(1, Ui.fieldLabel("USERNAME"), newUsername);
        form.addRow(2, Ui.fieldLabel("PASSWORD"), newPassword);
        form.addRow(3, Ui.fieldLabel("CONFIRM"), confirm);

        FormDialog.show("Create a customer account", "Create account", form, () -> {
            if (!newPassword.getText().equals(confirm.getText())) {
                throw new IllegalArgumentException("The two passwords do not match");
            }

            services.accounts().registerCustomer(name.getText(), newUsername.getText(),
                    newPassword.getText());
            username.setText(newUsername.getText().strip());
            password.clear();
            error.setText("Account created. Please sign in.");
            error.setStyle("-fx-text-fill: #3F6535;");
            return true;
        });
    }
}
