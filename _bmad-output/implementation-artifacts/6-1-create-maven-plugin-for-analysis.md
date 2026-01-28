# Story 6.1: Create Maven Plugin for Analysis

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to run the analysis as part of my Maven build,
So that I can automate graph generation in my CI/CD pipeline.

## Acceptance Criteria

1. **Given** I have added the services-graph-maven-plugin to my pom.xml
   **When** I run `mvn services-graph:analyze`
   **Then** The bytecode analysis is executed on the project
   **And** A `services-graph.json` file is generated in the target directory

2. **Given** the plugin runs
   **When** the analysis completes
   **Then** The plugin uses the same analysis engine as the CLI (`BytecodeAnalyzer`, `ConfigLoader`, `JsonGraphStore`)
   **And** The output JSON format is identical to CLI output

3. **Given** the plugin configuration in pom.xml
   **When** I set `<outputDirectory>`, `<outputFileName>`, `<configFile>` parameters
   **Then** The plugin respects these configuration options
   **And** Default values are: `${project.build.directory}` for output dir, `services-graph.json` for filename

4. **Given** the project has no compiled classes (target/classes missing)
   **When** I run `mvn services-graph:analyze`
   **Then** The plugin fails with a clear error message: "No compiled classes found"
   **And** The build fails with `MojoExecutionException`

5. **Given** the plugin runs successfully
   **When** the analysis completes
   **Then** The plugin logs the analysis summary via Maven logger (`getLog().info(...)`)
   **And** The project name is derived from `${project.name}` (Maven project property)

6. **Given** the plugin is configured with a `<skip>true</skip>` parameter
   **When** I run `mvn services-graph:analyze`
   **Then** The plugin execution is skipped with an info log message

## Tasks / Subtasks

