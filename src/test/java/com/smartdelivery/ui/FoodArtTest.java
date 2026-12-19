package com.smartdelivery.ui;

import com.smartdelivery.domain.FoodCategory;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FoodArtTest {

    @TempDir
    Path tempDir;

    @Test
    void drawsCanvasAndThumbnailForEveryFoodCategory() {
        FxTestHelper.onFx(() -> {
            for (FoodCategory category : FoodCategory.values()) {
                Canvas canvas = FoodArt.canvas(category, 160, 120);
                assertNotNull(canvas);
                assertEquals(160.0, canvas.getWidth(), 0.001);
                assertEquals(120.0, canvas.getHeight(), 0.001);

                Node thumb = FoodArt.thumbnail(category, 48);
                assertInstanceOf(StackPane.class, thumb);
                assertNotNull(thumb.getClip());
            }
        });
    }

    @Test
    void coverFallsBackToCanvasWhenImagePathIsMissingBlankOrCorrupt() throws IOException {
        Path corrupt = tempDir.resolve("corrupt.png");
        Files.writeString(corrupt, "not a real png");

        FxTestHelper.onFx(() -> {
            assertInstanceOf(Canvas.class, FoodArt.cover(null, FoodCategory.PIZZA, 200, 120));
            assertInstanceOf(Canvas.class, FoodArt.cover("   ", FoodCategory.BURGER, 200, 120));
            assertInstanceOf(Canvas.class, FoodArt.cover(
                    tempDir.resolve("missing.png").toString(), FoodCategory.SALAD, 200, 120));
            assertInstanceOf(Canvas.class, FoodArt.cover(
                    corrupt.toString(), FoodCategory.DESSERT, 200, 120));
        });
    }

    @Test
    void coverLoadsAndCropsRealImageFile() throws IOException {
        Path wideImg = tempDir.resolve("wide.png");
        BufferedImage wide = new BufferedImage(120, 40, BufferedImage.TYPE_INT_RGB);
        var g = wide.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 120, 40);
        g.dispose();
        ImageIO.write(wide, "png", wideImg.toFile());

        Path tallImg = tempDir.resolve("tall.png");
        BufferedImage tall = new BufferedImage(40, 120, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(tall, "png", tallImg.toFile());

        FxTestHelper.onFx(() -> {
            Node wideCover = FoodArt.cover(wideImg.toString(), FoodCategory.PIZZA, 200, 150);
            ImageView wideView = assertInstanceOf(ImageView.class, wideCover);
            assertEquals(200.0, wideView.getFitWidth(), 0.001);
            assertEquals(150.0, wideView.getFitHeight(), 0.001);
            assertNotNull(wideView.getViewport());

            Node tallCover = FoodArt.cover(tallImg.toString(), FoodCategory.PIZZA, 200, 150);
            ImageView tallView = assertInstanceOf(ImageView.class, tallCover);
            assertEquals(200.0, tallView.getFitWidth(), 0.001);
            assertEquals(150.0, tallView.getFitHeight(), 0.001);
            assertNotNull(tallView.getViewport());
        });
    }
}
