package com.smartdelivery.ui;

import com.smartdelivery.domain.User;
import com.smartdelivery.service.AppServices;
import com.smartdelivery.service.ServiceTestHelper;
import com.smartdelivery.ui.screens.CheckoutView;
import com.smartdelivery.ui.screens.CustomerDashboardView;
import com.smartdelivery.ui.screens.DriverManagementView;
import com.smartdelivery.ui.screens.LoginView;
import com.smartdelivery.ui.screens.ManagerDashboardView;
import com.smartdelivery.ui.screens.MenuManagementView;
import com.smartdelivery.ui.screens.MyOrdersView;
import com.smartdelivery.ui.screens.OrderManagementView;
import com.smartdelivery.ui.screens.PaymentManagementView;
import com.smartdelivery.ui.screens.RestaurantBrowseView;
import com.smartdelivery.ui.screens.RestaurantManagementView;
import com.smartdelivery.ui.screens.RestaurantMenuView;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ShellTest {

    @TempDir
    Path tempDir;

    private ScrollPane contentPane(Shell shell) {
        return (ScrollPane) ((javafx.scene.layout.BorderPane) shell.root()).getCenter();
    }

    @Test
    void customerShellNavigatesAcrossAllCustomerViewsCartAndLogout() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User customer = ServiceTestHelper.customer(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                AppRoot root = new AppRoot(stage, services);
                Shell shell = new Shell(root, services, customer);

                assertFalse(shell.isManager());
                assertSame(services, shell.services());
                assertSame(customer, shell.user());
                assertNotNull(shell.cart());
                assertInstanceOf(CustomerDashboardView.class, contentPane(shell).getContent());

                ButtonBase restaurantsNav = FxTestHelper.findButton(shell.root(), "Restaurants");
                restaurantsNav.fire();
                assertInstanceOf(RestaurantBrowseView.class, contentPane(shell).getContent());
                // Firing an already-selected nav toggle keeps it selected and stays navigable
                restaurantsNav.fire();
                assertTrue(((javafx.scene.control.ToggleButton) restaurantsNav).isSelected());

                shell.goMenu("Italian House");
                assertInstanceOf(RestaurantMenuView.class, contentPane(shell).getContent());

                ButtonBase cartButton = FxTestHelper.findButton(shell.root(), "Cart (0)");
                cartButton.fire();
                assertInstanceOf(CheckoutView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "My Orders").fire();
                assertInstanceOf(MyOrdersView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Home").fire();
                assertInstanceOf(CustomerDashboardView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Log out").fire();
                assertInstanceOf(LoginView.class,
                        ((javafx.scene.layout.StackPane) stage.getScene().getRoot()).getChildren().get(0)
                                instanceof javafx.scene.layout.StackPane sp
                                ? sp.getChildren().get(0) : null);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void managerShellNavigatesAcrossAllManagerViews() {
        AppServices services = ServiceTestHelper.newServices(tempDir);
        User manager = ServiceTestHelper.manager(services);

        FxTestHelper.onFx(() -> {
            Stage stage = new Stage();
            try {
                AppRoot root = new AppRoot(stage, services);
                Shell shell = new Shell(root, services, manager);

                assertTrue(shell.isManager());
                assertInstanceOf(ManagerDashboardView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Restaurants").fire();
                assertInstanceOf(RestaurantManagementView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Menus").fire();
                assertInstanceOf(MenuManagementView.class, contentPane(shell).getContent());

                shell.goMenus("Burger Station");
                assertInstanceOf(MenuManagementView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Orders").fire();
                assertInstanceOf(OrderManagementView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Drivers").fire();
                assertInstanceOf(DriverManagementView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Payments").fire();
                assertInstanceOf(PaymentManagementView.class, contentPane(shell).getContent());

                FxTestHelper.findButton(shell.root(), "Dashboard").fire();
                assertInstanceOf(ManagerDashboardView.class, contentPane(shell).getContent());
            } finally {
                stage.close();
            }
        });
    }
}
