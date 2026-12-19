package com.smartdelivery.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Map;

/**
 * A small set of simple line icons, drawn as vector paths on a 24 x 24 grid so
 * that they stay sharp at any size and take any colour.
 */
public final class Icons {

    public static final String HOME = "home";
    public static final String RESTAURANT = "restaurant";
    public static final String UTENSILS = "utensils";
    public static final String BAG = "bag";
    public static final String BIKE = "bike";
    public static final String CHEF = "chef";
    public static final String ORDERS = "orders";
    public static final String CARD = "card";
    public static final String USERS = "users";
    public static final String USER = "user";
    public static final String CHART = "chart";
    public static final String LOGOUT = "logout";
    public static final String PLUS = "plus";
    public static final String EDIT = "edit";
    public static final String TRASH = "trash";
    public static final String CHECK = "check";
    public static final String SEARCH = "search";
    public static final String REFRESH = "refresh";
    public static final String CLOCK = "clock";
    public static final String PIN = "pin";
    public static final String BACK = "back";
    public static final String COIN = "coin";
    public static final String POWER = "power";
    public static final String MENU = "menu";
    public static final String IMAGE = "image";
    public static final String CLOSE = "close";

    private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry(HOME, "M3 11 L12 3 L21 11 M5 9.5 V20 H10 V14 H14 V20 H19 V9.5"),
            Map.entry(RESTAURANT, "M3 10 L5 4 H19 L21 10 M3 10 C3 12.5 7 12.5 7 10 C7 12.5 11 12.5 11 10 "
                    + "C11 12.5 13 12.5 13 10 C13 12.5 17 12.5 17 10 C17 12.5 21 12.5 21 10 M5 13 V20 H19 V13 M10 20 V16 H14 V20"),
            Map.entry(UTENSILS, "M6 3 V9 M9 3 V9 M3 3 V9 M3 9 C3 11 9 11 9 9 M6 11 V21 "
                    + "M17 21 V3 C14.5 5 13.5 8 13.5 11 H17"),
            Map.entry(BAG, "M5 8 H19 L20 21 H4 Z M9 8 V6.5 A3 3 0 0 1 15 6.5 V8"),
            Map.entry(BIKE, "M2 17 A3.5 3.5 0 1 0 9 17 A3.5 3.5 0 1 0 2 17 M15 17 A3.5 3.5 0 1 0 22 17 A3.5 3.5 0 1 0 15 17 "
                    + "M5.5 17 L9.5 9 H14.5 L18.5 17 M9.5 9 L12 17 M8 7 H11.5 M14.5 9 L13.5 6 H16"),
            Map.entry(CHEF, "M7 14 C3.5 13 3.5 7.5 8 7.5 C8.5 4 15.5 4 16 7.5 C20.5 7.5 20.5 13 17 14 M7 14 V20 H17 V14 M7 17 H17"),
            Map.entry(ORDERS, "M6 3 H18 V21 L15 19 L12 21 L9 19 L6 21 Z M9 8 H15 M9 12 H15"),
            Map.entry(CARD, "M3 6 H21 V18 H3 Z M3 10 H21 M6 15 H10"),
            Map.entry(USERS, "M9 11 A3.2 3.2 0 1 0 9 4.6 A3.2 3.2 0 1 0 9 11 M3 20 C3 14 15 14 15 20 "
                    + "M16 4.8 A3 3 0 0 1 16 10.8 M17.5 14.2 C20 14.8 21 17 21 20"),
            Map.entry(USER, "M12 12 A4 4 0 1 0 12 4 A4 4 0 1 0 12 12 M4.5 21 C4.5 14.5 19.5 14.5 19.5 21"),
            Map.entry(CHART, "M4 20 H21 M7 20 V12 M12 20 V5 M17 20 V9"),
            Map.entry(LOGOUT, "M10 4 H5 V20 H10 M14 8 L19 12 L14 16 M19 12 H9"),
            Map.entry(PLUS, "M12 5 V19 M5 12 H19"),
            Map.entry(EDIT, "M4 20 L5 15 L16 4 L20 8 L9 19 Z M14 6 L18 10"),
            Map.entry(TRASH, "M4 7 H20 M9 7 V4 H15 V7 M6 7 L7 21 H17 L18 7 M10 11 V17 M14 11 V17"),
            Map.entry(CHECK, "M4 12.5 L9.5 18 L20 6.5"),
            Map.entry(SEARCH, "M4 11 A7 7 0 1 0 18 11 A7 7 0 1 0 4 11 M16 16 L21 21"),
            Map.entry(REFRESH, "M20 12 A8 8 0 1 1 17.5 6.3 M20 4 V9 H15"),
            Map.entry(CLOCK, "M3 12 A9 9 0 1 0 21 12 A9 9 0 1 0 3 12 M12 7 V12 L15.5 14"),
            Map.entry(PIN, "M12 21 C6 14 5 12 5 9.5 A7 7 0 0 1 19 9.5 C19 12 18 14 12 21 M9.5 9.5 A2.5 2.5 0 1 0 14.5 9.5 A2.5 2.5 0 1 0 9.5 9.5"),
            Map.entry(BACK, "M19 12 H5 M11 6 L5 12 L11 18"),
            Map.entry(COIN, "M3 12 A9 9 0 1 0 21 12 A9 9 0 1 0 3 12 M14.5 9 C14 8 13 7.6 12 7.6 C10.4 7.6 9.5 8.4 9.5 9.5 "
                    + "C9.5 12 14.5 11 14.5 14 C14.5 15.2 13.4 16.2 12 16.2 C10.8 16.2 9.8 15.7 9.3 14.8 M12 6 V7.6 M12 16.2 V18"),
            Map.entry(POWER, "M12 3 V12 M7 6.5 A8 8 0 1 0 17 6.5"),
            Map.entry(MENU, "M4 6 H20 M4 12 H20 M4 18 H20"),
            Map.entry(IMAGE, "M3 5 H21 V19 H3 Z M3 16 L9 10 L14 15 L17 12 L21 16 M15 8.5 A1.5 1.5 0 1 0 15 8.6"),
            Map.entry(CLOSE, "M6 6 L18 18 M18 6 L6 18"));

    private Icons() {
    }

    /**
     * Creates an icon.
     *
     * @param name  one of the icon names in this class
     * @param size  the size in pixels
     * @param color the line colour
     * @return the icon node
     */
    public static Node of(String name, double size, Color color) {
        SVGPath path = new SVGPath();
        path.setContent(PATHS.getOrDefault(name, PATHS.get(MENU)));
        path.setFill(Color.TRANSPARENT);
        path.setStroke(color);
        path.setStrokeWidth(1.9);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);

        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane holder = new StackPane(new Group(path));
        holder.setMinSize(size, size);
        holder.setPrefSize(size, size);
        holder.setMaxSize(size, size);
        return holder;
    }

    /**
     * Changes the colour of an icon created by {@link #of}.
     *
     * @param icon  the icon node
     * @param color the new line colour
     */
    public static void recolor(Node icon, Color color) {
        if (icon instanceof StackPane) {
            Node group = ((StackPane) icon).getChildren().get(0);

            if (group instanceof Group
                    && ((Group) group).getChildren().get(0) instanceof SVGPath) {
                ((SVGPath) ((Group) group).getChildren().get(0)).setStroke(color);
            }
        }
    }
}
