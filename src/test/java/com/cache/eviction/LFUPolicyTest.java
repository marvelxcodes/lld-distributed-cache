package com.cache.eviction;

import com.cache.node.CacheEntry;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LFUPolicyTest {

    private final LFUPolicy policy = new LFUPolicy();

    @Test
    void testEvictCandidateReturnsLeastFrequent() {
        Map<String, CacheEntry> cache = new HashMap<>();
        CacheEntry e1 = new CacheEntry("a", 1);
        CacheEntry e2 = new CacheEntry("b", 2);
        CacheEntry e3 = new CacheEntry("c", 3);

        cache.put("a", e1);
        cache.put("b", e2);
        cache.put("c", e3);

        // Access e1 and e3 multiple times
        policy.onAccess(e1);
        policy.onAccess(e1);
        policy.onAccess(e3);

        // e2 has lowest frequency (1)
        assertEquals(e2, policy.evictCandidate(cache));
    }

    @Test
    void testTieBreakerEvictsOldest() {
        Map<String, CacheEntry> cache = new HashMap<>();
        CacheEntry e1 = new CacheEntry("a", 1);
        CacheEntry e2 = new CacheEntry("b", 2);

        cache.put("a", e1);
        cache.put("b", e2);

        // Both have frequency 1, e1 is older
        assertEquals(e1, policy.evictCandidate(cache));
    }

    @Test
    void testEvictCandidateEmptyCache() {
        assertNull(policy.evictCandidate(new HashMap<>()));
    }

    @Test
    void testAccessIncreasesFrequency() {
        CacheEntry entry = new CacheEntry("key", "value");
        policy.onAccess(entry);
        policy.onAccess(entry);
        assertEquals(2, entry.getAccessFrequency());
    }
}
