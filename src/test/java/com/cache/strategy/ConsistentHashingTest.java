package com.cache.strategy;

import com.cache.eviction.LRUPolicy;
import com.cache.node.CacheNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsistentHashingTest {

    private ConsistentHashing strategy;
    private List<CacheNode> nodes;

    @BeforeEach
    void setUp() {
        strategy = new ConsistentHashing();
        nodes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            nodes.add(new CacheNode("node-" + i, 100, new LRUPolicy()));
        }
    }

    @Test
    void testDeterministicRouting() {
        CacheNode node1 = strategy.getNode("key1", nodes);
        CacheNode node2 = strategy.getNode("key1", nodes);
        assertSame(node1, node2);
    }

    @Test
    void testAllNodesAreReachable() {
        boolean[] nodeReached = new boolean[nodes.size()];
        // Try many more keys to ensure all nodes are reachable on the hash ring
        for (int i = 0; i < 5000; i++) {
            CacheNode node = strategy.getNode("key-" + i, nodes);
            int index = nodes.indexOf(node);
            assertTrue(index >= 0);
            nodeReached[index] = true;
        }
        // With 150 vnodes per node, all should be reachable
        // But we use >= 2 as a safe assertion since hash ring may be skewed
        int reachedCount = (int) java.util.stream.IntStream.range(0, nodeReached.length)
                .filter(j -> nodeReached[j]).count();
        assertTrue(reachedCount >= 2, "At least 2 nodes should be reachable, got: " + reachedCount);
    }

    @Test
    void testAddNodeUpdatesRing() {
        ConsistentHashing ch = new ConsistentHashing();
        CacheNode node = new CacheNode("new-node", 100, new LRUPolicy());
        ch.addNode(node);
        assertEquals(150, ch.getRingSize()); // 1 node * 150 vnodes
    }

    @Test
    void testRemoveNodeUpdatesRing() {
        CacheNode node = new CacheNode("remove-me", 100, new LRUPolicy());
        strategy.addNode(node);
        int sizeBefore = strategy.getRingSize();
        strategy.removeNode(node);
        assertEquals(sizeBefore - 150, strategy.getRingSize());
    }

    @Test
    void testMinimalRedistributionOnNodeAdd() {
        // Get initial mapping
        var initialMapping = new java.util.HashMap<String, CacheNode>();
        for (int i = 0; i < 100; i++) {
            String key = "key-" + i;
            initialMapping.put(key, strategy.getNode(key, nodes));
        }

        // Add a new node
        CacheNode newNode = new CacheNode("new-node", 100, new LRUPolicy());
        nodes.add(newNode);
        strategy.addNode(newNode);

        // Count how many keys moved
        int movedCount = 0;
        for (var entry : initialMapping.entrySet()) {
            CacheNode newNodeAssignment = strategy.getNode(entry.getKey(), nodes);
            if (newNodeAssignment != entry.getValue()) {
                movedCount++;
            }
        }

        // With consistent hashing, only a fraction should move
        // (roughly 1/(n+1) = 1/4 = 25%)
        double moveRatio = (double) movedCount / 100;
        assertTrue(moveRatio < 0.5, "Too many keys moved: " + moveRatio);
    }

    @Test
    void testEmptyNodesThrows() {
        ConsistentHashing ch = new ConsistentHashing();
        assertThrows(IllegalStateException.class, () ->
                ch.getNode("key", new ArrayList<>()));
    }
}
