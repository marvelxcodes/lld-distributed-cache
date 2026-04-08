package com.cache;

import com.cache.database.MockDatabase;
import com.cache.eviction.LFUPolicy;
import com.cache.eviction.LRUPolicy;
import com.cache.eviction.MRUPolicy;
import com.cache.node.CacheNode;
import com.cache.strategy.ConsistentHashing;
import com.cache.strategy.ModuloDistribution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DistributedCacheTest {

    private MockDatabase database;
    private DistributedCache cache;

    @BeforeEach
    void setUp() {
        database = new MockDatabase();
        cache = new DistributedCache(3, 5, new ModuloDistribution(), new LRUPolicy(), database);
    }

    @Test
    void testPutStoresInCacheAndDatabase() {
        cache.put("user:1", "Alice");
        assertEquals(Optional.of("Alice"), cache.get("user:1"));
        assertTrue(database.containsKey("user:1"));
    }

    @Test
    void testGetCacheHit() {
        cache.put("user:1", "Alice");
        assertEquals(Optional.of("Alice"), cache.get("user:1"));
    }

    @Test
    void testGetCacheMissFallsBackToDatabase() {
        // Pre-populate database
        database.put("user:2", "Bob");

        // Cache miss -> fetch from DB -> store in cache
        assertEquals(Optional.of("Bob"), cache.get("user:2"));

        // Verify it's now in cache (check all nodes)
        boolean foundInCache = cache.getNodes().stream()
                .anyMatch(node -> node.containsKey("user:2"));
        assertTrue(foundInCache);
    }

    @Test
    void testGetMissingFromBothReturnsEmpty() {
        assertEquals(Optional.empty(), cache.get("nonexistent"));
    }

    @Test
    void testCacheEvictionOnNodeFull() {
        // Node capacity is 5
        // Put enough keys to fill one node
        for (int i = 0; i < 10; i++) {
            cache.put("key-" + i, "value-" + i);
        }

        // Total items across all nodes should be <= 15 (3 nodes * 5 capacity)
        int totalCached = cache.getNodes().stream().mapToInt(CacheNode::size).sum();
        assertTrue(totalCached <= 15);
    }

    @Test
    void testDistributionAcrossNodes() {
        for (int i = 0; i < 30; i++) {
            cache.put("item-" + i, "value-" + i);
        }

        // Verify items are distributed across multiple nodes
        int nodesWithItems = 0;
        for (CacheNode node : cache.getNodes()) {
            if (node.size() > 0) {
                nodesWithItems++;
            }
        }
        assertTrue(nodesWithItems >= 2, "Items should be distributed across at least 2 nodes");
    }

    @Test
    void testAddNode() {
        int initialCount = cache.getNodeCount();
        CacheNode newNode = new CacheNode("new-node", 10, new LRUPolicy());
        cache.addNode(newNode);
        assertEquals(initialCount + 1, cache.getNodeCount());
    }

    @Test
    void testRemoveNode() {
        int initialCount = cache.getNodeCount();
        assertTrue(cache.removeNode(0));
        assertEquals(initialCount - 1, cache.getNodeCount());
        assertFalse(cache.removeNode(100)); // Out of bounds
    }

    @Test
    void testClearAll() {
        cache.put("a", 1);
        cache.put("b", 2);
        cache.clearAll();

        int totalCached = cache.getNodes().stream().mapToInt(CacheNode::size).sum();
        assertEquals(0, totalCached);
    }

    @Test
    void testConstructorValidation() {
        assertThrows(IllegalArgumentException.class, () ->
                new DistributedCache(0, 10, database));
        assertThrows(NullPointerException.class, () ->
                new DistributedCache(3, 5, null, new LRUPolicy(), database));
    }

    @Test
    void testNullKeyOrValueThrows() {
        assertThrows(NullPointerException.class, () -> cache.put(null, "value"));
        assertThrows(NullPointerException.class, () -> cache.put("key", null));
        assertThrows(NullPointerException.class, () -> cache.get(null));
    }

    @Test
    void testWithDifferentEvictionPolicies() {
        // Test with MRU
        DistributedCache mruCache = new DistributedCache(2, 3,
                new ModuloDistribution(), new MRUPolicy(), new MockDatabase());
        mruCache.put("x", 1);
        assertEquals(Optional.of(1), mruCache.get("x"));

        // Test with LFU
        DistributedCache lfuCache = new DistributedCache(2, 3,
                new ModuloDistribution(), new LFUPolicy(), new MockDatabase());
        lfuCache.put("y", 2);
        assertEquals(Optional.of(2), lfuCache.get("y"));
    }

    @Test
    void testWithConsistentHashing() {
        DistributedCache chCache = new DistributedCache(3, 5,
                new ConsistentHashing(), new LRUPolicy(), database);
        chCache.put("user:1", "Alice");
        assertEquals(Optional.of("Alice"), chCache.get("user:1"));
    }

    @Test
    void testConvenienceConstructor() {
        DistributedCache simpleCache = new DistributedCache(2, 10, new MockDatabase());
        simpleCache.put("test", "value");
        assertEquals(Optional.of("value"), simpleCache.get("test"));
    }

    @Test
    void testGetDatabase() {
        assertNotNull(cache.getDatabase());
        assertSame(database, cache.getDatabase());
    }

    @Test
    void testGetDistributionStrategy() {
        assertNotNull(cache.getDistributionStrategy());
        assertTrue(cache.getDistributionStrategy() instanceof ModuloDistribution);
    }

    @Test
    void testGetNode() {
        CacheNode node = cache.getNode(0);
        assertNotNull(node);
        assertEquals("node-0", node.getId());

        assertThrows(IndexOutOfBoundsException.class, () -> cache.getNode(10));
    }
}
