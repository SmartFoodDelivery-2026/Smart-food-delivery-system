package com.smartdelivery.persistence;

import com.smartdelivery.domain.BicycleDriver;
import com.smartdelivery.domain.CarDriver;
import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.ElectricVehicleDriver;
import com.smartdelivery.domain.MotorcycleDriver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DriverRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void savesAndLoadsAllDriverTypesAndStatuses() throws IOException {
        Path file = tempDir.resolve("drivers.json");
        DriverRepository repository = new DriverRepository(file);

        Driver plain = new Driver("D1", "Plain", 32.2, 35.2, 10);
        plain.setStatus(DriverStatus.BUSY);
        BicycleDriver bike = new BicycleDriver("D2", "Bike", 32.2, 35.2, 12, 4);
        MotorcycleDriver moto = new MotorcycleDriver("D3", "Moto", 32.2, 35.2, 9, 15);
        CarDriver car = new CarDriver("D4", "Car", 32.2, 35.2, 14, 25);
        ElectricVehicleDriver ev = new ElectricVehicleDriver("D5", "EV", 32.2, 35.2, 10, 20);

        repository.saveAll(List.of(plain, bike, moto, car, ev));

        List<Driver> loaded = repository.findAll();
        assertEquals(5, loaded.size());
        assertEquals(DriverStatus.BUSY, loaded.get(0).getStatus());
        assertInstanceOf(BicycleDriver.class, loaded.get(1));
        assertInstanceOf(MotorcycleDriver.class, loaded.get(2));
        assertInstanceOf(CarDriver.class, loaded.get(3));
        assertInstanceOf(ElectricVehicleDriver.class, loaded.get(4));
    }

    @Test
    void handlesMissingFileAndNullTypeOrStatusInDriverData() throws IOException {
        Path missing = tempDir.resolve("missing.json");
        DriverRepository repository = new DriverRepository(missing);
        assertTrue(repository.findAll().isEmpty());

        Path custom = tempDir.resolve("custom.json");
        JsonFileStorage storage = new JsonFileStorage();
        DriverRepository.DriverData raw = new DriverRepository.DriverData(
                null, "D9", "Legacy", 32.2, 35.2, 10, null, 0);
        storage.writeList(custom, List.of(raw));

        List<Driver> loaded = new DriverRepository(custom).findAll();
        assertEquals(1, loaded.size());
        assertEquals(DriverStatus.AVAILABLE, loaded.get(0).getStatus());
    }
}
