package com.smartdelivery.persistence;

import com.smartdelivery.domain.BicycleDriver;
import com.smartdelivery.domain.CarDriver;
import com.smartdelivery.domain.Driver;
import com.smartdelivery.domain.DriverStatus;
import com.smartdelivery.domain.DriverType;
import com.smartdelivery.domain.ElectricVehicleDriver;
import com.smartdelivery.domain.MotorcycleDriver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores drivers as JSON so that driver availability survives a restart.
 */
public class DriverRepository {

    private final JsonFileStorage storage;
    private final Path filePath;

    public DriverRepository(Path filePath) {
        this.storage = new JsonFileStorage();
        this.filePath = filePath;
    }

    public void saveAll(List<Driver> drivers) throws IOException {
        List<DriverData> data = new ArrayList<>();

        for (Driver driver : drivers) {
            data.add(new DriverData(
                    DriverType.of(driver),
                    driver.getId(),
                    driver.getName(),
                    driver.getLatitude(),
                    driver.getLongitude(),
                    driver.getEstimatedDeliveryTime(),
                    driver.getStatus(),
                    DriverType.limitOf(driver)
            ));
        }

        storage.writeList(filePath, data);
    }

    public List<Driver> findAll() throws IOException {
        List<DriverData> data = storage.readList(filePath, DriverData.class);
        List<Driver> drivers = new ArrayList<>();

        for (DriverData item : data) {
            Driver driver = create(item);

            if (item.status != null) {
                driver.setStatus(item.status);
            }

            drivers.add(driver);
        }

        return drivers;
    }

    /**
     * Builds a driver of the right concrete type.
     *
     * @param item the stored driver
     * @return the new driver, with the default AVAILABLE status
     */
    public static Driver create(DriverData item) {
        DriverType type = item.type == null ? DriverType.PLAIN : item.type;

        switch (type) {
            case BICYCLE:
                return new BicycleDriver(item.id, item.name, item.latitude,
                        item.longitude, item.estimatedDeliveryTime, item.limit);
            case MOTORCYCLE:
                return new MotorcycleDriver(item.id, item.name, item.latitude,
                        item.longitude, item.estimatedDeliveryTime, item.limit);
            case CAR:
                return new CarDriver(item.id, item.name, item.latitude,
                        item.longitude, item.estimatedDeliveryTime, item.limit);
            case ELECTRIC:
                return new ElectricVehicleDriver(item.id, item.name, item.latitude,
                        item.longitude, item.estimatedDeliveryTime, item.limit);
            default:
                return new Driver(item.id, item.name, item.latitude,
                        item.longitude, item.estimatedDeliveryTime);
        }
    }

    public static class DriverData {

        public DriverType type;
        public String id;
        public String name;
        public double latitude;
        public double longitude;
        public double estimatedDeliveryTime;
        public DriverStatus status;
        public double limit;

        public DriverData() {
        }

        public DriverData(DriverType type, String id, String name,
                          double latitude, double longitude,
                          double estimatedDeliveryTime,
                          DriverStatus status, double limit) {
            this.type = type;
            this.id = id;
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
            this.estimatedDeliveryTime = estimatedDeliveryTime;
            this.status = status;
            this.limit = limit;
        }
    }
}
