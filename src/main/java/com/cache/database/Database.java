package com.cache.database;

import java.util.Optional;

/**
 * Interface representing a data source that the cache can fall back to on cache misses.
 */
public interface Database {

    /**
     * Fetches a value by key from the database.
     *
     * @param key the key to look up
     * @return the value if found, empty otherwise
     */
    Optional<Object> get(String key);

    /**
     * Stores a key-value pair in the database.
     *
     * @param key   the key
     * @param value the value
     */
    void put(String key, Object value);
}
