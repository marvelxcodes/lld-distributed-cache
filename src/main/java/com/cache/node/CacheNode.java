package com.cache.node;

import com.cache.eviction.EvictionPolicy;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents a single cache node with bounded capacity and pluggable eviction policy.
 * Thread-safe for concurrent access.
 */
public class CacheNode {

    private final String id;
    private final int capacity;
    private final EvictionPolicy evictionPolicy;
    private final Map<String, CacheEntry> storage;

    public CacheNode(String id, int capacity, EvictionPolicy evictionPolicy) {
        this.id = Objects.requireNonNull(id, "Node ID cannot be null");
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        this.evictionPolicy = Objects.requireNonNull(evictionPolicy, "Eviction policy cannot be null");
        this.storage = new ConcurrentHashMap<>();
    }

    /**
     * Retrieves a value by key. Updates access metadata on hit.
     *
     * @param key the key to look up
     * @return Optional containing the value if found, empty otherwise
     */
    public Optional<Object> get(String key) {
        Objects.requireNonNull(key, "Key cannot be null");
        CacheEntry entry = storage.get(key);
        if (entry != null) {
            evictionPolicy.onAccess(entry);
            return Optional.of(entry.getValue());
        }
        return Optional.empty();
    }

    /**
     * Stores a key-value pair. Evicts if necessary.
     *
     * @param key   the key
     * @param value the value
     */
    public void put(String key, Object value) {
        Objects.requireNonNull(key, "Key cannot be null");
        Objects.requireNonNull(value, "Value cannot be null");

        // If key already exists, update it
        if (storage.containsKey(key)) {
            CacheEntry newEntry = new CacheEntry(key, value);
            evictionPolicy.onPut(newEntry, storage.size());
            storage.put(key, newEntry);
            return;
        }

        // Evict if at capacity
        if (storage.size() >= capacity) {
            evict();
        }

        CacheEntry newEntry = new CacheEntry(key, value);
        evictionPolicy.onPut(newEntry, storage.size());
        storage.put(key, newEntry);
    }

    /**
     * Checks if the node contains the given key.
     */
    public boolean containsKey(String key) {
        Objects.requireNonNull(key, "Key cannot be null");
        return storage.containsKey(key);
    }

    /**
     * Returns the current number of entries.
     */
    public int size() {
        return storage.size();
    }

    /**
     * Returns the maximum capacity of this node.
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the node identifier.
     */
    public String getId() {
        return id;
    }

    /**
     * Returns an unmodifiable view of the internal storage (for testing/inspection).
     */
    public Map<String, CacheEntry> getStorage() {
        return Collections.unmodifiableMap(storage);
    }

    /**
     * Evicts a single entry based on the configured eviction policy.
     */
    private void evict() {
        CacheEntry candidate = evictionPolicy.evictCandidate(storage);
        if (candidate != null) {
            storage.remove(candidate.getKey());
        }
    }

    /**
     * Removes a specific key from this node.
     *
     * @return true if the key was present and removed
     */
    public boolean remove(String key) {
        return storage.remove(key) != null;
    }

    /**
     * Clears all entries from this node.
     */
    public void clear() {
        storage.clear();
    }

    @Override
    public String toString() {
        return "CacheNode{id='%s', size=%d/%d}".formatted(id, storage.size(), capacity);
    }
}
