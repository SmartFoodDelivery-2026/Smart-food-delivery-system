package com.smartdelivery.ui;

import com.smartdelivery.domain.FoodCategory;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Rectangle;

import java.io.File;

/**
 * Flat food illustrations drawn in code, one per food category, plus helpers
 * to show a restaurant's own photo when the manager has added one.
 */
public final class FoodArt {

    private static final Color INK = Color.web("#344E41");

    private FoodArt() {
    }

    /**
     * Draws the illustration for a category on a new canvas.
     */
    public static Canvas canvas(FoodCategory category, double w, double h) {
        Canvas canvas = new Canvas(w, h);
        GraphicsContext g = canvas.getGraphicsContext2D();

        background(g, category, w, h);

        double cx = w / 2;
        double cy = h / 2 + h * 0.03;
        double r = Math.min(w, h) * 0.33;

        switch (category) {
            case PIZZA -> pizza(g, cx, cy, r);
            case BURGER -> burger(g, cx, cy, r);
            case PASTA -> pasta(g, cx, cy, r);
            case SALAD -> salad(g, cx, cy, r);
            case SANDWICH -> wrap(g, cx, cy, r);
            case GRILL -> grill(g, cx, cy, r);
            case DESSERT -> dessert(g, cx, cy, r);
            case DRINK -> drink(g, cx, cy, r);
            default -> cloche(g, cx, cy, r);
        }

        return canvas;
    }

    /** A rounded square thumbnail for menu items. */
    public static Node thumbnail(FoodCategory category, double size) {
        return rounded(canvas(category, size, size), 12);
    }

    /**
     * The picture for a restaurant: its own photo when available, otherwise
     * the illustration for its cuisine.
     */
    public static Node cover(String imagePath, FoodCategory category, double w, double h) {
        Node photo = photo(imagePath, w, h);

        return photo != null ? photo : canvas(category, w, h);
    }

    /** Clips a node to rounded corners. */
    public static Node rounded(Node node, double radius) {
        Rectangle clip = new Rectangle();
        clip.setArcWidth(radius * 2);
        clip.setArcHeight(radius * 2);
        StackPane box = new StackPane(node);
        clip.widthProperty().bind(box.widthProperty());
        clip.heightProperty().bind(box.heightProperty());
        box.setClip(clip);
        box.setMaxSize(StackPane.USE_PREF_SIZE, StackPane.USE_PREF_SIZE);
        return box;
    }

    private static Node photo(String path, double w, double h) {
        if (path == null || path.isBlank()) {
            return null;
        }

        File file = new File(path);

        if (!file.isFile()) {
            return null;
        }

        Image image = new Image(file.toURI().toString(), false);

        if (image.isError() || image.getWidth() <= 0) {
            return null;
        }

        ImageView view = new ImageView(image);
        double scale = Math.max(w / image.getWidth(), h / image.getHeight());
        double cropW = w / scale;
        double cropH = h / scale;
        view.setViewport(new Rectangle2D((image.getWidth() - cropW) / 2,
                (image.getHeight() - cropH) / 2, cropW, cropH));
        view.setFitWidth(w);
        view.setFitHeight(h);
        return view;
    }

    // ---------------------------------------------------------- drawings

