package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.Role;
import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.FxTestHelper;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LoginViewTest {

    @TempDir
    Path tempDir;

    @Test
    void loginRejectsBadCredentialsAndAuthenticatesValidUser() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        AtomicReference<User> loggedIn = new AtomicReference<>();

        FxTestHelper.onFx(() -> {
            LoginView view = new LoginView(services, loggedIn::set);
            List<TextField> allFields = FxTestHelper.findAll(view, TextField.class);
            TextField username = allFields.stream()
                    .filter(f -> !(f instanceof PasswordField)).findFirst().orElseThrow();
            PasswordField password = FxTestHelper.findAll(view, PasswordField.class).get(0);

            username.setText("customer");
            password.setText("wrong-pass");
            FxTestHelper.findButton(view, "Sign in").fire();

            assertNull(loggedIn.get());
            assertEquals("", password.getText());
            assertNotNull(FxTestHelper.findLabelContaining(view, "Invalid"));

            username.fireEvent(new ActionEvent());
            password.setText("customer123");
            password.fireEvent(new ActionEvent());

            assertNotNull(loggedIn.get());
            assertEquals("customer", loggedIn.get().getUsername());
            assertEquals(Role.CUSTOMER, loggedIn.get().getRole());
        });
    }

    @Test
    void registerDialogValidatesPasswordMismatchAndCreatesNewCustomer() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        AtomicReference<User> loggedIn = new AtomicReference<>();

        FxTestHelper.onFx(() -> {
            LoginView view = new LoginView(services, loggedIn::set);

            FxTestHelper.withDialog(
                    () -> FxTestHelper.findButton(view, "Create an account").fire(),
                    pane -> {
                        VBox content = (VBox) pane.getContent();
                        List<TextField> fields = FxTestHelper.findAll(content, TextField.class);
                        TextField fullName = fields.get(0);
                        TextField newUser = fields.get(1);
                        PasswordField pass = (PasswordField) fields.get(2);
                        PasswordField confirm = (PasswordField) fields.get(3);

                        ButtonType ok = pane.getButtonTypes().stream()
                                .filter(bt -> bt.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                                .findFirst().orElseThrow();
                        Button createBtn = (Button) pane.lookupButton(ok);

                        fullName.setText("Nadia Ali");
                        newUser.setText("nadia");
                        pass.setText("secret123");
                        confirm.setText("different");
                        createBtn.fire();

                        Label dialogError = (Label) content.getChildren().get(1);
                        assertTrue(dialogError.isVisible());
                        assertEquals("The two passwords do not match", dialogError.getText());
                        assertTrue(pane.getScene().getWindow().isShowing());

                        confirm.setText("secret123");
                        createBtn.fire();
                    });

            assertNotNull(FxTestHelper.findLabelContaining(view, "Account created. Please sign in."));
            PasswordField password = FxTestHelper.findAll(view, PasswordField.class).get(0);
            password.setText("secret123");
            FxTestHelper.findButton(view, "Sign in").fire();

            assertNotNull(loggedIn.get());
            assertEquals("nadia", loggedIn.get().getUsername());
        });
    }
}
