# Story 4.4: Configure Output Point Detection

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to configure output point detection rules,
So that I can exclude noise (e.g., java.util.*) or focus on specific external dependencies.

## Acceptance Criteria

1. **Given** a `.services-graph.yaml` configuration file
   **When** I specify `outputPoints.forceInclude` patterns
   **Then** Calls matching these patterns are force-included as output points (even if excluded)

2. **Given** a `.services-graph.yaml` configuration file
   **When** I specify `outputPoints.exclude` patterns (e.g., `java.lang.*`, `java.util.*`)
   **Then** Calls to those packages are not marked as output points

3. **Given** no output point configuration is provided
   **When** I run the analysis
   **Then** Sensible defaults exclude standard library noise (no behavior change from Story 4.3)

4. **Given** both `include` and `exclude` patterns are specified
   **When** a node matches both
   **Then** The `include` pattern takes priority (forceInclude overrides exclude)

5. **Given** output point configuration patterns are applied
   **When** I view the analysis summary
   **Then** The summary shows excluded and force-included output point counts

## Tasks / Subtasks

- [x] Task 1: Add OutputPointConfig to AnalysisConfig (AC: #1, #2, #3)
  - [x] 1.1 Create `OutputPointConfig` static inner class in `AnalysisConfig.java` (mirror `EntryPointConfig` exactly)
  - [x] 1.2 Add fields: `exclude` (List<String>), `forceInclude` (List<String>)
  - [x] 1.3 Add getters/setters and `hasPatterns()` method
  - [x] 1.4 Add `outputPoints` field to `AnalysisConfig` with getter/setter, initialized to `new OutputPointConfig()`
  - [x] 1.5 Write unit tests for OutputPointConfig (empty, with patterns, hasPatterns logic)

- [x] Task 2: Create OutputPointResult record (AC: #5)
  - [x] 2.1 Create `OutputPointResult.java` record mirroring `EntryPointResult`
  - [x] 2.2 Fields: `finalCount`, `excludedCount`, `forceIncludedCount`
  - [x] 2.3 Write unit tests for OutputPointResult

- [x] Task 3: Update OutputPointDetector with configuration support (AC: #1, #2, #3, #4)
  - [x] 3.1 Add `detectOutputPointsWithResult(Graph graph, Set<String> analyzedClassNames, OutputPointConfig config)` method
  - [x] 3.2 Implement three-step detection algorithm:
    - Step 1: Standard detection (mark nodes not in analyzedClassNames as output points — same as 4.3)
    - Step 2: Apply `exclude` patterns — un-mark nodes matching exclude patterns
    - Step 3: Apply `forceInclude` patterns — re-mark nodes matching forceInclude patterns (overrides exclude)
  - [x] 3.3 Reuse `globToRegex()` and `matchesAnyPattern()` from EntryPointDetector (or extract to shared utility)
  - [x] 3.4 Keep backward-compatible `detectOutputPoints(Graph, Set<String>)` method — delegates to new method with empty config
  - [x] 3.5 Log configuration application: "Applied output point config: X excluded, Y force-included, Z final output points"
  - [x] 3.6 Write comprehensive unit tests (see Testing Requirements)

- [x] Task 4: Update BytecodeAnalyzer integration (AC: #1, #2)
  - [x] 4.1 Modify `detectOutputPoints()` in BytecodeAnalyzer to pass `analysisConfig.getOutputPoints()` to detector
  - [x] 4.2 Call `detectOutputPointsWithResult()` instead of `detectOutputPoints()`
  - [x] 4.3 Store result counts in GraphMetadata
  - [x] 4.4 Write integration test verifying config affects output point detection

- [x] Task 5: Update GraphMetadata for output point config counts (AC: #5)
  - [x] 5.1 Add `excludedOutputPointCount` field with getter/setter (follow `@JsonInclude(NON_DEFAULT)` pattern)
  - [x] 5.2 Add `forceIncludedOutputPointCount` field with getter/setter
  - [x] 5.3 Update `toString()` and `equals()`/`hashCode()` to include new fields
  - [x] 5.4 Write tests for metadata serialization with new fields

- [x] Task 6: Update AnalysisResult summary (AC: #5)
  - [x] 6.1 Update `getSummary()` to include output point config breakdown in parentheses (same format as entry points)
  - [x] 6.2 Format: "O output points (X excluded, Y force-included)" when config is applied
  - [x] 6.3 Write tests for updated summary format

- [x] Task 7: Update ConfigLoader tests for output point config (AC: #1, #2, #3)
  - [x] 7.1 Add test YAML fixture with `outputPoints.exclude` and `outputPoints.forceInclude`
  - [x] 7.2 Verify ConfigLoader deserializes outputPoints config correctly
  - [x] 7.3 Verify missing outputPoints section returns empty default (backward compatible)

- [x] Task 8: Write comprehensive tests
  - [x] 8.1 Unit tests for OutputPointDetector with config (see Testing Requirements)
  - [x] 8.2 Integration test for full analysis with output point config
  - [x] 8.3 ConfigLoader deserialization tests for new YAML structure
  - [x] 8.4 Verify backward compatibility: no config = same behavior as Story 4.3

## Dev Notes

### Architecture Compliance

**ADR-025: Hierarchical Configuration**
- Output point config follows the same pattern as entry point config in `.services-graph.yaml`
- ConfigLoader already uses Jackson YAMLMapper with `@JsonIgnoreProperties(ignoreUnknown=true)`, so adding `outputPoints` is backward-compatible
- Config structure: `outputPoints.exclude` and `outputPoints.forceInclude` (parallel to `entryPoints.exclude` and `entryPoints.forceInclude`)

**ADR-008: ASM for Bytecode Analysis**
- Output point configuration is applied as POST-PROCESSING, not during ASM parsing
- Detection order in BytecodeAnalyzer: entry points first, then output points (unchanged)

**ADR-013: Hybrid Graph Model**
- Output point flags and config counts stored on nodes (flat graph) and GraphMetadata (aggregate)

### Critical Implementation Details

**Configuration YAML Format:**

```yaml
# .services-graph.yaml
entryPoints:
  exclude:
    - "*Test"
    - "*Config"
  forceInclude:
    - "*Controller.*"

outputPoints:
  exclude:
    - "org.slf4j.**"
    - "org.apache.logging.**"
  forceInclude:
    - "org.springframework.jdbc.**"
    - "com.rabbitmq.**"
```

**Three-Step Detection Algorithm (mirrors EntryPointDetector):**

```java
public OutputPointResult detectOutputPointsWithResult(
        Graph graph,
        Set<String> analyzedClassNames,
        OutputPointConfig config) {

    // Step 1: Standard detection (same as 4.3)
    // Mark nodes NOT in analyzedClassNames as output points
    int standardCount = 0;
    for (Node node : graph.getNodes()) {
        if (!analyzedClassNames.contains(node.getClassName())) {
            node.setOutputPoint(true);
            node.setOutputPointType(TYPE_EXTERNAL_CALL);
            standardCount++;
        }
    }

    if (config == null || !config.hasPatterns()) {
        log.info("Detected {} output point candidates", standardCount);
        return new OutputPointResult(standardCount, 0, 0);
    }

    // Step 2: Exclude — un-mark nodes matching exclude patterns
    int excludedCount = 0;
    List<Pattern> excludePatterns = compileGlobPatterns(config.getExclude());
    for (Node node : graph.getNodes()) {
        if (node.isOutputPoint() && matchesAnyPattern(node, excludePatterns)) {
            node.setOutputPoint(false);
            node.setOutputPointType(null);
            excludedCount++;
        }
    }

    // Step 3: ForceInclude — re-mark nodes matching forceInclude (overrides exclude)
    int forceIncludedCount = 0;
    List<Pattern> forceIncludePatterns = compileGlobPatterns(config.getForceInclude());
    for (Node node : graph.getNodes()) {
        if (!node.isOutputPoint() && !analyzedClassNames.contains(node.getClassName())
                && matchesAnyPattern(node, forceIncludePatterns)) {
            node.setOutputPoint(true);
            node.setOutputPointType(TYPE_FORCE_INCLUDED);
            forceIncludedCount++;
        }
    }

    int finalCount = standardCount - excludedCount + forceIncludedCount;
    log.info("Detected {} output points ({} excluded, {} force-included)",
             finalCount, excludedCount, forceIncludedCount);
    return new OutputPointResult(finalCount, excludedCount, forceIncludedCount);
}
```

**Glob Pattern Matching — Reuse from EntryPointDetector:**

The `EntryPointDetector` already implements `globToRegex()` and `matchesAnyPattern()`. Two options for reuse:

**Option A (Recommended): Extract to shared utility class**
- Create `PatternMatcher.java` in `com.servicesgraph.core.analysis` package
- Move `globToRegex()`, `compileGlobPatterns()`, `matchesAnyPattern()` to this class
- Both detectors use the shared utility
- This avoids code duplication (current EntryPointDetector has ~40 lines of pattern code)

**Option B: Duplicate the pattern matching code**
- Copy the methods to OutputPointDetector
- Simpler but violates DRY

The dev agent should choose Option A to follow KISS + DRY principles. The extraction is straightforward and prevents future drift.

**OutputPointConfig (mirrors EntryPointConfig):**

```java
// In AnalysisConfig.java
@JsonIgnoreProperties(ignoreUnknown = true)
public static class OutputPointConfig {
    private List<String> exclude = new ArrayList<>();
    private List<String> forceInclude = new ArrayList<>();

    public List<String> getExclude() { return exclude; }
    public void setExclude(List<String> exclude) { this.exclude = exclude; }
    public List<String> getForceInclude() { return forceInclude; }
    public void setForceInclude(List<String> forceInclude) { this.forceInclude = forceInclude; }

    public boolean hasPatterns() {
        return (exclude != null && !exclude.isEmpty())
            || (forceInclude != null && !forceInclude.isEmpty());
    }
}
```

**OutputPointResult record (mirrors EntryPointResult):**

```java
public record OutputPointResult(int finalCount, int excludedCount, int forceIncludedCount) {}
```

**Updated AnalysisResult Summary:**

Current format:
```
Analyzed X classes, Y methods, Z edges, W use cases, E entry points (A excluded, B force-included), O output points
```

New format (when config applied):
```
Analyzed X classes, Y methods, Z edges, W use cases, E entry points (A excluded, B force-included), O output points (C excluded, D force-included)
```

When no config: output point parentheses are omitted (same as current).

**BytecodeAnalyzer Integration Update:**

```java
// In detectOutputPoints() method:
private int detectOutputPoints(Graph graph) {
    OutputPointDetector detector = new OutputPointDetector();
    OutputPointResult result = detector.detectOutputPointsWithResult(
        graph, analyzedClassNames, analysisConfig.getOutputPoints());

    // Set NodeType for backward compatibility
    for (Node node : graph.getNodes()) {
        if (node.isOutputPoint()) {
            node.setType(NodeType.OUTPUT_POINT);
        }
    }

    graph.getMetadata().setOutputPointCount(result.finalCount());
    graph.getMetadata().setExcludedOutputPointCount(result.excludedCount());
    graph.getMetadata().setForceIncludedOutputPointCount(result.forceIncludedCount());

    return result.finalCount();
}
```

### Previous Story Intelligence

**From Story 4.3 (Detect Output Points - External Calls):**
- `OutputPointDetector` created with `detectOutputPoints(Graph, Set<String>)` method
- Detection logic: nodes with className NOT in analyzedClassNames → outputPoint=true
- Type constant: `TYPE_EXTERNAL_CALL = "EXTERNAL_CALL"`
- `BytecodeAnalyzer` tracks `analyzedClassNames` (HashSet) populated during class visiting
- Post-processing order: entry points first, output points second
- Backend: 272 core tests + 88 CLI tests = 360 total
- Frontend: 238 tests
- JSON round-trip tested for output point fields

**From Story 4.2 (Configure Entry Point Detection) — CRITICAL PATTERN REFERENCE:**
- `EntryPointConfig` inner class in `AnalysisConfig`: `exclude`, `forceInclude` (List<String>)
- `EntryPointDetector.detectEntryPointsWithResult()` returns `EntryPointResult` record
- Three-step algorithm: standard → exclude → forceInclude
- `globToRegex()` converts `*` to `[^.]*`, `**` to `.*`, escapes special regex chars
- `matchesAnyPattern()` matches against both node ID and label
- `ConfigLoader` uses Jackson YAMLMapper with `@JsonIgnoreProperties(ignoreUnknown=true)`
- Test fixtures in `src/test/resources/fixtures/`: `valid-config.yaml`, `config-exclude-only.yaml`, etc.
- 253 core tests, 84 CLI tests

**From Story 4.2 Learnings (Anti-Patterns Avoided):**
- Pattern matching uses pre-compiled `java.util.regex.Pattern` for performance
- ForceInclude ALWAYS overrides exclude (clear precedence)
- Empty pattern lists = no effect (not null pointer risk)
- Config objects initialized to empty defaults (never null)
- Backward compatibility: no config = same behavior as before config existed

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

**Most recent commits:**
```
c64070c [review] 4.3: Detect Output Points (External Calls)
93620cf [review] 4.2: Configure Entry Point Detection
b1689c6 [review] 4.1: Auto-Detect Entry Point Candidates
```

**Key files from 4.2 and 4.3 that inform this story:**
- `EntryPointDetector.java` — Pattern matching code to reuse/extract
- `EntryPointResult.java` — Record pattern to mirror for OutputPointResult
- `AnalysisConfig.java` — Add OutputPointConfig (parallel to EntryPointConfig)
- `ConfigLoader.java` — No changes needed (already flexible via Jackson)
- `OutputPointDetector.java` — Add config support (main implementation)
- `BytecodeAnalyzer.java` — Update to pass output point config to detector
- `GraphMetadata.java` — Add excluded/forceIncluded count fields

### Project Structure Notes

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── model/
│   │   ├── GraphMetadata.java     # MODIFY - add excludedOutputPointCount, forceIncludedOutputPointCount
│   │   └── Node.java              # NO CHANGES (output point fields exist from 4.3)
│   ├── analysis/
│   │   ├── BytecodeAnalyzer.java  # MODIFY - pass output point config to detector
│   │   ├── EntryPointDetector.java # MODIFY - extract pattern matching to shared utility
│   │   ├── OutputPointDetector.java # MODIFY - add config support, three-step algorithm
│   │   ├── OutputPointResult.java # NEW - result record with breakdown counts
│   │   ├── PatternMatcher.java    # NEW - shared glob pattern matching utility
│   │   └── AnalysisResult.java    # MODIFY - update summary with output point config breakdown
│   └── config/
│       ├── AnalysisConfig.java    # MODIFY - add OutputPointConfig inner class + outputPoints field
│       └── ConfigLoader.java      # NO CHANGES (Jackson handles new fields automatically)
├── src/test/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── OutputPointDetectorTest.java # MODIFY - add config tests
│   │   ├── OutputPointResultTest.java   # NEW
│   │   ├── PatternMatcherTest.java      # NEW (if extracting utility)
│   │   └── EntryPointDetectorTest.java  # VERIFY - still passes after extraction
│   └── config/
│       ├── AnalysisConfigTest.java      # MODIFY - add OutputPointConfig tests
│       └── ConfigLoaderTest.java        # MODIFY - add YAML fixture test
├── src/test/resources/fixtures/
│   ├── config-with-output-points.yaml   # NEW - test fixture
│   └── config-full.yaml                 # NEW or MODIFY - add outputPoints section

services-graph-cli/
├── src/test/java/com/servicesgraph/cli/commands/
│   └── AnalyzeCommandTest.java          # POSSIBLY MODIFY - verify summary format
```

**Frontend: NO CHANGES** — This story is backend-only configuration. The frontend already displays output points from Story 4.3. No new UI elements needed.

### Library/Framework Requirements

No new dependencies needed. All required libraries already available:
- Jackson YAMLMapper for config deserialization (already in core)
- `java.util.regex.Pattern` for glob pattern matching (JDK standard)
- SLF4J for logging (already in core)
- JUnit 5 + AssertJ for testing (already in core)

### Testing Requirements

**Test naming convention:** `should_<expected>_when_<condition>()`

**OutputPointDetectorTest.java (new tests to ADD):**

```java
// Config tests (add to existing test class)

@Test
void should_exclude_matching_output_points_when_exclude_patterns_configured() {
    // Graph with external nodes org.slf4j.Logger.info, com.rabbitmq.Client.send
    // Config: exclude ["org.slf4j.**"]
    // Expected: org.slf4j.Logger.info NOT marked, com.rabbitmq.Client.send IS marked
}

@Test
void should_force_include_when_forceInclude_overrides_exclude() {
    // Graph with external node org.springframework.jdbc.JdbcTemplate.query
    // Config: exclude ["org.springframework.**"], forceInclude ["org.springframework.jdbc.**"]
    // Expected: JdbcTemplate.query IS marked (forceInclude wins)
}

@Test
void should_use_force_included_type_when_force_included() {
    // Verify outputPointType = "FORCE_INCLUDED" for force-included nodes
}

@Test
void should_return_correct_result_counts() {
    // Verify OutputPointResult has correct finalCount, excludedCount, forceIncludedCount
}

@Test
void should_behave_same_as_no_config_when_config_is_empty() {
    // Empty OutputPointConfig → same results as null config
}

@Test
void should_behave_same_as_no_config_when_config_is_null() {
    // null config → same results as 4.3 behavior
}

@Test
void should_match_glob_star_single_segment() {
    // Pattern "org.slf4j.*" matches "org.slf4j.Logger" but NOT "org.slf4j.impl.SimpleLogger"
}

@Test
void should_match_glob_doublestar_cross_package() {
    // Pattern "org.slf4j.**" matches "org.slf4j.Logger" AND "org.slf4j.impl.SimpleLogger"
}
```

**PatternMatcherTest.java (if extracting):**

```java
@Test
void should_convert_glob_to_regex_single_star() { }

@Test
void should_convert_glob_to_regex_double_star() { }

@Test
void should_escape_special_regex_chars() { }

@Test
void should_match_node_by_id_or_label() { }
```

**ConfigLoader tests:**

```java
@Test
void should_deserialize_output_point_config_from_yaml() {
    // YAML with outputPoints.exclude and outputPoints.forceInclude
    // Verify AnalysisConfig.getOutputPoints() returns correct config
}

@Test
void should_return_empty_output_point_config_when_missing() {
    // YAML without outputPoints section
    // Verify getOutputPoints() returns empty config (not null)
}
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No outputPoints config in YAML | Defaults to empty config, detection unchanged from 4.3 |
| Empty exclude/forceInclude lists | No effect, standard detection applies |
| outputPoints config is null | Treat as empty config |
| Pattern matches all output points | All excluded, 0 output points reported |
| ForceInclude without exclude | Only forceInclude applies on top of standard detection |
| Exclude without forceInclude | Only exclude removes from standard detection |
| Both patterns match same node | ForceInclude wins (explicit override) |
| Glob pattern `*` vs `**` | `*` = single package segment, `**` = any depth |
| Invalid regex in glob pattern | Log WARN, skip that pattern, continue |
| Node with null className | Skip safely during pattern matching |

### Anti-Patterns to AVOID

1. **DO NOT create a new config loading mechanism** — Reuse existing ConfigLoader + Jackson YAMLMapper
2. **DO NOT change the detection algorithm for nodes without config** — Backward compatibility is critical
3. **DO NOT duplicate glob pattern matching code** — Extract to shared utility (PatternMatcher) or reuse from EntryPointDetector
4. **DO NOT make forceInclude re-mark internal (analyzed) nodes** — ForceInclude only applies to nodes that were ALREADY detected as output points (external), then excluded, then force-included back
5. **DO NOT forget null checks on config** — Config may be null if not present in YAML
6. **DO NOT modify ConfigLoader.java** — Jackson with `@JsonIgnoreProperties(ignoreUnknown=true)` already handles new fields
7. **DO NOT add frontend changes** — This story is backend-only configuration
8. **DO NOT add a new TYPE_FORCE_INCLUDED constant without careful thought** — The forceInclude should set `outputPointType = "FORCE_INCLUDED"` to distinguish from standard `"EXTERNAL_CALL"` detection (parallel to entry point types)
9. **DO NOT break existing OutputPointDetector tests** — Keep backward-compatible method signature

### Verification Commands

```bash
# Backend - Run new tests
cd services-graph-core
mvn test -Dtest=OutputPointDetectorTest
mvn test -Dtest=PatternMatcherTest
mvn test -Dtest=AnalysisConfigTest

# Backend - Run all core tests
cd services-graph-core
mvn test

# Backend - Run all tests
cd services-graph
mvn test

# Backend - Build
cd services-graph
mvn clean package

# Verify backward compatibility
# Run full analysis without config - should produce same results as 4.3
java -jar services-graph-cli/target/services-graph-cli.jar analyze --project /path/to/sample

# Verify config applied
# Create .services-graph.yaml with outputPoints section, re-run analysis
# Summary should show "(X excluded, Y force-included)" breakdown
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Epic 4]
- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.4]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-013 (Hybrid Graph Model)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-025 (Hierarchical Configuration)]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-3-detect-output-points-external-calls.md]
- [Source: _bmad-output/implementation-artifacts/4-2-configure-entry-point-detection.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/ConfigLoader.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointResult.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointDetector.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java]
- [Source: services-graph-web/src/types/Graph.ts]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

### Completion Notes List

- Implemented OutputPointConfig as static inner class in AnalysisConfig, mirroring EntryPointConfig exactly
- Created OutputPointResult record with standard() factory method
- Extracted shared glob pattern matching to PatternMatcher utility class (used by both EntryPointDetector and OutputPointDetector)
- Updated EntryPointDetector to delegate to PatternMatcher (no behavior change, verified by existing tests)
- Updated OutputPointDetector with three-step detection algorithm: standard -> exclude -> forceInclude
- Backward-compatible: detectOutputPoints(Graph, Set) delegates to detectOutputPointsWithResult with null config
- Updated BytecodeAnalyzer.detectOutputPoints() to pass config and store result counts in GraphMetadata
- Added excludedOutputPointCount and forceIncludedOutputPointCount to GraphMetadata with @JsonInclude(NON_DEFAULT)
- Updated AnalysisResult.getSummary() to show output point config breakdown in parentheses
- All 317 core tests pass (45 new), 88 CLI tests pass, 238 frontend tests pass = 643 total, 0 failures

### Code Review Fixes Applied
- [H1] Updated GraphMetadata Javadoc to include new output point config fields
- [H2] Created AnalysisResultTest with 6 tests covering output point summary format
- [H3] Removed unused NodeType import from OutputPointDetectorTest
- [M2] Removed dead EntryPointDetector.globToRegex() delegate, updated tests to use PatternMatcher directly
- [M3] Added null-safety to PatternMatcher.matchesAnyPattern() for node/id/label
- [L2] Fixed AC#1 wording: "include" → "forceInclude"

### Change Log

- 2026-01-26: Implemented Story 4.4 - Configure Output Point Detection (all 8 tasks completed)
- 2026-01-26: Code review: fixed 6 issues (3 HIGH, 2 MEDIUM, 1 LOW), added AnalysisResultTest

### File List

New files:
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointResult.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/PatternMatcher.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/OutputPointResultTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/PatternMatcherTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/AnalysisResultTest.java
- services-graph-core/src/test/resources/fixtures/config-with-output-points.yaml

Modified files:
- services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointDetector.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java
- services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java
- services-graph-core/src/test/java/com/servicesgraph/core/config/AnalysisConfigTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/config/ConfigLoaderTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/OutputPointDetectorTest.java
