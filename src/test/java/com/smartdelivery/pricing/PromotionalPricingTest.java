package com.smartdelivery.pricing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


public class PromotionalPricingTest {
	 @Test
	    void calculatesPriceWithDiscount() {
	        PromotionalPricing pricing = new PromotionalPricing(0.20);

	        double result = pricing.calculatePrice(100);

	        assertEquals(80, result, 0.001);
	    }

	 @Test
	    void rejectsInvalidDiscountRate() {
	        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricing(-0.1));
	        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricing(1.1));
	        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricing(Double.NaN));
	        assertThrows(IllegalArgumentException.class, () -> new PromotionalPricing(Double.POSITIVE_INFINITY));
	    }


}
