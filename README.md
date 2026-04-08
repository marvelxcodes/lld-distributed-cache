# Distributed Cache System

A flexible, extensible distributed cache system with pluggable distribution strategies and eviction policies.

## Architecture

### Class Diagram

```
<<interface>>                     <<interface>>                  <<interface>>
DistributionStrategy              EvictionPolicy                 Database
+getNode(key, nodes)              +onAccess(entry)               +get(key) -> value
+addNode(node)                    +onPut(entry, cap)             +put(key, value)
+removeNode(node)                 +evictCandidate()

        │                               │                           ▲
   ┌────┴─────┐                  ┌──────┴──────┐             ┌──────┴──────┐
   │          │                  │      │      │             │             │
ModuloDist  ConsistentHash     LRU    MRU    LFU          MockDB

<<class>> CacheNode
-id: String
-capacity: int
-storage: Map<String, CacheEntry>
-evictionPolicy: EvictionPolicy
+get(key) -> Optional<Value>
+put(key, value) -> void

<<class>> DistributedCache
-nodes: List<CacheNode>
-distributionStrategy: DistributionStrategy
-database: Database
+get(key) -> Optional<Value>
+put(key, value) -> void
+addNode(node) -> void
+removeNode(nodeId) -> void
```

## Design Principles

1. **Strategy Pattern**: Distribution and eviction are pluggable via interfaces
2. **Single Responsibility**: Each class has one clear purpose
3. **Open/Closed**: New strategies can be added without modifying existing code
4. **Dependency Injection**: Dependencies are injected via constructor
5. **Thread Safety**: CacheNode uses `ConcurrentHashMap` for concurrent access

## How It Works

### Data Distribution
- Keys are routed to cache nodes using a `DistributionStrategy`
- **ModuloDistribution**: `hash(key) % numNodes` — simple, deterministic, but requires full rebalancing when nodes change
- **ConsistentHashing**: Maps nodes and keys to a hash ring with virtual nodes — minimizes redistribution when nodes are added/removed
- **Extensibility**: Implement `DistributionStrategy` interface to add new strategies (e.g., range-based, weighted)

### Cache Miss Handling (Cache-Aside Pattern)
```
get(key):
  1. Use DistributionStrategy to find target node
  2. Check if key exists in target node
  3. If HIT: return cached value
  4. If MISS:
     a. Fetch from Database
     b. If found in DB: store in cache node
     c. Return value (or empty if not in DB)
```

### Eviction
- Each `CacheNode` has a bounded capacity
- When a node is full and a new key is added, the `EvictionPolicy` selects a victim
- **LRU**: Evicts least recently accessed entry (default)
- **MRU**: Evicts most recently accessed entry
- **LFU**: Evicts least frequently accessed entry (ties broken by age)
- **Extensibility**: Implement `EvictionPolicy` interface to add new policies (e.g., TTL, Random, ARC)

### Extensibility Examples

```java
// Add a custom distribution strategy
public class WeightedDistribution implements DistributionStrategy {
    private final Map<CacheNode, Integer> weights;
    // ... implementation
}

// Add a custom eviction policy
public class TTLPolicy implements EvictionPolicy {
    private final long ttlMillis;
    // ... implementation
}

// Use them
DistributedCache cache = new DistributedCache(
    3, 100,
    new WeightedDistribution(),
    new TTLPolicy(5000),
    database
);
```

## Usage

```java
// Create database
Database db = new MockDatabase();

// Create distribution strategy
DistributionStrategy strategy = new ModuloDistribution();

// Create eviction policy
EvictionPolicy eviction = new LRUPolicy();

// Create distributed cache with 3 nodes, capacity 100 each
DistributedCache cache = new DistributedCache(3, 100, strategy, eviction, db);

// Operations
cache.put("user:1", "Alice");
String value = (String) cache.get("user:1").orElse("NOT FOUND");  // Returns "Alice"

// Scale out
CacheNode newNode = new CacheNode("node-3", 100, eviction);
cache.addNode(newNode);
```

## Project Structure

```
src/
├── main/java/com/cache/
│   ├── strategy/
│   │   ├── DistributionStrategy.java      # Interface
│   │   ├── ModuloDistribution.java        # Modulo-based routing
│   │   └── ConsistentHashing.java         # Consistent hash ring
│   ├── eviction/
│   │   ├── EvictionPolicy.java            # Interface
│   │   ├── LRUPolicy.java                 # Least Recently Used
│   │   ├── MRUPolicy.java                 # Most Recently Used
│   │   └── LFUPolicy.java                 # Least Frequently Used
│   ├── database/
│   │   ├── Database.java                  # Interface
│   │   └── MockDatabase.java              # In-memory implementation
│   ├── node/
│   │   ├── CacheNode.java                 # Single cache node
│   │   └── CacheEntry.java                # Entry with metadata
│   ├── DistributedCache.java              # Orchestrator
│   └── Main.java                          # Demo
└── test/java/com/cache/
    ├── strategy/
    │   ├── ModuloDistributionTest.java
    │   └── ConsistentHashingTest.java
    ├── eviction/
    │   ├── LRUPolicyTest.java
    │   └── LFUPolicyTest.java
    ├── node/
    │   └── CacheNodeTest.java
    └── DistributedCacheTest.java
```

## Build & Test

```bash
gradle test        # Run all tests (53 tests)
gradle build       # Compile and test
java -cp build/classes/java/main com.cache.Main  # Run demo
```

## Test Results

```
53 tests completed, 0 failures
- CacheNodeTest: 13 tests
- LRUPolicyTest: 7 tests
- LFUPolicyTest: 4 tests
- ModuloDistributionTest: 7 tests
- ConsistentHashingTest: 6 tests
- DistributedCacheTest: 16 tests
```
