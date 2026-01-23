# Story 1.1: Initialize Maven Multi-Module Project Structure

Status: ready-for-dev

## Story

As a developer,
I want to have a properly structured Maven multi-module project,
So that I can build and extend services-graph with clear module boundaries.

## Acceptance Criteria

1. **Given** I have cloned the repository
   **When** I run `mvn clean install`
   **Then** The build succeeds with 5 modules: parent, annotations, core, cli, maven-plugin
   **And** Each module has proper dependencies declared
   **And** JDK 21 is configured as the target

2. **Given** the project is built
   **When** I examine the module dependencies
   **Then** `annotations` has zero external dependencies
   **And** `core` depends only on `annotations`
   **And** `cli` depends on `core`, Spring Boot, and Picocli
   **And** `maven-plugin` depends on `core` and Maven Plugin API

3. **Given** the project structure exists
   **When** I run `mvn dependency:tree`
   **Then** No circular dependencies exist between modules

## Tasks / Subtasks

- [ ] Task 1: Create parent POM with dependency management (AC: #1, #2)
  - [ ] 1.1 Create `pom.xml` at project root with `<packaging>pom</packaging>`
  - [ ] 1.2 Configure JDK 21 via `maven.compiler.source` and `target`
  - [ ] 1.3 Add `<dependencyManagement>` for all shared dependencies with versions
  - [ ] 1.4 Add `<pluginManagement>` for common plugins
  - [ ] 1.5 Define module list in `<modules>` section

- [ ] Task 2: Create services-graph-annotations module (AC: #2, #3)
  - [ ] 2.1 Create `services-graph-annotations/pom.xml` with parent reference
  - [ ] 2.2 Create package `com.servicesgraph.annotations`
  - [ ] 2.3 Create placeholder `package-info.java`
  - [ ] 2.4 Verify zero external dependencies

- [ ] Task 3: Create services-graph-core module (AC: #2, #3)
  - [ ] 3.1 Create `services-graph-core/pom.xml` with parent reference
  - [ ] 3.2 Add dependency on `services-graph-annotations`
  - [ ] 3.3 Add ASM dependency (9.6+)
  - [ ] 3.4 Add Jackson dependency for JSON
  - [ ] 3.5 Add JUnit 5 and AssertJ test dependencies
  - [ ] 3.6 Create package structure: `com.servicesgraph.core.{model,analysis,store,config}`
  - [ ] 3.7 Create placeholder classes for each package

- [ ] Task 4: Create services-graph-cli module (AC: #2, #3)
  - [ ] 4.1 Create `services-graph-cli/pom.xml` with parent reference
  - [ ] 4.2 Add dependency on `services-graph-core`
  - [ ] 4.3 Add Spring Boot starter dependencies
  - [ ] 4.4 Add Picocli dependencies
  - [ ] 4.5 Configure Spring Boot Maven plugin for fat JAR
  - [ ] 4.6 Create package `com.servicesgraph.cli`
  - [ ] 4.7 Create placeholder main class

- [ ] Task 5: Create services-graph-maven-plugin module (AC: #2, #3)
  - [ ] 5.1 Create `services-graph-maven-plugin/pom.xml` with `<packaging>maven-plugin</packaging>`
  - [ ] 5.2 Add dependency on `services-graph-core`
  - [ ] 5.3 Add Maven Plugin API and annotations dependencies
  - [ ] 5.4 Create package `com.servicesgraph.maven`
  - [ ] 5.5 Create placeholder Mojo class

- [ ] Task 6: Validate build and structure (AC: #1, #2, #3)
  - [ ] 6.1 Run `mvn clean install` and verify success
  - [ ] 6.2 Run `mvn dependency:tree` and verify no circular deps
  - [ ] 6.3 Create basic `.gitignore` for Maven projects
  - [ ] 6.4 Create `.editorconfig` for consistent formatting

## Dev Notes

### Project Structure

Create the following exact structure:

```
services-graph/
├── pom.xml                          # Parent POM
├── .gitignore
├── .editorconfig
├── services-graph-annotations/      # Zero-dep annotation JAR
│   ├── pom.xml
│   └── src/main/java/com/servicesgraph/annotations/
│       └── package-info.java
├── services-graph-core/             # Analysis engine + graph model
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/servicesgraph/core/
│       │   ├── model/
│       │   ├── analysis/
│       │   ├── store/
│       │   └── config/
│       └── test/java/com/servicesgraph/core/
├── services-graph-cli/              # CLI + API server
│   ├── pom.xml
│   └── src/main/java/com/servicesgraph/cli/
├── services-graph-maven-plugin/     # Maven plugin
│   ├── pom.xml
│   └── src/main/java/com/servicesgraph/maven/
```

### Critical Technology Versions (ADR-006, ADR-007, ADR-008, ADR-009)

| Dependency | Version | Notes |
|------------|---------|-------|
| JDK | 21 LTS | NOT 22 - use LTS |
| Maven | 3.9+ | Multi-module parent POM |
| ASM | 9.6+ | Bytecode analysis |
| Spring Boot | 3.2+ | CLI module only |
| Picocli | 4.7+ | CLI framework |
| JUnit | 5.10+ | Testing |
| AssertJ | 3.24+ | Fluent assertions |
| Jackson | via Spring Boot | JSON serialization |
| SLF4J + Logback | via Spring Boot | Logging |

### Parent POM Key Configurations

```xml
<properties>
    <java.version>21</java.version>
    <maven.compiler.source>21</maven.compiler.source>
    <maven.compiler.target>21</maven.compiler.target>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>

    <!-- Dependency versions -->
    <spring-boot.version>3.2.0</spring-boot.version>
    <picocli.version>4.7.5</picocli.version>
    <asm.version>9.6</asm.version>
    <junit.version>5.10.1</junit.version>
    <assertj.version>3.24.2</assertj.version>
</properties>
```

### Module Dependency Rules (CRITICAL - ADR-006)

```
annotations ← (ZERO dependencies - critical for zero-runtime-dep)
core ← annotations
cli ← core, spring-boot, picocli
maven-plugin ← core, maven-plugin-api
```

**NEVER add Spring or other runtime deps to `annotations` module!**

### Package Naming Convention (project-context.md)

Root package: `com.servicesgraph` (NOT `fr.cc.digital.factory` or other)

| Module | Package |
|--------|---------|
| annotations | `com.servicesgraph.annotations` |
| core | `com.servicesgraph.core.{model,analysis,store,config}` |
| cli | `com.servicesgraph.cli` |
| maven-plugin | `com.servicesgraph.maven` |

### .gitignore Must Include

```gitignore
target/
*.class
*.jar
*.log
.idea/
*.iml
.DS_Store
.env
node_modules/
dist/
```

### .editorconfig Must Include

```editorconfig
root = true

[*]
indent_style = space
indent_size = 4
end_of_line = lf
charset = utf-8
trim_trailing_whitespace = true
insert_final_newline = true

[*.{yml,yaml,json}]
indent_size = 2

[*.xml]
indent_size = 2
```

### Anti-Patterns to AVOID

1. **Do NOT use `spring-boot-starter-parent` as parent** - use `dependencyManagement` import instead to keep our own parent
2. **Do NOT add any external dependency to annotations module** - must remain zero-dep
3. **Do NOT use JDK 22** - use JDK 21 LTS for stability
4. **Do NOT create circular module dependencies**
5. **Do NOT use `fr.*` or other package prefixes** - use `com.servicesgraph` only

### Project Structure Notes

- This is a greenfield project - no existing code to worry about
- Follow Maven standard directory layout exactly
- All modules must reference the parent POM correctly
- The `services-graph-web` (Vue frontend) will be created in a later story (Epic 2)

### References

- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-006] - Maven Multi-Module Build
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-007] - JDK 21 LTS
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008] - ASM for bytecode
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-009] - JUnit 5 + AssertJ
- [Source: _bmad-output/planning-artifacts/architecture.md#Project Structure] - Complete structure
- [Source: _bmad-output/project-context.md#Technology Stack] - Version requirements

## Dev Agent Record

### Agent Model Used

{{agent_model_name_version}}

### Debug Log References

### Completion Notes List

### File List

