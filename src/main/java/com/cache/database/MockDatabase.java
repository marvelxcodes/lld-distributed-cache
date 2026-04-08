package com.cache.database;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory mock database implementation for testing and demonstration.
 * Simulates a persistent data store that the cache falls back to on misses.
 */
public class MockDatabase implements Database {

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    @Override
    public Optional<Object> get(String key) {
        Objects.requireNonNull(key, "Key cannot be null");
        return Optional.ofNullable(store.get(key));
    }

    @Override
    public void put(String key, Object value) {
        Objects.requireNonNull(key, "Key cannot be null");
        Objects.requireNonNull(value, "Value cannot be null");
        store.put(key, value);
    }

    /**
     * Returns the number of entries in the database.
     */
    public int size() {
        return store.size();
    }

    /**
     * Clears all entries from the database.
     */
    public void clear() {
        store.clear();
    }

    /**
     * Checks if the database contains the given key.
     */
    public boolean containsKey(String key) {
        return store.containsKey(key);
    }
}
