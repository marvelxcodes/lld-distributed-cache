package com.cache.eviction;

import com.cache.node.CacheEntry;
import java.util.Map;
import java.util.Objects;

/**
 * Least Recently Used (LRU) eviction policy.
 * Evicts the entry that hasn't been accessed for the longest time.
 */
public class LRUPolicy implements EvictionPolicy {

    @Override
    public void onAccess(CacheEntry entry) {
        entry.touch();
    }

    @Override
    public void onPut(CacheEntry entry, int cacheSize) {
        entry.touch();
    }

    @Override
    public CacheEntry evictCandidate(Map<String, CacheEntry> cache) {
        Objects.requireNonNull(cache, "Cache cannot be null");
        if (cache.isEmpty()) {
            return null;
        }
        return cache.values().stream()
                .min((e1, e2) -> Long.compare(e1.getLastAccessTime(), e2.getLastAccessTime()))
                .orElse(null);
    }
}
