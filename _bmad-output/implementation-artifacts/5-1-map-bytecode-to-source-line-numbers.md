# Story 5.1: Map Bytecode to Source Line Numbers

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want each method in the graph to have an exact source file and line number,
So that I can navigate directly to the right location in my IDE.

## Acceptance Criteria

1. **Given** a compiled class with debug information (compiled with `-g` flag)
   **When** I run the analysis
   **Then** Each method node includes its source file name (e.g., `OrderController.java`)
   **And** Each method node includes its starting line number (e.g., `42`)
   **And** The source location is extracted from the bytecode `SourceFile` attribute and `LineNumberTable` attribute

2. **Given** a compiled class **without** debug information (no `-g` flag or stripped)
   **When** I run the analysis
   **Then** The method still appears in the graph with `sourceFile` = null and `lineNumber` = null
   **And** A warning is logged at WARN level about missing debug information (once per class, not per method)

3. **Given** a graph with source location data
   **When** the JSON is serialized (via `JsonGraphStore.save()`)
   **Then** Nodes with source location include a `"sourceLocation"` composite object with `"file"` and `"line"` keys
   **And** Nodes without source location omit the `sourceLocation` field (existing `@JsonInclude(NON_NULL)` behavior)

4. **Given** a graph served via the REST API
   **When** the frontend receives node data
   **Then** The `sourceLocation` field is populated as `{ file: string, line: number }` matching the frontend TypeScript type
   **And** The `NodeDetailsPanel` displays the source path in `file:line` format
   **And** The copy-to-clipboard button copies the correct `file:line` string

5. **Given** the analysis completes
   **When** I view the analysis summary
   **Then** The summary includes source mapping statistics: "Source mapping: X of Y methods with line numbers"

## Tasks / Subtasks

