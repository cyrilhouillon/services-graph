# Story 1.5: Read @UseCase Annotations from Bytecode

Status: done

## Story

As a developer,
I want the analyzer to detect my `@UseCase` annotations,
So that methods are automatically associated with their declared use cases.

## Acceptance Criteria

1. **Given** A class with methods annotated with `@UseCase("X")`
   **When** The bytecode analyzer processes the class
   **Then** The annotation value is extracted from bytecode
   **And** The method node is tagged with the use case name

2. **Given** A method with multiple `@UseCase` annotations (via `@UseCases` container)
   **When** The bytecode analyzer processes the method
   **Then** All use case names are extracted
   **And** The method node is tagged with ALL use case names

3. **Given** A class annotated with `@UseCase("X")` (class-level annotation)
   **When** The bytecode analyzer processes the class
   **Then** ALL methods in the class inherit the use case (public, private, static, etc.)
   **And** Method-level annotations ADD to (not replace) class-level use cases

   *Note: This AC extends the original scope to fully support `@Target(ElementType.TYPE)` declared in the annotation.*

4. **Given** A method with no `@UseCase` annotation
   **When** The bytecode analyzer processes the method
   **Then** The method node has an empty use cases set
   **And** No error or warning is logged

## Tasks / Subtasks

- [x] Task 1: Add annotation reading to ClassAnalyzer (AC: #1, #2, #3)
  - [x] 1.1 Add annotation descriptor constants to ClassAnalyzer
  - [x] 1.2 Implement `UseCaseAnnotationVisitor` inner class
  - [x] 1.3 Implement `UseCasesContainerVisitor` inner class (for @Repeatable)
  - [x] 1.4 Override `visitAnnotation()` in ClassAnalyzerVisitor for class-level
  - [x] 1.5 Override `visitAnnotation()` in MethodCallVisitor for method-level
  - [x] 1.6 Merge class-level + method-level use cases in `visitEnd()`

- [x] Task 2: Integrate UseCase objects into Graph (AC: #1, #2, #3, #4)
  - [x] 2.1 In BytecodeAnalyzer, after ClassAnalyzer.analyze(), create UseCase objects
  - [x] 2.2 Register annotated node IDs in UseCase.nodeIds
  - [x] 2.3 Add `getUseCaseCount()` to AnalysisResult for summary reporting

- [x] Task 3: Create unit tests (AC: #1, #2, #3, #4)
  - [x] 3.1 Create test fixtures with @UseCase annotations (compile automatically)
  - [x] 3.2 Test single @UseCase on method
  - [x] 3.3 Test multiple @UseCase (repeatable) on method
  - [x] 3.4 Test class-level @UseCase inheritance to all methods
  - [x] 3.5 Test method + class level use cases merge correctly
  - [x] 3.6 Test methods without @UseCase have empty set

- [x] Task 4: Integration test with real annotations (AC: #1, #2)
  - [x] 4.1 Analyze `services-graph-annotations` module (dogfooding)
  - [x] 4.2 Verify UseCase.java methods are discovered
  - [x] 4.3 Analyze compiled test fixtures and verify use case extraction

## Dev Notes

### Annotation Descriptor Constants (DEFINE FIRST)

```java
// Add to ClassAnalyzer class
private static final String USECASE_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCase;";
private static final String USECASES_DESCRIPTOR = "Lcom/servicesgraph/annotations/UseCases;";

private static boolean isUseCaseAnnotation(String descriptor) {
    return USECASE_DESCRIPTOR.equals(descriptor);
}

private static boolean isUseCasesContainerAnnotation(String descriptor) {
    return USECASES_DESCRIPTOR.equals(descriptor);
}
```

### UseCaseAnnotationVisitor Implementation

```java
private static class UseCaseAnnotationVisitor extends AnnotationVisitor {
    private final List<String> useCases;

    UseCaseAnnotationVisitor(List<String> useCases) {
        super(Opcodes.ASM9);
        this.useCases = useCases;
    }

    @Override
    public void visit(String name, Object value) {
        if ("value".equals(name) && value instanceof String useCaseName) {
            useCases.add(useCaseName);
        }
    }
}
```

### UseCasesContainerVisitor Implementation (Repeatable)

```java
private static class UseCasesContainerVisitor extends AnnotationVisitor {
    private final List<String> useCases;

    UseCasesContainerVisitor(List<String> useCases) {
        super(Opcodes.ASM9);
        this.useCases = useCases;
    }

    @Override
    public AnnotationVisitor visitArray(String name) {
        if ("value".equals(name)) {
            return new AnnotationVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                    return new UseCaseAnnotationVisitor(useCases);
                }
            };
        }
        return super.visitArray(name);
    }
}
```

### ClassAnalyzerVisitor Modifications

```java
private static class ClassAnalyzerVisitor extends ClassVisitor {
    private String className;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Edge> edges = new ArrayList<>();
    private final List<String> classLevelUseCases = new ArrayList<>();  // ADD THIS

    // ... existing visit() method unchanged ...

    @Override
    public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
        if (isUseCaseAnnotation(descriptor)) {
            return new UseCaseAnnotationVisitor(classLevelUseCases);
        }
        if (isUseCasesContainerAnnotation(descriptor)) {
            return new UseCasesContainerVisitor(classLevelUseCases);
        }
        return super.visitAnnotation(descriptor, visible);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor,
                                      String signature, String[] exceptions) {
        String nodeId = Node.createId(className, name, descriptor);
        String label = Node.createHumanReadableLabel(className, name, descriptor);
        Node node = new Node(nodeId, label, className, name, descriptor, NodeType.METHOD);
        nodes.add(node);

        // Pass node reference AND classLevelUseCases to MethodCallVisitor
        return new MethodCallVisitor(Opcodes.ASM9, nodeId, edges, node, classLevelUseCases);
    }
}
```

### MethodCallVisitor Modifications

```java
private static class MethodCallVisitor extends MethodVisitor {
    private final String callerNodeId;
    private final List<Edge> edges;
    private final Node node;  // ADD: reference to node
    private final List<String> classLevelUseCases;  // ADD: inherited from class
    private final List<String> methodUseCases = new ArrayList<>();  // ADD: method-level

    MethodCallVisitor(int api, String nodeId, List<Edge> edges,
                      Node node, List<String> classLevelUseCases) {
        super(api);
        this.callerNodeId = nodeId;
        this.edges = edges;
        this.node = node;
        this.classLevelUseCases = classLevelUseCases;
    }

    @Override
    public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
        if (isUseCaseAnnotation(descriptor)) {
            return new UseCaseAnnotationVisitor(methodUseCases);
        }
        if (isUseCasesContainerAnnotation(descriptor)) {
            return new UseCasesContainerVisitor(methodUseCases);
        }
        return super.visitAnnotation(descriptor, visible);
    }

    // ... existing visitMethodInsn() and visitInvokeDynamicInsn() unchanged ...

    @Override
    public void visitEnd() {
        // Merge class-level and method-level use cases into node
        for (String useCase : classLevelUseCases) {
            node.addUseCase(useCase);
        }
        for (String useCase : methodUseCases) {
            node.addUseCase(useCase);
        }
        super.visitEnd();
    }
}
```

### Graph UseCase Integration (in BytecodeAnalyzer)

**IMPORTANT:** `Graph.getOrCreateUseCase()` does NOT exist. Use this pattern:

```java
// In BytecodeAnalyzer, after ClassAnalyzer.analyze() returns result
for (Node node : result.getNodes()) {
    for (String useCaseName : node.getUseCases()) {
        // Get or create UseCase
        UseCase useCase = graph.getUseCase(useCaseName)
            .orElseGet(() -> {
                UseCase uc = new UseCase(useCaseName);
                graph.addUseCase(uc);
                return uc;
            });
        useCase.addNodeId(node.getId());
    }
}
```

### AnalysisResult Enhancement

Add use case count to the summary. Modify `AnalysisResult.getSummary()`:

```java
public String getSummary() {
    StringBuilder sb = new StringBuilder();
    sb.append(classCount).append(" classes, ");
    sb.append(getMethodCount()).append(" methods, ");
    sb.append(getEdgeCount()).append(" edges, ");
    sb.append(graph.getUseCaseCount()).append(" use cases");  // ADD THIS
    if (hasWarnings()) {
        sb.append(", ").append(getWarningCount()).append(" warning(s)");
    }
    return sb.toString();
}
```

### Test Fixtures (Compile Automatically)

Create in `services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/`:

```java
// AnnotatedService.java
package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

public class AnnotatedService {
    @UseCase("OrderCreation")
    public void createOrder() { }

    @UseCase("OrderCreation")
    @UseCase("OrderModification")
    public void validateOrder() { }

    public void noAnnotation() { }
}
```

```java
// AnnotatedClass.java
package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

@UseCase("UserManagement")
public class AnnotatedClass {
    public void inheritedUseCase() { }  // Gets "UserManagement" from class

    @UseCase("SpecificUseCase")
    public void methodAndClassUseCase() { }  // Gets BOTH use cases

    private void privateMethod() { }  // Also gets "UserManagement"
}
```

These compile automatically during `mvn test-compile` and bytecode is available for tests.

### Previous Story Intelligence

**From Story 1.4 (Bytecode Analysis):**
- Modify `ClassAnalyzer.java` - add inner visitor classes
- `ClassAnalyzerVisitor` and `MethodCallVisitor` are inner classes
- Keep performance flags: `SKIP_DEBUG | SKIP_FRAMES`
- ASM API version: `Opcodes.ASM9`

**From Story 1.3 (Graph Domain Model):**
- `Node.addUseCase(String)` exists - use it
- `Graph.getUseCase(String)` returns `Optional<UseCase>`
- `Graph.addUseCase(UseCase)` adds new use case
- `UseCase.addNodeId(String)` registers node membership

**From Story 1.2 (@UseCase Annotation):**
- `@UseCase` has `RetentionPolicy.RUNTIME` - visible in bytecode
- `@UseCase` is `@Repeatable(UseCases.class)`
- `@UseCase` targets `METHOD` and `TYPE` (hence class-level support)

### Technology Versions

| Technology | Version |
|------------|---------|
| JDK | 21 LTS |
| ASM | 9.6 |
| JUnit | 5.10.1 |
| AssertJ | 3.24.2 |

### Anti-Patterns to AVOID

1. **DO NOT use `graph.getOrCreateUseCase()`** - it doesn't exist, use the get+orElseGet pattern
2. **DO NOT forget `@UseCases` container** - repeatable annotations use this wrapper
3. **DO NOT replace method use cases with class use cases** - they MERGE (Set deduplicates)
4. **DO NOT crash on missing annotations** - empty set is valid, no warning needed
5. **DO NOT modify annotation module** - all changes in `core` module only
6. **DO NOT call `node.addUseCase()` before node is added to graph** - index won't update

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| `@UseCase("")` | Valid - empty string is a use case name |
| Duplicate use cases | Set deduplicates automatically |
| No annotations | Empty set, no warning |
| Private methods with class annotation | Inherit class use case |
| Abstract methods | Include use case, method has no body |
| Constructors `<init>` | Can have annotations, include |
| Static initializers `<clinit>` | Can have annotations, include |

### Verification Commands

```bash
# Run tests for this story
mvn test -pl services-graph-core -Dtest="ClassAnalyzerTest"

# Run all core module tests
mvn test -pl services-graph-core

# Full build
mvn clean install
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 1.5]
- [Source: _bmad-output/implementation-artifacts/1-4-implement-basic-bytecode-analysis-with-asm.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java]
- [Source: services-graph-annotations/src/main/java/com/servicesgraph/annotations/UseCase.java]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- Tests initially failed as expected (RED phase): 8 UseCase annotation tests failed with empty use cases
- After implementation (GREEN phase): All 158 tests pass
- Full build: SUCCESS across all 5 modules

### Completion Notes List

- Implemented ASM AnnotationVisitor pattern for @UseCase extraction
- Added UseCaseAnnotationVisitor for single @UseCase annotations
- Added UseCasesContainerVisitor for @UseCases repeatable container
- Modified ClassAnalyzerVisitor to capture class-level annotations
- Modified MethodCallVisitor to capture method-level annotations and merge with class-level
- Integrated UseCase registration into BytecodeAnalyzer.processClassBytecode()
- Added getUseCaseCount() to AnalysisResult
- Updated AnalysisResult.getSummary() to include use case count
- Created test fixtures: AnnotatedService.java, AnnotatedClass.java
- Added 9 unit tests for annotation extraction in ClassAnalyzerTest
- Added 3 integration tests for UseCase integration in BytecodeAnalyzerIntegrationTest

**Code Review Fixes (2026-01-24):**
- [H1] Added test for empty string @UseCase("") edge case
- [H2] Added MultiAnnotatedClass fixture and tests for repeatable @UseCase at class level
- [H3] Added assertion for "InternalProcess" use case from private method in integration test
- [M2] Optimized debug logging in visitEnd() to avoid per-item overhead
- [M4] Removed System.out.println from integration tests
- [L1] Added explanatory comment for magic number 5 in test assertion
- Total: 7 issues fixed, 4 new tests added (12 total in UseCase suite)

### File List

**New Files:**
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/AnnotatedService.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/AnnotatedClass.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/package-info.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/MultiAnnotatedClass.java (code review fix)
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/testfixtures/EmptyUseCaseClass.java (code review fix)

**Modified Files:**
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java (added annotation reading, optimized logging)
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java (added UseCase registration)
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java (added getUseCaseCount())
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/ClassAnalyzerTest.java (added 12 tests, including edge cases)
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerIntegrationTest.java (added 3 tests, fixed assertions)

