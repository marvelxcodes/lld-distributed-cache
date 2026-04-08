package com.cache.eviction;

import com.cache.node.CacheEntry;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LRUPolicyTest {

    private final LRUPolicy policy = new LRUPolicy();

    @Test
    void testEvictCandidateReturnsLRU() {
        Map<String, CacheEntry> cache = new HashMap<>();
        CacheEntry e1 = new CacheEntry("a", 1);
        CacheEntry e2 = new CacheEntry("b", 2);
        CacheEntry e3 = new CacheEntry("c", 3);

        cache.put("a", e1);
        cache.put("b", e2);
        cache.put("c", e3);

        // e1 is oldest (least recently used)
        assertEquals(e1, policy.evictCandidate(cache));
    }

    @Test
    void testEvictCandidateAfterAccess() {
        Map<String, CacheEntry> cache = new HashMap<>();
        CacheEntry e1 = new CacheEntry("a", 1);
        CacheEntry e2 = new CacheEntry("b", 2);

        cache.put("a", e1);
        cache.put("b", e2);

        // Access e1 to make it recently used
        policy.onAccess(e1);

        // e2 should now be LRU
        assertEquals(e2, policy.evictCandidate(cache));
    }

    @Test
    void testEvictCandidateEmptyCache() {
        Map<String, CacheEntry> cache = new HashMap<>();
        assertNull(policy.evictCandidate(cache));
    }

    @Test
    void testOnAccessUpdatesTimestamp() {
        CacheEntry entry = new CacheEntry("key", "value");
        long beforeAccess = entry.getLastAccessTime();

        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        policy.onAccess(entry);
        assertTrue(entry.getLastAccessTime() > beforeAccess);
        assertEquals(1, entry.getAccessFrequency());
    }

    @Test
    void testOnPutInitializesEntry() {
        CacheEntry entry = new CacheEntry("key", "value");
        policy.onPut(entry, 0);
        assertEquals(1, entry.getAccessFrequency());
    }

    @Test
    void testNullCacheThrows() {
        assertThrows(NullPointerException.class, () -> policy.evictCandidate(null));
    }
}
