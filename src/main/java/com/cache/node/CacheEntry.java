package com.cache.node;

import java.util.Objects;

/**
 * Represents a single entry in the cache with metadata for eviction policies.
 */
public class CacheEntry {

    private final String key;
    private final Object value;
    private long lastAccessTime;
    private int accessFrequency;
    private final long createdAt;

    public CacheEntry(String key, Object value) {
        this.key = key;
        this.value = value;
        this.createdAt = System.nanoTime();
        this.lastAccessTime = this.createdAt;
        this.accessFrequency = 0;
    }

    public String getKey() {
        return key;
    }

    public Object getValue() {
        return value;
    }

    public long getLastAccessTime() {
        return lastAccessTime;
    }

    public void touch() {
        this.lastAccessTime = System.nanoTime();
        this.accessFrequency++;
    }

    public int getAccessFrequency() {
        return accessFrequency;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CacheEntry that = (CacheEntry) o;
        return Objects.equals(key, that.key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key);
    }

    @Override
    public String toString() {
        return "CacheEntry{key='%s', value=%s, freq=%d}".formatted(key, value, accessFrequency);
    }
}
