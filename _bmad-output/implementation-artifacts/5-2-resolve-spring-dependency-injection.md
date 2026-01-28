# Story 5.2: Resolve Spring Dependency Injection

Status: review

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want the analyzer to understand Spring @Autowired and constructor injection,
So that the call graph includes calls made through injected dependencies.

## Acceptance Criteria

1. **Given** a Spring project with `@Autowired` fields
   **When** I run the analysis
   **Then** Fields annotated with `@Autowired`, `@Inject`, or `@Resource` are detected
   **And** The field type (interface or class) is recorded as an injection dependency
   **And** The class is marked as a Spring component with its annotation type

2. **Given** a Spring project with constructor injection (no `@Autowired` on constructor)
   **When** I run the analysis on a class annotated with `@Component`, `@Service`, `@Repository`, or `@Controller`
   **Then** Constructor parameters are detected as injected dependencies
   **And** If the class has a single constructor, its parameters are automatically considered injected (Spring 4.3+ behavior)
   **And** If the class has multiple constructors, only `@Autowired`-annotated constructors are considered

3. **Given** method calls on an injected field
   **When** the analyzer processes INVOKEVIRTUAL or INVOKEINTERFACE on a known injected field
   **Then** The call graph edge target is resolved to the implementation type(s) instead of the interface
   **And** If one implementation exists, a direct edge is created
   **And** If multiple implementations exist, edges to ALL implementations are created (polymorphic resolution)
   **And** Polymorphic edges are labeled with `"callType": "SPRING_INJECTED"` to distinguish them from standard calls

4. **Given** the analysis completes with Spring DI resolution
   **When** I view the analysis summary
   **Then** The summary includes: "Spring DI: X components, Y injected fields, Z resolved calls"
   **And** The `GraphMetadata` includes `springComponentCount`, `injectedFieldCount`, and `resolvedCallCount`

5. **Given** a project with NO Spring dependencies
   **When** I run the analysis
   **Then** The analyzer functions exactly as before (zero behavioral change)
   **And** No Spring-related metadata appears in the output
   **And** No Spring-related warnings are logged

6. **Given** a field annotated with `@Autowired` but with no matching implementation found in the analyzed codebase
   **When** I run the analysis
   **Then** The call is NOT resolved (existing edge to interface/abstract type is kept)
   **And** A DEBUG-level log entry notes: "No implementation found for injected type: {typeName}"
   **And** No error or warning is emitted (the external type is already handled as an output point by existing logic)

## Tasks / Subtasks

