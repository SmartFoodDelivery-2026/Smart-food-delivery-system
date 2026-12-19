package com.smartdelivery.ui.screens;

import com.smartdelivery.domain.FoodCategory;
import com.smartdelivery.service.RestaurantInfo;
import com.smartdelivery.ui.Shell;
import com.smartdelivery.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;

/**
 * Lists the restaurants that are open, with search and a cuisine filter.
 */
public class RestaurantBrowseView extends VBox {

    private static final String ALL = "All cuisines";

    private final Shell shell;
    private final List<RestaurantInfo> restaurants;
    private final TextField search = new TextField();
    private final ComboBox<String> cuisine = new ComboBox<>();
    private final FlowPane cards = new FlowPane(18, 18);

    public RestaurantBrowseView(Shell shell) {
        super(18);
        this.shell = shell;
        this.restaurants = shell.services().customer().browseRestaurants(shell.user());
        setPadding(new Insets(26, 32, 32, 32));

        search.setPromptText("Search restaurants or dishes...");
        search.getStyleClass().add("search-field");
        search.setPrefWidth(340);
        cuisine.getItems().add(ALL);
        restaurants.stream().map(r -> r.category().getLabel()).distinct().sorted()
                .forEach(cuisine.getItems()::add);
        cuisine.setValue(ALL);

        search.textProperty().addListener((o, a, b) -> render());
        cuisine.valueProperty().addListener((o, a, b) -> render());

        HBox filters = new HBox(12, search, cuisine);
        filters.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(
                Ui.header("Restaurants", "Order from restaurants that are open right now."),
                filters, cards);
        render();
    }

    private void render() {
        String needle = search.getText() == null ? "" : search.getText().strip().toLowerCase(Locale.ROOT);
        cards.getChildren().clear();

        for (RestaurantInfo info : restaurants) {
            boolean cuisineOk = ALL.equals(cuisine.getValue())
                    || info.category().getLabel().equals(cuisine.getValue());

            if (cuisineOk && matches(info, needle)) {
                cards.getChildren().add(RestaurantCard.create(info, () -> shell.goMenu(info.name())));
            }
        }

        if (cards.getChildren().isEmpty()) {
            cards.getChildren().add(Ui.emptyState(FoodCategory.OTHER,
                    restaurants.isEmpty() ? "No restaurants are open right now"
                            : "No restaurants match your search",
                    restaurants.isEmpty() ? "Please check back soon."
                            : "Try a different word or cuisine."));
        }
    }

    private static boolean matches(RestaurantInfo info, String needle) {
        if (needle.isEmpty() || info.name().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }

        if (info.cuisine() != null && info.cuisine().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }

        return info.menu().stream().anyMatch(i -> i.name().toLowerCase(Locale.ROOT).contains(needle));
    }
}
