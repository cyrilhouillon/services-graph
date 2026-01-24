# Story 1.6: Implement JSON Graph Persistence

Status: done

## Story

As a developer,
I want to save and load the analysis graph as JSON,
So that I can persist results between sessions and share them.

## Acceptance Criteria

1. **Given** A populated Graph object
   **When** I call the `JsonGraphStore.save(graph, path)` method
   **Then** The graph is serialized to a JSON file at the specified path
   **And** The format follows the Cytoscape.js structure (nodes + edges in `elements` wrapper)
   **And** UseCase metadata is included in the output
   **And** GraphMetadata (projectName, analyzedAt, counts) is included

2. **Given** A valid `services-graph.json` file
   **When** I call `JsonGraphStore.load(path)`
   **Then** The original Graph object is reconstructed with all nodes, edges, and use cases
   **And** All internal indexes are properly rebuilt (outgoingEdgesIndex, incomingEdgesIndex, useCaseToNodeIdsIndex)
   **And** GraphMetadata is restored

3. **Given** A path to a non-existent file
   **When** I call `JsonGraphStore.load(path)`
   **Then** An `IOException` is thrown with a clear error message

4. **Given** A path with a non-existent parent directory
   **When** I call `JsonGraphStore.save(graph, path)`
   **Then** The parent directories are created automatically
   **And** The file is saved successfully

5. **Given** A corrupted or invalid JSON file
   **When** I call `JsonGraphStore.load(path)`
   **Then** An `IOException` is thrown with details about the parsing failure

## Tasks / Subtasks

