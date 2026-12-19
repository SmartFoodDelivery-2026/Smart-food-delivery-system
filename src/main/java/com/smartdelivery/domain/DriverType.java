package com.smartdelivery.domain;

/**
 * The kinds of drivers the system knows about. Used to persist drivers and to
 * describe their delivery limits to the user interface.
 */
public enum DriverType {
    PLAIN("Standard driver"),
    BICYCLE("Bicycle"),
    MOTORCYCLE("Motorcycle"),
    CAR("Car"),
    ELECTRIC("Electric vehicle");

    private final String label;

    DriverType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Finds the type of an existing driver.
     *
     * @param driver the driver to classify
     * @return the matching type
     */
    public static DriverType of(Driver driver) {
        if (driver instanceof BicycleDriver) {
            return BICYCLE;
        }
        if (driver instanceof MotorcycleDriver) {
            return MOTORCYCLE;
        }
        if (driver instanceof CarDriver) {
            return CAR;
        }
        if (driver instanceof ElectricVehicleDriver) {
            return ELECTRIC;
        }
        return PLAIN;
    }

    /**
     * Returns the vehicle limit of a driver: maximum distance (km) for
     * bicycles and motorcycles, maximum weight for cars, remaining range (km)
     * for electric vehicles, or 0 for a plain driver.
     *
     * @param driver the driver to inspect
     * @return the driver's limit
     */
    public static double limitOf(Driver driver) {
        if (driver instanceof BicycleDriver) {
            return ((BicycleDriver) driver).getMaxDeliveryDistance();
        }
        if (driver instanceof MotorcycleDriver) {
            return ((MotorcycleDriver) driver).getMaxDeliveryDistance();
        }
        if (driver instanceof CarDriver) {
            return ((CarDriver) driver).getMaxOrderWeight();
        }
        if (driver instanceof ElectricVehicleDriver) {
            return ((ElectricVehicleDriver) driver).getRemainingRange();
        }
        return 0;
    }

    /**
     * Describes the limit of this driver type in words.
     *
     * @return a short description such as "Max distance (km)"
     */
    public String limitLabel() {
        switch (this) {
            case BICYCLE:
            case MOTORCYCLE:
                return "Max distance (km)";
            case CAR:
                return "Max order weight";
            case ELECTRIC:
                return "Remaining range (km)";
            default:
                return "No vehicle limit";
        }
    }
}
