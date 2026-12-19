package com.smartdelivery.persistence;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Stores restaurant profiles as JSON.
 */
public class RestaurantProfileRepository {

    private final JsonFileStorage storage;
    private final Path filePath;

    public RestaurantProfileRepository(Path filePath) {
        this.storage = new JsonFileStorage();
        this.filePath = filePath;
    }

    public void saveAll(List<RestaurantProfile> profiles) throws IOException {
        storage.writeList(filePath, profiles);
    }

    public List<RestaurantProfile> findAll() throws IOException {
        return storage.readList(filePath, RestaurantProfile.class);
    }
}
