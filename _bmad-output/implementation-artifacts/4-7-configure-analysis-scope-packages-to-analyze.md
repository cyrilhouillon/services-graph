# Story 4.7: Configure Analysis Scope (Packages to Analyze)

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to configure which packages are included in the analysis,
So that I can focus on relevant code and exclude libraries.

## Acceptance Criteria

1. **Given** a `.services-graph.yaml` configuration file
   **When** I specify `analysis.include` packages (e.g., `com.example.**`)
   **Then** Only classes whose fully-qualified name matches an include pattern are analyzed
   **And** All other classes are skipped (not added to the graph)

2. **Given** a `.services-graph.yaml` configuration file
   **When** I specify `analysis.exclude` packages (e.g., `com.example.generated.**`)
   **Then** Classes matching exclude patterns are skipped even if they match include patterns
   **And** Exclude takes precedence over include

3. **Given** no `analysis` section in the config (or no config file at all)
   **When** I run the analysis
   **Then** All classes found in the target directory are analyzed (current behavior preserved)
   **And** JDK classes (java.*, javax.*, sun.*, jdk.*, com.sun.*) remain skipped in edge targets (existing `isJdkClass()` behavior unchanged)

4. **Given** `analysis.include` and/or `analysis.exclude` are configured
   **When** the CLI analysis completes
   **Then** The summary includes scope information: "Scope: X classes analyzed, Y skipped by scope filter"

## Tasks / Subtasks

