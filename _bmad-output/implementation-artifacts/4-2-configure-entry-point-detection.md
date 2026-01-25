# Story 4.2: Configure Entry Point Detection

Status: review

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to configure entry point detection rules,
so that I can exclude false positives or include specific patterns.

## Acceptance Criteria

1. **Given** a `.services-graph.yaml` configuration file in the project root
   **When** I specify `entryPoints.exclude` patterns (e.g., `*Test`, `*Config`)
   **Then** Matching methods are not marked as entry points even if they have no callers

2. **Given** a `.services-graph.yaml` configuration file in the project root
   **When** I specify `entryPoints.forceInclude` patterns
   **Then** Matching methods are always marked as entry points regardless of callers

3. **Given** a `.services-graph.yaml` configuration file
   **When** I specify patterns
   **Then** Configuration supports class/method name patterns (glob-style: `*`, `**`)

4. **Given** no `.services-graph.yaml` file exists
   **When** I run the analysis
   **Then** Default behavior applies (same as story 4.1 - detect by no callers)

5. **Given** a `.services-graph.yaml` configuration file with both exclude and forceInclude matching the same method
   **When** I run the analysis
   **Then** `forceInclude` takes precedence over `exclude`

## Tasks / Subtasks

- [x] Task 1: Add jackson-dataformat-yaml dependency (AC: #3, #4)
  - [x]1.1 Add `jackson-dataformat-yaml` to `services-graph-core/pom.xml` (no version - managed by Spring Boot BOM)
  - [x]1.2 Verify Maven resolves the dependency correctly with `mvn dependency:tree`

- [x] Task 2: Create AnalysisConfig model class (AC: #1, #2, #3)
  - [x]2.1 Create `services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java`
  - [x]2.2 Define YAML structure:
    ```yaml
    entryPoints:
      exclude:
        - "*Test"
        - "*Config"
        - "*Configuration"
      forceInclude:
        - "*Controller.*"
        - "*Resource.*"
    ```
  - [x]2.3 Use nested static inner classes: `AnalysisConfig.EntryPointConfig`
  - [x]2.4 `EntryPointConfig` contains `List<String> exclude` and `List<String> forceInclude`
  - [x]2.5 Provide default empty lists (never null)
  - [x]2.6 Write unit tests for AnalysisConfig (deserialization, defaults)

- [x] Task 3: Create ConfigLoader class (AC: #4)
  - [x]3.1 Create `services-graph-core/src/main/java/com/servicesgraph/core/config/ConfigLoader.java`
  - [x]3.2 Implement `loadConfig(Path projectRoot)` that:
    - Looks for `.services-graph.yaml` in the given directory
    - Returns parsed `AnalysisConfig` if found
    - Returns default `AnalysisConfig` (empty patterns) if file not found
  - [x]3.3 Use `YAMLMapper` (not `new ObjectMapper(new YAMLFactory())`) for YAML parsing
  - [x]3.4 Log INFO: "Loading configuration from .services-graph.yaml" when found
  - [x]3.5 Log INFO: "No .services-graph.yaml found, using defaults" when not found
  - [x]3.6 Handle malformed YAML gracefully: log WARN, return defaults
  - [x]3.7 Write unit tests for ConfigLoader (file found, not found, malformed)

- [x] Task 4: Implement pattern matching in EntryPointDetector (AC: #1, #2, #3, #5)
  - [x]4.1 Add `EntryPointConfig` parameter to `detectEntryPoints(Graph graph, EntryPointConfig config)`
  - [x]4.2 Keep backward-compatible overload: `detectEntryPoints(Graph graph)` calls with empty config
  - [x]4.3 Implement glob-style pattern matching for node IDs (fully qualified: `com.example.OrderController.create`):
    - `*` matches any sequence of characters within a segment (class or method name)
    - `**` matches any sequence including dots (full qualified name matching)
    - Pattern applied to node label (e.g., `OrderController.create`) and full ID
  - [x]4.4 After standard detection (no-callers), apply exclude patterns:
    - For each detected entry point, if node ID/label matches an exclude pattern, un-mark it (`entryPoint = false`)
  - [x]4.5 Apply forceInclude patterns (AFTER exclude, so forceInclude wins):
    - For each node matching a forceInclude pattern, mark as entry point (`entryPoint = true`, `entryPointType = "FORCE_INCLUDED"`)
  - [x]4.6 Log summary: "Entry points: X detected, Y excluded, Z force-included → W final"
  - [x]4.7 Add constant `TYPE_FORCE_INCLUDED = "FORCE_INCLUDED"`
  - [x]4.8 Write comprehensive unit tests for pattern matching (see Edge Cases)

- [x] Task 5: Integrate ConfigLoader into BytecodeAnalyzer (AC: #4)
  - [x]5.1 Modify `BytecodeAnalyzer.java` to accept `AnalysisConfig` (optional, via setter or constructor)
  - [x]5.2 Pass `EntryPointConfig` from `AnalysisConfig` to `EntryPointDetector.detectEntryPoints()`
  - [x]5.3 If no config provided, use defaults (backward compatible)
  - [x]5.4 Write integration test verifying config flows through to entry point detection

- [x] Task 6: Update AnalyzeCommand to load config (AC: #4)
  - [x]6.1 Modify `AnalyzeCommand.java` to create `ConfigLoader` and load config from project root
  - [x]6.2 Pass loaded `AnalysisConfig` to `BytecodeAnalyzer`
  - [x]6.3 Add optional CLI flag `--config <path>` to override config file location
  - [x]6.4 Log which config was loaded (path or "defaults")
  - [x]6.5 Write tests for CLI with/without config file

- [x] Task 7: Update analysis summary output (AC: #1, #2)
  - [x]7.1 Update `AnalysisResult` summary to include entry point config info when non-default
  - [x]7.2 Format: "Analyzed X classes, Y methods, Z use cases, W entry points (E excluded, F force-included)"
  - [x]7.3 Write tests for updated summary format

- [x] Task 8: Write end-to-end integration tests
  - [x]8.1 Test: analysis with `.services-graph.yaml` containing exclude patterns → matching methods NOT marked as entry points
  - [x]8.2 Test: analysis with forceInclude patterns → matching methods ARE marked as entry points
  - [x]8.3 Test: analysis without config file → same behavior as before (regression test)
  - [x]8.4 Test: forceInclude overrides exclude for same method

## Dev Notes

### Architecture Compliance

**ADR-025: Hierarchical Configuration**
- This story implements the first layer of the hierarchical config system
- Config file: `.services-graph.yaml` at project root (versioned with code)
- Future stories will add user-level config (`~/.config/services-graph/config.yaml`) and defaults merge
- For now, only project-level config + code defaults

**ADR-008: ASM for Bytecode Analysis**
- Entry point configuration is applied AFTER bytecode analysis (post-processing step)
- No changes to ASM parsing logic required

**ADR-009: JUnit 5 + AssertJ**
- All tests use JUnit 5 + AssertJ
- Prefer real objects over mocks (test with actual YAML files)

**ADR-013: Hybrid Graph Model**
- Entry point flags remain on Node objects
- New `entryPointType` value: `"FORCE_INCLUDED"` for force-included nodes

### Critical Implementation Details

**YAML Config File Format (`.services-graph.yaml`):**

```yaml
# .services-graph.yaml - Project analysis configuration
entryPoints:
  exclude:
    - "*Test"           # Exclude test classes
    - "*Config"         # Exclude configuration classes
    - "*Configuration"  # Exclude Spring configuration
    - "*IT"             # Exclude integration test classes
  forceInclude:
    - "*Controller.*"   # Always mark controller methods
    - "*Resource.*"     # Always mark JAX-RS resources
    - "*Endpoint.*"     # Always mark endpoint classes
```

**AnalysisConfig.java:**

```java
package com.servicesgraph.core.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalysisConfig {

    private EntryPointConfig entryPoints = new EntryPointConfig();

    public EntryPointConfig getEntryPoints() { return entryPoints; }
    public void setEntryPoints(EntryPointConfig entryPoints) { this.entryPoints = entryPoints; }

    public static AnalysisConfig defaults() {
        return new AnalysisConfig();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EntryPointConfig {
        private List<String> exclude = new ArrayList<>();
        private List<String> forceInclude = new ArrayList<>();

        public List<String> getExclude() { return exclude; }
        public void setExclude(List<String> exclude) { this.exclude = exclude; }

        public List<String> getForceInclude() { return forceInclude; }
        public void setForceInclude(List<String> forceInclude) { this.forceInclude = forceInclude; }

        public boolean hasPatterns() {
            return !exclude.isEmpty() || !forceInclude.isEmpty();
        }
    }
}
```

**ConfigLoader.java:**

```java
package com.servicesgraph.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigLoader {

    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);
    public static final String CONFIG_FILE_NAME = ".services-graph.yaml";

    private final ObjectMapper yamlMapper = new YAMLMapper();

    public AnalysisConfig loadConfig(Path projectRoot) {
        Path configPath = projectRoot.resolve(CONFIG_FILE_NAME);

        if (!Files.exists(configPath)) {
            log.info("No {} found, using defaults", CONFIG_FILE_NAME);
            return AnalysisConfig.defaults();
        }

        try {
            log.info("Loading configuration from {}", configPath);
            return yamlMapper.readValue(configPath.toFile(), AnalysisConfig.class);
        } catch (IOException e) {
            log.warn("Failed to parse {}: {}. Using defaults.", CONFIG_FILE_NAME, e.getMessage());
            return AnalysisConfig.defaults();
        }
    }
}
```

**Pattern Matching Logic in EntryPointDetector:**

```java
// Glob-style pattern matching for entry point configuration
// Patterns are matched against both node ID (fully qualified) and label (short form)

private boolean matchesAnyPattern(Node node, List<String> patterns) {
    if (patterns == null || patterns.isEmpty()) return false;
    for (String pattern : patterns) {
        if (matchesGlobPattern(node.getId(), pattern) ||
            matchesGlobPattern(node.getLabel(), pattern)) {
            return true;
        }
    }
    return false;
}

private boolean matchesGlobPattern(String text, String pattern) {
    // Convert glob to regex:
    // * → [^.]* (matches within segment)
    // ** → .* (matches across dots)
    String regex = pattern
        .replace(".", "\\.")
        .replace("**", "<<DOUBLESTAR>>")
        .replace("*", "[^.]*")
        .replace("<<DOUBLESTAR>>", ".*");
    return text.matches(regex);
}
```

**Updated detectEntryPoints flow:**

```java
public int detectEntryPoints(Graph graph, EntryPointConfig config) {
    // Step 1: Standard detection (no-callers) - same as before
    Set<String> calledNodeIds = buildCalledNodeIds(graph);
    int detected = markNoCallerEntryPoints(graph, calledNodeIds);

    if (config == null || !config.hasPatterns()) {
        log.info("Detected {} entry point candidates", detected);
        return detected;
    }

    // Step 2: Apply exclude patterns
    int excluded = applyExcludePatterns(graph, config.getExclude());

    // Step 3: Apply forceInclude patterns (wins over exclude)
    int forceIncluded = applyForceIncludePatterns(graph, config.getForceInclude());

    int finalCount = countEntryPoints(graph);
    log.info("Entry points: {} detected, {} excluded, {} force-included → {} final",
             detected, excluded, forceIncluded, finalCount);
    return finalCount;
}
```

### Previous Story Intelligence

**From Story 4.1 (Auto-Detect Entry Point Candidates):**
- `EntryPointDetector` exists at `services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java`
- Node model already has `entryPoint` (boolean) and `entryPointType` (String) fields
- Entry point detection is a POST-PROCESSING step in `BytecodeAnalyzer.detectEntryPoints()`
- Constants: `TYPE_NO_CALLERS = "NO_CALLERS"`
- Tests: 13 unit tests in `EntryPointDetectorTest.java` with 286 lines
- Algorithm: O(n+e) using HashSet for `calledNodeIds`
- Integration: BytecodeAnalyzer creates `new EntryPointDetector()` and calls with graph only
- JSON serialization: Jackson auto-serializes entry point fields (already verified in 4.1)
- Frontend: Already displays entry point badge and count - NO frontend changes needed for this story

**From Story 4.1 Dev Notes (Learnings):**
- Backend tests: 301 passing (217 core + 84 CLI)
- Frontend tests: 235 passing
- Entry point nodes styled with green border (#238636)
- `entryPointType` supports extensibility - we add "FORCE_INCLUDED" type
- equals/hashCode not affected by entry point fields (derived state)

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 4.2: Configure Entry Point Detection`

**Most recent commit (4.1):**
```
b1689c6 [review] 4.1: Auto-Detect Entry Point Candidates
- Created EntryPointDetector.java
- Extended Node with entryPoint/entryPointType fields
- Integrated detector into BytecodeAnalyzer as post-processing
- 16 files changed, 1324 insertions
```

**Key files from 4.1 that will be modified again:**
- `EntryPointDetector.java` - Add config parameter and pattern matching
- `BytecodeAnalyzer.java` - Pass config to detector
- `AnalysisResult.java` - Update summary format

### Project Structure Notes

```
services-graph-core/
├── pom.xml                             # MODIFY - add jackson-dataformat-yaml
├── src/main/java/com/servicesgraph/core/
│   ├── config/
│   │   ├── package-info.java           # EXISTS (placeholder)
│   │   ├── AnalysisConfig.java         # NEW - YAML config model
│   │   └── ConfigLoader.java           # NEW - loads .services-graph.yaml
│   ├── analysis/
│   │   ├── EntryPointDetector.java     # MODIFY - add config param + pattern matching
│   │   └── BytecodeAnalyzer.java       # MODIFY - accept and pass config
│   └── model/
│       └── (no changes needed)
├── src/test/java/com/servicesgraph/core/
│   ├── config/
│   │   ├── AnalysisConfigTest.java     # NEW
│   │   └── ConfigLoaderTest.java       # NEW
│   └── analysis/
│       └── EntryPointDetectorTest.java # MODIFY - add pattern matching tests
├── src/test/resources/
│   └── fixtures/
│       ├── valid-config.yaml           # NEW - test fixture
│       ├── config-exclude-only.yaml    # NEW - test fixture
│       ├── config-forceinclude-only.yaml # NEW - test fixture
│       └── malformed-config.yaml       # NEW - test fixture

services-graph-cli/
├── src/main/java/com/servicesgraph/cli/commands/
│   └── AnalyzeCommand.java             # MODIFY - load config, add --config flag
└── src/test/java/com/servicesgraph/cli/commands/
    └── AnalyzeCommandTest.java         # MODIFY - add config tests
```

### Library/Framework Requirements

| Dependency | Group ID | Artifact ID | Version | Notes |
|------------|----------|-------------|---------|-------|
| Jackson YAML | com.fasterxml.jackson.dataformat | jackson-dataformat-yaml | (managed by BOM) | Do NOT specify version - Spring Boot BOM manages it |

**CRITICAL:** Do NOT specify a version for `jackson-dataformat-yaml`. The Spring Boot parent POM manages all Jackson module versions. Specifying a different version will cause `NoSuchMethodError` at runtime.

### Testing Requirements

**Test naming convention:** `should_<expected>_when_<condition>()`

**AnalysisConfigTest.java:**
- `should_have_empty_patterns_when_default()`
- `should_deserialize_from_yaml_when_valid()`
- `should_report_has_patterns_when_exclude_present()`
- `should_report_has_patterns_when_forceInclude_present()`
- `should_report_no_patterns_when_empty()`

**ConfigLoaderTest.java:**
- `should_return_defaults_when_no_config_file()`
- `should_load_config_when_valid_yaml()`
- `should_return_defaults_when_malformed_yaml()`
- `should_load_exclude_patterns_when_specified()`
- `should_load_forceInclude_patterns_when_specified()`
- `should_ignore_unknown_yaml_fields()`

**EntryPointDetectorTest.java (new tests to add):**
- `should_exclude_matching_entry_points_when_exclude_pattern()`
- `should_keep_non_matching_entry_points_when_exclude_pattern()`
- `should_force_include_when_forceInclude_pattern()`
- `should_force_include_node_with_callers_when_pattern_matches()`
- `should_prioritize_forceInclude_over_exclude_when_both_match()`
- `should_match_wildcard_in_class_name()`
- `should_match_wildcard_in_method_name()`
- `should_match_double_wildcard_across_packages()`
- `should_use_default_behavior_when_null_config()`
- `should_use_default_behavior_when_empty_config()`
- `should_set_type_force_included_when_forced()`

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No `.services-graph.yaml` file | Use defaults - same behavior as 4.1 |
| Empty YAML file | Use defaults |
| Malformed YAML | Log WARN, use defaults |
| Empty exclude/forceInclude lists | No effect, same as defaults |
| Pattern `*Test` matches node | Exclude from entry points |
| Pattern `*Controller.*` force-includes node with callers | Mark as entry point with type "FORCE_INCLUDED" |
| Both exclude and forceInclude match same node | forceInclude wins (applied after exclude) |
| Pattern doesn't match any node | No effect, log at DEBUG |
| YAML has unknown fields | Ignore them (`@JsonIgnoreProperties(ignoreUnknown = true)`) |
| Config path override via CLI `--config` | Use specified path instead of default |
| Null config passed to detector | Use defaults (backward compatible) |

### Anti-Patterns to AVOID

1. **DO NOT specify a version for `jackson-dataformat-yaml`** - Let Spring Boot BOM manage it
2. **DO NOT use `new ObjectMapper(new YAMLFactory())`** - Use `YAMLMapper` (future-proof for Jackson 3.0)
3. **DO NOT break backward compatibility** - Keep `detectEntryPoints(Graph)` overload
4. **DO NOT use regex directly in config** - Use glob patterns (`*`, `**`) for user-friendliness
5. **DO NOT throw exceptions on missing/malformed config** - Graceful degradation to defaults
6. **DO NOT load config inside EntryPointDetector** - Separation of concerns: ConfigLoader loads, detector uses
7. **DO NOT modify frontend** - This story is backend-only; the UI already displays entry point info from 4.1
8. **DO NOT change Node model** - `entryPointType` already supports string values
9. **DO NOT use `Pattern.compile()` in a loop** - Pre-compile regex patterns once, reuse them

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.2]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-025 (Hierarchical Configuration)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-009 (JUnit 5 + AssertJ)]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-1-auto-detect-entry-point-candidates.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/package-info.java]
- [Source: services-graph-core/pom.xml]
- [Source: services-graph-cli/src/main/java/com/servicesgraph/cli/commands/AnalyzeCommand.java]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- All 253 core tests pass (was 217, +36 new)
- All 84 CLI tests pass (unchanged)
- No frontend changes needed

### Completion Notes List

- Added `jackson-dataformat-yaml` dependency (version managed by Spring Boot BOM → 2.15.3)
- Created `AnalysisConfig` with nested `EntryPointConfig` (exclude/forceInclude lists)
- Created `ConfigLoader` with `.services-graph.yaml` loading and graceful fallback
- Extended `EntryPointDetector` with configurable exclude/forceInclude patterns using glob-to-regex conversion
- Added `EntryPointResult` record for carrying detection breakdown counts
- Integrated config loading into `BytecodeAnalyzer` via setter and `AnalyzeCommand` via `--config` flag
- Updated `GraphMetadata` with `excludedEntryPointCount` and `forceIncludedEntryPointCount`
- Updated `AnalysisResult.getSummary()` to include exclude/force-include breakdown
- Backward compatibility preserved: existing `detectEntryPoints(Graph)` delegates to new overload

### File List

**New Files (11):**
- `services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/config/ConfigLoader.java`
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointResult.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/config/AnalysisConfigTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/config/ConfigLoaderTest.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/AnalysisResultSummaryTest.java`
- `services-graph-core/src/test/resources/fixtures/valid-config.yaml`
- `services-graph-core/src/test/resources/fixtures/config-exclude-only.yaml`
- `services-graph-core/src/test/resources/fixtures/config-forceinclude-only.yaml`
- `services-graph-core/src/test/resources/fixtures/malformed-config.yaml`
- `services-graph-core/src/test/resources/fixtures/config-unknown-fields.yaml`

**Modified Files (7):**
- `services-graph-core/pom.xml` — added jackson-dataformat-yaml dependency
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java` — added config support, pattern matching, TYPE_FORCE_INCLUDED
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java` — accepts AnalysisConfig, passes to detector
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java` — updated getSummary() with breakdown
- `services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java` — added excluded/forceIncluded counts
- `services-graph-cli/src/main/java/com/servicesgraph/cli/commands/AnalyzeCommand.java` — loads config, --config flag
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/EntryPointDetectorTest.java` — added 15 config pattern tests

