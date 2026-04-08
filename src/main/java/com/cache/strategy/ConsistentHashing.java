package com.cache.strategy;

import com.cache.node.CacheNode;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Consistent hashing distribution strategy.
 * Maps both nodes and keys to a hash ring, minimizing redistribution when nodes change.
 * Each node is represented by multiple virtual nodes for better load balancing.
 */
public class ConsistentHashing implements DistributionStrategy {

    private static final int VIRTUAL_NODES_PER_NODE = 150;
    private final SortedMap<Integer, CacheNode> hashRing = new TreeMap<>();

    @Override
    public CacheNode getNode(String key, List<CacheNode> nodes) {
        Objects.requireNonNull(key, "Key cannot be null");
        Objects.requireNonNull(nodes, "Nodes list cannot be null");
        if (hashRing.isEmpty()) {
            // Build ring from provided nodes
            for (CacheNode node : nodes) {
                addNode(node);
            }
        }
        if (hashRing.isEmpty()) {
            throw new IllegalStateException("No cache nodes available");
        }

        int hash = hash(key);
        // Find the first node with hash >= key hash
        SortedMap<Integer, CacheNode> tailMap = hashRing.tailMap(hash);
        int nodeHash = tailMap.isEmpty() ? hashRing.firstKey() : tailMap.firstKey();
        return hashRing.get(nodeHash);
    }

    @Override
    public void addNode(CacheNode node) {
        Objects.requireNonNull(node, "Node cannot be null");
        IntStream.range(0, VIRTUAL_NODES_PER_NODE)
                .forEach(i -> {
                    String virtualNodeKey = node.getId() + "#vnode#" + i;
                    hashRing.put(hash(virtualNodeKey), node);
                });
    }

    @Override
    public void removeNode(CacheNode node) {
        Objects.requireNonNull(node, "Node cannot be null");
        IntStream.range(0, VIRTUAL_NODES_PER_NODE)
                .forEach(i -> {
                    String virtualNodeKey = node.getId() + "#vnode#" + i;
                    hashRing.remove(hash(virtualNodeKey));
                });
    }

    /**
     * FNV-1a hash for better distribution on the hash ring.
     */
    private int hash(String key) {
        final int p = 16777619;
        int hash = (int) 2166136261L;
        for (byte b : key.getBytes()) {
            hash = (hash ^ b) * p;
        }
        hash += hash << 13;
        hash ^= hash >> 7;
        hash += hash << 3;
        hash ^= hash >> 17;
        hash += hash << 5;
        return hash;
    }

    /**
     * Returns the current size of the hash ring (for testing/debugging).
     */
    public int getRingSize() {
        return hashRing.size();
    }
}
