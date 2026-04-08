package com.cache.strategy;

import com.cache.node.CacheNode;
import java.util.List;

/**
 * Strategy interface for determining which cache node should store/retrieve a given key.
 * Implementations can use different distribution algorithms (modulo, consistent hashing, etc.)
 */
public interface DistributionStrategy {

    /**
     * Determines which cache node should handle the given key.
     *
     * @param key   the cache key
     * @param nodes list of available cache nodes
     * @return the target CacheNode for this key
     * @throws IllegalStateException if no nodes are available
     */
    CacheNode getNode(String key, List<CacheNode> nodes);

    /**
     * Called when a new node is added to the cluster.
     * Some strategies (like consistent hashing) may need to update internal state.
     *
     * @param node the node being added
     */
    default void addNode(CacheNode node) {
        // No-op by default
    }

    /**
     * Called when a node is removed from the cluster.
     * Some strategies may need to cleanup internal state.
     *
     * @param node the node being removed
     */
    default void removeNode(CacheNode node) {
        // No-op by default
    }
}
