package com.smartdelivery.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DriverTypeTest {

    @Test
    void ofClassifiesAllConcreteDriverTypes() {
        Driver plain = new Driver("D1", "Plain", 32.2, 35.2, 10);
        BicycleDriver bicycle = new BicycleDriver("D2", "Bike", 32.2, 35.2, 12, 4);
        MotorcycleDriver moto = new MotorcycleDriver("D3", "Moto", 32.2, 35.2, 9, 15);
        CarDriver car = new CarDriver("D4", "Car", 32.2, 35.2, 14, 25);
        ElectricVehicleDriver ev = new ElectricVehicleDriver("D5", "EV", 32.2, 35.2, 10, 20);

        assertEquals(DriverType.PLAIN, DriverType.of(plain));
        assertEquals(DriverType.BICYCLE, DriverType.of(bicycle));
        assertEquals(DriverType.MOTORCYCLE, DriverType.of(moto));
        assertEquals(DriverType.CAR, DriverType.of(car));
        assertEquals(DriverType.ELECTRIC, DriverType.of(ev));
    }

    @Test
    void limitOfAndLabelsDescribeEachDriverType() {
        Driver plain = new Driver("D1", "Plain", 32.2, 35.2, 10);
        BicycleDriver bicycle = new BicycleDriver("D2", "Bike", 32.2, 35.2, 12, 4);
        MotorcycleDriver moto = new MotorcycleDriver("D3", "Moto", 32.2, 35.2, 9, 15);
        CarDriver car = new CarDriver("D4", "Car", 32.2, 35.2, 14, 25);
        ElectricVehicleDriver ev = new ElectricVehicleDriver("D5", "EV", 32.2, 35.2, 10, 20);

        assertEquals(0.0, DriverType.limitOf(plain), 0.001);
        assertEquals(4.0, DriverType.limitOf(bicycle), 0.001);
        assertEquals(15.0, DriverType.limitOf(moto), 0.001);
        assertEquals(25.0, DriverType.limitOf(car), 0.001);
        assertEquals(20.0, DriverType.limitOf(ev), 0.001);

        assertEquals("Standard driver", DriverType.PLAIN.getLabel());
        assertEquals("Bicycle", DriverType.BICYCLE.getLabel());
        assertEquals("Motorcycle", DriverType.MOTORCYCLE.getLabel());
        assertEquals("Car", DriverType.CAR.getLabel());
        assertEquals("Electric vehicle", DriverType.ELECTRIC.getLabel());

        assertEquals("No vehicle limit", DriverType.PLAIN.limitLabel());
        assertEquals("Max distance (km)", DriverType.BICYCLE.limitLabel());
        assertEquals("Max distance (km)", DriverType.MOTORCYCLE.limitLabel());
        assertEquals("Max order weight", DriverType.CAR.limitLabel());
        assertEquals("Remaining range (km)", DriverType.ELECTRIC.limitLabel());
    }
}
