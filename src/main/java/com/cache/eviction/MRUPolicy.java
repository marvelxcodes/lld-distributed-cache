package com.cache.eviction;

import com.cache.node.CacheEntry;
import java.util.Map;
import java.util.Objects;

/**
 * Most Recently Used (MRU) eviction policy.
 * Evicts the entry that was most recently accessed.
 * Useful in scenarios where recently accessed items are less likely to be accessed again soon.
 */
public class MRUPolicy implements EvictionPolicy {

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
                .max((e1, e2) -> Long.compare(e1.getLastAccessTime(), e2.getLastAccessTime()))
                .orElse(null);
    }
}
