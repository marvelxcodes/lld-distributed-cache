package com.cache;

import com.cache.database.MockDatabase;
import com.cache.eviction.LFUPolicy;
import com.cache.eviction.LRUPolicy;
import com.cache.eviction.MRUPolicy;
import com.cache.strategy.ConsistentHashing;
import com.cache.strategy.ModuloDistribution;

/**
 * Demonstrates usage of the Distributed Cache system.
 */
public class Main {

    public static void main(String[] args) {
        demoBasicOperations();
        demoCacheMissFallback();
        demoConsistentHashing();
        demoDifferentEvictionPolicies();
        demoDynamicScaling();
    }

    private static void demoBasicOperations() {
        System.out.println("=== Basic Operations ===");
        MockDatabase db = new MockDatabase();
        DistributedCache cache = new DistributedCache(3, 5, db);

        cache.put("user:1", "Alice");
        cache.put("user:2", "Bob");
        cache.put("user:3", "Charlie");

        System.out.println("Get user:1 -> " + cache.get("user:1").orElse("NOT FOUND"));
        System.out.println("Get user:2 -> " + cache.get("user:2").orElse("NOT FOUND"));
        System.out.println();
    }

    private static void demoCacheMissFallback() {
        System.out.println("=== Cache Miss -> Database Fallback ===");
        MockDatabase db = new MockDatabase();
        db.put("product:100", "Laptop");  // Pre-populate DB

        DistributedCache cache = new DistributedCache(2, 10, db);

        // Cache miss: fetches from DB and stores in cache
        System.out.println("Get product:100 (cache miss) -> " + cache.get("product:100").orElse("NOT FOUND"));

        // Now it's cached
        System.out.println("Get product:100 (cache hit) -> " + cache.get("product:100").orElse("NOT FOUND"));
        System.out.println();
    }

    private static void demoConsistentHashing() {
        System.out.println("=== Consistent Hashing Distribution ===");
        MockDatabase db = new MockDatabase();
        DistributedCache cache = new DistributedCache(
                3, 10,
                new ConsistentHashing(),
                new LRUPolicy(),
                db
        );

        for (int i = 0; i < 10; i++) {
            cache.put("item-" + i, "Value-" + i);
        }

        cache.getNodes().forEach(node ->
                System.out.println(node + " -> entries: " + node.getStorage().keySet()));
        System.out.println();
    }

    private static void demoDifferentEvictionPolicies() {
        System.out.println("=== Eviction Policies ===");
        MockDatabase db = new MockDatabase();

        // LRU
        DistributedCache lruCache = new DistributedCache(1, 3,
                new ModuloDistribution(), new LRUPolicy(), db);
        lruCache.put("a", 1);
        lruCache.put("b", 2);
        lruCache.put("c", 3);
        lruCache.get("a"); // Access "a"
        lruCache.put("d", 4); // Evicts "b" (LRU)
        System.out.println("LRU: After adding d, 'b' evicted -> " + lruCache.get("b").orElse("EVICTED"));

        // MRU
        DistributedCache mruCache = new DistributedCache(1, 3,
                new ModuloDistribution(), new MRUPolicy(), new MockDatabase());
        mruCache.put("a", 1);
        mruCache.put("b", 2);
        mruCache.put("c", 3);
        mruCache.put("d", 4); // Evicts "c" (MRU)
        System.out.println("MRU: After adding d, 'c' evicted -> " + mruCache.get("c").orElse("EVICTED"));

        // LFU
        DistributedCache lfuCache = new DistributedCache(1, 3,
                new ModuloDistribution(), new LFUPolicy(), new MockDatabase());
        lfuCache.put("a", 1);
        lfuCache.put("b", 2);
        lfuCache.put("c", 3);
        lfuCache.get("a");
        lfuCache.get("a"); // "a" accessed twice
        lfuCache.put("d", 4); // Evicts "b" or "c" (lowest frequency)
        System.out.println("LFU: After adding d, low-freq entry evicted");
        System.out.println();
    }

    private static void demoDynamicScaling() {
        System.out.println("=== Dynamic Node Scaling ===");
        MockDatabase db = new MockDatabase();
        DistributedCache cache = new DistributedCache(2, 10, db);

        System.out.println("Initial nodes: " + cache.getNodeCount());

        cache.put("x", 100);
        cache.put("y", 200);

        // Add a node
        cache.addNode(new com.cache.node.CacheNode("node-2", 10, new LRUPolicy()));
        System.out.println("After adding node: " + cache.getNodeCount());

        // Remove a node
        cache.removeNode(0);
        System.out.println("After removing node: " + cache.getNodeCount());
        System.out.println();
    }
}
