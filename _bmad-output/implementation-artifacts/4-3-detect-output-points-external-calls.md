# Story 4.3: Detect Output Points (External Calls)

Status: review

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to identify methods that call external code (no implementation in the project),
So that I can understand the side effects and external dependencies of each use case.

## Acceptance Criteria

1. **Given** a codebase that calls external libraries (JDBC, HTTP clients, etc.)
   **When** I run the analysis
   **Then** Method calls where the target has no implementation in the project are detected as output points

2. **Given** the analysis has completed
   **When** I view the graph model
   **Then** Output points are marked in the graph model with an `outputPoint` flag and `outputPointType`

3. **Given** the analysis has completed
   **When** I view the graph in the UI
   **Then** Output points are visually distinguished (orange dashed border badge)

4. **Given** the analysis has completed
   **When** I view the analysis summary
   **Then** The count of output points is shown in the analysis summary

## Tasks / Subtasks

- [x] Task 1: Extend Node model for output point detection (AC: #2)
  - [x] 1.1 Add `outputPoint: boolean` field to `Node.java` (parallel to `entryPoint`)
  - [x] 1.2 Add `outputPointType: String` field (values: `"EXTERNAL_CALL"`, `"FORCE_INCLUDED"`)
  - [x] 1.3 Add getter/setter methods: `isOutputPoint()`, `setOutputPoint()`, `getOutputPointType()`, `setOutputPointType()`
  - [x] 1.4 Write unit tests for Node with output point fields
  - [x] 1.5 Verify Jackson serialization round-trip preserves output point fields

- [x] Task 2: Update GraphMetadata for output point counts (AC: #4)
  - [x] 2.1 Add `outputPointCount: int` field to `GraphMetadata.java`
  - [x] 2.2 Add getter/setter
  - [x] 2.3 Write unit tests for metadata with output point counts

- [x] Task 3: Create OutputPointDetector class (AC: #1, #2)
  - [x] 3.1 Create `services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointDetector.java`
  - [x] 3.2 Implement `detectOutputPoints(Graph graph)` method that:
    - Iterates through all nodes in the graph
    - Identifies nodes whose outgoing edges target methods with NO implementation in the project (placeholder nodes)
    - A node is an output point if it makes at least one call to a target that is NOT in the set of analyzed classes
  - [x] 3.3 Implement detection logic:
    - Build a set of all "internal" node IDs (nodes that were found during bytecode analysis, i.e., nodes that have `className` pointing to an analyzed class)
    - For each edge, check if the target node's className belongs to an analyzed class
    - If the target is external (not in analyzed classes), mark the **calling node** as making an external call. The **target** node (if it exists as a placeholder) is the output point itself
    - Mark the target node (the external method) with `outputPoint = true` and `outputPointType = "EXTERNAL_CALL"`
  - [x] 3.4 Handle edge cases: empty graph, no external calls, all calls external
  - [x] 3.5 Log detection summary (INFO level): "Detected X output point candidates"
  - [x] 3.6 Write comprehensive unit tests (see Testing Requirements section)

- [x] Task 4: Integrate OutputPointDetector into BytecodeAnalyzer (AC: #1)
  - [x] 4.1 Modify `BytecodeAnalyzer.java` to invoke `OutputPointDetector.detectOutputPoints(graph)` as a post-processing step
  - [x] 4.2 Call output point detection AFTER entry point detection (both are post-processing)
  - [x] 4.3 Store output point count in `graph.getMetadata().setOutputPointCount(count)`
  - [x] 4.4 Write integration test verifying output points are detected in full analysis flow

- [x] Task 5: Update AnalysisResult summary (AC: #4)
  - [x] 5.1 Add `getOutputPointCount()` method to `AnalysisResult.java` reading from metadata
  - [x] 5.2 Update `getSummary()` to include output point count: "Analyzed X classes, Y methods, Z edges, W use cases, E entry points, O output points"
  - [x] 5.3 Write tests for updated summary format

- [x] Task 6: Update JSON serialization (AC: #2)
  - [x] 6.1 Verify Jackson serializes `outputPoint` and `outputPointType` fields in `JsonGraphStore`
  - [x] 6.2 Write test verifying JSON round-trip preserves output point fields
  - [x] 6.3 Verify Cytoscape.js JSON format includes output point data in node data

- [x] Task 7: Update frontend TypeScript types (AC: #3)
  - [x] 7.1 Add `outputPoint?: boolean` and `outputPointType?: string` to `NodeData` interface in `Graph.ts`
  - [x] 7.2 Add `outputPointCount?: number` to `GraphMetadata` interface
  - [x] 7.3 Update App.vue header statistics to include output point count

- [x] Task 8: Add output point visual in frontend (AC: #3)
  - [x] 8.1 Add Cytoscape.js style rule for output point nodes in `GraphView.vue`:
    ```typescript
    {
      selector: 'node[?outputPoint], node[type="OUTPUT_POINT"]',
      style: {
        'border-width': 3,
        'border-color': '#d29922',  // GitHub warning orange
        'border-style': 'dashed'
      }
    }
    ```
  - [x] 8.2 Update `NodeDetailsPanel.vue` to show "Output Point (EXTERNAL_CALL)" badge
  - [x] 8.3 Add `badge-output` CSS class if not already present (should exist already)
  - [x] 8.4 Write tests for output point visualization

- [x] Task 9: Write comprehensive tests
  - [x] 9.1 Unit tests for OutputPointDetector (see Testing Requirements)
  - [x] 9.2 Integration test for full analysis with output points
  - [x] 9.3 JSON serialization/deserialization tests
  - [x] 9.4 Frontend tests (NodeDetailsPanel output point badge)

## Dev Notes

### Architecture Compliance

**ADR-014: Method-Level Granularity**
- Output points are detected at method level: a specific external method call is the output point
- A class can have multiple output point methods

**ADR-008: ASM for Bytecode Analysis**
- Output point detection is a POST-PROCESSING step after ASM analysis builds the full graph
- During ASM analysis, `BytecodeAnalyzer.addEdgeSafely()` already creates placeholder nodes for non-JDK external targets
- JDK classes (java.*, javax.*, sun.*, jdk.*, com.sun.*) are SKIPPED and NOT added to the graph
- Therefore output points = placeholder nodes that exist in the graph but were not part of the analyzed bytecode

**ADR-013: Hybrid Graph Model**
- Output point flag is stored on the Node in the flat graph (same pattern as entry points)
- Metadata section includes aggregate output point statistics

**ADR-016: REST API with Cytoscape.js Format**
- Output point fields included in node data for Cytoscape.js compatibility
- No separate endpoint needed - output points are part of graph response
- The `NodeType` enum already has `OUTPUT_POINT` value (added at model creation)

**ADR-025: Hierarchical Configuration**
- Output point configuration will be added in Story 4.4 (Configure Output Point Detection)
- This story uses default detection only (no user configuration)
- The detector should accept an optional config parameter for future extensibility, but Story 4.3 only implements detection without config

### Critical Implementation Details

**Output Point Detection Strategy:**

The key insight is how `BytecodeAnalyzer` handles external calls:
1. During analysis, when an edge target is NOT found among analyzed classes:
   - If target is a JDK class (java.*, javax.*, etc.) → edge is SKIPPED entirely
   - If target is a non-JDK external class → a **placeholder node** is created in the graph
2. These placeholder nodes have their `className` set but were never visited by the ASM `ClassVisitor`
3. Output points = nodes that are placeholder (external) AND have at least one incoming edge from an internal node

**Detection Algorithm:**

```java
public class OutputPointDetector {

    private static final Logger log = LoggerFactory.getLogger(OutputPointDetector.class);

    public static final String TYPE_EXTERNAL_CALL = "EXTERNAL_CALL";

    /**
     * Detects output points in the call graph.
     * Output points are nodes representing external methods (no implementation in the project)
     * that are called by internal methods.
     *
     * @param graph the call graph to analyze
     * @param analyzedClassNames set of fully qualified class names that were analyzed from bytecode
     * @return the number of output points detected
     */
    public int detectOutputPoints(Graph graph, Set<String> analyzedClassNames) {
        if (graph == null || graph.getNodes().isEmpty()) {
            log.debug("Empty or null graph, no output points to detect");
            return 0;
        }

        int outputPointCount = 0;
        for (Node node : graph.getNodes()) {
            // A node is an output point if its class was NOT in the analyzed bytecode
            if (!analyzedClassNames.contains(node.getClassName())) {
                node.setOutputPoint(true);
                node.setOutputPointType(TYPE_EXTERNAL_CALL);
                outputPointCount++;
            }
        }

        log.info("Detected {} output point candidates", outputPointCount);
        return outputPointCount;
    }
}
```

**Key Design Decisions:**

1. **What is an output point?** A node in the graph whose class was NOT part of the analyzed bytecode. These are placeholder nodes created by `addEdgeSafely()` when an edge target belongs to a non-JDK external library.

2. **Why mark the external node (not the calling node)?** The PRD says "output points = external dependencies". The external method is what represents the side effect. The calling method is internal. Story 4.5 will show output points PER use case (traced from entry points).

3. **How do we know which classes were analyzed?** `BytecodeAnalyzer` must track the set of analyzed class names. It already processes `.class` files - it needs to store the fully qualified class names it visits. This set is then passed to `OutputPointDetector`.

4. **JDK classes are already filtered:** The `BytecodeAnalyzer` already skips java.*, javax.*, sun.*, jdk.*, com.sun.* when creating edges. So output points will only include non-JDK external libraries (Spring, JDBC, HTTP clients, etc.).

**BytecodeAnalyzer Integration:**

```java
// In BytecodeAnalyzer, after building the graph:

// Track analyzed classes during analysis
private Set<String> analyzedClassNames = new HashSet<>();

// In the class visit loop:
analyzedClassNames.add(fullyQualifiedClassName);

// Post-processing:
Graph graph = buildCallGraph();

// 1. Detect entry points (existing)
EntryPointDetector entryPointDetector = new EntryPointDetector();
entryPointDetector.detectEntryPoints(graph, config.getEntryPoints());

// 2. Detect output points (NEW)
OutputPointDetector outputPointDetector = new OutputPointDetector();
int outputPointCount = outputPointDetector.detectOutputPoints(graph, analyzedClassNames);
graph.getMetadata().setOutputPointCount(outputPointCount);
```

**JSON Output Format (extended):**

```json
{
  "elements": {
    "nodes": [
      {
        "data": {
          "id": "com.example.OrderController.createOrder",
          "label": "OrderController.createOrder",
          "entryPoint": true,
          "entryPointType": "NO_CALLERS",
          "outputPoint": false
        }
      },
      {
        "data": {
          "id": "org.springframework.jdbc.core.JdbcTemplate.query",
          "label": "JdbcTemplate.query",
          "entryPoint": false,
          "outputPoint": true,
          "outputPointType": "EXTERNAL_CALL"
        }
      }
    ],
    "edges": [...]
  },
  "metadata": {
    "nodeCount": 42,
    "edgeCount": 67,
    "entryPointCount": 5,
    "outputPointCount": 12,
    "useCaseCount": 3
  }
}
```

**Frontend Styles (parallel to entry point):**

```typescript
// Entry points: Green solid (incoming)
{
  selector: 'node[?entryPoint], node[type="ENTRY_POINT"]',
  style: {
    'border-width': 3,
    'border-color': '#238636',  // GitHub success green
    'border-style': 'solid'
  }
}

// Output points: Orange dashed (outgoing) - NEW
{
  selector: 'node[?outputPoint], node[type="OUTPUT_POINT"]',
  style: {
    'border-width': 3,
    'border-color': '#d29922',  // GitHub warning orange
    'border-style': 'dashed'
  }
}
```

### Previous Story Intelligence

**From Story 4.1 (Auto-Detect Entry Point Candidates):**
- `EntryPointDetector` pattern: simple post-processing on graph structure
- Node model already supports `entryPoint` + `entryPointType` fields
- `NodeType` enum already has `OUTPUT_POINT` value
- GraphMetadata already tracks `entryPointCount`
- Frontend already handles entry point badge display
- Cytoscape styles use `node[?fieldName]` selector for boolean flags
- 301 backend tests (217 core + 84 CLI), 235 frontend tests

**From Story 4.2 (Configure Entry Point Detection):**
- `AnalysisConfig` + `ConfigLoader` infrastructure exists
- Glob-to-regex pattern matching implemented in `EntryPointDetector`
- `EntryPointResult` record pattern for carrying detection counts
- `BytecodeAnalyzer` accepts `AnalysisConfig` via setter
- `AnalyzeCommand` loads config via `ConfigLoader`
- 253 core tests, 84 CLI tests
- **Story 4.4 will add configuration for output points** - this story only implements detection

**From Story 4.1 Learnings (Anti-Patterns Avoided):**
- Entry point detection is POST-PROCESSING (not during ASM parsing)
- Uses HashSet for O(1) lookups
- Empty graph handling returns 0, does not throw
- Does not mutate graph during iteration

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 4.3: Detect Output Points (External Calls)`

**Most recent commits:**
```
93620cf [review] 4.2: Configure Entry Point Detection (253 core tests, 84 CLI)
b1689c6 [review] 4.1: Auto-Detect Entry Point Candidates (301 tests)
```

**Key files from 4.1 and 4.2 that inform this story:**
- `EntryPointDetector.java` - Pattern to follow for OutputPointDetector
- `EntryPointResult.java` - Pattern for OutputPointResult if needed
- `BytecodeAnalyzer.java` - Integration point for new detector
- `Node.java` - Already has entry point fields, add output point fields
- `GraphMetadata.java` - Already has entry point counts, add output point counts
- `AnalysisResult.java` - Already has entry point in summary, add output point

### Project Structure Notes

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── model/
│   │   ├── Node.java              # MODIFY - add outputPoint, outputPointType
│   │   ├── NodeType.java          # EXISTS - already has OUTPUT_POINT enum value
│   │   ├── GraphMetadata.java     # MODIFY - add outputPointCount
│   │   └── Graph.java             # EXISTS - no changes needed
│   ├── analysis/
│   │   ├── BytecodeAnalyzer.java  # MODIFY - track analyzedClassNames, integrate detector
│   │   ├── EntryPointDetector.java # EXISTS - pattern reference
│   │   ├── OutputPointDetector.java # NEW - output point detection
│   │   └── AnalysisResult.java    # MODIFY - add getOutputPointCount(), update getSummary()
│   └── config/
│       └── AnalysisConfig.java    # NO CHANGES (config for output points = Story 4.4)
├── src/test/java/com/servicesgraph/core/
│   ├── model/
│   │   ├── NodeTest.java          # MODIFY - add output point tests
│   │   └── GraphSerializationTest.java # MODIFY - add output point serialization tests
│   └── analysis/
│       └── OutputPointDetectorTest.java # NEW

services-graph-cli/
├── src/main/java/com/servicesgraph/cli/commands/
│   └── AnalyzeCommand.java         # VERIFY - summary now includes output points via AnalysisResult
└── src/test/java/com/servicesgraph/cli/commands/
    └── AnalyzeCommandTest.java     # POSSIBLY MODIFY - if summary format test needs update

services-graph-web/src/
├── types/
│   └── Graph.ts                   # MODIFY - add outputPoint, outputPointType, outputPointCount
├── components/
│   ├── GraphView.vue              # MODIFY - add output point Cytoscape styles
│   ├── NodeDetailsPanel.vue       # MODIFY - add output point badge
│   └── App.vue                    # MODIFY - add output point count to header stats
└── components/__tests__/
    └── NodeDetailsPanel.spec.ts   # MODIFY - add output point badge test
```

### Library/Framework Requirements

No new dependencies needed. All required libraries are already available:
- Jackson for JSON serialization (already in core)
- ASM for bytecode analysis (already in core)
- SLF4J for logging (already in core)
- JUnit 5 + AssertJ for testing (already in core)

### Testing Requirements

**Test naming convention:** `should_<expected>_when_<condition>()`

**OutputPointDetectorTest.java:**

```java
class OutputPointDetectorTest {
    private OutputPointDetector detector;

    @BeforeEach
    void setUp() {
        detector = new OutputPointDetector();
    }

    @Test
    void should_return_zero_when_graph_is_null() {
        int count = detector.detectOutputPoints(null, Set.of());
        assertThat(count).isZero();
    }

    @Test
    void should_return_zero_when_graph_is_empty() {
        Graph graph = new Graph();
        int count = detector.detectOutputPoints(graph, Set.of());
        assertThat(count).isZero();
    }

    @Test
    void should_return_zero_when_all_nodes_are_internal() {
        Graph graph = new Graph();
        graph.addNode(new Node("com.example.A.method", "A.method", "com.example.A", "method"));
        graph.addNode(new Node("com.example.B.method", "B.method", "com.example.B", "method"));
        graph.addEdge(new Edge("e1", "com.example.A.method", "com.example.B.method"));

        Set<String> analyzed = Set.of("com.example.A", "com.example.B");
        int count = detector.detectOutputPoints(graph, analyzed);

        assertThat(count).isZero();
    }

    @Test
    void should_detect_output_point_when_target_is_external() {
        Graph graph = new Graph();
        Node internal = new Node("com.example.Service.call", "Service.call", "com.example.Service", "call");
        Node external = new Node("org.lib.Client.send", "Client.send", "org.lib.Client", "send");
        graph.addNode(internal);
        graph.addNode(external);
        graph.addEdge(new Edge("e1", "com.example.Service.call", "org.lib.Client.send"));

        Set<String> analyzed = Set.of("com.example.Service");
        int count = detector.detectOutputPoints(graph, analyzed);

        assertThat(count).isEqualTo(1);
        assertThat(external.isOutputPoint()).isTrue();
        assertThat(external.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
        assertThat(internal.isOutputPoint()).isFalse();
    }

    @Test
    void should_detect_multiple_output_points() {
        // Graph with multiple external targets
    }

    @Test
    void should_not_double_mark_shared_external_node() {
        // Same external node called from multiple internal nodes
    }

    @Test
    void should_handle_graph_with_no_edges() {
        // Nodes exist but no edges - no output points
    }

    @Test
    void should_handle_analyzed_classes_set_being_empty() {
        // All nodes would be output points
    }
}
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Empty graph | Return 0 output points, log debug |
| No external calls | Return 0 output points |
| All calls are external | Mark all external nodes as output points |
| Same external method called from multiple internal methods | Marked once as output point (node is shared) |
| Node with no className | Skip safely (defensive) |
| analyzedClassNames is null | Treat as empty set (all nodes would be output points - defensive only) |
| Node already has NodeType.OUTPUT_POINT | Still apply boolean flag for consistency |
| Graph with only placeholder nodes | All are output points |

### Anti-Patterns to AVOID

1. **DO NOT detect output points during ASM parsing** - Must be post-processing after full graph is built
2. **DO NOT mark internal callers as output points** - The output point is the EXTERNAL target node, not the internal node that calls it
3. **DO NOT confuse with JDK classes** - JDK classes are already filtered out by BytecodeAnalyzer; they don't appear in the graph at all
4. **DO NOT add output point configuration in this story** - That's Story 4.4
5. **DO NOT modify AnalysisConfig** - Config for output points is Story 4.4
6. **DO NOT forget to pass analyzedClassNames from BytecodeAnalyzer** - The detector needs to know which classes are "internal"
7. **DO NOT use string comparison on class names without null check** - Placeholder nodes might have null className
8. **DO NOT mutate nodes during iteration without proper handling** - Use simple iteration + set operations

### Verification Commands

```bash
# Backend - Run new tests
cd services-graph-core
mvn test -Dtest=OutputPointDetectorTest

# Backend - Run all tests
cd services-graph
mvn test

# Backend - Build
cd services-graph
mvn clean package

# Frontend - Type check
cd services-graph-web
npm run type-check

# Frontend - Run tests
cd services-graph-web
npm test

# Integration test - Run analysis on sample project
java -jar services-graph-cli/target/services-graph-cli.jar analyze --project /path/to/sample
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Epic 4]
- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.3]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-013 (Hybrid Graph Model)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-014 (Method-Level Granularity)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016 (REST API)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-025 (Hierarchical Configuration)]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-1-auto-detect-entry-point-candidates.md]
- [Source: _bmad-output/implementation-artifacts/4-2-configure-entry-point-detection.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/NodeType.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/components/GraphView.vue]
- [Source: services-graph-web/src/components/NodeDetailsPanel.vue]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A

### Completion Notes List

- All 9 tasks completed successfully
- Backend: 272 core tests + 88 CLI tests = 360 total (all passing)
- Frontend: 238 tests (all passing)
- TypeScript type check passes
- Output point detection follows exact same pattern as entry point detection for consistency
- No new dependencies needed
- Output point configuration (exclude/forceInclude patterns) deferred to Story 4.4

### File List

**New Files:**
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointDetector.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/OutputPointDetectorTest.java`

**Modified Files (Backend):**
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java` (outputPoint, outputPointType fields + builder)
- `services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java` (outputPointCount field)
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java` (track analyzedClassNames, call detectOutputPoints)
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java` (getOutputPointCount, updated summary)
- `services-graph-core/src/test/java/com/servicesgraph/core/model/NodeTest.java` (output point tests)
- `services-graph-core/src/test/java/com/servicesgraph/core/model/GraphSerializationTest.java` (output point serialization tests)

**Modified Files (Frontend):**
- `services-graph-web/src/types/Graph.ts` (outputPoint, outputPointType, outputPointCount)
- `services-graph-web/src/components/GraphView.vue` (output point Cytoscape.js style)
- `services-graph-web/src/components/NodeDetailsPanel.vue` (output point badge display)
- `services-graph-web/src/App.vue` (output point count in header stats)
- `services-graph-web/src/components/__tests__/NodeDetailsPanel.spec.ts` (output point badge tests)

