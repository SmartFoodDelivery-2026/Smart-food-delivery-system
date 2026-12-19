package com.smartdelivery.domain;

import java.util.Locale;

/**
 * A broad kind of food, used to pick a fitting illustration for a restaurant
 * or a menu item.
 */
public enum FoodCategory {
    PIZZA("Pizza", "pizza", "margherita", "calzone", "pepperoni"),
    BURGER("Burger", "burger", "cheeseburger", "slider"),
    PASTA("Pasta", "pasta", "spaghetti", "lasagna", "alfredo", "penne", "noodle", "ravioli"),
    SALAD("Salad", "salad", "bowl", "vegan", "veggie"),
    SANDWICH("Sandwich & Wraps", "shawarma", "sandwich", "wrap", "falafel", "panini"),
    GRILL("Grill", "grill", "chicken", "steak", "kebab", "meat", "bbq", "ribs", "mansaf", "shish"),
    DESSERT("Dessert", "cake", "dessert", "ice cream", "knafeh", "kunafa", "brownie",
            "cookie", "waffle", "pancake", "sweet", "baklava", "donut"),
    DRINK("Drinks", "juice", "cola", "coffee", "tea", "lemonade", "shake", "smoothie",
            "drink", "water", "soda"),
    OTHER("Other");

    private final String label;
    private final String[] keywords;

    FoodCategory(String label, String... keywords) {
        this.label = label;
        this.keywords = keywords;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Guesses the category from a name or description.
     *
     * @param text the text to inspect; may be null
     * @return the first category whose keyword occurs in the text, or
     *         {@link #OTHER}
     */
    public static FoodCategory detect(String text) {
        if (text == null) {
            return OTHER;
        }

        String lower = text.toLowerCase(Locale.ROOT);

        for (FoodCategory category : values()) {
            for (String keyword : category.keywords) {
                if (lower.contains(keyword)) {
                    return category;
                }
            }
        }

        return OTHER;
    }

    /**
     * Reads a category from its stored name.
     *
     * @param name the stored name; may be null or unknown
     * @return the category, or null if the name does not match one
     */
    public static FoodCategory fromName(String name) {
        if (name == null) {
            return null;
        }

        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
