
package com.smartdelivery.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class RestaurantTest {

    @Test
    void gettersReturnCorrectValues() {
    	Set<String> areas = new HashSet<>(Set.of("Nablus" , "Tubas" , "Tamoon"));
    	double min = 10;
        Restaurant restaurant = new Restaurant("Pizza House", true , min , areas);

        assertEquals("Pizza House", restaurant.getName());
        assertEquals(10 , restaurant.getMinOrderValue());
        assertEquals(Set.of("Nablus" , "Tubas" , "Tamoon" ) , restaurant.getDeliveryAreas());
        assertTrue(restaurant.isOpen());
    }
    
    @Test
    void acceptZeroasMinOrderValue() {
        Restaurant restaurant = new Restaurant("Pizza House", true , 0 , Set.of("Nablus"));
        
        assertEquals(0, restaurant.getMinOrderValue());

    }
    
    @Test
    void rejectsNullName() {
      	 assertThrows(IllegalArgumentException.class, () -> new Restaurant(null, true, 20 , Set.of("Rafidia")));
    }
    
    @Test
    void rejectsBlankName() {
     	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("   ", true, 20 , Set.of("Rafidia")));
   }
    
    
   @Test
   void rejectsNulldeliveryAreas() {
   	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Pizza House", true, 20 , null ));
   }
   
   
   @Test
   void rejectsEmptydeliveryAreas() {
	   Set<String> deliveryAreas =new HashSet<>();
   	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Pizza House", true, 20 , deliveryAreas ));
   }
   
   @Test
   void rejectsNullAreaName() {
	   Set<String> areas = new HashSet<>();
	   areas.add("Rafedia");
	   areas.add(null);
   	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Pizza House", true, 20 , areas));
   }
   
   @Test
   void rejectsBlankAreaName() {
	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Pizza House", true, 20 , Set.of("Rafedia" , " ")));
	   }
    
    
    @Test
    void rejectsNegativeMinOrderValue() {
    	Set<String> areas = new HashSet<>(Set.of("Nablus" , "Tubas" , "Tamoon"));
    	double min = -10;
    	
    	assertThrows(IllegalArgumentException.class, ()->new Restaurant("Pizza House", true , min , areas));
    }
    
    
    @Test
    void rejectsNaNminOrderValue() {
    	Set<String> areas = new HashSet<>(Set.of("Nablus" , "Tubas" , "Tamoon"));
    	
    	assertThrows(IllegalArgumentException.class, ()->new Restaurant("Pizza House", true , Double.NaN , areas));
    }
    
    
    @Test
    void rejectsPositiveInfintyMin() {
    	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Cafe", true, Double.POSITIVE_INFINITY, Set.of("Rafidia")));
    }
    
    @Test
    void rejectsNegativeInfintyMin() {
   	 assertThrows(IllegalArgumentException.class, () -> new Restaurant("Cafe", true, Double.NEGATIVE_INFINITY, Set.of("Rafidia")));
    }
    
    @Test
    void stipsNameandAreaName() {
    	Set<String> areas = new HashSet<>(Set.of("  Nablus "));
    	double min = 10;
        Restaurant restaurant = new Restaurant(" Pizza House ", true , min , areas);

        assertEquals("Pizza House", restaurant.getName());
        assertEquals(Set.of("Nablus") , restaurant.getDeliveryAreas());
    }

    @Test
    void closedRestaurantReturnsFalse() {
    	Set<String> areas = new HashSet<>(Set.of("Nablus" , "Tubas" , "Tamoon"));
    	double min = 10;
     
        Restaurant restaurant = new Restaurant("Burger House", false , min , areas);

        assertFalse(restaurant.isOpen());
    }
    
    
    @Test
    void rejectsModificationOfDeliveryAreasThroughGetter() {
        Restaurant restaurant = new Restaurant( "Pizza House", true,10, Set.of("Nablus", "Tubas"));

        assertThrows(UnsupportedOperationException.class, () -> restaurant.getDeliveryAreas().add("Rafidia")
        );
    }

    @Test
    void supportsManagerEditingAndMenuItemManagement() {
        Restaurant restaurant = new Restaurant("Pizza House", true, 10, Set.of("Nablus"));
        MenuItem pizza = new MenuItem("Pizza", 25, true, 0.5);
        MenuItem pasta = new MenuItem("Pasta", 30, true, 0.4);
        MenuItem missing = new MenuItem("Other", 10, true);

        restaurant.rename("  New Pizza House  ");
        assertEquals("New Pizza House", restaurant.getName());
        assertThrows(IllegalArgumentException.class, () -> restaurant.rename(null));
        assertThrows(IllegalArgumentException.class, () -> restaurant.rename("   "));

        restaurant.setOpen(false);
        assertFalse(restaurant.isOpen());

        restaurant.setMinOrderValue(25.0);
        assertEquals(25.0, restaurant.getMinOrderValue());
        assertThrows(IllegalArgumentException.class, () -> restaurant.setMinOrderValue(-1));
        assertThrows(IllegalArgumentException.class, () -> restaurant.setMinOrderValue(Double.NaN));

        restaurant.setDeliveryAreas(Set.of("  Ramallah ", "Jenin"));
        assertEquals(Set.of("Ramallah", "Jenin"), restaurant.getDeliveryAreas());
        assertThrows(IllegalArgumentException.class, () -> restaurant.setDeliveryAreas(null));
        assertThrows(IllegalArgumentException.class, () -> restaurant.setDeliveryAreas(Set.of()));
        Set<String> withNullArea = new HashSet<>();
        withNullArea.add(null);
        assertThrows(IllegalArgumentException.class, () -> restaurant.setDeliveryAreas(withNullArea));
        assertThrows(IllegalArgumentException.class, () -> restaurant.setDeliveryAreas(Set.of(" ")));

        assertThrows(IllegalArgumentException.class, () -> restaurant.addMenuItem(null));
        restaurant.addMenuItem(pizza);
        restaurant.replaceMenuItem(pizza, pasta);
        assertEquals(List.of(pasta), restaurant.getMenuItems());

        assertThrows(IllegalArgumentException.class, () -> restaurant.replaceMenuItem(pasta, null));
        assertThrows(IllegalArgumentException.class, () -> restaurant.replaceMenuItem(missing, pizza));

        assertThrows(IllegalArgumentException.class, () -> restaurant.removeMenuItem(null));
        assertThrows(IllegalArgumentException.class, () -> restaurant.removeMenuItem(missing));
        restaurant.removeMenuItem(pasta);
        assertTrue(restaurant.getMenuItems().isEmpty());
    }
}
