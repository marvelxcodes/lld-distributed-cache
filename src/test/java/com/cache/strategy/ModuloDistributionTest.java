package com.cache.strategy;

import com.cache.eviction.LRUPolicy;
import com.cache.node.CacheNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModuloDistributionTest {

    private ModuloDistribution strategy;
    private List<CacheNode> nodes;

    @BeforeEach
    void setUp() {
        strategy = new ModuloDistribution();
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
    void testDifferentKeysMayRouteToDifferentNodes() {
        CacheNode nodeA = strategy.getNode("user:1", nodes);
        CacheNode nodeB = strategy.getNode("user:2", nodes);
        // May or may not be same node - just verify no exception
        assertNotNull(nodeA);
        assertNotNull(nodeB);
    }

    @Test
    void testAllNodesAreReachable() {
        // Try many keys to ensure all nodes are reachable
        boolean[] nodeReached = new boolean[nodes.size()];
        for (int i = 0; i < 1000; i++) {
            CacheNode node = strategy.getNode("key-" + i, nodes);
            int index = nodes.indexOf(node);
            assertTrue(index >= 0);
            nodeReached[index] = true;
        }
        // Verify all nodes were reached
        for (int i = 0; i < nodes.size(); i++) {
            assertTrue(nodeReached[i], "Node " + i + " was never reached");
        }
    }

    @Test
    void testEmptyNodesThrows() {
        assertThrows(IllegalStateException.class, () ->
                strategy.getNode("key", new ArrayList<>()));
    }

    @Test
    void testNullKeyThrows() {
        assertThrows(NullPointerException.class, () ->
                strategy.getNode(null, nodes));
    }

    @Test
    void testNullNodesThrows() {
        assertThrows(NullPointerException.class, () ->
                strategy.getNode("key", null));
    }

    @Test
    void testSingleNode() {
        List<CacheNode> singleNode = List.of(
                new CacheNode("solo", 100, new LRUPolicy()));
        assertSame(singleNode.get(0), strategy.getNode("anykey", singleNode));
    }
}
