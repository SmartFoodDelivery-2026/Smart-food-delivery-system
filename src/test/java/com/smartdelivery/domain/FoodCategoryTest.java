package com.smartdelivery.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FoodCategoryTest {

    @Test
    void detectMatchesKeywordsIgnoringCaseAndFallsBackToOther() {
        assertEquals(FoodCategory.OTHER, FoodCategory.detect(null));
        assertEquals(FoodCategory.OTHER, FoodCategory.detect("Chef Special"));
        assertEquals(FoodCategory.PIZZA, FoodCategory.detect("Margherita Pizza"));
        assertEquals(FoodCategory.BURGER, FoodCategory.detect("Cheese Burger"));
        assertEquals(FoodCategory.PASTA, FoodCategory.detect("Creamy Alfredo"));
        assertEquals(FoodCategory.SALAD, FoodCategory.detect("Buddha Bowl"));
        assertEquals(FoodCategory.SANDWICH, FoodCategory.detect("Falafel Wrap"));
        assertEquals(FoodCategory.GRILL, FoodCategory.detect("Mixed Grill Plate"));
        assertEquals(FoodCategory.DESSERT, FoodCategory.detect("Traditional Knafeh"));
        assertEquals(FoodCategory.DRINK, FoodCategory.detect("Fresh Lemonade"));
    }

    @Test
    void fromNameAndGetLabelHandleValidNullAndUnknownValues() {
        assertNull(FoodCategory.fromName(null));
        assertNull(FoodCategory.fromName("NOT_A_CATEGORY"));
        assertEquals(FoodCategory.PIZZA, FoodCategory.fromName("PIZZA"));
        assertEquals("Pizza", FoodCategory.PIZZA.getLabel());
        assertEquals("Sandwich & Wraps", FoodCategory.SANDWICH.getLabel());
    }
}