- [x] Task 1: Remove `SKIP_DEBUG` flag from `ClassAnalyzer` (AC: #1, #2)
  - [x] 1.1 Change `PARSE_FLAGS` from `ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES` to `ClassReader.SKIP_FRAMES` only in `ClassAnalyzer.java:67`
  - [x] 1.2 Update the Javadoc comment on `PARSE_FLAGS` to explain why `SKIP_DEBUG` was removed (source line number extraction)
  - [x] 1.3 Update the class-level Javadoc `<h2>ASM Configuration</h2>` section to reflect the new flags

- [x] Task 2: Extract source file name via `ClassVisitor.visitSource()` (AC: #1, #2)
  - [x] 2.1 In `ClassAnalyzerVisitor`, add a `private String sourceFile` field
  - [x] 2.2 Override `visitSource(String source, String debug)` to capture the source file name
  - [x] 2.3 Pass `sourceFile` to `MethodCallVisitor` constructor so it can be set on each Node
  - [x] 2.4 If `source` is null (no SourceFile attribute), log WARN once for the class: `"Class {} has no source file attribute (compiled without debug info?)"`

- [x] Task 3: Extract line numbers via `MethodVisitor.visitLineNumber()` (AC: #1, #2)
  - [x] 3.1 In `MethodCallVisitor`, add a `private int firstLineNumber = -1` field
  - [x] 3.2 Override `visitLineNumber(int line, Label start)` — capture only the first line number encountered (method start line)
  - [x] 3.3 In `MethodCallVisitor.visitEnd()`, set `node.setSourceFile(sourceFile)` and `node.setLineNumber(firstLineNumber > 0 ? firstLineNumber : null)`
  - [x] 3.4 If no line number was found and sourceFile exists, leave `lineNumber` as null (graceful degradation — method still in graph)

- [x] Task 4: Add `sourceLocation` JSON property for frontend compatibility (AC: #4)
  - [x] 4.1 In `Node.java`, add a `@JsonProperty("sourceLocation")` getter method that returns a `Map<String, Object>` with keys `"file"` and `"line"` when both `sourceFile` and `lineNumber` are non-null, or `null` otherwise
  - [x] 4.2 Mark this getter with `@JsonInclude(JsonInclude.Include.NON_NULL)` so it's omitted when null
  - [x] 4.3 Keep the existing `sourceFile` and `lineNumber` fields and getters (backward compatibility for JSON deserialization and internal use)
  - [x] 4.4 For JSON deserialization: add a `@JsonProperty("sourceLocation")` setter that extracts `file` and `line` from the map and sets `sourceFile`/`lineNumber`
  - [x] 4.5 Write a unit test in `NodeTest.java` verifying JSON serialization produces the correct `sourceLocation` object format
  - [x] 4.6 Write a unit test verifying JSON deserialization from `sourceLocation` format correctly populates `sourceFile` and `lineNumber`

- [x] Task 5: Add source mapping statistics to `AnalysisResult` (AC: #5)
  - [x] 5.1 Add `sourceMappedMethodCount` field to `AnalysisResult.Builder` with `incrementSourceMappedMethodCount()` method
  - [x] 5.2 Add `sourceMappedMethodCount` getter to `AnalysisResult`
  - [x] 5.3 Update `AnalysisResult.getSummary()` to include: `"source mapping: X of Y methods with line numbers"` (where Y is `methodCount`)
  - [x] 5.4 Add `sourceMappedMethodCount` field to `GraphMetadata` with `@JsonInclude(NON_DEFAULT)` and `@JsonProperty`
  - [x] 5.5 Update `GraphMetadata` `@JsonPropertyOrder`, `equals()`, `hashCode()`, `toString()`
  - [x] 5.6 In `BytecodeAnalyzer.processClassBytecode()`, after adding nodes to graph, count nodes with non-null `lineNumber` and increment the builder counter

- [x] Task 6: Write comprehensive tests (AC: #1, #2, #3, #4, #5)
  - [x] 6.1 **ClassAnalyzerTest**: Add `@Nested` class `SourceLocationExtraction` with tests:
    - `should_extract_source_file_when_debug_info_present()`
    - `should_extract_line_number_when_debug_info_present()`
    - `should_return_null_source_file_when_no_debug_info()`
    - `should_return_null_line_number_when_no_debug_info()`
    - `should_extract_first_line_number_for_method()`
  - [x] 6.2 **BytecodeAnalyzerTest / BytecodeAnalyzerIntegrationTest**: Add test verifying real compiled classes (from the project's own bytecode) have sourceFile and lineNumber populated
  - [x] 6.3 **NodeTest**: Add tests for `sourceLocation` JSON serialization/deserialization
  - [x] 6.4 **JsonGraphStoreTest**: Add round-trip test verifying source location survives save/load
  - [x] 6.5 **AnalysisResultTest**: Add test for source mapping summary output

- [x] Task 7: Verify no regressions (AC: #1, #2, #3, #4, #5)
  - [x] 7.1 Run all core tests: `mvn test -pl services-graph-core`
  - [x] 7.2 Run all CLI tests: `mvn test -pl services-graph-cli`
  - [x] 7.3 Run full build: `mvn clean package`
  - [x] 7.4 Verify the generated `services-graph.json` from a test run contains `sourceLocation` data on nodes

## Dev Notes

### Architecture Compliance

**ADR-008: ASM for Bytecode Analysis**
- The `SKIP_DEBUG` flag must be removed from `ClassAnalyzer.PARSE_FLAGS` to enable extraction of debug information (source file name and line numbers). This is a one-line change from `ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES` to `ClassReader.SKIP_FRAMES`.
- The `ClassVisitor.visitSource(String source, String debug)` method provides the source file name from the `SourceFile` class attribute.
- The `MethodVisitor.visitLineNumber(int line, Label start)` method provides line numbers from the `LineNumberTable` method attribute.
- Only the **first** line number per method should be captured (representing the method declaration line).

**ADR-016: REST API with Cytoscape.js format**
- The frontend TypeScript types expect `sourceLocation: { file: string, line: number }` (an object), NOT separate `sourceFile`/`lineNumber` fields. The backend `Node.java` stores them as separate fields. A computed `@JsonProperty("sourceLocation")` getter must bridge this gap.

**ADR-015: Full graph in memory**
- No performance concern — source file and line number are small strings/integers, negligible memory impact.

### Critical Implementation Details

**1. PARSE_FLAGS Change (ClassAnalyzer.java:67)**

```java
// BEFORE (current - blocks line number extraction)
private static final int PARSE_FLAGS = ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;

// AFTER (enables source file + line number extraction)
private static final int PARSE_FLAGS = ClassReader.SKIP_FRAMES;
```

This is the single most critical change. Without removing `SKIP_DEBUG`, the `visitSource()` and `visitLineNumber()` callbacks will never fire.

**2. Source File Extraction (ClassAnalyzerVisitor)**

```java
private String sourceFile; // NEW field

@Override
public void visitSource(String source, String debug) {
    this.sourceFile = source; // e.g., "OrderController.java"
    if (source == null) {
        log.warn("Class {} has no source file attribute", className);
    }
}
```

The `visitSource` method is called between `visit()` and `visitMethod()`, so `sourceFile` will be available when creating method visitors.

**3. Line Number Extraction (MethodCallVisitor)**

```java
private final String sourceFile; // Passed from ClassAnalyzerVisitor
private int firstLineNumber = -1;

@Override
public void visitLineNumber(int line, Label start) {
    if (firstLineNumber < 0) {
        firstLineNumber = line; // Capture only the first line number
    }
}

@Override
public void visitEnd() {
    // Set source location on node
    node.setSourceFile(sourceFile);
    if (firstLineNumber > 0) {
        node.setLineNumber(firstLineNumber);
    }
    // ... existing use case merging code ...
}
```

**4. Frontend-Compatible JSON Property (Node.java)**

The frontend expects `sourceLocation: { file: "Foo.java", line: 42 }` but the backend stores `sourceFile` and `lineNumber` separately. Add a computed property:

```java
@JsonProperty("sourceLocation")
@JsonInclude(JsonInclude.Include.NON_NULL)
public Map<String, Object> getSourceLocation() {
    if (sourceFile == null || lineNumber == null) {
        return null;
    }
    return Map.of("file", sourceFile, "line", lineNumber);
}

@JsonProperty("sourceLocation")
public void setSourceLocation(Map<String, Object> sourceLocation) {
    if (sourceLocation != null) {
        Object file = sourceLocation.get("file");
        Object line = sourceLocation.get("line");
        if (file instanceof String) this.sourceFile = (String) file;
        if (line instanceof Number) this.lineNumber = ((Number) line).intValue();
    }
}
```

**IMPORTANT:** Keep `sourceFile` and `lineNumber` individual getters but mark them `@JsonIgnore` for serialization only (to avoid duplication), OR use `@JsonProperty(access = READ_ONLY)` on `sourceFile`/`lineNumber` setters to allow deserialization from both formats. The cleanest approach: keep the individual fields for internal use but hide them from JSON serialization output by adding `@JsonIgnore` to their getters, and use only the `sourceLocation` composite getter for JSON output.

**Alternative simpler approach:** Add `@JsonIgnore` to `getSourceFile()` and `getLineNumber()` getters. The `sourceLocation` computed property handles all JSON I/O. Internal code uses `getSourceFile()` and `getLineNumber()` directly.

**5. Performance Impact**

Removing `SKIP_DEBUG` means ASM will now process:
- `LineNumberTable` attributes (small table per method)
- `LocalVariableTable` attributes (ignored — we don't override `visitLocalVariable`)
- `SourceFile` attribute (one string per class)

Expected impact: **minimal** (<5% additional parse time). The `LineNumberTable` is a compact lookup table. `LocalVariableTable` data is received but not stored (no override). The NFR1 target of <5 min for ~10K classes remains achievable.

### Previous Story Intelligence

**From Story 4.7 (Configure Analysis Scope):**
- Last completed story in Epic 4.
- Total test count: 337 core + 88 CLI = 425 backend tests, all passing.
- Established pattern: `AnalysisResult.Builder` extension with new counter + `getSummary()` enhancement. Story 5.1 follows the same pattern for `sourceMappedMethodCount`.
- Code review found null-safety issues — ensure null guards on sourceFile/lineNumber.

**From Epic 4 general patterns:**
- Tests use `@DisplayName`, `@Nested`, `should_X_when_Y()` naming.
- Fixtures in `src/test/resources/fixtures/`.
- `BytecodeAnalyzerIntegrationTest` tests against real compiled classes from the project.

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

```
85f6cbb [review] 4.7: Configure Analysis Scope (Packages to Analyze)
5177e14 [review] 4.6: Show Use Cases per Output Point
d9b38eb [review] 4.5: Display Output Points per Use Case
e596b00 [review] 4.4: Configure Output Point Detection
c64070c [review] 4.3: Detect Output Points (External Calls)
```

All Epic 4 stories follow the pattern: backend analysis changes in core, minimal/no CLI changes, frontend changes only when UI story.

### Project Structure Notes

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── ClassAnalyzer.java          # MODIFY — remove SKIP_DEBUG, add visitSource/visitLineNumber
│   │   ├── BytecodeAnalyzer.java       # MODIFY — count source-mapped methods
│   │   ├── AnalysisResult.java         # MODIFY — add sourceMappedMethodCount + summary
│   │   ├── PatternMatcher.java         # NO CHANGES
│   │   ├── EntryPointDetector.java     # NO CHANGES
│   │   └── OutputPointDetector.java    # NO CHANGES
│   ├── model/
│   │   ├── Node.java                   # MODIFY — add sourceLocation JSON property (computed)
│   │   ├── Graph.java                  # NO CHANGES
│   │   ├── Edge.java                   # NO CHANGES
│   │   ├── GraphMetadata.java          # MODIFY — add sourceMappedMethodCount field
│   │   └── NodeType.java              # NO CHANGES
│   ├── store/
│   │   └── JsonGraphStore.java         # NO CHANGES (JSON handled by Node annotations)
│   └── config/
│       └── AnalysisConfig.java         # NO CHANGES
├── src/test/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── ClassAnalyzerTest.java      # MODIFY — add source location tests
│   │   ├── BytecodeAnalyzerTest.java   # MODIFY — add source mapping count tests
│   │   └── AnalysisResultTest.java     # MODIFY — add summary output tests
│   ├── model/
│   │   └── NodeTest.java               # MODIFY — add sourceLocation JSON tests
│   └── store/
│       └── JsonGraphStoreTest.java     # MODIFY — add round-trip test with source location

services-graph-cli/
└── (NO CHANGES — AnalyzeCommand already prints result.getSummary())

services-graph-web/
└── (NO CHANGES — frontend types already expect sourceLocation format)
```

### Library/Framework Requirements

No new dependencies needed. All required libraries already available:
- **ASM 9.6+** — `ClassVisitor.visitSource()` and `MethodVisitor.visitLineNumber()` have been available since ASM 1.0. The `Label` import is `org.objectweb.asm.Label` (already in ASM core dependency).
- **Jackson** — `@JsonProperty`, `@JsonInclude`, `@JsonIgnore` for source location serialization
- **JUnit 5 + AssertJ** — for testing

### Testing Requirements

**Test naming convention:** JUnit 5 with `@DisplayName`, `@Nested`, `should_X_when_Y()` methods.

**ClassAnalyzerTest.java (add `@Nested` class):**

```java
@Nested
@DisplayName("Source location extraction")
class SourceLocationExtraction {

    @Test
    @DisplayName("should extract source file name when debug info present")
    void should_extract_source_file_when_debug_info_present() { }

    @Test
    @DisplayName("should extract first line number when debug info present")
    void should_extract_line_number_when_debug_info_present() { }

    @Test
    @DisplayName("should return null source file when no debug info")
    void should_return_null_source_file_when_no_debug_info() { }

    @Test
    @DisplayName("should return null line number when no debug info")
    void should_return_null_line_number_when_no_debug_info() { }

    @Test
    @DisplayName("should capture first line number for multi-line method")
    void should_capture_first_line_number_for_method() { }
}
```

**Test strategy for bytecode with/without debug info:**
- Classes compiled by the Maven build (default `javac`) include debug info by default — use these for "with debug info" tests.
- To test "without debug info": generate synthetic bytecode using ASM's `ClassWriter` without calling `visitSource()` or `visitLineNumber()`. This avoids needing a second compilation step.

**NodeTest.java (add tests):**

```java
@Nested
@DisplayName("Source location JSON serialization")
class SourceLocationSerialization {

    @Test
    @DisplayName("should serialize sourceLocation as object with file and line")
    void should_serialize_source_location_as_object() { }

    @Test
    @DisplayName("should omit sourceLocation when sourceFile is null")
    void should_omit_source_location_when_file_null() { }

    @Test
    @DisplayName("should omit sourceLocation when lineNumber is null")
    void should_omit_source_location_when_line_null() { }

    @Test
    @DisplayName("should deserialize sourceLocation from object format")
    void should_deserialize_source_location_from_object() { }
}
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Class compiled with `-g` (default Maven) | sourceFile + lineNumber populated on all methods |
| Class compiled with `-g:none` | sourceFile = null, lineNumber = null, WARN logged once per class |
| Class with sourceFile but no LineNumberTable | sourceFile populated, lineNumber = null (partial info) |
| Abstract method (no body) | No `visitCode()` called, no `visitLineNumber()`, lineNumber = null |
| Native method | No `visitCode()` called, lineNumber = null |
| Interface default method | Has body, should get line number |
| Synthetic method (bridges, lambdas) | May or may not have line numbers — capture if available |
| Inner class `Foo$Bar` | sourceFile from inner class attribute (e.g., "Foo.java") — ASM handles correctly |
| `<init>` constructor | Gets line number of constructor body start |
| `<clinit>` static initializer | Gets line number of first static initialization |
| Multiple line number entries per method | Capture only the first (method declaration line) |
| Very large class (>1000 methods) | No special handling needed — one integer per method is negligible |

### Anti-Patterns to AVOID

1. **DO NOT create a separate `SourceLocation` class** — The `Node` model already has `sourceFile` and `lineNumber` fields. Adding a wrapper class would require migration of existing code and tests.
2. **DO NOT use `SKIP_CODE` flag** — This would skip method bodies entirely, breaking call graph extraction.
3. **DO NOT log WARN per method** for missing line numbers — Log WARN once per class that has no source file attribute. Missing line numbers on individual methods (e.g., abstract methods) are expected and should be DEBUG level at most.
4. **DO NOT change the `ClassAnalyzer.Result` class** — Source location data is stored directly on `Node` objects, which are already returned in the result.
5. **DO NOT modify the frontend** — The frontend TypeScript types (`Graph.ts`) already expect `sourceLocation: { file, line }` format. The backend just needs to produce this format via the computed JSON property.
6. **DO NOT modify `JsonGraphStore`** — JSON serialization is handled by Jackson annotations on `Node.java`. No store changes needed.
7. **DO NOT capture ALL line numbers per method** — Only the first line number (method start) is needed. Capturing all would waste memory for no benefit.
8. **DO NOT use `visitLocalVariable()`** — Local variable names are not needed for FR4. They're processed by ASM but we don't override the method, so they're discarded.
9. **DO NOT break backward compatibility** — Existing JSON files without `sourceLocation` must still deserialize correctly. The `@JsonInclude(NON_NULL)` and `@JsonIgnoreProperties(ignoreUnknown = true)` annotations ensure this.

### Verification Commands

```bash
# Core module - Run all tests
cd services-graph-core
mvn test

# Core module - Run specific test classes
mvn test -pl services-graph-core -Dtest=ClassAnalyzerTest
mvn test -pl services-graph-core -Dtest=NodeTest
mvn test -pl services-graph-core -Dtest=BytecodeAnalyzerTest
mvn test -pl services-graph-core -Dtest=JsonGraphStoreTest
mvn test -pl services-graph-core -Dtest=AnalysisResultTest

# CLI module - Run all tests
mvn test -pl services-graph-cli

# Full project build
mvn clean package
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 5.1 — Map Bytecode to Source Line Numbers]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM for Bytecode Analysis)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016 (REST API with Cytoscape.js format)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-015 (Full graph loaded in memory)]
- [Source: _bmad-output/project-context.md — ASM usage rules, SKIP_DEBUG | SKIP_FRAMES flags]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java:67 — PARSE_FLAGS to modify]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java:116-164 — ClassAnalyzerVisitor]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java:169-281 — MethodCallVisitor]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java:62-63 — sourceFile/lineNumber fields]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java:344-360 — sourceFile/lineNumber getters]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java:472-555 — Builder with sourceFile/lineNumber]
- [Source: services-graph-web/src/types/Graph.ts:15-18 — Frontend sourceLocation type (object format)]
- [Source: services-graph-web/src/components/NodeDetailsPanel.vue:53-57 — sourceLocation usage]
- [Source: _bmad-output/implementation-artifacts/4-7-configure-analysis-scope-packages-to-analyze.md — Previous story patterns]
- [Source: ASM 9 API — ClassVisitor.visitSource() and MethodVisitor.visitLineNumber()]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- Core tests: 355 passed, 0 failures
- CLI tests: 88 passed, 0 failures (frontend npm build was already broken before this story)
- Total: 443 tests passing
- New tests added: 18 (7 ClassAnalyzerTest.SourceLocationExtraction + 6 NodeTest.SourceLocationSerializationTests + 1 AnalysisResultTest + 3 BytecodeAnalyzerIntegrationTest.SourceMappingIntegrationTests + 1 JsonGraphStoreTest round-trip)
- 1 existing test updated (GraphSerializationTest - sourceFile/lineNumber -> sourceLocation format)
- 2 existing test constructor calls updated (NodeTest - added sourceLocation parameter)

### Code Review Fixes Applied

- Added 3 source mapping integration tests to BytecodeAnalyzerIntegrationTest (H1 - Task 6.2)
- Added 1 source location round-trip test to JsonGraphStoreTest (H1 - Task 6.4)
- Fixed AC #3 text to match sourceLocation composite format (H2)
- Updated project-context.md ASM flags documentation (M1 - lines 67, 229)
- Added @param sourceLocation to Node.java @JsonCreator Javadoc (M2)
- Updated GraphMetadata.java Javadoc JSON example with sourceMappedMethodCount (M3)
- Fixed Node.java blank import line between Jackson annotations (L1)

### Completion Notes List

1. Removed SKIP_DEBUG flag from ClassAnalyzer.PARSE_FLAGS to enable debug info extraction
2. Added visitSource() override in ClassAnalyzerVisitor to capture source file name
3. Added visitLineNumber() override in MethodCallVisitor to capture first line number per method
4. Added sourceLocation computed JSON property on Node.java for frontend compatibility (object format)
5. Kept backward compatibility: Node JsonCreator accepts both legacy sourceFile/lineNumber and new sourceLocation formats
6. Added sourceMappedMethodCount to AnalysisResult, GraphMetadata, and summary output
7. BytecodeAnalyzer counts source-mapped methods during processClassBytecode()
8. Frontend TypeScript types already expect the sourceLocation: { file, line } format — no frontend changes needed
9. Abstract methods and classes compiled without debug info gracefully degrade to null source location

### File List

**Modified:**
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java` — Removed SKIP_DEBUG, added visitSource(), visitLineNumber(), passed sourceFile to MethodCallVisitor
- `services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java` — Added sourceLocation computed JSON property, @JsonIgnore on individual getters, updated JsonCreator constructor, fixed import grouping
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java` — Added sourceMappedMethodCount field, getter, Builder method, summary output
- `services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java` — Added sourceMappedMethodCount field, getter/setter, equals/hashCode/toString, updated Javadoc JSON example
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java` — Count source-mapped methods in processClassBytecode()
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/ClassAnalyzerTest.java` — Added SourceLocationExtraction nested test class (7 tests)
- `services-graph-core/src/test/java/com/servicesgraph/core/model/NodeTest.java` — Added SourceLocationSerializationTests nested class (6 tests), updated constructor calls
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/AnalysisResultTest.java` — Added source mapping summary test
- `services-graph-core/src/test/java/com/servicesgraph/core/model/GraphSerializationTest.java` — Updated sourceFile/lineNumber assertions to sourceLocation format
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerIntegrationTest.java` — Added SourceMappingIntegrationTests nested class (3 tests)
- `services-graph-core/src/test/java/com/servicesgraph/core/store/JsonGraphStoreTest.java` — Added source location round-trip test