    private static void background(GraphicsContext g, FoodCategory c, double w, double h) {
        Color base = switch (c) {
            case PIZZA -> Color.web("#F6E3C8");
            case BURGER -> Color.web("#F2E0C9");
            case PASTA -> Color.web("#F5E8C8");
            case SALAD -> Color.web("#DDE9D4");
            case SANDWICH -> Color.web("#EFE3C9");
            case GRILL -> Color.web("#EBD9CC");
            case DESSERT -> Color.web("#EFDCD3");
            case DRINK -> Color.web("#DCE8E4");
            default -> Color.web("#E4ECE1");
        };

        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, base.brighter()), new Stop(1, base.darker().desaturate())));
        g.fillRect(0, 0, w, h);

        g.setFill(Color.rgb(255, 255, 255, 0.35));
        g.fillOval(-w * 0.12, -h * 0.2, w * 0.5, w * 0.5);
        g.fillOval(w * 0.72, h * 0.62, w * 0.45, w * 0.45);
        g.setFill(Color.rgb(52, 78, 65, 0.08));
        g.fillOval(w * 0.08, h * 0.74, w * 0.07, w * 0.07);
        g.fillOval(w * 0.86, h * 0.18, w * 0.05, w * 0.05);
    }

    private static void shadow(GraphicsContext g, double cx, double cy, double rx, double ry) {
        g.setFill(Color.rgb(52, 78, 65, 0.16));
        g.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
    }

    private static void plate(GraphicsContext g, double cx, double cy, double r) {
        shadow(g, cx, cy + r * 0.92, r * 1.25, r * 0.28);
        g.setFill(Color.WHITE);
        g.fillOval(cx - r * 1.25, cy - r * 1.25, r * 2.5, r * 2.5);
        g.setStroke(Color.web("#E4DFD1"));
        g.setLineWidth(Math.max(1, r * 0.05));
        g.strokeOval(cx - r * 0.95, cy - r * 0.95, r * 1.9, r * 1.9);
    }

    private static void pizza(GraphicsContext g, double cx, double cy, double r) {
        shadow(g, cx, cy + r * 0.95, r * 1.2, r * 0.25);
        g.setFill(Color.web("#D9944A"));
        g.fillOval(cx - r * 1.15, cy - r * 1.15, r * 2.3, r * 2.3);
        g.setFill(Color.web("#F3C969"));
        g.fillOval(cx - r * 0.95, cy - r * 0.95, r * 1.9, r * 1.9);
        g.setFill(Color.web("#B5493A"));
        double[][] spots = {{-0.4, -0.35}, {0.35, -0.45}, {0.5, 0.15}, {-0.1, 0.1}, {-0.5, 0.45}, {0.2, 0.55}};
        for (double[] s : spots) {
            g.fillOval(cx + s[0] * r - r * 0.17, cy + s[1] * r - r * 0.17, r * 0.34, r * 0.34);
        }
        g.setFill(Color.web("#5E8C61"));
        g.fillOval(cx + r * 0.05, cy - r * 0.7, r * 0.22, r * 0.12);
        g.fillOval(cx - r * 0.65, cy + r * 0.05, r * 0.22, r * 0.12);
        g.setStroke(Color.web("#D9944A"));
        g.setLineWidth(Math.max(1, r * 0.05));
        g.strokeLine(cx, cy - r * 0.95, cx, cy + r * 0.95);
        g.strokeLine(cx - r * 0.82, cy - r * 0.48, cx + r * 0.82, cy + r * 0.48);
    }

    private static void burger(GraphicsContext g, double cx, double cy, double r) {
        double w = r * 2.3;
        double x = cx - w / 2;
        shadow(g, cx, cy + r * 1.0, r * 1.2, r * 0.2);
        g.setFill(Color.web("#D9954A"));
        g.fillRoundRect(x + w * 0.02, cy + r * 0.5, w * 0.96, r * 0.42, r * 0.4, r * 0.4);
        g.setFill(Color.web("#5B3A2E"));
        g.fillRoundRect(x - w * 0.01, cy + r * 0.12, w * 1.02, r * 0.42, r * 0.3, r * 0.3);
        g.setFill(Color.web("#F1C453"));
        g.fillPolygon(new double[] {x, x + w, x + w * 0.85, x + w * 0.7, x + w * 0.55, x + w * 0.3, x + w * 0.15},
                new double[] {cy + r * 0.12, cy + r * 0.12, cy + r * 0.38, cy + r * 0.2, cy + r * 0.38, cy + r * 0.2, cy + r * 0.38}, 7);
        g.setFill(Color.web("#C8553D"));
        g.fillRoundRect(x + w * 0.04, cy - r * 0.08, w * 0.92, r * 0.2, r * 0.2, r * 0.2);
        g.setFill(Color.web("#7FA866"));
        g.fillRoundRect(x - w * 0.02, cy - r * 0.3, w * 1.04, r * 0.26, r * 0.26, r * 0.26);
        g.setFill(Color.web("#E0A55A"));
        g.fillArc(x + w * 0.02, cy - r * 1.05, w * 0.96, r * 1.5, 0, 180, ArcType.ROUND);
        g.setFill(Color.web("#F6E7C9"));
        double[][] seeds = {{0.3, -0.75}, {0.5, -0.9}, {0.68, -0.72}, {0.42, -0.58}, {0.6, -0.55}};
        for (double[] s : seeds) {
            g.fillOval(x + w * s[0], cy + r * s[1], r * 0.12, r * 0.07);
        }
    }

    private static void pasta(GraphicsContext g, double cx, double cy, double r) {
        plate(g, cx, cy, r);
        g.setStroke(Color.web("#E8C873"));
        g.setLineWidth(Math.max(2, r * 0.1));
        for (int i = 0; i < 5; i++) {
            double k = 0.85 - i * 0.14;
            g.strokeArc(cx - r * k, cy - r * k * 0.8, r * 2 * k, r * 1.6 * k, 20 + i * 40, 250, ArcType.OPEN);
        }
        g.setFill(Color.web("#C8553D"));
        g.fillOval(cx - r * 0.3, cy - r * 0.3, r * 0.6, r * 0.5);
        g.setFill(Color.web("#5E8C61"));
        g.fillOval(cx - r * 0.1, cy - r * 0.38, r * 0.25, r * 0.13);
    }

    private static void salad(GraphicsContext g, double cx, double cy, double r) {
        shadow(g, cx, cy + r * 0.95, r * 1.2, r * 0.22);
        Color[] greens = {Color.web("#5E8C61"), Color.web("#7FA866"), Color.web("#A5C47A"), Color.web("#4B7A55")};
        for (int i = 0; i < 9; i++) {
            g.setFill(greens[i % greens.length]);
            double a = i * 0.7;
            g.fillOval(cx + Math.cos(a) * r * 0.7 - r * 0.3, cy - r * 0.25 + Math.sin(a) * r * 0.25 - r * 0.2, r * 0.6, r * 0.4);
        }
        g.setFill(Color.web("#C8553D"));
        g.fillOval(cx - r * 0.5, cy - r * 0.55, r * 0.3, r * 0.3);
        g.fillOval(cx + r * 0.25, cy - r * 0.4, r * 0.28, r * 0.28);
        g.setFill(Color.web("#E39A45"));
        g.fillOval(cx - r * 0.05, cy - r * 0.62, r * 0.22, r * 0.22);
        g.setFill(Color.WHITE);
        g.fillArc(cx - r * 1.2, cy - r * 0.55, r * 2.4, r * 1.9, 180, 180, ArcType.ROUND);
        g.setFill(Color.web("#789477"));
        g.fillRoundRect(cx - r * 1.25, cy - r * 0.6, r * 2.5, r * 0.18, r * 0.18, r * 0.18);
    }

    private static void wrap(GraphicsContext g, double cx, double cy, double r) {
        g.save();
        g.translate(cx, cy);
        g.rotate(-22);
        shadow(g, 0, r * 0.95, r * 1.1, r * 0.2);
        g.setFill(Color.web("#7FA866"));
        g.fillOval(-r * 0.7, -r * 1.0, r * 0.5, r * 0.4);
        g.setFill(Color.web("#C8553D"));
        g.fillOval(-r * 0.3, -r * 1.05, r * 0.4, r * 0.35);
        g.setFill(Color.web("#F2E5C4"));
        g.fillOval(0.0, -r * 1.0, r * 0.5, r * 0.35);
        g.setFill(Color.web("#E7C58B"));
        g.fillRoundRect(-r * 0.65, -r * 0.85, r * 1.3, r * 1.8, r * 0.5, r * 0.5);
        g.setFill(Color.web("#D6B374"));
        g.fillRoundRect(-r * 0.65, -r * 0.2, r * 1.3, r * 1.15, r * 0.35, r * 0.35);
        g.setStroke(Color.web("#C99D5A"));
        g.setLineWidth(Math.max(1, r * 0.05));
        g.strokeLine(-r * 0.65, -r * 0.2, r * 0.65, -r * 0.2);
        g.restore();
    }

    private static void grill(GraphicsContext g, double cx, double cy, double r) {
        plate(g, cx, cy, r);
        g.setFill(Color.web("#8B4B33"));
        g.fillOval(cx - r * 0.75, cy - r * 0.5, r * 1.5, r * 1.0);
        g.setFill(Color.web("#A95F42"));
        g.fillOval(cx - r * 0.65, cy - r * 0.42, r * 1.3, r * 0.8);
        g.setStroke(Color.web("#5B3024"));
        g.setLineWidth(Math.max(2, r * 0.07));
        for (int i = -2; i <= 2; i++) {
            g.strokeLine(cx + i * r * 0.22 - r * 0.15, cy - r * 0.3, cx + i * r * 0.22 + r * 0.15, cy + r * 0.3);
        }
        g.setFill(Color.web("#5E8C61"));
        g.fillOval(cx + r * 0.45, cy - r * 0.6, r * 0.3, r * 0.15);
        g.fillOval(cx + r * 0.6, cy - r * 0.45, r * 0.3, r * 0.15);
    }

    private static void dessert(GraphicsContext g, double cx, double cy, double r) {
        plate(g, cx, cy + r * 0.2, r);
        double[] xs = {cx - r * 0.85, cx + r * 0.85, cx + r * 0.85, cx - r * 0.85};
        g.setFill(Color.web("#6B3F2A"));
        g.fillPolygon(xs, new double[] {cy - r * 0.2, cy - r * 0.55, cy + r * 0.55, cy + r * 0.55}, 4);
        g.setFill(Color.web("#F6E7C9"));
        g.fillPolygon(xs, new double[] {cy + r * 0.0, cy - r * 0.35, cy - r * 0.1, cy + r * 0.25}, 4);
        g.setFill(Color.web("#8A5438"));
        g.fillPolygon(xs, new double[] {cy + r * 0.3, cy + r * 0.0, cy + r * 0.12, cy + r * 0.42}, 4);
        g.setFill(Color.web("#F2D8C0"));
        g.fillPolygon(xs, new double[] {cy - r * 0.2, cy - r * 0.55, cy - r * 0.4, cy - r * 0.05}, 4);
        g.setFill(Color.web("#B5493A"));
        g.fillOval(cx - r * 0.1, cy - r * 0.78, r * 0.3, r * 0.3);
        g.setStroke(Color.web("#5E8C61"));
        g.setLineWidth(Math.max(1, r * 0.05));
        g.strokeLine(cx + r * 0.05, cy - r * 0.78, cx + r * 0.2, cy - r * 0.98);
    }

    private static void drink(GraphicsContext g, double cx, double cy, double r) {
        shadow(g, cx, cy + r * 1.05, r * 0.8, r * 0.16);
        g.setStroke(Color.web("#D8A66A"));
        g.setLineWidth(Math.max(2, r * 0.1));
        g.strokeLine(cx + r * 0.1, cy - r * 1.15, cx + r * 0.35, cy - r * 0.2);
        double[] xs = {cx - r * 0.65, cx + r * 0.65, cx + r * 0.5, cx - r * 0.5};
        double[] ys = {cy - r * 0.7, cy - r * 0.7, cy + r * 1.0, cy + r * 1.0};
        g.setFill(Color.rgb(255, 255, 255, 0.75));
        g.fillPolygon(xs, ys, 4);
        g.setFill(Color.web("#E8A54B"));
        g.fillPolygon(new double[] {cx - r * 0.6, cx + r * 0.6, cx + r * 0.5, cx - r * 0.5},
                new double[] {cy - r * 0.3, cy - r * 0.3, cy + r * 1.0, cy + r * 1.0}, 4);
        g.setFill(Color.rgb(255, 255, 255, 0.7));
        g.fillRoundRect(cx - r * 0.35, cy - r * 0.1, r * 0.3, r * 0.3, r * 0.08, r * 0.08);
        g.fillRoundRect(cx + r * 0.05, cy + r * 0.3, r * 0.28, r * 0.28, r * 0.08, r * 0.08);
        g.setStroke(Color.web("#9BB09C"));
        g.setLineWidth(Math.max(1, r * 0.05));
        g.strokePolygon(xs, ys, 4);
        g.setFill(Color.web("#E6C74F"));
        g.fillOval(cx + r * 0.45, cy - r * 0.9, r * 0.5, r * 0.5);
        g.setFill(Color.web("#F5E7A0"));
        g.fillOval(cx + r * 0.53, cy - r * 0.82, r * 0.34, r * 0.34);
    }

    private static void cloche(GraphicsContext g, double cx, double cy, double r) {
        shadow(g, cx, cy + r * 0.8, r * 1.2, r * 0.2);
        g.setFill(Color.web("#C9D2C6"));
        g.fillRoundRect(cx - r * 1.2, cy + r * 0.45, r * 2.4, r * 0.2, r * 0.2, r * 0.2);
        g.setFill(Color.WHITE);
        g.fillArc(cx - r * 1.0, cy - r * 0.8, r * 2.0, r * 2.6, 0, 180, ArcType.ROUND);
        g.setFill(Color.web("#E4ECE1"));
        g.fillArc(cx - r * 0.75, cy - r * 0.55, r * 0.7, r * 1.4, 70, 80, ArcType.OPEN);
        g.setFill(INK);
        g.fillOval(cx - r * 0.12, cy - r * 0.98, r * 0.24, r * 0.24);
    }
}
