package com.smartdelivery.ui.screens;

import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.FoodArt;
import com.smartdelivery.ui.Fmt;
import com.smartdelivery.ui.Icons;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * The card that presents a restaurant: picture, name, cuisine and key facts.
 */
final class RestaurantCard {

    static final double WIDTH = 270;

    private RestaurantCard() {
    }

    static VBox create(RestaurantInfo info, Runnable onOpen) {
        VBox card = new VBox();
        card.getStyleClass().add("restaurant-card");
        card.setPrefWidth(WIDTH);
        card.setMaxWidth(WIDTH);

        card.getChildren().add(FoodArt.cover(info.imagePath(), info.category(), WIDTH, 150));

        Label name = Ui.label(info.name(), "section-title");
        Label cuisine = Ui.label(info.cuisine() == null || info.cuisine().isBlank()
                ? info.category().getLabel() : info.cuisine(), "small-muted");
        Label description = Ui.label(info.description() == null ? "" : info.description(), "muted");
        description.setWrapText(true);
        description.setMinHeight(34);
        description.setMaxHeight(34);

        FlowPane chips = new FlowPane(6, 6,
                Ui.chip("Min " + Fmt.money(info.minOrderValue())),
                Ui.chip(info.availableItemCount() + " items available"));

        Button open = Ui.primary("View menu", Icons.UTENSILS, onOpen);
        open.setMaxWidth(Double.MAX_VALUE);

        VBox body = new VBox(6, name, cuisine, description, chips, open);
        body.setPadding(new Insets(14));
        body.setAlignment(Pos.TOP_LEFT);
        card.getChildren().add(body);

        card.setOnMouseClicked(e -> Ui.guard(onOpen));
        return card;
    }
}
