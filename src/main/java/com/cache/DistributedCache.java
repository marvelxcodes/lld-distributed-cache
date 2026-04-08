package com.cache;

import com.cache.database.Database;
import com.cache.eviction.EvictionPolicy;
import com.cache.eviction.LRUPolicy;
import com.cache.node.CacheNode;
import com.cache.strategy.DistributionStrategy;
import com.cache.strategy.ModuloDistribution;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * DistributedCache orchestrates multiple cache nodes with pluggable distribution
 * and eviction strategies. Handles cache-aside pattern on get operations.
 *
 * <p><b>Design Highlights:</b>
 * <ul>
 *   <li><b>Distribution:</b> Delegates key-to-node routing to a pluggable DistributionStrategy</li>
 *   <li><b>Cache Miss:</b> Falls back to database, stores result in cache, then returns it</li>
 *   <li><b>Eviction:</b> Each node uses a pluggable EvictionPolicy when at capacity</li>
 *   <li><b>Extensibility:</b> New strategies can be added by implementing interfaces</li>
 * </ul>
 */
public class DistributedCache {

    private final List<CacheNode> nodes;
    private final DistributionStrategy distributionStrategy;
    private final Database database;

    /**
     * Creates a DistributedCache with the given configuration.
     *
     * @param numNodes            number of cache nodes to create
     * @nodeCapacity            capacity of each individual node
     * @param distributionStrategy strategy for routing keys to nodes
     * @param evictionPolicy      policy for evicting entries when a node is full
     * @param database            backing database for cache misses
     */
    public DistributedCache(int numNodes,
                            int nodeCapacity,
                            DistributionStrategy distributionStrategy,
                            EvictionPolicy evictionPolicy,
                            Database database) {
        if (numNodes <= 0) {
            throw new IllegalArgumentException("Number of nodes must be positive");
        }
        Objects.requireNonNull(distributionStrategy, "Distribution strategy cannot be null");
        Objects.requireNonNull(evictionPolicy, "Eviction policy cannot be null");
        Objects.requireNonNull(database, "Database cannot be null");

        this.distributionStrategy = distributionStrategy;
        this.database = database;
        this.nodes = new ArrayList<>();

        IntStream.range(0, numNodes).forEach(i -> {
            CacheNode node = new CacheNode("node-" + i, nodeCapacity, evictionPolicy);
            nodes.add(node);
            distributionStrategy.addNode(node);
        });
    }

    /**
     * Convenience constructor with default strategies.
     */
    public DistributedCache(int numNodes, int nodeCapacity, Database database) {
        this(numNodes, nodeCapacity, new ModuloDistribution(), new LRUPolicy(), database);
    }

    /**
     * Retrieves a value by key.
     * <p>
     * Cache-aside pattern:
     * 1. Check the target cache node
     * 2. On hit: return cached value
     * 3. On miss: fetch from database, store in cache, return value
     *
     * @param key the key to retrieve
     * @return Optional containing the value if found (cache or database), empty otherwise
     */
    public Optional<Object> get(String key) {
        Objects.requireNonNull(key, "Key cannot be null");

        CacheNode targetNode = distributionStrategy.getNode(key, nodes);
        Optional<Object> cachedValue = targetNode.get(key);

        if (cachedValue.isPresent()) {
            return cachedValue;
        }

        // Cache miss: fall back to database
        Optional<Object> dbValue = database.get(key);
        dbValue.ifPresent(value -> targetNode.put(key, value));

        return dbValue;
    }

    /**
     * Stores a key-value pair in the appropriate cache node and updates the database.
     *
     * @param key   the key
     * @param value the value
     */
    public void put(String key, Object value) {
        Objects.requireNonNull(key, "Key cannot be null");
        Objects.requireNonNull(value, "Value cannot be null");

        // Update database
        database.put(key, value);

        // Update cache
        CacheNode targetNode = distributionStrategy.getNode(key, nodes);
        targetNode.put(key, value);
    }

    /**
     * Adds a new cache node to the cluster.
     * Note: Existing data is NOT rebalanced automatically.
     *
     * @param node the node to add
     */
    public void addNode(CacheNode node) {
        Objects.requireNonNull(node, "Node cannot be null");
        nodes.add(node);
        distributionStrategy.addNode(node);
    }

    /**
     * Removes a cache node from the cluster by index.
     * Note: Data on the removed node is lost and NOT rebalanced.
     *
     * @param nodeIndex the index of the node to remove
     * @return true if the node was found and removed
     */
    public boolean removeNode(int nodeIndex) {
        if (nodeIndex < 0 || nodeIndex >= nodes.size()) {
            return false;
        }
        CacheNode removed = nodes.remove(nodeIndex);
        distributionStrategy.removeNode(removed);
        return true;
    }

    /**
     * Returns the number of cache nodes in the cluster.
     */
    public int getNodeCount() {
        return nodes.size();
    }

    /**
     * Returns a specific cache node by index (for inspection/testing).
     */
    public CacheNode getNode(int index) {
        if (index < 0 || index >= nodes.size()) {
            throw new IndexOutOfBoundsException("Node index out of range");
        }
        return nodes.get(index);
    }

    /**
     * Returns all cache nodes (for inspection/testing).
     */
    public List<CacheNode> getNodes() {
        return List.copyOf(nodes);
    }

    /**
     * Clears all cache nodes.
     */
    public void clearAll() {
        nodes.forEach(CacheNode::clear);
    }

    /**
     * Returns the distribution strategy in use.
     */
    public DistributionStrategy getDistributionStrategy() {
        return distributionStrategy;
    }

    /**
     * Returns the backing database (for inspection/testing).
     */
    public Database getDatabase() {
        return database;
    }
}
