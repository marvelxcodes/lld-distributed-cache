package com.cache.node;

import com.cache.eviction.LRUPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CacheNodeTest {

    private CacheNode node;

    @BeforeEach
    void setUp() {
        node = new CacheNode("test-node", 3, new LRUPolicy());
    }

    @Test
    void testPutAndGet() {
        node.put("key1", "value1");
        assertEquals(Optional.of("value1"), node.get("key1"));
    }

    @Test
    void testGetMissingKey() {
        assertEquals(Optional.empty(), node.get("nonexistent"));
    }

    @Test
    void testContainsKey() {
        node.put("key1", "value1");
        assertTrue(node.containsKey("key1"));
        assertFalse(node.containsKey("key2"));
    }

    @Test
    void testSize() {
        assertEquals(0, node.size());
        node.put("key1", "value1");
        assertEquals(1, node.size());
        node.put("key2", "value2");
        assertEquals(2, node.size());
    }

    @Test
    void testUpdateExistingKey() {
        node.put("key1", "value1");
        node.put("key1", "updated");
        assertEquals(Optional.of("updated"), node.get("key1"));
        assertEquals(1, node.size());
    }

    @Test
    void testEvictionWhenFull() {
        node.put("key1", "value1");
        node.put("key2", "value2");
        node.put("key3", "value3");
        assertEquals(3, node.size());

        // Adding 4th should evict LRU (key1)
        node.put("key4", "value4");
        assertEquals(3, node.size());
        assertEquals(Optional.empty(), node.get("key1"));
        assertTrue(node.containsKey("key2"));
        assertTrue(node.containsKey("key3"));
        assertTrue(node.containsKey("key4"));
    }

    @Test
    void testLRUEvictionOrder() {
        node.put("a", 1);
        node.put("b", 2);
        node.put("c", 3);

        // Access "a" to make it recently used
        node.get("a");

        // Add new entry - should evict "b" (least recently used)
        node.put("d", 4);
        assertEquals(Optional.empty(), node.get("b"));
        assertEquals(Optional.of(1), node.get("a"));
        assertEquals(Optional.of(3), node.get("c"));
        assertEquals(Optional.of(4), node.get("d"));
    }

    @Test
    void testRemove() {
        node.put("key1", "value1");
        assertTrue(node.remove("key1"));
        assertFalse(node.containsKey("key1"));
        assertFalse(node.remove("nonexistent"));
    }

    @Test
    void testClear() {
        node.put("key1", "value1");
        node.put("key2", "value2");
        node.clear();
        assertEquals(0, node.size());
        assertEquals(Optional.empty(), node.get("key1"));
    }

    @Test
    void testConstructorValidation() {
        assertThrows(IllegalArgumentException.class, () ->
                new CacheNode("node", 0, new LRUPolicy()));
        assertThrows(NullPointerException.class, () ->
                new CacheNode(null, 10, new LRUPolicy()));
        assertThrows(NullPointerException.class, () ->
                new CacheNode("node", 10, null));
    }

    @Test
    void testNullKeyOrValue() {
        assertThrows(NullPointerException.class, () -> node.put(null, "value"));
        assertThrows(NullPointerException.class, () -> node.put("key", null));
        assertThrows(NullPointerException.class, () -> node.get(null));
    }

    @Test
    void testGetStorageReturnsUnmodifiableView() {
        node.put("key1", "value1");
        var storage = node.getStorage();
        assertThrows(UnsupportedOperationException.class, () ->
                storage.put("key2", new CacheEntry("key2", "value2")));
    }

    @Test
    void testToString() {
        node.put("key1", "value1");
        String result = node.toString();
        assertTrue(result.contains("test-node"));
        assertTrue(result.contains("1/3"));
    }
}
