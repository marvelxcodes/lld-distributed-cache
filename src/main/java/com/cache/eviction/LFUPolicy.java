package com.cache.eviction;

import com.cache.node.CacheEntry;
import java.util.Map;
import java.util.Objects;

/**
 * Least Frequently Used (LFU) eviction policy.
 * Evicts the entry with the lowest access frequency.
 * Ties are broken by evicting the oldest entry (earliest creation time).
 */
public class LFUPolicy implements EvictionPolicy {

    @Override
    public void onAccess(CacheEntry entry) {
        entry.touch();
    }

    @Override
    public void onPut(CacheEntry entry, int cacheSize) {
        // Initialize frequency at 1 for new entries
        entry.touch();
    }

    @Override
    public CacheEntry evictCandidate(Map<String, CacheEntry> cache) {
        Objects.requireNonNull(cache, "Cache cannot be null");
        if (cache.isEmpty()) {
            return null;
        }
        return cache.values().stream()
                .min((e1, e2) -> {
                    int freqCompare = Integer.compare(e1.getAccessFrequency(), e2.getAccessFrequency());
                    if (freqCompare != 0) return freqCompare;
                    // Tie-breaker: evict oldest first
                    return Long.compare(e1.getCreatedAt(), e2.getCreatedAt());
                })
                .orElse(null);
    }
}
