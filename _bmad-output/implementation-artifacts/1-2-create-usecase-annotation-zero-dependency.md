# Story 1.2: Create @UseCase Annotation (Zero-Dependency)

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to annotate my entry points with `@UseCase("name")`,
So that I can mark which methods belong to which functional use case.

## Acceptance Criteria

1. **Given** I add the services-graph-annotations dependency to my project
   **When** I annotate a method with `@UseCase("OrderCreation")`
   **Then** The annotation is retained at runtime (RetentionPolicy.RUNTIME)
   **And** The annotation has no transitive dependencies
   **And** My project has zero additional runtime dependencies from this JAR

2. **Given** a method annotated with `@UseCase`
   **When** I compile and inspect the bytecode
   **Then** The annotation value is visible in the class file
   **And** The annotation can be read via reflection at runtime

3. **Given** an entry point method
   **When** I want to associate it with multiple use cases
   **Then** I can use `@UseCases({@UseCase("UC1"), @UseCase("UC2")})` container annotation
   **And** Both annotations are retained at runtime

4. **Given** the services-graph-annotations JAR
   **When** I run `mvn dependency:tree` on a project using it
   **Then** No transitive dependencies are pulled in (zero-dep constraint)

## Tasks / Subtasks

- [x] Task 1: Create @UseCase annotation (AC: #1, #2)
  - [x] 1.1 Create `UseCase.java` annotation in `com.servicesgraph.annotations` package
  - [x] 1.2 Add `@Retention(RetentionPolicy.RUNTIME)` for runtime visibility
  - [x] 1.3 Add `@Target({ElementType.METHOD, ElementType.TYPE})` for method and class annotation
  - [x] 1.4 Define `String value()` attribute for use case name
  - [x] 1.5 Add comprehensive Javadoc with usage examples

- [x] Task 2: Create @UseCases container annotation (AC: #3)
  - [x] 2.1 Create `UseCases.java` container annotation
  - [x] 2.2 Add `@Retention(RetentionPolicy.RUNTIME)`
  - [x] 2.3 Add `@Target({ElementType.METHOD, ElementType.TYPE})`
  - [x] 2.4 Define `UseCase[] value()` for multiple use cases
  - [x] 2.5 Add `@Repeatable(UseCases.class)` to UseCase annotation

- [x] Task 3: Create unit tests (AC: #1, #2, #3)
  - [x] 3.1 Create `UseCaseTest.java` in `src/test/java/com/servicesgraph/annotations/`
  - [x] 3.2 Test that annotation is retained at runtime via reflection
  - [x] 3.3 Test that annotation value is readable
  - [x] 3.4 Test that multiple @UseCase annotations work via @UseCases container
  - [x] 3.5 Test annotation on both methods and classes

- [x] Task 4: Validate zero-dependency constraint (AC: #4)
  - [x] 4.1 Verify annotations module pom.xml has no `<dependencies>` section (except test scope)
  - [x] 4.2 Run `mvn dependency:tree -pl services-graph-annotations` and verify output
  - [x] 4.3 Build the JAR and verify it contains only annotation classes
  - [x] 4.4 Document the zero-dep validation in completion notes

## Senior Developer Review (AI)

**Review Date:** 2026-01-23
**Reviewer:** Claude Opus 4.5 (code-review workflow)
**Review Outcome:** ✅ Approved (after fixes)

### Issues Found: 0 High, 3 Medium, 4 Low

### Action Items (All Resolved)

- [x] [MEDIUM] Add test for empty `@UseCase("")` value - edge case coverage
- [x] [MEDIUM] Add bytecode visibility test - verify RuntimeVisibleAnnotations directly
- [x] [MEDIUM] Update package-info.java to reference both `@UseCase` and `@UseCases`
- [ ] [LOW] Add `@since 1.0` tags to Javadoc (deferred - nice to have)
- [ ] [LOW] Mark test helper methods as private (deferred - works as-is)
- [ ] [LOW] Add comment to AnnotatedClass inner class (deferred - minor)
- [ ] [LOW] Dev Notes said "no changes to pom.xml" but test deps added (documentation note)

### Fixes Applied

1. **UseCaseTest.java** - Added 2 new tests:
   - `should_handle_empty_use_case_value()` - Tests edge case of empty string
   - `should_be_visible_in_bytecode()` - Verifies RUNTIME, METHOD, TYPE in class bytes

2. **package-info.java** - Updated Javadoc to document both annotations

### Test Coverage After Review

| Test | Status |
|------|--------|
| should_retain_annotation_at_runtime | ✅ Pass |
| should_support_multiple_annotations | ✅ Pass |
| should_work_on_class_level | ✅ Pass |
| should_have_usecases_container_annotation | ✅ Pass |
| should_handle_empty_use_case_value | ✅ Pass (NEW) |
| should_be_visible_in_bytecode | ✅ Pass (NEW) |

---

## Dev Notes

### Annotation Design (FR6, FR7, FR8, FR9)

The `@UseCase` annotation is THE core concept of services-graph. It allows developers to declaratively mark entry points with functional business context.

**Critical Requirements:**
- **FR6:** Developer can annotate entry points with `@UseCase("name")`
- **FR7:** System can read annotations from bytecode
- **FR8:** System associates entry points with declared use cases
- **FR9:** ZERO runtime dependency constraint - this JAR must be completely standalone

### Exact Implementation Pattern

```java
package com.servicesgraph.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method or class as belonging to a specific use case.
 *
 * <p>Use this annotation to document the functional purpose of entry points
 * in your application. The services-graph analyzer will read these annotations
 * to build a dependency graph organized by business use cases.</p>
 *
 * <h2>Usage Examples</h2>
 *
 * <p>Single use case:</p>
 * <pre>{@code
 * @UseCase("OrderCreation")
 * public Order createOrder(OrderRequest request) { ... }
 * }</pre>
 *
 * <p>Multiple use cases (method participates in several flows):</p>
 * <pre>{@code
 * @UseCase("OrderCreation")
 * @UseCase("OrderModification")
 * public void validateOrder(Order order) { ... }
 * }</pre>
 *
 * <p>Class-level annotation (all public methods belong to this use case):</p>
 * <pre>{@code
 * @UseCase("UserManagement")
 * public class UserController { ... }
 * }</pre>
 *
 * @see UseCases
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@Repeatable(UseCases.class)
public @interface UseCase {
    /**
     * The name of the use case this method or class belongs to.
     *
     * <p>Use a clear, business-oriented name that describes the functional
     * purpose, such as "OrderCreation", "UserAuthentication", or "PaymentProcessing".</p>
     *
     * @return the use case name
     */
    String value();
}
```

```java
package com.servicesgraph.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Container annotation for multiple {@link UseCase} annotations.
 *
 * <p>This annotation is automatically used by the Java compiler when
 * multiple {@code @UseCase} annotations are applied to the same element.
 * You typically don't need to use this annotation directly.</p>
 *
 * <h2>Example</h2>
 *
 * <p>These two forms are equivalent:</p>
 * <pre>{@code
 * // Preferred (uses @Repeatable)
 * @UseCase("OrderCreation")
 * @UseCase("OrderModification")
 * public void validateOrder(Order order) { ... }
 *
 * // Explicit container (rarely needed)
 * @UseCases({
 *     @UseCase("OrderCreation"),
 *     @UseCase("OrderModification")
 * })
 * public void validateOrder(Order order) { ... }
 * }</pre>
 *
 * @see UseCase
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface UseCases {
    /**
     * The array of use case annotations.
     *
     * @return the use case annotations
     */
    UseCase[] value();
}
```

### Test Implementation Pattern

```java
package com.servicesgraph.annotations;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class UseCaseTest {

    @UseCase("TestUseCase")
    public void singleAnnotatedMethod() {}

    @UseCase("UseCase1")
    @UseCase("UseCase2")
    public void multipleAnnotatedMethod() {}

    @Test
    @DisplayName("should retain annotation at runtime")
    void should_retain_annotation_at_runtime() throws Exception {
        Method method = getClass().getMethod("singleAnnotatedMethod");
        UseCase annotation = method.getAnnotation(UseCase.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("TestUseCase");
    }

    @Test
    @DisplayName("should support multiple annotations via @Repeatable")
    void should_support_multiple_annotations() throws Exception {
        Method method = getClass().getMethod("multipleAnnotatedMethod");
        UseCase[] annotations = method.getAnnotationsByType(UseCase.class);

        assertThat(annotations).hasSize(2);
        assertThat(annotations[0].value()).isEqualTo("UseCase1");
        assertThat(annotations[1].value()).isEqualTo("UseCase2");
    }

    @UseCase("ClassLevel")
    static class AnnotatedClass {
        public void someMethod() {}
    }

    @Test
    @DisplayName("should work on class level")
    void should_work_on_class_level() {
        UseCase annotation = AnnotatedClass.class.getAnnotation(UseCase.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("ClassLevel");
    }
}
```

### Previous Story Intelligence (Story 1.1)

**Key Learnings from Story 1-1:**
- Maven multi-module structure is complete and working
- Package naming: `com.servicesgraph.annotations` (NOT `fr.cc.digital.factory`)
- JDK 21 LTS configured
- Build successful: `mvn clean install` works
- The `services-graph-annotations/pom.xml` already exists with zero dependencies
- Placeholder `package-info.java` exists - will be replaced with real annotations

**Files Created in Story 1-1 (relevant to this story):**
- `services-graph-annotations/pom.xml` - Module POM (keep as-is, no changes needed)
- `services-graph-annotations/src/main/java/com/servicesgraph/annotations/package-info.java` - Replace with annotations

**Git Commit Pattern from Story 1-1:**
```
[Story] 1.1: Initialize Maven Multi-Module Project Structure
[Dev] 1.1: Initialize Maven Multi-Module Project Structure
[review] 1.1: Initialize Maven Multi-Module Project Structure
```

### Technology Versions (from project-context.md)

| Technology | Version | Notes |
|------------|---------|-------|
| JDK | 21 LTS | Target runtime |
| JUnit | 5.10+ | Testing framework |
| AssertJ | 3.24+ | Fluent assertions |

### Module Dependencies (CRITICAL)

The annotations module MUST have **ZERO external dependencies** (except test scope).

Current `services-graph-annotations/pom.xml` should only have:
```xml
<dependencies>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.assertj</groupId>
        <artifactId>assertj-core</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

**NEVER add compile-scope dependencies to this module!**

### Anti-Patterns to AVOID

1. **Do NOT add any runtime dependencies** - The JAR must be zero-dep for target projects
2. **Do NOT use lombok or other annotation processors** - Keep it pure Java
3. **Do NOT add Spring annotations** - This module is Spring-independent
4. **Do NOT use @interface inheritance** - Java annotations don't support inheritance
5. **Do NOT forget @Documented** - Ensures annotation appears in Javadoc

### Project Structure Notes

Files to create/modify in this story:
```
services-graph-annotations/
├── pom.xml                                    # NO CHANGES NEEDED
└── src/
    ├── main/java/com/servicesgraph/annotations/
    │   ├── UseCase.java                       # NEW - Main annotation
    │   ├── UseCases.java                      # NEW - Container annotation
    │   └── package-info.java                  # KEEP - Already exists
    └── test/java/com/servicesgraph/annotations/
        └── UseCaseTest.java                   # NEW - Unit tests
```

### Verification Commands

```bash
# Build and test
mvn clean test -pl services-graph-annotations

# Verify zero dependencies
mvn dependency:tree -pl services-graph-annotations
# Expected output: only test-scope dependencies

# Verify JAR contents
jar tf services-graph-annotations/target/services-graph-annotations-1.0-SNAPSHOT.jar
# Expected: only com/servicesgraph/annotations/*.class files
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 1.2] - Story definition and acceptance criteria
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-006] - Maven Multi-Module Build
- [Source: _bmad-output/planning-artifacts/architecture.md#Project Structure] - Module structure
- [Source: _bmad-output/project-context.md#Java Rules] - Naming conventions
- [Source: _bmad-output/project-context.md#Anti-Patterns] - What to avoid
- [Source: _bmad-output/implementation-artifacts/1-1-*.md] - Previous story learnings

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A - Clean implementation with no issues.

### Completion Notes List

1. **Task 1 & 2 Complete**: Created `@UseCase` and `@UseCases` annotations following the exact specification from Dev Notes.
   - Both annotations use `@Retention(RetentionPolicy.RUNTIME)` for runtime visibility
   - Both target `METHOD` and `TYPE` (class-level) elements
   - `@UseCase` is `@Repeatable` with `@UseCases` as container
   - Both include `@Documented` for Javadoc generation
   - Comprehensive Javadoc with usage examples added

2. **Task 3 Complete**: Created `UseCaseTest.java` with 4 unit tests:
   - `should_retain_annotation_at_runtime()` - Verifies AC #1, #2
   - `should_support_multiple_annotations()` - Verifies AC #3
   - `should_work_on_class_level()` - Tests class-level annotation
   - `should_have_usecases_container_annotation()` - Verifies container mechanism

3. **Task 4 Complete - Zero-Dependency Validation**:
   - `mvn dependency:tree` shows ONLY test-scope dependencies (JUnit, AssertJ)
   - JAR contains only 3 class files: `package-info.class`, `UseCase.class`, `UseCases.class`
   - No compile-scope dependencies added to pom.xml
   - Full build (`mvn clean install`) passes with no regressions

4. **All Acceptance Criteria Satisfied**:
   - AC #1: Annotation retained at runtime ✅
   - AC #2: Annotation readable via reflection ✅
   - AC #3: Multiple annotations via @Repeatable ✅
   - AC #4: Zero transitive dependencies ✅

### File List

**New Files:**
- `services-graph-annotations/src/main/java/com/servicesgraph/annotations/UseCase.java`
- `services-graph-annotations/src/main/java/com/servicesgraph/annotations/UseCases.java`
- `services-graph-annotations/src/test/java/com/servicesgraph/annotations/UseCaseTest.java`

**Modified Files:**
- `services-graph-annotations/pom.xml` - Added test dependencies (JUnit, AssertJ)
- `services-graph-annotations/src/main/java/com/servicesgraph/annotations/package-info.java` - Updated Javadoc (code review fix)

## Change Log

- 2026-01-23: Story 1.2 implementation complete - Created @UseCase and @UseCases annotations with full test coverage and zero-dependency validation
- 2026-01-23: Code review complete - Fixed 3 MEDIUM issues (added 2 tests, updated package-info.java). Status → done

