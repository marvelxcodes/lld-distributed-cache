package com.cache.strategy;

import com.cache.node.CacheNode;
import java.util.List;
import java.util.Objects;

/**
 * Modulo-based distribution strategy.
 * Routes keys to nodes using: hash(key) % numberOfNodes
 * Simple and effective for fixed node counts, but requires rebalancing when nodes change.
 */
public class ModuloDistribution implements DistributionStrategy {

    @Override
    public CacheNode getNode(String key, List<CacheNode> nodes) {
        Objects.requireNonNull(key, "Key cannot be null");
        Objects.requireNonNull(nodes, "Nodes list cannot be null");
        if (nodes.isEmpty()) {
            throw new IllegalStateException("No cache nodes available");
        }
        int index = Math.floorMod(key.hashCode(), nodes.size());
        return nodes.get(index);
    }
}