- [x] Task 1: Implement AnalyzeMojo with full analysis logic (AC: #1, #2, #5)
  - [x] 1.1 Replace placeholder `execute()` in `AnalyzeMojo.java` with actual analysis logic
  - [x] 1.2 Add `@Parameter` for `project` (`MavenProject`, `${project}`, readonly) to access project properties
  - [x] 1.3 Create `BytecodeAnalyzer`, call `analyzeDirectory()` on `target/classes` path
  - [x] 1.4 Load configuration via `ConfigLoader` (check for `.services-graph.yaml` in project basedir)
  - [x] 1.5 Set `analyzer.setAnalysisConfig(config)` before running analysis
  - [x] 1.6 Save result graph via `JsonGraphStore.save()` to resolved output path
  - [x] 1.7 Set `projectName` on graph metadata from `project.getName()`
  - [x] 1.8 Log analysis summary via `getLog().info(result.getSummary())`

- [x] Task 2: Add configurable parameters (AC: #3)
  - [x] 2.1 Keep existing `outputDirectory` parameter (`@Parameter(defaultValue = "${project.build.directory}")`)
  - [x] 2.2 Add `outputFileName` parameter (`@Parameter(defaultValue = "services-graph.json")`)
  - [x] 2.3 Add `configFile` parameter (`@Parameter(property = "services-graph.configFile")`) — optional, nullable
  - [x] 2.4 Resolve output path as `outputDirectory/outputFileName`

- [x] Task 3: Add skip support and error handling (AC: #4, #6)
  - [x] 3.1 Add `skip` parameter (`@Parameter(property = "services-graph.skip", defaultValue = "false")`)
  - [x] 3.2 At start of `execute()`, check `skip` flag and return early with info log
  - [x] 3.3 Validate that `target/classes` exists; throw `MojoExecutionException` if missing
  - [x] 3.4 Wrap `IOException` in `MojoExecutionException` with clear message

- [x] Task 4: Add AssertJ test dependency to maven-plugin pom.xml
  - [x] 4.1 Add `assertj-core` test dependency (managed version from parent)

- [x] Task 5: Write unit tests for AnalyzeMojo (AC: #1-#6)
  - [x] 5.1 Create `AnalyzeMojoTest.java` in `src/test/java/com/servicesgraph/maven/`
  - [x] 5.2 Test: `should_analyze_directory_and_produce_output()` — set up temp dir with compiled classes, verify JSON file created
  - [x] 5.3 Test: `should_fail_when_classes_directory_missing()` — verify MojoExecutionException
  - [x] 5.4 Test: `should_use_project_name_in_metadata()` — verify projectName from MavenProject
  - [x] 5.5 Test: `should_skip_when_skip_flag_is_true()` — verify no analysis runs, no output created
  - [x] 5.6 Test: `should_use_custom_output_filename()` — verify custom output file name
  - [x] 5.7 Test: `should_load_config_from_project_basedir()` — verify ConfigLoader invoked with correct path
  - [x] 5.8 Test: `should_load_config_from_explicit_path()` — verify configFile parameter used

- [x] Task 6: Run all tests and verify build (AC: #1-#6)
  - [x] 6.1 Run `mvn test -pl services-graph-maven-plugin` — all tests pass
  - [x] 6.2 Run `mvn clean package` — full build succeeds including plugin descriptor generation
  - [x] 6.3 Verify plugin descriptor in `target/classes/META-INF/maven/plugin.xml` lists the `analyze` goal with all parameters

## Dev Notes

### Architecture Compliance

**ADR-006: Maven Multi-Module Build**
- The `services-graph-maven-plugin` module already exists in the parent POM's `<modules>` section.
- Module `pom.xml` already declares `<packaging>maven-plugin</packaging>` and includes `maven-plugin-plugin` for descriptor generation.
- Dependencies already declared: `services-graph-core`, `maven-plugin-api`, `maven-plugin-annotations` (provided), `maven-core` (provided).

**ADR-002: Maven Plugin Goal**
- Goal name: `analyze` (already set via `@Mojo(name = "analyze")`)
- Default lifecycle phase: `PROCESS_CLASSES` (already set via `defaultPhase = LifecyclePhase.PROCESS_CLASSES`)
- Invocation: `mvn services-graph:analyze` or bound to lifecycle phase

**Module Dependency Order:** `annotations <- core <- maven-plugin`
- The plugin depends ONLY on `services-graph-core`. It must NOT depend on `services-graph-cli` or Spring Boot.

### Critical Implementation Details

**1. Follow AnalyzeCommand Pattern Exactly**

The CLI `AnalyzeCommand.java` (`services-graph-cli`) implements the same analysis flow. The Mojo MUST replicate this exact pattern:

```java
// 1. Resolve paths
Path classesPath = new File(project.getBuild().getOutputDirectory()).toPath();
Path resolvedOutputPath = outputDirectory.toPath().resolve(outputFileName);

// 2. Load configuration
ConfigLoader configLoader = new ConfigLoader();
AnalysisConfig config;
if (configFile != null && configFile.exists()) {
    config = configLoader.loadConfigFile(configFile.toPath());
} else {
    config = configLoader.loadConfig(project.getBasedir().toPath());
}
analyzer.setAnalysisConfig(config);

// 3. Run analysis
AnalysisResult result = analyzer.analyzeDirectory(classesPath);

// 4. Set project name
result.getGraph().getMetadata().setProjectName(project.getName());

// 5. Save output
graphStore.save(result.getGraph(), resolvedOutputPath);

// 6. Log summary
getLog().info("Analysis complete: " + result.getSummary());
getLog().info("Output: " + resolvedOutputPath);
```

**2. MavenProject Access**

```java
@Parameter(defaultValue = "${project}", readonly = true, required = true)
private MavenProject project;
```

This gives access to:
- `project.getName()` — human-readable project name
- `project.getBasedir()` — project root directory (for config discovery)
- `project.getBuild().getOutputDirectory()` — `target/classes` path

**3. Parameter Annotations**

```java
@Parameter(defaultValue = "${project.build.directory}", property = "outputDir", required = true)
private File outputDirectory;

@Parameter(defaultValue = "services-graph.json", property = "services-graph.outputFileName")
private String outputFileName;

@Parameter(property = "services-graph.configFile")
private File configFile;  // nullable — optional

@Parameter(property = "services-graph.skip", defaultValue = "false")
private boolean skip;
```

**4. Error Handling Pattern**

```java
@Override
public void execute() throws MojoExecutionException {
    if (skip) {
        getLog().info("Skipping services-graph analysis");
        return;
    }
    try {
        // ... analysis logic
    } catch (IOException e) {
        throw new MojoExecutionException("Analysis failed: " + e.getMessage(), e);
    }
}
```

### Previous Story Intelligence

**From Story 5.2 (Resolve Spring DI):**
- `BytecodeAnalyzer` constructor is no-arg: `new BytecodeAnalyzer()`
- Config is set via `analyzer.setAnalysisConfig(config)` BEFORE calling `analyzeDirectory()`
- `AnalysisResult.getSummary()` returns a one-line summary string
- `AnalysisResult.getGraph()` returns the `Graph` for metadata updates and persistence
- 400 tests currently passing in core module

**From Story 4.7 (Analysis Scope Configuration):**
- `ConfigLoader.loadConfig(Path projectRoot)` looks for `.services-graph.yaml` in the given directory
- `ConfigLoader.loadConfigFile(Path configFile)` loads from a specific file path
- If no config found, returns `AnalysisConfig.defaults()` (empty patterns)

**From AnalyzeCommand.java (reference implementation):**
- Path resolution: `projectPath.toAbsolutePath().normalize()`
- Classes directory: `resolvedProjectPath.resolve("target/classes")`
- Validation: check `Files.isDirectory(classesPath)` before analysis
- Graph metadata: `result.getGraph().getMetadata().setProjectName(projectName)`
- Persistence: `graphStore.save(result.getGraph(), resolvedOutputPath)`
- Summary: `result.getSummary()` + `result.hasWarnings()` / `result.getWarnings()`

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

```
cf5d9a1 [review] 5.1+5.2: Source line mapping & Spring DI resolution
85f6cbb [review] 4.7: Configure Analysis Scope (Packages to Analyze)
```

### Project Structure Notes

```
services-graph-maven-plugin/                       # FR23
├── pom.xml                                        # EXISTS — packaging=maven-plugin, dependencies correct
└── src/
    ├── main/java/com/servicesgraph/maven/
    │   └── AnalyzeMojo.java                       # EXISTS — MODIFY (replace placeholder with real logic)
    └── test/java/com/servicesgraph/maven/
        └── AnalyzeMojoTest.java                   # NEW — unit tests for Mojo
```

**Files to modify:**
- `services-graph-maven-plugin/pom.xml` — add assertj-core test dependency
- `services-graph-maven-plugin/src/main/java/com/servicesgraph/maven/AnalyzeMojo.java` — REPLACE placeholder with full analysis logic

**Files to create:**
- `services-graph-maven-plugin/src/test/java/com/servicesgraph/maven/AnalyzeMojoTest.java` — unit tests

**Files NOT to modify:**
- `services-graph-core/` — no changes needed, all APIs already exist
- `services-graph-cli/` — no changes needed
- Parent `pom.xml` — no changes needed (module already declared)

### Library/Framework Requirements

**Already declared in parent pom.xml (no additions needed):**
- `maven-plugin-api` 3.9.6
- `maven-plugin-annotations` 3.10.2 (provided)
- `maven-core` 3.9.6 (provided) — provides `MavenProject`
- `services-graph-core` (internal)

**Add to maven-plugin pom.xml (test scope):**
- `assertj-core` (managed version from parent) — not currently in module pom.xml

**NOT needed:**
- Spring Boot — the plugin is Spring-independent
- Picocli — CLI only
- maven-plugin-testing-harness — use direct unit tests instead (simpler, follows project pattern)

### Testing Requirements

**Test pattern:** Direct unit tests with mock `MavenProject`. Use `java.lang.reflect.Field` or setter methods to inject Mojo parameters for testing.

**MavenProject mock approach:**
```java
// Use a real MavenProject with minimal setup (maven-core provides it)
MavenProject project = new MavenProject();
project.setName("test-project");
project.getBuild().setOutputDirectory(tempDir.resolve("target/classes").toString());
project.setFile(tempDir.resolve("pom.xml").toFile());
```

**Test fixture:** Copy compiled `.class` files from the test resources or use a minimal temp directory with the `services-graph-annotations` compiled class as a fixture.

**Simpler alternative:** Use the existing test fixtures from `services-graph-core` tests — copy a `.class` file into a temp directory as test input.

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| `target/classes` does not exist | `MojoExecutionException` with clear message |
| `target/classes` is empty (no .class files) | Analysis runs, produces empty graph (zero nodes/edges) — not an error |
| No `.services-graph.yaml` config file | Uses `AnalysisConfig.defaults()` — no error |
| `configFile` parameter set but file missing | `ConfigLoader` returns defaults — no error (matches CLI behavior) |
| `skip=true` | Logs info, returns immediately, no analysis |
| `outputDirectory` does not exist | Create parent directories before writing |
| Plugin bound to `process-classes` phase | Runs automatically after compilation |
| Multi-module Maven project | Each module runs independently (plugin executes per-module) |

### Anti-Patterns to AVOID

1. **DO NOT depend on `services-graph-cli`** — The plugin depends only on `services-graph-core`. Do not import CLI classes.
2. **DO NOT use Spring Boot in the plugin** — The plugin is a plain Maven plugin, not a Spring application.
3. **DO NOT use `System.out/err`** — Use `getLog().info()`, `getLog().warn()`, `getLog().error()` (Maven logger).
4. **DO NOT use maven-plugin-testing-harness** — Direct unit tests are simpler and follow existing project patterns.
5. **DO NOT create `GraphStore` interface implementations** — Reuse `JsonGraphStore` directly (same as CLI).
6. **DO NOT add a `classesDirectory` parameter** — Use `project.getBuild().getOutputDirectory()` which Maven already provides correctly for each module.
7. **DO NOT silently skip when classes directory is missing** — This is a build error that should fail the build.

### Verification Commands

```bash
# Plugin module — Run all tests
mvn test -pl services-graph-maven-plugin

# Full project build (includes plugin descriptor generation)
mvn clean package

# Verify plugin descriptor
cat services-graph-maven-plugin/target/classes/META-INF/maven/plugin.xml

# Test plugin manually on the project itself (after install)
mvn install -pl services-graph-annotations,services-graph-core,services-graph-maven-plugin -DskipTests
mvn services-graph:analyze -pl services-graph-core
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 6.1 — Create Maven Plugin for Analysis]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-006 (Maven Multi-Module Build)]
- [Source: _bmad-output/planning-artifacts/prd.md#FR23 (Plugin Maven)]
- [Source: _bmad-output/project-context.md — Module dependency order, naming conventions]
- [Source: services-graph-cli/src/main/java/com/servicesgraph/cli/commands/AnalyzeCommand.java — Reference implementation for analysis flow]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/ConfigLoader.java — Config loading API]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/config/AnalysisConfig.java — Config model]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java — Analysis engine API]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java — Result model with getSummary()]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/store/JsonGraphStore.java — Graph persistence]
- [Source: services-graph-maven-plugin/pom.xml — Existing module configuration]
- [Source: services-graph-maven-plugin/src/main/java/com/servicesgraph/maven/AnalyzeMojo.java — Existing scaffold to replace]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

None — clean implementation, no debugging required.

### Completion Notes List

- Replaced placeholder AnalyzeMojo with full analysis logic replicating the CLI AnalyzeCommand pattern
- Removed unused `basePackage` parameter from the placeholder scaffold
- Added `MavenProject`, `outputFileName`, `configFile`, and `skip` parameters
- Uses `project.getBuild().getOutputDirectory()` for classes path (Maven-standard)
- Uses `project.getBasedir()` for config discovery (project root)
- Error handling: MojoExecutionException for missing classes dir, IOException wrapped in MojoExecutionException
- Warnings logged via `getLog().warn()` (Maven logger, not System.err)
- Tests use reflection to inject private Mojo fields (standard Maven plugin testing pattern without harness)
- Tests use real MavenProject with minimal setup (no mocking framework needed)
- 8 unit tests covering all 6 acceptance criteria
- 400 core tests + 8 plugin tests all passing
- Plugin descriptor correctly generated with all 5 parameters

### File List

- `services-graph-maven-plugin/src/main/java/com/servicesgraph/maven/AnalyzeMojo.java` — MODIFIED (replaced placeholder with full analysis logic)
- `services-graph-maven-plugin/pom.xml` — MODIFIED (added assertj-core test dependency)
- `services-graph-maven-plugin/src/test/java/com/servicesgraph/maven/AnalyzeMojoTest.java` — NEW (8 unit tests)
