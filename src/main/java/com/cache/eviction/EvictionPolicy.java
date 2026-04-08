package com.cache.eviction;

import com.cache.node.CacheEntry;
import java.util.Map;

/**
 * Strategy interface for cache eviction policies.
 * Implementations define which entry should be evicted when cache is full.
 * Supports LRU, MRU, LFU, and other eviction strategies.
 */
public interface EvictionPolicy {

    /**
     * Called when a cache entry is accessed (get operation).
     * Used by policies like LRU/LFU to update access metadata.
     *
     * @param entry the entry that was accessed
     */
    void onAccess(CacheEntry entry);

    /**
     * Called when a new entry is added to the cache.
     * Used by policies to initialize metadata (creation time, frequency, etc.)
     *
     * @param entry     the entry being added
     * @param cacheSize current number of entries in the cache
     */
    void onPut(CacheEntry entry, int cacheSize);

    /**
     * Determines which entry should be evicted next.
     *
     * @param cache the current cache contents
     * @return the entry that should be evicted, or null if cache is empty
     */
    CacheEntry evictCandidate(Map<String, CacheEntry> cache);
}