- [x] Task 1: Create GraphStore interface (AC: #1, #2)
  - [x] 1.1 Create `GraphStore` interface in `com.servicesgraph.core.store`
  - [x] 1.2 Define `void save(Graph graph, Path path) throws IOException`
  - [x] 1.3 Define `Graph load(Path path) throws IOException`
  - [x] 1.4 Add Javadoc documenting the contract

- [x] Task 2: Implement JsonGraphStore (AC: #1, #2, #3, #4, #5)
  - [x] 2.1 Create `JsonGraphStore` class implementing `GraphStore`
  - [x] 2.2 Configure ObjectMapper with JavaTimeModule and pretty printing
  - [x] 2.3 Implement `save()` with automatic parent directory creation
  - [x] 2.4 Implement `load()` with proper error handling
  - [x] 2.5 Ensure index rebuilding after deserialization

- [x] Task 3: Handle Graph deserialization challenges (AC: #2)
  - [x] 3.1 Add `@JsonCreator` or default constructor to Graph if needed
  - [x] 3.2 Implement `rebuildIndexes()` method in Graph for post-deserialization
  - [x] 3.3 Ensure Node.useCases Set is mutable after deserialization
  - [x] 3.4 Ensure UseCase.nodeIds Set is mutable after deserialization

- [x] Task 4: Create unit tests (AC: #1, #2, #3, #4, #5)
  - [x] 4.1 Test save creates valid JSON file
  - [x] 4.2 Test load reconstructs Graph correctly (roundtrip)
  - [x] 4.3 Test load throws IOException for non-existent file
  - [x] 4.4 Test save creates parent directories
  - [x] 4.5 Test load throws IOException for corrupted JSON
  - [x] 4.6 Test roundtrip preserves all use cases
  - [x] 4.7 Test roundtrip preserves GraphMetadata
  - [x] 4.8 Test indexes are rebuilt correctly after load

- [x] Task 5: Integration test (AC: #1, #2)
  - [x] 5.1 Analyze a real project, save graph, reload, verify integrity
  - [x] 5.2 Verify JSON format matches Cytoscape.js specification

## Dev Notes

### Architecture Decisions

Per ADR-003 from architecture.md:
- JSON persistence with GraphStore abstraction
- Cytoscape.js format for frontend compatibility
- Jackson for serialization (already configured)

### Existing Infrastructure (CRITICAL - DO NOT DUPLICATE)

**Jackson is already configured in the model classes:**

```java
// Graph.java already has:
@JsonPropertyOrder({"elements", "metadata"})
public class Graph {
    @JsonProperty("elements")
    public Elements getElements() { ... }  // Returns Cytoscape.js format

    @JsonProperty("metadata")
    public GraphMetadata getMetadata() { ... }
}

// Elements wrapper already exists as inner class in Graph.java
// NodeWrapper and EdgeWrapper already exist for Cytoscape.js format
```

**GraphSerializationTest.java already validates the format:**
```java
// Expected output structure:
{
  "elements": {
    "nodes": [{"data": {"id": "...", "label": "...", ...}}, ...],
    "edges": [{"data": {"id": "...", "source": "...", "target": "...", ...}}, ...]
  },
  "metadata": {
    "projectName": "test-project",
    "analyzedAt": "2026-01-23T14:30:00Z",
    "nodeCount": 2,
    "edgeCount": 1,
    "useCaseCount": 1
  }
}
```

### ObjectMapper Configuration Pattern

Use this exact configuration (from existing tests):

```java
private static ObjectMapper createObjectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    return mapper;
}
```

### Deserialization Challenge: Index Rebuilding

**Problem:** Graph has internal indexes that won't be populated by Jackson:
- `outgoingEdgesIndex` (Map<String, List<Edge>>)
- `incomingEdgesIndex` (Map<String, List<Edge>>)
- `useCaseToNodeIdsIndex` (Map<String, Set<String>>)

**Solution:** Add a `rebuildIndexes()` method to Graph and call it after deserialization:

```java
// In Graph.java - ADD THIS METHOD
public void rebuildIndexes() {
    outgoingEdgesIndex.clear();
    incomingEdgesIndex.clear();
    useCaseToNodeIdsIndex.clear();

    for (Edge edge : edges) {
        outgoingEdgesIndex.computeIfAbsent(edge.getSource(), k -> new ArrayList<>()).add(edge);
        incomingEdgesIndex.computeIfAbsent(edge.getTarget(), k -> new ArrayList<>()).add(edge);
    }

    for (Node node : nodes.values()) {
        for (String useCaseName : node.getUseCases()) {
            useCaseToNodeIdsIndex.computeIfAbsent(useCaseName, k -> new HashSet<>()).add(node.getId());
        }
    }
}
```

### Deserialization Challenge: JSON Structure Mismatch

**Problem:** The serialized format uses `elements.nodes[].data` wrapper, but Graph stores nodes directly.

**Solution Options:**
1. **Custom deserializer** - More complex but clean separation
2. **DTO pattern** - Create `GraphDto` that matches JSON structure, convert to Graph
3. **@JsonCreator with unwrapping** - Add factory method to Graph

**Recommended: DTO Pattern** (simplest for this case):

```java
// Internal DTO class in JsonGraphStore
private static class GraphDto {
    public Elements elements;
    public GraphMetadata metadata;

    public static class Elements {
        public List<NodeWrapper> nodes;
        public List<EdgeWrapper> edges;
    }

    public static class NodeWrapper {
        public Node data;
    }

    public static class EdgeWrapper {
        public Edge data;
    }
}
```

### GraphStore Interface Design

```java
package com.servicesgraph.core.store;

import com.servicesgraph.core.model.Graph;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Abstraction for graph persistence operations.
 * Implementations handle serialization/deserialization to various formats.
 */
public interface GraphStore {

    /**
     * Saves the graph to the specified path.
     * Creates parent directories if they don't exist.
     *
     * @param graph the graph to save
     * @param path the file path to save to
     * @throws IOException if saving fails
     * @throws NullPointerException if graph or path is null
     */
    void save(Graph graph, Path path) throws IOException;

    /**
     * Loads a graph from the specified path.
     *
     * @param path the file path to load from
     * @return the loaded graph with all indexes rebuilt
     * @throws IOException if loading fails or file doesn't exist
     * @throws NullPointerException if path is null
     */
    Graph load(Path path) throws IOException;
}
```

### JsonGraphStore Implementation Skeleton

```java
package com.servicesgraph.core.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.servicesgraph.core.model.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public class JsonGraphStore implements GraphStore {

    private final ObjectMapper objectMapper;

    public JsonGraphStore() {
        this.objectMapper = createObjectMapper();
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Override
    public void save(Graph graph, Path path) throws IOException {
        Objects.requireNonNull(graph, "graph must not be null");
        Objects.requireNonNull(path, "path must not be null");

        // Create parent directories if needed
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        // Write with pretty printing
        objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(path.toFile(), graph);
    }

    @Override
    public Graph load(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");

        if (!Files.exists(path)) {
            throw new IOException("Graph file not found: " + path);
        }

        // Read and convert from DTO
        GraphDto dto = objectMapper.readValue(path.toFile(), GraphDto.class);
        Graph graph = convertToGraph(dto);
        graph.rebuildIndexes();

        return graph;
    }

    private Graph convertToGraph(GraphDto dto) {
        Graph graph = new Graph();

        // Set metadata
        if (dto.metadata != null) {
            graph.setMetadata(dto.metadata);
        }

        // Add nodes (unwrap from data wrapper)
        if (dto.elements != null && dto.elements.nodes != null) {
            for (GraphDto.NodeWrapper wrapper : dto.elements.nodes) {
                if (wrapper.data != null) {
                    graph.addNode(wrapper.data);
                }
            }
        }

        // Add edges (unwrap from data wrapper)
        if (dto.elements != null && dto.elements.edges != null) {
            for (GraphDto.EdgeWrapper wrapper : dto.elements.edges) {
                if (wrapper.data != null) {
                    graph.addEdge(wrapper.data);
                }
            }
        }

        // Rebuild use cases from node annotations
        // (UseCases are derived from nodes, not stored separately)
        rebuildUseCases(graph);

        return graph;
    }

    private void rebuildUseCases(Graph graph) {
        for (Node node : graph.getNodes()) {
            for (String useCaseName : node.getUseCases()) {
                UseCase useCase = graph.getUseCase(useCaseName)
                    .orElseGet(() -> {
                        UseCase uc = new UseCase(useCaseName);
                        graph.addUseCase(uc);
                        return uc;
                    });
                useCase.addNodeId(node.getId());
            }
        }
    }

    // Internal DTO for JSON deserialization
    private static class GraphDto {
        public Elements elements;
        public GraphMetadata metadata;

        public static class Elements {
            public java.util.List<NodeWrapper> nodes;
            public java.util.List<EdgeWrapper> edges;
        }

        public static class NodeWrapper {
            public Node data;
        }

        public static class EdgeWrapper {
            public Edge data;
        }
    }
}
```

### Graph.java Modifications Required

**Add these to Graph.java:**

```java
// 1. Add setter for metadata (for deserialization)
public void setMetadata(GraphMetadata metadata) {
    this.metadata = metadata;
}

// 2. Add rebuildIndexes() method
public void rebuildIndexes() {
    outgoingEdgesIndex.clear();
    incomingEdgesIndex.clear();
    useCaseToNodeIdsIndex.clear();

    for (Edge edge : edges) {
        outgoingEdgesIndex.computeIfAbsent(edge.getSource(), k -> new ArrayList<>()).add(edge);
        incomingEdgesIndex.computeIfAbsent(edge.getTarget(), k -> new ArrayList<>()).add(edge);
    }

    for (Node node : nodes.values()) {
        for (String useCaseName : node.getUseCases()) {
            useCaseToNodeIdsIndex.computeIfAbsent(useCaseName, k -> new HashSet<>()).add(node.getId());
        }
    }
}
```

### Node.java Modifications Required

Ensure Node can be deserialized by Jackson. Check if default constructor exists or add `@JsonCreator`:

```java
// If no default constructor exists, add:
@JsonCreator
public Node(
    @JsonProperty("id") String id,
    @JsonProperty("label") String label,
    @JsonProperty("className") String className,
    @JsonProperty("methodName") String methodName,
    @JsonProperty("methodDescriptor") String methodDescriptor,
    @JsonProperty("type") NodeType type
) {
    // ... initialization
}
```

### Edge.java Modifications Required

Same pattern as Node - ensure Jackson can deserialize:

```java
@JsonCreator
public Edge(
    @JsonProperty("id") String id,
    @JsonProperty("source") String source,
    @JsonProperty("target") String target,
    @JsonProperty("label") String label,
    @JsonProperty("callType") String callType
) {
    // ... initialization
}
```

### Project Structure Notes

Files to create/modify:
```
services-graph-core/src/main/java/com/servicesgraph/core/
├── store/
│   ├── GraphStore.java          # NEW: Interface
│   └── JsonGraphStore.java      # NEW: Implementation
└── model/
    └── Graph.java               # MODIFY: Add setMetadata(), rebuildIndexes()

services-graph-core/src/test/java/com/servicesgraph/core/
└── store/
    └── JsonGraphStoreTest.java  # NEW: Unit tests
```

### Previous Story Intelligence

**From Story 1.5 (UseCase Annotations):**
- UseCase objects are created from Node annotations
- `graph.getUseCase(name)` returns `Optional<UseCase>`
- `graph.addUseCase(useCase)` registers new use case
- Node.getUseCases() returns Set<String> of use case names

**From Story 1.4 (Bytecode Analysis):**
- BytecodeAnalyzer produces AnalysisResult containing Graph
- Graph is populated with nodes, edges, and use cases during analysis

**From Story 1.3 (Graph Domain Model):**
- Graph has internal indexes for efficient queries
- Indexes are populated during addNode/addEdge operations
- Need to rebuild indexes after deserialization

### Technology Versions

| Technology | Version |
|------------|---------|
| JDK | 21 LTS |
| Jackson | 2.15+ (via Spring Boot BOM) |
| JavaTimeModule | jackson-datatype-jsr310 |
| JUnit | 5.10.1 |
| AssertJ | 3.24.2 |

### Anti-Patterns to AVOID

1. **DO NOT serialize/deserialize internal indexes** - They are transient/computed
2. **DO NOT forget to call rebuildIndexes()** after loading
3. **DO NOT use raw Jackson without JavaTimeModule** - Instant won't serialize correctly
4. **DO NOT create files without checking/creating parent directories**
5. **DO NOT return mutable internal collections** - Always use unmodifiable wrappers
6. **DO NOT swallow IOExceptions** - Let them propagate with meaningful messages
7. **DO NOT duplicate ObjectMapper instances** - Create once, reuse

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Empty graph (no nodes/edges) | Valid - save/load empty JSON structure |
| Graph with no use cases | Valid - useCases array is empty |
| Non-existent parent directory | Create directories automatically |
| File already exists | Overwrite without warning |
| Invalid JSON content | Throw IOException with parse error details |
| Missing required fields | Jackson throws, wrap in IOException |
| Unicode in use case names | Handled by Jackson (UTF-8 default) |

### Verification Commands

```bash
# Run tests for this story
mvn test -pl services-graph-core -Dtest="JsonGraphStoreTest"

# Run all store tests
mvn test -pl services-graph-core -Dtest="*StoreTest"

# Run full test suite
mvn test -pl services-graph-core

# Full build
mvn clean install
```

### Default Output Filename

Per PRD and architecture, the default filename is: `services-graph.json`

This will be used by the CLI in Story 1.7 but JsonGraphStore should accept any path.

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 1.6]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-003]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Edge.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/UseCase.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java]
- [Source: services-graph-core/src/test/java/com/servicesgraph/core/model/GraphSerializationTest.java]
- [Source: _bmad-output/implementation-artifacts/1-5-read-usecase-annotations-from-bytecode.md]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- All 28 new tests pass (24 unit + 4 integration)
- Total test count: 195 tests across project (189 core + 6 annotations)
- Full build: SUCCESS

### Completion Notes List

- Created `GraphStore` interface with complete Javadoc documenting save/load contract
- Implemented `JsonGraphStore` using DTO pattern for Cytoscape.js JSON deserialization
- Added `@JsonCreator` constructors to `Node` and `Edge` for Jackson deserialization
- Added `rebuildIndexes()` method to `Graph` for post-deserialization index reconstruction
- Added `addNodeInternal()` and `addEdgeInternal()` methods to `Graph` for validation-free loading
- Moved `jackson-datatype-jsr310` from test scope to compile scope in pom.xml
- UseCase objects are rebuilt from node annotations during load (not stored separately in JSON)
- Implementation follows existing Jackson serialization patterns from GraphSerializationTest

### File List

**New Files:**
- services-graph-core/src/main/java/com/servicesgraph/core/store/GraphStore.java
- services-graph-core/src/main/java/com/servicesgraph/core/store/JsonGraphStore.java
- services-graph-core/src/test/java/com/servicesgraph/core/store/JsonGraphStoreTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/store/JsonGraphStoreIntegrationTest.java

**Modified Files:**
- services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java (added rebuildIndexes(), addNodeInternal(), addEdgeInternal(), getUseCasesForJson())
- services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java (added @JsonCreator constructor)
- services-graph-core/src/main/java/com/servicesgraph/core/model/Edge.java (added @JsonCreator constructor)
- services-graph-core/src/main/java/com/servicesgraph/core/model/UseCase.java (added @JsonCreator constructor, nodeIds serialization)
- services-graph-core/pom.xml (moved jackson-datatype-jsr310 to compile scope)

### Code Review Fixes Applied

**HIGH-1 & HIGH-3: UseCase metadata now included in JSON**
- Added `useCases` array to JSON output with full UseCase objects
- entryPointId, name, and nodeIds are now preserved in roundtrip
- Added @JsonCreator to UseCase for proper deserialization
- Added test: `should_preserve_usecase_entryPointId_in_roundtrip`
- Added test: `should_include_usecases_in_json_output`

**HIGH-2: Integration tests now use explicit skip**
- Replaced silent `return;` with `Assumptions.assumeTrue()` in all 4 places
- Tests now show as "skipped" in CI/CD if prerequisites missing

**MEDIUM-1: Thread-safety documentation clarified**
- Updated Javadoc to explain ObjectMapper behavior with file handles

**MEDIUM-3: Unicode test added**
- Added test: `should_handle_unicode_in_usecase_names`
- Verifies French, Chinese, and emoji characters in use case names

**Not Fixed (documented for future):**
- MEDIUM-2: DTO public fields - acceptable for internal classes
- MEDIUM-4: addNodeInternal() public - documented in Javadoc as internal API
- LOW-1 & LOW-2: Minor issues, not critical

