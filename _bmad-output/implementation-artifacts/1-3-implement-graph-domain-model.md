# Story 1.3: Implement Graph Domain Model

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want a well-defined graph data model,
So that the analysis results can be stored and queried consistently.

## Acceptance Criteria

1. **Given** The core module is initialized
   **When** I create a Graph object
   **Then** I can add Node objects representing methods
   **And** I can add Edge objects representing call relationships
   **And** I can associate UseCase metadata with nodes
   **And** The model supports method-level granularity (class.method)

2. **Given** A populated Graph object
   **When** I serialize it to JSON
   **Then** The output follows Cytoscape.js format with "elements" containing "nodes" and "edges"
   **And** Each node has "data" with id, label, and metadata fields
   **And** Each edge has "data" with id, source, and target fields

3. **Given** A Graph with nodes associated to use cases
   **When** I query the graph for nodes by use case
   **Then** I can retrieve all nodes belonging to that use case
   **And** I can identify nodes belonging to multiple use cases

4. **Given** A Graph with multiple nodes and edges
   **When** I query the graph
   **Then** I can retrieve a node by its ID
   **And** I can retrieve all outgoing edges from a node
   **And** I can retrieve all incoming edges to a node

## Tasks / Subtasks

- [x] Task 1: Create Node model class (AC: #1, #2)
  - [x] 1.1 Create `Node.java` in `com.servicesgraph.core.model` package
  - [x] 1.2 Define required fields: `id` (String), `label` (String), `className` (String), `methodName` (String), `methodDescriptor` (String)
  - [x] 1.3 Define optional fields: `sourceFile` (String), `lineNumber` (Integer), `useCases` (Set<String>)
  - [x] 1.4 Add `NodeType` enum: `METHOD`, `ENTRY_POINT`, `OUTPUT_POINT`
  - [x] 1.5 Add static factory method `createId(className, methodName, methodDescriptor)` to build unique IDs
  - [x] 1.6 Add method `toHumanReadableLabel()` to convert descriptor to readable form (e.g., "OrderService.process(Order)")
  - [x] 1.7 Implement Jackson annotations for Cytoscape.js "data" format
  - [x] 1.8 Implement `equals()`, `hashCode()` based on `id`
  - [x] 1.9 Add comprehensive Javadoc

- [x] Task 2: Create Edge model class (AC: #1, #2)
  - [x] 2.1 Create `Edge.java` in `com.servicesgraph.core.model` package
  - [x] 2.2 Define required fields: `id` (String), `source` (String), `target` (String)
  - [x] 2.3 Define optional fields: `label` (String), `callType` (String - e.g., INVOKE_VIRTUAL, INVOKE_STATIC)
  - [x] 2.4 Implement Jackson annotations for Cytoscape.js "data" format
  - [x] 2.5 Implement `equals()`, `hashCode()` based on `id`
  - [x] 2.6 Add comprehensive Javadoc

- [x] Task 3: Create UseCase model class (AC: #1, #3)
  - [x] 3.1 Create `UseCase.java` in `com.servicesgraph.core.model` package
  - [x] 3.2 Define fields: `id` (String), `name` (String), `entryPointId` (String), `nodeIds` (Set<String>)
  - [x] 3.3 Add methods to compute node count
  - [x] 3.4 Add comprehensive Javadoc

- [x] Task 4: Create Graph container class (AC: #1, #2, #3, #4)
  - [x] 4.1 Create `Graph.java` in `com.servicesgraph.core.model` package
  - [x] 4.2 Define collections: `nodes` (Map<String, Node>), `edges` (List<Edge>), `useCases` (Map<String, UseCase>)
  - [x] 4.3 Implement `addNode(Node)` with duplicate detection
  - [x] 4.4 Implement `addEdge(Edge)` with source/target validation
  - [x] 4.5 Implement `getNode(String id)` returning Optional<Node>
  - [x] 4.6 Implement `getOutgoingEdges(String nodeId)` returning List<Edge>
  - [x] 4.7 Implement `getIncomingEdges(String nodeId)` returning List<Edge>
  - [x] 4.8 Implement `getNodesByUseCase(String useCaseId)` returning Set<Node>
  - [x] 4.9 Implement Jackson annotations for Cytoscape.js format
  - [x] 4.10 Add comprehensive Javadoc

- [x] Task 5: Create GraphMetadata class (AC: #2)
  - [x] 5.1 Create `GraphMetadata.java` in `com.servicesgraph.core.model` package
  - [x] 5.2 Define fields: `projectName`, `analyzedAt` (Instant), `nodeCount`, `edgeCount`, `useCaseCount`
  - [x] 5.3 Add methods to compute counts from Graph

- [x] Task 6: Create unit tests (AC: #1, #2, #3, #4)
  - [x] 6.1 Create `NodeTest.java` with tests for equals, hashCode, and field access
  - [x] 6.2 Create `EdgeTest.java` with tests for equals, hashCode, and field access
  - [x] 6.3 Create `GraphTest.java` with tests for:
    - [x] Adding nodes and edges
    - [x] Retrieving nodes by ID
    - [x] Retrieving outgoing/incoming edges
    - [x] Querying nodes by use case
    - [x] Detecting duplicate nodes
    - [x] Validating edge source/target exist

- [x] Task 7: Validate JSON serialization format (AC: #2)
  - [x] 7.1 Create `GraphSerializationTest.java` to verify Cytoscape.js format
  - [x] 7.2 Test that Graph serializes to `{"elements": {"nodes": [...], "edges": [...]}, "metadata": {...}}`
  - [x] 7.3 Test that Node serializes with "data" wrapper: `{"data": {"id": "...", "label": "..."}}`
  - [x] 7.4 Test that Edge serializes with "data" wrapper: `{"data": {"source": "...", "target": "..."}}`

## Dev Notes

### Domain Model Design (ADR-013, ADR-014)

The graph domain model is the foundation for all services-graph functionality. It follows a **hybrid model** (ADR-013) with flat graph structure for Cytoscape.js compatibility and hierarchical metadata for navigation.

**Key Design Decisions:**
- **Method-level granularity** (ADR-014): Nodes represent methods, not classes
- **Cytoscape.js format** (ADR-016): JSON output must be directly consumable by Cytoscape.js
- **Immutable-friendly**: Prefer final fields and builders where appropriate
- **No Spring dependency**: Core module must remain Spring-independent

### Cytoscape.js JSON Format (CRITICAL - ADR-016)

The Graph MUST serialize to this exact format:

```json
{
  "elements": {
    "nodes": [
      {
        "data": {
          "id": "com.example.OrderController.createOrder(Lcom/example/OrderRequest;)Lcom/example/Order;",
          "label": "OrderController.createOrder(OrderRequest)",
          "className": "com.example.OrderController",
          "methodName": "createOrder",
          "methodDescriptor": "(Lcom/example/OrderRequest;)Lcom/example/Order;",
          "type": "ENTRY_POINT",
          "useCases": ["OrderCreation"]
        }
      }
    ],
    "edges": [
      {
        "data": {
          "id": "e1",
          "source": "com.example.OrderController.createOrder(Lcom/example/OrderRequest;)Lcom/example/Order;",
          "target": "com.example.OrderService.processOrder(Lcom/example/Order;)V"
        }
      }
    ]
  },
  "metadata": {
    "projectName": "my-project",
    "analyzedAt": "2026-01-23T14:30:00Z",
    "nodeCount": 42,
    "edgeCount": 67,
    "useCaseCount": 5
  }
}
```

### Node ID Convention (CRITICAL - Method Overloading)

Node IDs MUST include the **method descriptor** to uniquely identify overloaded methods.

**Format:** `fully.qualified.ClassName.methodName(parameterDescriptor)returnDescriptor`

This follows the JVM internal format used by ASM:
- `(Ljava/lang/String;I)V` = `void method(String, int)`
- `()V` = `void method()`
- `(Lcom/example/Order;)Lcom/example/Order;` = `Order method(Order)`

**Examples:**
- `com.example.OrderService.process(Lcom/example/Order;)V` - `void process(Order)`
- `com.example.OrderService.process(Lcom/example/Order;Lcom/example/Customer;)V` - `void process(Order, Customer)`
- `com.example.OrderController.createOrder()Lcom/example/Order;` - `Order createOrder()`
- `com.example.OrderService.<init>()V` - Constructor with no args
- `com.example.OrderService.<init>(Lcom/example/Config;)V` - Constructor with Config param

**Why JVM descriptor format?**
- ASM provides this directly during bytecode analysis
- Unambiguous - no parsing issues with generic types or arrays
- Consistent with how bytecode stores method references

**Node fields should include:**
- `id`: Full unique identifier (class + method + descriptor)
- `className`: `com.example.OrderService`
- `methodName`: `process`
- `methodDescriptor`: `(Lcom/example/Order;)V`
- `label`: Human-readable form for UI: `OrderService.process(Order)`

### Previous Story Intelligence

**From Story 1.1 (Maven Multi-Module):**
- Package structure already created: `com.servicesgraph.core.model/` exists with `package-info.java`
- JDK 21, Jackson, JUnit 5, AssertJ already in `services-graph-core/pom.xml`
- Build verified working: `mvn clean install` succeeds

**From Story 1.2 (@UseCase Annotation):**
- `@UseCase` annotation is complete with `@Repeatable` support
- UseCase model in this story should reference the use case NAME (String), not the annotation
- Test pattern: `should_<expected>_when_<condition>()`

**Git commit pattern observed:**
```
[story] X.Y: Story Title
[dev] X.Y: Story Title
[review] X.Y: Story Title
```

### Technology Versions (from project-context.md)

| Technology | Version | Usage |
|------------|---------|-------|
| JDK | 21 LTS | Records, pattern matching available |
| Jackson | via Spring Boot BOM | JSON serialization |
| JUnit | 5.10+ | Testing |
| AssertJ | 3.24+ | Fluent assertions |

### Implementation Patterns

**Naming Conventions (project-context.md):**
- Classes: `PascalCase` → `Node`, `Edge`, `Graph`
- Methods: `camelCase` → `addNode()`, `getOutgoingEdges()`
- Constants: `UPPER_SNAKE_CASE` → `NodeType.ENTRY_POINT`
- JSON fields: `camelCase` → `"useCases"`, `"nodeCount"`

**Test Naming:**
```java
@Test
void should_add_node_when_node_is_valid() { }

@Test
void should_throw_when_edge_source_not_found() { }
```

**Jackson Annotations Pattern:**

```java
@JsonPropertyOrder({"elements", "metadata"})
public class Graph {
    @JsonProperty("elements")
    public Elements getElements() {
        return new Elements(nodes.values(), edges);
    }
}

// Nested wrapper for Cytoscape format
public record Elements(
    @JsonProperty("nodes") Collection<NodeWrapper> nodes,
    @JsonProperty("edges") Collection<EdgeWrapper> edges
) {}

public record NodeWrapper(@JsonProperty("data") Node data) {}
public record EdgeWrapper(@JsonProperty("data") Edge data) {}
```

### Anti-Patterns to AVOID

1. **Do NOT use snake_case** for Java fields or JSON → use camelCase everywhere
2. **Do NOT create circular dependencies** between model classes
3. **Do NOT add Spring annotations** to core model classes
4. **Do NOT use Lombok** - stick to plain Java (records are OK for immutable classes)
5. **Do NOT create mutable collections** - prefer unmodifiable views for getters
6. **Do NOT skip the "data" wrapper** - Cytoscape.js requires nodes/edges wrapped in "data"
7. **Do NOT use Hungarian notation** (e.g., `nodeId` is fine, `sNodeId` is wrong)

### Edge Cases to Handle

- **Duplicate node IDs**: Reject with clear error message
- **Edge referencing non-existent nodes**: Reject with clear error message (or warn and skip)
- **Empty use case name**: Store as-is (empty string is valid)
- **Null fields**: Use Optional or @Nullable annotations, document behavior
- **Method overloads**: HANDLED - methodDescriptor in ID uniquely identifies each overload
- **Synthetic methods**: May have names like `lambda$0` or `access$000` - include them with appropriate label
- **Bridge methods**: Generated by compiler for generics - consider flagging or filtering

### Files to Create

```
services-graph-core/
└── src/
    ├── main/java/com/servicesgraph/core/model/
    │   ├── Node.java           # NEW
    │   ├── NodeType.java       # NEW (enum)
    │   ├── Edge.java           # NEW
    │   ├── UseCase.java        # NEW
    │   ├── Graph.java          # NEW
    │   ├── GraphMetadata.java  # NEW
    │   └── package-info.java   # EXISTING - update Javadoc
    └── test/java/com/servicesgraph/core/model/
        ├── NodeTest.java               # NEW
        ├── EdgeTest.java               # NEW
        ├── GraphTest.java              # NEW
        └── GraphSerializationTest.java # NEW
```

### Verification Commands

```bash
# Build and test
mvn clean test -pl services-graph-core

# Verify tests pass
mvn test -pl services-graph-core -Dtest="*Test"

# Full build (verify no regressions)
mvn clean install
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 1.3] - Story definition
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-013] - Hybrid graph model
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-014] - Method-level granularity
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016] - REST with Cytoscape.js format
- [Source: _bmad-output/project-context.md#Java Rules] - Naming conventions
- [Source: _bmad-output/project-context.md#API & JSON Rules] - JSON field naming
- [Source: _bmad-output/implementation-artifacts/1-1-*.md] - Story 1.1 learnings
- [Source: _bmad-output/implementation-artifacts/1-2-*.md] - Story 1.2 learnings

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A - Clean implementation with no issues.

### Completion Notes List

1. **Task 1 Complete**: Created `Node.java` and `NodeType.java` enum with all required fields and methods:
   - Node ID includes methodDescriptor for unique identification of overloaded methods
   - `createId()` static factory method builds unique IDs
   - `createHumanReadableLabel()` converts JVM descriptors to readable form (e.g., "(Ljava/lang/String;I)V" → "String, int")
   - Handles all primitive types, object types, and arrays in descriptors
   - Builder pattern for convenient construction
   - Jackson annotations for Cytoscape.js JSON format
   - Unmodifiable set for useCases getter

2. **Task 2 Complete**: Created `Edge.java` with:
   - Required fields: id, source, target
   - Optional fields: label, callType (for JVM invoke instructions)
   - `createId()` generates deterministic IDs from source/target pair
   - Builder pattern for construction

3. **Task 3 Complete**: Created `UseCase.java` with:
   - Fields: id, name, entryPointId, nodeIds
   - `getNodeCount()` computed property
   - Unmodifiable set for nodeIds getter

4. **Task 4 Complete**: Created `Graph.java` as the main container with:
   - Collections: nodes (Map), edges (List), useCases (Map)
   - Edge indexes for O(1) incoming/outgoing lookups
   - Duplicate node detection with clear error message
   - Edge validation (source/target must exist)
   - `getNodesByUseCase()` for use case filtering
   - Cytoscape.js serialization with nested `Elements`, `NodeWrapper`, `EdgeWrapper` records
   - Unmodifiable views for all collection getters

5. **Task 5 Complete**: Created `GraphMetadata.java` with:
   - Fields: projectName, analyzedAt (Instant), nodeCount, edgeCount, useCaseCount
   - `fromGraph()` factory method to compute counts

6. **Task 6 Complete**: Created comprehensive unit tests:
   - `NodeTest.java`: 20 tests covering createId, createHumanReadableLabel (all type conversions), equals/hashCode, useCases, builder
   - `EdgeTest.java`: 14 tests covering constructor, createId, equals/hashCode, optional fields, builder
   - `GraphTest.java`: 22 tests covering addNode, getNode, addEdge, getOutgoingEdges, getIncomingEdges, getNodesByUseCase, useCase operations, metadata, unmodifiable collections

7. **Task 7 Complete**: Created `GraphSerializationTest.java` with 10 tests verifying:
   - Cytoscape.js format with `elements` and `metadata` structure
   - Nodes wrapped in `{"data": {...}}`
   - Edges wrapped in `{"data": {...}}`
   - Metadata fields serialized correctly with ISO 8601 timestamps
   - Empty useCases array not included
   - Null optional fields not included
   - Complete graph serialization roundtrip

8. **All Acceptance Criteria Satisfied**:
   - AC #1: Graph, Node, Edge, UseCase with method-level granularity ✅
   - AC #2: Cytoscape.js JSON format with data wrappers ✅
   - AC #3: Query nodes by use case, identify multi-use-case nodes ✅
   - AC #4: Query by ID, outgoing/incoming edges ✅

9. **Build Verified**: `mvn clean install` succeeds with no regressions

### File List

**New Files:**
- `services-graph-core/src/main/java/com/servicesgraph/core/model/NodeType.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Edge.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/model/UseCase.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/NodeTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/EdgeTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/UseCaseTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/GraphTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/GraphMetadataTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/model/GraphSerializationTest.java`

**Modified Files:**
- `services-graph-core/pom.xml` (added jackson-datatype-jsr310 test dependency)
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Edge.java` (fixed createId collision)
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java` (added useCaseToNodeIdsIndex, associateNodeWithUseCase)
- `services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java` (added equals/hashCode)

## Change Log

- 2026-01-23: Story 1.3 implementation complete - Created Graph Domain Model with Node, Edge, UseCase, Graph, GraphMetadata classes and comprehensive test coverage (66 tests)
- 2026-01-23: Code review completed - Fixed 9 issues identified during adversarial review:
  - **H1 FIXED**: Changed `Edge.createId()` from hash-based to deterministic concatenation ("source->target") to eliminate collision risk
  - **H2 FIXED**: Created `UseCaseTest.java` with 21 tests for comprehensive coverage
  - **M1 FIXED**: Added `useCaseToNodeIdsIndex` to `Graph.java` for O(1) use case lookups, plus `associateNodeWithUseCase()` method
  - **M2 FIXED**: Added multi-dimensional array test in `NodeTest.java` (2D int[][], 3D String[][][], mixed)
  - **M3 FIXED**: Added `equals()` and `hashCode()` to `GraphMetadata.java`, created `GraphMetadataTest.java`
  - **M4 SKIPPED**: `UseCase.nodeIds` intentionally not serialized - nodeCount summary is sufficient, actual associations stored on Node objects
  - **H3 SKIPPED**: `Graph.useCases` map intentionally not serialized - use case associations are on Node.useCases field per Cytoscape.js format
  - **L1 ACCEPTED**: No methodDescriptor validation - ASM provides valid descriptors, validation would be redundant
  - **L2 ACCEPTED**: File list documentation in Dev Notes is sufficient
  - All 111 tests passing after fixes
