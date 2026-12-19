package com.smartdelivery.ui;

import com.smartdelivery.service.OrderRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CartStateTest {

    @Test
    void tracksItemsCountAndRestaurantConflicts() {
        CartState cart = new CartState();

        assertTrue(cart.isEmpty());
        assertNull(cart.getRestaurantName());
        assertEquals(0, cart.countProperty().get());
        assertFalse(cart.conflictsWith("Italian House"));
        assertEquals(0, cart.quantityOf("Margherita Pizza"));
        assertTrue(cart.lines().isEmpty());

        cart.add("Italian House", "Margherita Pizza", 2);
        assertFalse(cart.isEmpty());
        assertEquals("Italian House", cart.getRestaurantName());
        assertEquals(2, cart.countProperty().get());
        assertEquals(2, cart.quantityOf("Margherita Pizza"));
        assertFalse(cart.conflictsWith("Italian House"));
        assertTrue(cart.conflictsWith("Burger Station"));

        cart.add("Italian House", "Margherita Pizza", 1);
        cart.add("Italian House", "Pasta Alfredo", 2);
        assertEquals(3, cart.quantityOf("Margherita Pizza"));
        assertEquals(5, cart.countProperty().get());
        List<OrderRequest.CartLine> lines = cart.lines();
        assertEquals(2, lines.size());

        cart.add("Burger Station", "Classic Burger", 2);
        assertEquals("Burger Station", cart.getRestaurantName());
        assertEquals(0, cart.quantityOf("Margherita Pizza"));
        assertEquals(2, cart.quantityOf("Classic Burger"));
        assertEquals(2, cart.countProperty().get());

        cart.setQuantity("Classic Burger", 4);
        assertEquals(4, cart.quantityOf("Classic Burger"));
        assertEquals(4, cart.countProperty().get());

        cart.setQuantity("Classic Burger", 0);
        assertTrue(cart.isEmpty());
        assertEquals(0, cart.countProperty().get());

        cart.add("Burger Station", "Cheese Burger", 1);
        cart.clear();
        assertTrue(cart.isEmpty());
        assertNull(cart.getRestaurantName());
        assertEquals(0, cart.countProperty().get());
    }
}