- [x] Task 1: Detect Spring component annotations on classes (AC: #1, #5)
  - [x]1.1 In `ClassAnalyzerVisitor.visitAnnotation()`, detect Spring stereotype annotations: `@Component`, `@Service`, `@Repository`, `@Controller`, `@RestController`, `@Configuration`
  - [x]1.2 Store detected annotation as `springComponentType` on a new per-class metadata structure returned in `ClassAnalyzer.Result`
  - [x]1.3 Add annotation descriptor constants for all Spring stereotypes in `ClassAnalyzer`
  - [x]1.4 Ensure non-Spring classes produce zero Spring metadata (AC #5)

- [x] Task 2: Detect `@Autowired`, `@Inject`, `@Resource` on fields (AC: #1)
  - [x]2.1 Override `ClassVisitor.visitField()` in `ClassAnalyzerVisitor` to return a custom `FieldVisitor`
  - [x]2.2 In the custom `FieldVisitor.visitAnnotation()`, detect `@Autowired` (`Lorg/springframework/beans/factory/annotation/Autowired;`), `@Inject` (`Ljakarta/inject/Inject;` and legacy `Ljavax/inject/Inject;`), `@Resource` (`Ljakarta/annotation/Resource;` and legacy `Ljavax/annotation/Resource;`)
  - [x]2.3 Record each injected field as `InjectedField(fieldName, fieldTypeDescriptor, annotationType)` in a per-class list returned via `ClassAnalyzer.Result`
  - [x]2.4 Parse the field type descriptor to obtain the canonical class name (e.g., `Lcom/example/OrderRepository;` -> `com.example.OrderRepository`)

- [x] Task 3: Detect constructor injection (AC: #2)
  - [x]3.1 In `ClassAnalyzerVisitor`, track constructor count and constructor parameter descriptors
  - [x]3.2 When a class has a single `<init>` method (ignoring the default no-arg constructor if the class has no explicit constructors), detect its parameter types as injected dependencies
  - [x]3.3 When a class has multiple constructors, only consider `@Autowired`-annotated constructors (detected via `MethodVisitor.visitAnnotation()` in the `<init>` method)
  - [x]3.4 Only apply constructor injection inference for classes detected as Spring components (Task 1)
  - [x]3.5 Add constructor-injected fields to the same `InjectedField` list with `annotationType = "CONSTRUCTOR"`

- [x] Task 4: Build interface-to-implementation mapping (AC: #3)
  - [x]4.1 In `BytecodeAnalyzer`, after all classes are analyzed, build a `Map<String, Set<String>>` mapping interface/abstract class names to their implementation class names
  - [x]4.2 Use `ClassAnalyzer.Result.getSuperName()` and `getInterfaces()` (add to Result if not present) to populate the mapping
  - [x]4.3 Handle transitive interface implementation (A implements B extends C -> both B and C map to A)
  - [x]4.4 Store this mapping in a `SpringDiResolver` helper class for clean separation

- [x] Task 5: Resolve injected field calls to implementations (AC: #3, #6)
  - [x]5.1 Create `SpringDiResolver` class in `com.servicesgraph.core.analysis` package
  - [x]5.2 After all classes are analyzed and the interface-to-implementation map is built, iterate over all edges in the graph
  - [x]5.3 For each edge where the target is an interface/abstract class AND the source class has an injected field of that type: replace the edge target(s) with the implementation type(s)
  - [x]5.4 If multiple implementations exist, create multiple edges (one per implementation), each with `callType = "SPRING_INJECTED"`
  - [x]5.5 If a single implementation exists, replace the target and set `callType = "SPRING_INJECTED"`
  - [x]5.6 If NO implementation is found, keep the original edge unchanged and log at DEBUG level (AC #6)
  - [x]5.7 Ensure new target nodes exist in the graph (create placeholders if the implementation class wasn't analyzed — this can happen if it's in an excluded scope)

- [x] Task 6: Add Spring DI statistics to AnalysisResult and GraphMetadata (AC: #4, #5)
  - [x]6.1 Add `springComponentCount`, `injectedFieldCount`, `resolvedCallCount` fields to `AnalysisResult.Builder` with increment methods
  - [x]6.2 Add corresponding getters to `AnalysisResult`
  - [x]6.3 Update `AnalysisResult.getSummary()` to conditionally include Spring DI line: `"Spring DI: X components, Y injected fields, Z resolved calls"` — only if springComponentCount > 0 (AC #5)
  - [x]6.4 Add `springComponentCount`, `injectedFieldCount`, `resolvedCallCount` fields to `GraphMetadata` with `@JsonInclude(NON_DEFAULT)` so they are omitted when zero (AC #5)
  - [x]6.5 Update `GraphMetadata` `@JsonPropertyOrder`, `equals()`, `hashCode()`, `toString()`

- [x] Task 7: Integrate Spring DI resolution into BytecodeAnalyzer pipeline (AC: #1-#6)
  - [x]7.1 After `processClassBytecode()` loop completes, collect all `InjectedField` data from analyzed classes
  - [x]7.2 Build the interface-to-implementation map using class hierarchy data
  - [x]7.3 Call `SpringDiResolver.resolve(graph, injectedFields, implementationMap)` as a post-processing step (similar to entry/output point detection)
  - [x]7.4 Update result builder with Spring DI statistics
  - [x]7.5 Ensure the Spring DI resolution runs BEFORE entry/output point detection (so resolved edges are considered for entry/output point analysis)

- [x] Task 8: Write comprehensive tests (AC: #1-#6)
  - [x]8.1 Create test fixtures in `src/test/java/com/servicesgraph/core/analysis/testfixtures/spring/`:
    - `SimpleService.java` — `@Service` class with `@Autowired` field
    - `OrderRepository.java` — `@Repository` interface
    - `JpaOrderRepository.java` — implementation of `OrderRepository`
    - `ConstructorInjectedService.java` — `@Component` with constructor injection (single constructor)
    - `MultiConstructorService.java` — class with multiple constructors, one `@Autowired`
    - `NonSpringClass.java` — plain class with no Spring annotations
    - `MultipleImplInterface.java` — interface with 2+ implementations
    - `ImplA.java`, `ImplB.java` — implementations of the above
  - [x]8.2 **ClassAnalyzerTest**: Add `@Nested` class `SpringAnnotationDetection` with tests:
    - `should_detect_service_annotation()`
    - `should_detect_component_annotation()`
    - `should_detect_repository_annotation()`
    - `should_detect_autowired_field()`
    - `should_detect_inject_field()`
    - `should_detect_constructor_injection_single_constructor()`
    - `should_detect_constructor_injection_autowired_constructor()`
    - `should_not_detect_spring_on_plain_class()`
  - [x]8.3 **SpringDiResolverTest**: New test class with:
    - `should_resolve_single_implementation()`
    - `should_resolve_multiple_implementations()`
    - `should_keep_edge_when_no_implementation_found()`
    - `should_set_spring_injected_call_type()`
    - `should_not_modify_non_injected_calls()`
    - `should_handle_transitive_interface_implementation()`
  - [x]8.4 **BytecodeAnalyzerIntegrationTest**: Add `@Nested` class `SpringDiIntegration` with tests:
    - `should_resolve_autowired_field_to_implementation()`
    - `should_count_spring_components_in_result()`
    - `should_not_produce_spring_metadata_for_non_spring_project()`
  - [x]8.5 **AnalysisResultTest**: Add test for Spring DI summary output (conditional display)
  - [x]8.6 **GraphMetadataTest**: Add test for Spring DI fields serialization (omitted when zero)

- [x] Task 9: Verify no regressions (AC: #1-#6)
  - [x]9.1 Run all core tests: `mvn test -pl services-graph-core`
  - [x]9.2 Run all CLI tests: `mvn test -pl services-graph-cli`
  - [x]9.3 Run full build: `mvn clean package`
  - [x]9.4 Verify the generated `services-graph.json` from a test run still works correctly (no Spring metadata when analyzing non-Spring project)

## Dev Notes

### Architecture Compliance

**ADR-008: ASM for Bytecode Analysis**
- Spring DI resolution extends the existing ASM visitor pattern. The `ClassVisitor.visitField()` method returns a `FieldVisitor` which can detect annotations on fields — this is the primary mechanism for `@Autowired` detection.
- `ClassVisitor.visitAnnotation()` already detects `@UseCase`; the same pattern is extended for Spring stereotype annotations (`@Component`, `@Service`, etc.).
- Constructor injection requires detecting `@Autowired` on `<init>` methods via `MethodVisitor.visitAnnotation()` in the existing `MethodCallVisitor`.
- **CRITICAL**: The `SKIP_FRAMES` flag (no `SKIP_DEBUG`) is already set correctly — field and annotation visitors work regardless of this flag.

**ADR-013: Hybrid Graph Model**
- Spring DI resolution adds edges of a new type (`SPRING_INJECTED`) but does NOT change the graph structure. Existing flat graph + hierarchical metadata model is preserved.
- New metadata fields (`springComponentCount`, etc.) are added to `GraphMetadata` with `@JsonInclude(NON_DEFAULT)` to maintain backward compatibility.

**ADR-015: Full Graph in Memory**
- The interface-to-implementation mapping is built as a post-processing step after all classes are loaded into memory. This is consistent with the in-memory approach and keeps the resolution simple.

**ADR-016: REST API with Cytoscape.js format**
- No API changes needed. The new `SPRING_INJECTED` call type is just a string value in the existing `Edge.callType` field, which is already serialized.

### Critical Implementation Details

**1. Spring Annotation Descriptors**

```java
// Stereotype annotations (class-level)
private static final String COMPONENT_DESCRIPTOR = "Lorg/springframework/stereotype/Component;";
private static final String SERVICE_DESCRIPTOR = "Lorg/springframework/stereotype/Service;";
private static final String REPOSITORY_DESCRIPTOR = "Lorg/springframework/stereotype/Repository;";
private static final String CONTROLLER_DESCRIPTOR = "Lorg/springframework/stereotype/Controller;";
private static final String REST_CONTROLLER_DESCRIPTOR = "Lorg/springframework/web/bind/annotation/RestController;";
private static final String CONFIGURATION_DESCRIPTOR = "Lorg/springframework/context/annotation/Configuration;";

// Injection annotations (field/constructor-level)
private static final String AUTOWIRED_DESCRIPTOR = "Lorg/springframework/beans/factory/annotation/Autowired;";
private static final String INJECT_DESCRIPTOR = "Ljakarta/inject/Inject;";
private static final String INJECT_JAVAX_DESCRIPTOR = "Ljavax/inject/Inject;";
private static final String RESOURCE_DESCRIPTOR = "Ljakarta/annotation/Resource;";
private static final String RESOURCE_JAVAX_DESCRIPTOR = "Ljavax/annotation/Resource;";
```

**2. FieldVisitor Pattern for @Autowired Detection**

```java
@Override
public FieldVisitor visitField(int access, String name, String descriptor,
                                String signature, Object value) {
    // descriptor is the field type, e.g., "Lcom/example/OrderRepository;"
    return new FieldVisitor(Opcodes.ASM9) {
        @Override
        public AnnotationVisitor visitAnnotation(String annotDescriptor, boolean visible) {
            if (isInjectionAnnotation(annotDescriptor)) {
                String fieldType = descriptorToClassName(descriptor);
                injectedFields.add(new InjectedField(name, fieldType, annotDescriptor));
            }
            return super.visitAnnotation(annotDescriptor, visible);
        }
    };
}
```

**3. Constructor Injection Detection**

Spring 4.3+ auto-injects single-constructor beans. Detection strategy:
1. Count `<init>` methods during class visiting (excluding synthetic default constructors).
2. If class is a Spring component AND has exactly one explicit constructor, treat all parameters as injected.
3. If multiple constructors, only consider `@Autowired`-annotated ones.
4. Parse constructor descriptor to extract parameter types: `(Lcom/example/OrderRepository;Lcom/example/PaymentService;)V` -> `["com.example.OrderRepository", "com.example.PaymentService"]`

**4. Interface-to-Implementation Mapping**

```java
// Built as post-processing after all classes analyzed
Map<String, Set<String>> interfaceToImpls = new HashMap<>();

// From ClassAnalyzer.Result: superName and interfaces
for (ClassAnalyzer.Result result : allResults) {
    String className = result.getClassName();

    // Direct interface implementation
    for (String iface : result.getInterfaces()) {
        interfaceToImpls.computeIfAbsent(iface, k -> new HashSet<>()).add(className);
    }

    // Superclass (for abstract class implementations)
    if (result.getSuperName() != null && !result.getSuperName().equals("java.lang.Object")) {
        interfaceToImpls.computeIfAbsent(result.getSuperName(), k -> new HashSet<>()).add(className);
    }
}
```

**5. Edge Resolution Strategy**

```java
// For each analyzed class with injected fields:
for (InjectedField field : classInjectedFields) {
    String fieldType = field.getTypeName(); // e.g., "com.example.OrderRepository"
    Set<String> impls = interfaceToImpls.getOrDefault(fieldType, Set.of());

    if (impls.isEmpty()) {
        log.debug("No implementation found for injected type: {}", fieldType);
        continue; // Keep original edges unchanged
    }

    // Find edges from this class's methods to fieldType's methods
    for (Edge edge : graph.getOutgoingEdges(methodNodeId)) {
        String targetClassName = extractClassName(edge.getTarget());
        if (targetClassName.equals(fieldType)) {
            // Replace with resolved edges
            for (String impl : impls) {
                String resolvedTarget = edge.getTarget().replace(fieldType, impl);
                Edge resolvedEdge = Edge.builder()
                    .id(Edge.createId(edge.getSource(), resolvedTarget))
                    .source(edge.getSource())
                    .target(resolvedTarget)
                    .callType("SPRING_INJECTED")
                    .build();
                graph.addEdge(resolvedEdge);
            }
            // Remove original interface edge
            graph.removeEdge(edge.getId());
        }
    }
}
```

**IMPORTANT:** The `Graph` class currently does NOT have a `removeEdge()` method. This must be added (simple removal from the edges list + index update). Alternatively, mark the edge for replacement and do a bulk replace operation.

**6. Performance Considerations**

- The interface-to-implementation map is O(n) to build where n = number of analyzed classes.
- Edge resolution is O(e * f) where e = edges from component classes and f = injected fields. For typical Spring apps this is well within performance bounds.
- New `FieldVisitor` overhead is negligible — it's just an annotation check per field.
- No impact on non-Spring projects (annotation descriptors won't match, zero overhead beyond the string comparisons).

### Previous Story Intelligence

**From Story 5.1 (Map Bytecode to Source Line Numbers):**
- Established pattern for extending `ClassAnalyzerVisitor` with new visitor callbacks (`visitSource`, `visitLineNumber`).
- Showed how to pass data from class-level visitor to method-level visitor (sourceFile passed to MethodCallVisitor constructor).
- Demonstrated extending `AnalysisResult.Builder` with new counter + `getSummary()` enhancement.
- Demonstrated extending `GraphMetadata` with new fields using `@JsonInclude(NON_DEFAULT)`.
- Total passing tests before this story: **443** (355 core + 88 CLI).
- Code review found null-safety issues — ensure null guards on all Spring-related fields.

**From Story 4.7 (Configure Analysis Scope):**
- `PatternMatcher` provides glob pattern compilation and matching.
- `AnalysisConfig` provides a clean pattern for adding new configuration sections.
- Scope filtering runs in `BytecodeAnalyzer.processClassBytecode()` before adding to graph.

**From Epic 4 patterns:**
- Post-processing steps (entry point detection, output point detection) run AFTER all classes are loaded.
- `EntryPointDetector` and `OutputPointDetector` are standalone classes instantiated by `BytecodeAnalyzer`.
- They receive the full `Graph` and configuration, and mutate nodes directly.
- The same pattern applies to `SpringDiResolver`.

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

```
85f6cbb [review] 4.7: Configure Analysis Scope (Packages to Analyze)
5177e14 [review] 4.6: Show Use Cases per Output Point
d9b38eb [review] 4.5: Display Output Points per Use Case
```

**Note:** Story 5.1 changes are in the working directory but not yet committed. The dev agent should ensure all 5.1 changes are committed before starting 5.2.

### Project Structure Notes

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── ClassAnalyzer.java          # MODIFY — add visitField(), Spring annotation detection, constructor injection, expose superName/interfaces in Result
│   │   ├── BytecodeAnalyzer.java       # MODIFY — build interface-to-impl map, call SpringDiResolver, count Spring stats
│   │   ├── SpringDiResolver.java       # NEW — resolve injected field calls to implementations
│   │   ├── AnalysisResult.java         # MODIFY — add springComponentCount, injectedFieldCount, resolvedCallCount + conditional summary
│   │   ├── PatternMatcher.java         # NO CHANGES
│   │   ├── EntryPointDetector.java     # NO CHANGES
│   │   └── OutputPointDetector.java    # NO CHANGES
│   ├── model/
│   │   ├── Node.java                   # NO CHANGES (edge callType already supports string values)
│   │   ├── Graph.java                  # MODIFY — add removeEdge() method for edge replacement
│   │   ├── Edge.java                   # NO CHANGES (callType is already a string field)
│   │   ├── GraphMetadata.java          # MODIFY — add Spring DI statistic fields
│   │   └── NodeType.java              # NO CHANGES
│   ├── store/
│   │   └── JsonGraphStore.java         # NO CHANGES
│   └── config/
│       └── AnalysisConfig.java         # NO CHANGES (Spring DI config not needed for MVP — auto-detection only)
├── src/test/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── ClassAnalyzerTest.java      # MODIFY — add SpringAnnotationDetection nested class
│   │   ├── SpringDiResolverTest.java   # NEW — comprehensive resolver tests
│   │   ├── BytecodeAnalyzerIntegrationTest.java  # MODIFY — add SpringDiIntegration nested class
│   │   └── AnalysisResultTest.java     # MODIFY — add Spring DI conditional summary test
│   ├── analysis/testfixtures/spring/   # NEW — Spring annotation test fixtures
│   │   ├── SimpleService.java
│   │   ├── OrderRepository.java
│   │   ├── JpaOrderRepository.java
│   │   ├── ConstructorInjectedService.java
│   │   ├── MultiConstructorService.java
│   │   ├── NonSpringClass.java
│   │   ├── MultipleImplInterface.java
│   │   ├── ImplA.java
│   │   └── ImplB.java
│   ├── model/
│   │   └── GraphMetadataTest.java      # MODIFY or NEW — test Spring DI field serialization
│   └── store/
│       └── JsonGraphStoreTest.java     # NO CHANGES

services-graph-cli/
└── (NO CHANGES — AnalyzeCommand already prints result.getSummary())

services-graph-web/
└── (NO CHANGES — frontend types already support string callType values)
```

### Library/Framework Requirements

**No new production dependencies needed.** All required libraries are already available:
- **ASM 9.6+** — `FieldVisitor`, `ClassVisitor.visitField()`, `AnnotationVisitor` all available since ASM 1.0
- **Jackson** — existing annotations for JSON serialization
- **JUnit 5 + AssertJ** — existing test framework

**Test fixture annotations:** The test fixtures reference Spring annotations (`@Service`, `@Autowired`, etc.) but do NOT need Spring as a dependency. The test fixtures are compiled with their annotations retained in bytecode. We only need the annotation JARs at compile time for the test fixtures. However, to keep things simple and avoid adding Spring dependencies to the test scope:

**CRITICAL: Test fixtures should use synthetic bytecode (ASM ClassWriter) instead of real Spring annotations.** This avoids adding any Spring dependency to the core module. Create helper methods that generate bytecode with the correct annotation descriptors using ASM's `ClassWriter`.

Alternative approach: Create a tiny `src/test/java/com/servicesgraph/core/analysis/testfixtures/spring/` package with stub annotation interfaces that mirror the Spring descriptors. Since ASM reads annotations by descriptor string, the actual annotation class doesn't matter at analysis time — only the descriptor string in the bytecode matters. However, for compilation, the annotations need to exist. **The simplest approach: generate test bytecode with ASM ClassWriter.**

### Testing Requirements

**Test naming convention:** JUnit 5 with `@DisplayName`, `@Nested`, `should_X_when_Y()` methods.

**ClassAnalyzerTest.java (add `@Nested` class):**

```java
@Nested
@DisplayName("Spring annotation detection")
class SpringAnnotationDetection {

    @Test
    @DisplayName("should detect @Service annotation on class")
    void should_detect_service_annotation() { }

    @Test
    @DisplayName("should detect @Autowired field injection")
    void should_detect_autowired_field() { }

    @Test
    @DisplayName("should detect single-constructor injection for Spring component")
    void should_detect_constructor_injection_single_constructor() { }

    @Test
    @DisplayName("should not detect Spring metadata on plain class")
    void should_not_detect_spring_on_plain_class() { }
}
```

**SpringDiResolverTest.java (new file):**

```java
class SpringDiResolverTest {

    @Nested
    @DisplayName("Edge resolution")
    class EdgeResolution {

        @Test
        @DisplayName("should resolve single implementation")
        void should_resolve_single_implementation() { }

        @Test
        @DisplayName("should resolve multiple implementations with polymorphic edges")
        void should_resolve_multiple_implementations() { }

        @Test
        @DisplayName("should keep original edge when no implementation found")
        void should_keep_edge_when_no_implementation_found() { }

        @Test
        @DisplayName("should set SPRING_INJECTED call type on resolved edges")
        void should_set_spring_injected_call_type() { }
    }
}
```

**Test bytecode generation helper:**

```java
// Generate a class with @Service annotation using ASM ClassWriter
private byte[] generateServiceClass(String className) {
    ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
    cw.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, className.replace('.', '/'),
             null, "java/lang/Object", null);
    // Add @Service annotation
    AnnotationVisitor av = cw.visitAnnotation(
        "Lorg/springframework/stereotype/Service;", true);
    av.visitEnd();
    // Add @Autowired field
    FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE, "repository",
        "Lcom/example/OrderRepository;", null, null);
    AnnotationVisitor fav = fv.visitAnnotation(
        "Lorg/springframework/beans/factory/annotation/Autowired;", true);
    fav.visitEnd();
    fv.visitEnd();
    // ... add methods
    cw.visitEnd();
    return cw.toByteArray();
}
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| `@Autowired` on field | Detected as field injection |
| `@Inject` (Jakarta) on field | Detected as field injection (same as @Autowired) |
| `@Inject` (javax, legacy) on field | Detected as field injection (backward compat) |
| `@Resource` on field | Detected as field injection |
| Single constructor on `@Component` class | All parameters auto-injected (Spring 4.3+ behavior) |
| Multiple constructors, one `@Autowired` | Only @Autowired constructor params injected |
| Multiple constructors, none `@Autowired` | No constructor injection detected |
| `@Autowired` on setter method | NOT supported in this story (field + constructor only) |
| Interface with 1 implementation | Direct edge replacement (1:1) |
| Interface with 2+ implementations | Multiple edges created (polymorphic, callType=SPRING_INJECTED) |
| Interface with 0 implementations in scope | Original edge kept, DEBUG log, no error |
| Non-Spring class | Zero Spring metadata, zero behavioral change |
| `@Autowired(required = false)` | Still detected as injection (required flag not relevant for call graph) |
| `@Qualifier` annotation | NOT resolved in this story — implementation is type-based only |
| Field of concrete class type (not interface) | Still detected, but no resolution needed (concrete type already in edge) |
| `@Configuration` + `@Bean` methods | `@Configuration` detected as component; `@Bean` method return types NOT resolved in this story |
| Abstract class with single subclass | Resolved like interface → implementation |
| Self-injection (class injects itself) | Handled naturally — edge points to same class |
| Circular injection (A injects B, B injects A) | Each resolved independently, no issue |

### Anti-Patterns to AVOID

1. **DO NOT add Spring as a production dependency to services-graph-core** — The core module must remain Spring-independent. Spring annotation descriptors are hardcoded strings.
2. **DO NOT add Spring as a test dependency** — Use ASM ClassWriter to generate test bytecode with Spring annotations.
3. **DO NOT resolve `@Qualifier` in this story** — Type-based resolution only. @Qualifier support is a future enhancement.
4. **DO NOT resolve `@Bean` method return types** — Only field and constructor injection. @Bean resolution is a future enhancement.
5. **DO NOT modify `AnalysisConfig`** — Spring DI detection is automatic (no configuration needed). Users don't enable/disable it.
6. **DO NOT create a separate `SpringAnnotation` enum** — Use simple String constants for annotation descriptors. An enum would be over-engineering.
7. **DO NOT log WARN for missing implementations** — Missing implementations are expected (external libraries). Use DEBUG level only.
8. **DO NOT modify `Node.java` or `Edge.java` structure** — The existing `callType` string field on Edge already supports new values. No new fields needed on Node for this story.
9. **DO NOT break existing edge creation** — Spring DI resolution is a POST-PROCESSING step that modifies existing edges. It does NOT change how edges are initially created during bytecode analysis.
10. **DO NOT resolve method references on injected fields that are in external/JDK classes** — Only resolve if the injected type has implementations in the analyzed codebase.

### Verification Commands

```bash
# Core module - Run all tests
mvn test -pl services-graph-core

# Core module - Run specific test classes
mvn test -pl services-graph-core -Dtest=ClassAnalyzerTest
mvn test -pl services-graph-core -Dtest=SpringDiResolverTest
mvn test -pl services-graph-core -Dtest=BytecodeAnalyzerIntegrationTest
mvn test -pl services-graph-core -Dtest=AnalysisResultTest

# CLI module - Run all tests
mvn test -pl services-graph-cli

# Full project build
mvn clean package
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 5.2 — Resolve Spring Dependency Injection]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008 (ASM for Bytecode Analysis)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-013 (Hybrid Graph Model)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-015 (Full graph loaded in memory)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016 (REST API with Cytoscape.js format)]
- [Source: _bmad-output/project-context.md — ASM usage rules, module dependencies]
- [Source: _bmad-output/implementation-artifacts/5-1-map-bytecode-to-source-line-numbers.md — Previous story patterns and learnings]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java — ClassAnalyzerVisitor, MethodCallVisitor]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java — processClassBytecode, post-processing pipeline]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/EntryPointDetector.java — Post-processing pattern for graph mutation]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/OutputPointDetector.java — analyzedClassNames set pattern]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java — Node/Edge storage, indexes]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Edge.java — callType field]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java — Node model with source location]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/GraphMetadata.java — Metadata extension pattern]
- [Source: ASM 9 API — ClassVisitor.visitField(), FieldVisitor.visitAnnotation()]
- [Web: https://www.baeldung.com/java-asm — ASM bytecode manipulation guide]
- [Web: https://asm.ow2.io/javadoc/org/objectweb/asm/FieldVisitor.html — FieldVisitor API]

## Dev Agent Record

### Agent Model Used

{{agent_model_name_version}}

### Debug Log References

### Completion Notes List

### File List
