package com.smartdelivery.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IconsTest {

    @Test
    void createsIconsForAllNamesAndUnknownFallbackAndRecolorsSafely() {
        List<String> allIcons = List.of(
                Icons.HOME, Icons.RESTAURANT, Icons.UTENSILS, Icons.BAG, Icons.BIKE,
                Icons.CHEF, Icons.ORDERS, Icons.CARD, Icons.USERS, Icons.USER,
                Icons.CHART, Icons.LOGOUT, Icons.PLUS, Icons.EDIT, Icons.TRASH,
                Icons.CHECK, Icons.SEARCH, Icons.REFRESH, Icons.CLOCK, Icons.PIN,
                Icons.BACK, Icons.COIN, Icons.POWER, Icons.MENU, Icons.IMAGE, Icons.CLOSE,
                "unknown-icon-fallback"
        );

        FxTestHelper.onFx(() -> {
            assertNotNull(Theme.DEEP_GREEN);
            assertEquals("/css/app.css", Theme.STYLESHEET);

            for (String name : allIcons) {
                Node node = Icons.of(name, 20, Theme.GOLD);
                StackPane holder = assertInstanceOf(StackPane.class, node);
                assertEquals(20.0, holder.getPrefWidth(), 0.001);

                Icons.recolor(holder, Theme.SAGE);
                Group group = (Group) holder.getChildren().get(0);
                SVGPath path = (SVGPath) group.getChildren().get(0);
                assertEquals(Theme.SAGE, path.getStroke());
            }

            Icons.recolor(new Label("not an icon"), Color.BLACK);
            Icons.recolor(new StackPane(new Label("not a group")), Color.BLACK);
            Icons.recolor(new StackPane(new Group(new Label("not svg"))), Color.BLACK);
        });
    }
}