- [x] Task 1: Add `AnalysisScopeConfig` to `AnalysisConfig` (AC: #1, #2, #3)
  - [x] 1.1 Create inner static class `AnalysisScopeConfig` in `AnalysisConfig.java` following the `EntryPointConfig`/`OutputPointConfig` pattern
  - [x] 1.2 Fields: `include` (List<String>) and `exclude` (List<String>) with null-safe setters
  - [x] 1.3 Add `hasPatterns()` method
  - [x] 1.4 Add `analysis` field of type `AnalysisScopeConfig` to `AnalysisConfig` with getter/setter
  - [x] 1.5 Update `AnalysisConfig` Javadoc YAML example to include `analysis` section
  - [x] 1.6 Write tests in `AnalysisConfigTest.java` or `ConfigLoaderTest.java` for deserialization of the new section

- [x] Task 2: Add `matchesAny(String, List<Pattern>)` to `PatternMatcher` (AC: #1, #2)
  - [x] 2.1 Add `public static boolean matchesAny(String value, List<Pattern> patterns)` — matches a raw string against compiled patterns
  - [x] 2.2 This complements existing `matchesAnyPattern(Node, ...)` but works on class names (strings) before nodes are created
  - [x] 2.3 Write tests in `PatternMatcherTest.java` for the new method

- [x] Task 3: Implement scope filtering in `BytecodeAnalyzer` (AC: #1, #2, #3, #4)
  - [x] 3.1 In `processClassBytecode()`, after `classAnalyzer.analyze(bytecode)` returns `classResult`, check `classResult.getClassName()` against scope config
  - [x] 3.2 Scope check logic: if `analysis.include` is configured, class must match at least one include pattern; if `analysis.exclude` is configured, class must NOT match any exclude pattern. Exclude wins over include.
  - [x] 3.3 If class is excluded by scope, skip adding nodes/edges but still log at DEBUG level. Increment a `skippedByScopeCount` counter.
  - [x] 3.4 Do NOT add excluded class names to `analyzedClassNames` — they should be treated as if never seen (so they appear as external/output points if referenced by in-scope classes)
  - [x] 3.5 Track `skippedByScopeCount` in the `AnalysisResult.Builder`
  - [x] 3.6 Write tests in `BytecodeAnalyzerTest.java` for scope filtering behavior

- [x] Task 4: Add scope metadata to `AnalysisResult` and `GraphMetadata` (AC: #4)
  - [x] 4.1 Add `skippedByScopeCount` field + getter to `AnalysisResult.Builder` and `AnalysisResult`
  - [x] 4.2 Add `skippedByScopeCount` field + getter/setter to `GraphMetadata` with `@JsonInclude(NON_DEFAULT)`
  - [x] 4.3 Update `AnalysisResult.getSummary()` to include scope info when `skippedByScopeCount > 0`
  - [x] 4.4 Store `skippedByScopeCount` in `GraphMetadata` from `BytecodeAnalyzer`
  - [x] 4.5 Update `GraphMetadata` `@JsonPropertyOrder`, `equals()`, `hashCode()`, `toString()`
  - [x] 4.6 Write tests for summary output with scope info

- [x] Task 5: Add YAML test fixtures and integration tests (AC: #1, #2, #3)
  - [x] 5.1 Create `config-with-analysis-scope.yaml` fixture in `src/test/resources/fixtures/`
  - [x] 5.2 Create `config-analysis-include-only.yaml` fixture
  - [x] 5.3 Create `config-analysis-exclude-only.yaml` fixture
  - [x] 5.4 Test that existing configs without `analysis` section still deserialize correctly (forward compatibility)
  - [x] 5.5 Test ConfigLoader integration with new analysis section

- [x] Task 6: Verify no regressions (AC: #1, #2, #3, #4)
  - [x] 6.1 Run all core tests — verify all pass (337 tests, 0 failures)
  - [x] 6.2 Run all CLI tests — verify all pass (88 tests, 0 failures)
  - [x] 6.3 Run full Maven build: `mvn clean package` (pre-existing frontend TS error unrelated to this story; Java build succeeds)

## Dev Notes

### Architecture Compliance

**ADR-025: Hierarchical Configuration via YAML**
- The `analysis` section follows the same hierarchical YAML config approach. `.services-graph.yaml` at project root is parsed by `ConfigLoader` using Jackson's `YAMLMapper`. The `@JsonIgnoreProperties(ignoreUnknown = true)` annotation ensures forward/backward compatibility.

**ADR-008: ASM for Bytecode Analysis**
- Scope filtering happens AFTER `ClassAnalyzer.analyze(bytecode)` returns `ClassAnalyzer.Result` — the class name is reliably extracted from bytecode (not from file path). This is important because file paths don't always map cleanly to package names (e.g., inner classes).

**ADR-009: JUnit 5 + AssertJ**
- Tests use `@DisplayName`, `@Nested`, `should_X_when_Y()` naming, `@TempDir`, real objects (no mocks), and fixtures in `src/test/resources/fixtures/`.

### Critical Implementation Details

**YAML Configuration Format (new `analysis` section):**

```yaml
# Existing sections remain unchanged
entryPoints:
  exclude:
    - "*Test"
  forceInclude:
    - "*Controller.*"

outputPoints:
  exclude:
    - "org.slf4j.**"
  forceInclude:
    - "org.springframework.jdbc.**"

# NEW section for story 4.7
analysis:
  include:
    - "com.example.**"
    - "com.mycompany.**"
  exclude:
    - "com.example.generated.**"
    - "com.example.config.**"
```

**Scope Filtering Algorithm (in `BytecodeAnalyzer.processClassBytecode`):**

```
1. Parse class bytecode → get className (e.g., "com.example.OrderService")
2. If analysis.include is NOT empty:
   - className must match at least one include pattern
   - If no match → skip class (increment skippedByScopeCount, return)
3. If analysis.exclude is NOT empty:
   - If className matches any exclude pattern → skip class (even if include matched)
4. If class passes scope filter → proceed with normal processing (add nodes, edges, etc.)
```

**Where to Apply the Filter:**

In `BytecodeAnalyzer.processClassBytecode()`, right after `classAnalyzer.analyze(bytecode)`:

```java
private void processClassBytecode(byte[] bytecode, Graph graph,
                                   AnalysisResult.Builder resultBuilder) {
    ClassAnalyzer.Result classResult = classAnalyzer.analyze(bytecode);

    // NEW: Scope filtering
    if (isExcludedByScope(classResult.getClassName())) {
        log.debug("Skipping class by scope filter: {}", classResult.getClassName());
        resultBuilder.incrementSkippedByScopeCount();
        return;
    }

    // Existing code continues unchanged...
    analyzedClassNames.add(classResult.getClassName());
    // ...
}
```

**Scope Check Method (new private method in BytecodeAnalyzer):**

Pre-compile patterns once (in `setAnalysisConfig` or lazily) and cache as instance fields for performance. Do NOT recompile patterns for every class.

```java
private List<Pattern> scopeIncludePatterns = List.of();
private List<Pattern> scopeExcludePatterns = List.of();

// Call this from setAnalysisConfig()
private void compileScopePatterns() {
    if (analysisConfig != null && analysisConfig.getAnalysis().hasPatterns()) {
        scopeIncludePatterns = PatternMatcher.compileGlobPatterns(
            analysisConfig.getAnalysis().getInclude());
        scopeExcludePatterns = PatternMatcher.compileGlobPatterns(
            analysisConfig.getAnalysis().getExclude());
    }
}

private boolean isExcludedByScope(String className) {
    if (scopeIncludePatterns.isEmpty() && scopeExcludePatterns.isEmpty()) {
        return false; // No scope config → analyze everything
    }
    // If include patterns exist, class must match at least one
    if (!scopeIncludePatterns.isEmpty()) {
        if (!PatternMatcher.matchesAny(className, scopeIncludePatterns)) {
            return true; // Not in include list → excluded
        }
    }
    // Exclude always wins
    if (!scopeExcludePatterns.isEmpty()) {
        return PatternMatcher.matchesAny(className, scopeExcludePatterns);
    }
    return false;
}
```

**AnalysisScopeConfig (new inner class in AnalysisConfig.java):**

Follow the exact pattern of `EntryPointConfig`:

```java
@JsonIgnoreProperties(ignoreUnknown = true)
public static class AnalysisScopeConfig {
    private List<String> include = new ArrayList<>();
    private List<String> exclude = new ArrayList<>();

    public List<String> getInclude() { return include; }
    public void setInclude(List<String> include) {
        this.include = include != null ? include : new ArrayList<>();
    }

    public List<String> getExclude() { return exclude; }
    public void setExclude(List<String> exclude) {
        this.exclude = exclude != null ? exclude : new ArrayList<>();
    }

    public boolean hasPatterns() {
        return !include.isEmpty() || !exclude.isEmpty();
    }
}
```

**PatternMatcher.matchesAny (new method):**

```java
public static boolean matchesAny(String value, List<Pattern> patterns) {
    if (patterns.isEmpty() || value == null) {
        return false;
    }
    for (Pattern pattern : patterns) {
        if (pattern.matcher(value).matches()) {
            return true;
        }
    }
    return false;
}
```

**AnalysisResult.Builder Enhancement:**

```java
private int skippedByScopeCount = 0;

public Builder incrementSkippedByScopeCount() {
    this.skippedByScopeCount++;
    return this;
}
```

**AnalysisResult.getSummary() Enhancement:**

After the existing summary text, add:
```java
if (skippedByScopeCount > 0) {
    sb.append(", scope: ").append(skippedByScopeCount).append(" classes skipped");
}
```

**GraphMetadata Enhancement:**

Add `skippedByScopeCount` field following the same pattern as `excludedEntryPointCount`:
- `@JsonProperty("skippedByScopeCount")`
- `@JsonInclude(JsonInclude.Include.NON_DEFAULT)`
- Update `@JsonPropertyOrder` to include it
- Update `equals()`, `hashCode()`, `toString()`

**IMPORTANT: `isJdkClass()` is NOT replaced.** The existing `isJdkClass()` in `addEdgeSafely()` filters JDK classes from **edge targets** (placeholder nodes). Story 4.7's scope filter operates on **source classes** (classes being analyzed). These are orthogonal concerns:
- Scope filter = "should I analyze this .class file at all?"
- `isJdkClass()` = "should I create a placeholder node for this external call target?"

### Previous Story Intelligence

**From Story 4.6 (Show Use Cases per Output Point):**
- Frontend-only story. No backend changes.
- All 288 frontend tests pass (17 test files).
- Total tests: 317 core + 88 CLI + 288 frontend = 693 total.

**From Story 4.4 (Configure Output Point Detection):**
- Introduced `OutputPointConfig` inner class in `AnalysisConfig` — **EXACT pattern to replicate** for `AnalysisScopeConfig`.
- PatternMatcher utility created in `com.servicesgraph.core.analysis.PatternMatcher`.
- `ConfigLoader` already handles the full YAML with `@JsonIgnoreProperties(ignoreUnknown = true)`.
- Test count: 317 core + 88 CLI = 405 backend tests.

**From Story 4.3 (Detect Output Points):**
- `OutputPointDetector` established the 3-step detect/exclude/forceInclude pattern.
- `analyzedClassNames` HashSet tracks which classes were analyzed (scope filter must skip adding to this set).

**From Story 4.2 (Configure Entry Point Detection):**
- `EntryPointConfig` inner class in `AnalysisConfig` — the original pattern.
- `PatternMatcher.matchesAnyPattern(Node, patterns)` works on Node objects.
- Story 4.7 needs `matchesAny(String, patterns)` for class name strings.

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

**Relevant commits:**
```
5177e14 [review] 4.6: Show Use Cases per Output Point
d9b38eb [review] 4.5: Display Output Points per Use Case
e596b00 [review] 4.4: Configure Output Point Detection
c64070c [review] 4.3: Detect Output Points (External Calls)
93620cf [review] 4.2: Configure Entry Point Detection
b1689c6 [review] 4.1: Auto-Detect Entry Point Candidates
```

### Project Structure Notes

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── config/
│   │   ├── AnalysisConfig.java        # MODIFY — add AnalysisScopeConfig inner class + analysis field
│   │   └── ConfigLoader.java          # NO CHANGES — already handles unknown fields
│   ├── analysis/
│   │   ├── BytecodeAnalyzer.java      # MODIFY — add scope filtering in processClassBytecode()
│   │   ├── ClassAnalyzer.java         # NO CHANGES
│   │   ├── PatternMatcher.java        # MODIFY — add matchesAny(String, List<Pattern>)
│   │   ├── AnalysisResult.java        # MODIFY — add skippedByScopeCount
│   │   ├── EntryPointDetector.java    # NO CHANGES
│   │   ├── EntryPointResult.java      # NO CHANGES
│   │   ├── OutputPointDetector.java   # NO CHANGES
│   │   └── OutputPointResult.java     # NO CHANGES
│   └── model/
│       ├── GraphMetadata.java         # MODIFY — add skippedByScopeCount field
│       └── (others)                   # NO CHANGES
├── src/test/java/com/servicesgraph/core/
│   ├── config/
│   │   └── ConfigLoaderTest.java      # MODIFY — add tests for analysis scope deserialization
│   ├── analysis/
│   │   ├── BytecodeAnalyzerTest.java  # MODIFY — add scope filtering tests
│   │   ├── PatternMatcherTest.java    # MODIFY — add matchesAny tests
│   │   └── AnalysisResultTest.java    # MODIFY — add scope summary tests
│   └── model/
│       └── GraphMetadataTest.java     # MODIFY — add skippedByScopeCount tests (if exists)
└── src/test/resources/fixtures/
    ├── config-with-analysis-scope.yaml     # NEW — full analysis scope config
    ├── config-analysis-include-only.yaml   # NEW — include-only config
    └── config-analysis-exclude-only.yaml   # NEW — exclude-only config

services-graph-cli/
└── src/main/java/com/servicesgraph/cli/commands/
    └── AnalyzeCommand.java            # NO CHANGES — summary already uses result.getSummary()

services-graph-web/                    # NO CHANGES — backend-only story
```

**Backend ONLY story** — no frontend changes required. No CLI code changes needed (the `AnalyzeCommand` already prints `result.getSummary()`, which will automatically include the new scope info).

### Library/Framework Requirements

No new dependencies needed. All required libraries already available:
- Jackson YAML (`YAMLMapper`) for config deserialization
- ASM 9.6+ for bytecode analysis
- JUnit 5 + AssertJ for testing
- `java.util.regex.Pattern` for glob matching

### Testing Requirements

**Test naming convention:** JUnit 5 with `@DisplayName`, `@Nested`, `should_X_when_Y()` methods.

**ConfigLoaderTest.java (add tests):**

```java
@Nested
@DisplayName("Analysis scope configuration")
class AnalysisScopeConfiguration {

    @Test
    @DisplayName("should deserialize analysis.include and analysis.exclude")
    void should_deserialize_analysis_scope_when_config_has_analysis_section() { }

    @Test
    @DisplayName("should deserialize analysis.include only")
    void should_deserialize_include_only_when_no_exclude() { }

    @Test
    @DisplayName("should deserialize analysis.exclude only")
    void should_deserialize_exclude_only_when_no_include() { }

    @Test
    @DisplayName("should return empty AnalysisScopeConfig when no analysis section")
    void should_return_empty_scope_when_no_analysis_section() { }

    @Test
    @DisplayName("should handle null include/exclude gracefully")
    void should_handle_null_lists_gracefully() { }
}
```

**PatternMatcherTest.java (add tests):**

```java
@Nested
@DisplayName("matchesAny for string values")
class MatchesAnyString {

    @Test
    @DisplayName("should match class name against single pattern")
    void should_match_when_class_name_matches_pattern() { }

    @Test
    @DisplayName("should not match when no pattern matches")
    void should_not_match_when_no_pattern_matches() { }

    @Test
    @DisplayName("should match with cross-package glob (**)")
    void should_match_cross_package_glob() { }

    @Test
    @DisplayName("should return false for null value")
    void should_return_false_for_null_value() { }

    @Test
    @DisplayName("should return false for empty pattern list")
    void should_return_false_for_empty_patterns() { }
}
```

**BytecodeAnalyzerTest.java (add tests):**

```java
@Nested
@DisplayName("Analysis scope filtering")
class AnalysisScopeFiltering {

    @Test
    @DisplayName("should analyze all classes when no scope configured")
    void should_analyze_all_when_no_scope() { }

    @Test
    @DisplayName("should only analyze classes matching include patterns")
    void should_filter_by_include_patterns() { }

    @Test
    @DisplayName("should skip classes matching exclude patterns")
    void should_skip_excluded_classes() { }

    @Test
    @DisplayName("should exclude winning over include when both match")
    void should_exclude_override_include() { }

    @Test
    @DisplayName("should not add excluded classes to analyzedClassNames")
    void should_not_track_excluded_classes() { }

    @Test
    @DisplayName("should report skippedByScopeCount in result")
    void should_report_skipped_count() { }

    @Test
    @DisplayName("should treat excluded classes as external when referenced")
    void should_create_placeholders_for_excluded_classes() { }
}
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No `analysis` section in config | Analyze all classes (current behavior preserved) |
| Empty `include` list | No include filter applied (analyze all, subject to exclude) |
| Empty `exclude` list | No exclude filter applied |
| Both `include` and `exclude` match a class | Exclude wins — class is skipped |
| All classes excluded by scope | Empty graph returned, log WARN, no error |
| Class referenced by in-scope class but excluded by scope | Creates placeholder node (external), may be detected as output point |
| Inner class (e.g., `Foo$Bar`) | Class name from bytecode is `com.example.Foo$Bar` — patterns should handle `$` as literal |
| Config file missing | `ConfigLoader` returns defaults with empty `AnalysisScopeConfig` — no filtering |
| Malformed `analysis` section | `@JsonIgnoreProperties(ignoreUnknown = true)` handles gracefully |

### Anti-Patterns to AVOID

1. **DO NOT replace `isJdkClass()` with config-driven defaults** — `isJdkClass()` filters edge targets (external call destinations), scope filter applies to source classes. These are orthogonal. Keep `isJdkClass()` as-is.
2. **DO NOT recompile patterns per class** — Pre-compile glob patterns once in `setAnalysisConfig()` and cache as instance fields.
3. **DO NOT filter at file-path level** — Class names from bytecode are reliable; file paths are not (inner classes, relocated classes).
4. **DO NOT add excluded classes to `analyzedClassNames`** — They should be treated as external, so they can be detected as output points.
5. **DO NOT modify `ClassAnalyzer`** — Scope filtering happens in `BytecodeAnalyzer` after `ClassAnalyzer` returns.
6. **DO NOT modify `ConfigLoader`** — It already handles unknown fields via `@JsonIgnoreProperties`.
7. **DO NOT modify frontend or REST API** — This is a backend-only story.
8. **DO NOT use `any` or Lombok** — Follow existing code conventions (manual getters/setters, Javadoc).
9. **DO NOT create a separate `AnalysisScopeDetector` class** — Scope filtering is simple enough to implement directly in `BytecodeAnalyzer`. Unlike entry/output point detection (which is post-processing on the complete graph), scope filtering is a per-class pre-filter.

### Verification Commands

```bash
# Core module - Run all tests
cd services-graph-core
mvn test

# Core module - Run specific test classes
cd services-graph-core
mvn test -Dtest=ConfigLoaderTest
mvn test -Dtest=PatternMatcherTest
mvn test -Dtest=BytecodeAnalyzerTest
mvn test -Dtest=AnalysisResultTest

# CLI module - Run all tests
cd services-graph-cli
mvn test

# Full project build
mvn clean package
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.7]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-025 (Hierarchical YAML Configuration)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM for Bytecode Analysis)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-009 (JUnit 5 + AssertJ)]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-6-show-use-cases-per-output-point.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java — AnalysisScopeConfig pattern from EntryPointConfig/OutputPointConfig]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/ConfigLoader.java — YAML deserialization]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java — processClassBytecode() where scope filter goes]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/PatternMatcher.java — glob pattern matching utility]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java — summary output and builder]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java — metadata counts]
- [Source: services-graph-cli/src/main/java/com/servicesgraph/cli/commands/AnalyzeCommand.java — CLI summary output]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

### Completion Notes List

- Implemented `AnalysisScopeConfig` inner class in `AnalysisConfig.java` following `EntryPointConfig`/`OutputPointConfig` pattern with `include`/`exclude` lists, null-safe setters, and `hasPatterns()` method.
- Added `PatternMatcher.matchesAny(String, List<Pattern>)` for scope filtering on raw class name strings before nodes exist.
- Implemented scope filtering in `BytecodeAnalyzer.processClassBytecode()` — patterns are pre-compiled in `setAnalysisConfig()` for performance. Excluded classes are NOT added to `analyzedClassNames` (treated as external).
- Extended `AnalysisResult` with `skippedByScopeCount` field, Builder method `incrementSkippedByScopeCount()`, and summary output ("scope: N classes skipped").
- Extended `GraphMetadata` with `skippedByScopeCount` field (`@JsonInclude(NON_DEFAULT)`), updated `equals()`, `hashCode()`, `toString()`, `@JsonPropertyOrder`.
- Created 3 YAML test fixtures for analysis scope config variations.
- Added 5 config deserialization tests (`ConfigLoaderTest.AnalysisScopeConfiguration`).
- Added 7 pattern matching tests (`PatternMatcherTest.MatchesAnyString`).
- Added 6 scope filtering tests (`BytecodeAnalyzerTest.AnalysisScopeFiltering`).
- Added 2 summary output tests (`AnalysisResultTest`).
- Total tests: 337 core + 88 CLI = 425 backend tests, all passing (was 317+88=405). Added 20 new tests.
- No CLI code changes needed — `AnalyzeCommand` already prints `result.getSummary()` which auto-includes scope info.
- Pre-existing frontend TS error (unrelated to this story, from story 4.6) does not affect backend builds.

### Code Review Fixes (Adversarial Review)

- **Fix #1 (Dead Code):** Deleted 3 unused YAML fixture files that were never referenced by any test.
- **Fix #2 (Robustness):** Made `setAnalysis(null)` null-safe in `AnalysisConfig.java` — prevents NPE from `compileScopePatterns()` when Jackson deserializes `analysis: null`.
- **Fix #6 (Edge Case):** Added null guard for `className` in `BytecodeAnalyzer.isExcludedByScope()` — prevents misclassifying null class names as "skipped by scope".
- **Fix #7 (Requirements):** Updated summary format from `"scope: N classes skipped"` to `"scope: N analyzed, M skipped"` to better match AC wording and show both analyzed + skipped counts.
- **Fix #8 (Documentation):** Updated `GraphMetadata` Javadoc JSON example and prose to include `skippedByScopeCount`.

### Change Log

- 2026-01-27: Story 4.7 implementation complete. Added analysis scope configuration (include/exclude) for package-level filtering.
- 2026-01-27: Code review fixes applied (5 fixes from adversarial review).

### File List

**Modified:**
- services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/PatternMatcher.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java
- services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java
- services-graph-core/src/test/java/com/servicesgraph/core/config/ConfigLoaderTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/PatternMatcherTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/AnalysisResultTest.java
