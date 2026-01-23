# Story 1.4: Implement Basic Bytecode Analysis with ASM

Status: done

## Story

As a developer,
I want to analyze Java bytecode to extract method calls,
So that I can build a static call graph of my codebase.

## Acceptance Criteria

1. **Given** A compiled Java project (JAR or classes directory)
   **When** I run the bytecode analyzer
   **Then** All classes are parsed using ASM
   **And** Method invocations (INVOKE* opcodes) are extracted
   **And** A call graph is constructed with caller -> callee edges
   **And** Java 8+ bytecode (version 52+) is supported

2. **Given** A class file with multiple methods
   **When** The analyzer processes the class
   **Then** Each method becomes a Node in the graph
   **And** Each method call becomes an Edge from caller to callee
   **And** The Node ID follows the format: `className.methodName(descriptor)`

3. **Given** A class directory or JAR file
   **When** I provide it to the analyzer
   **Then** All `.class` files are discovered recursively
   **And** Each class is analyzed independently
   **And** The total graph contains nodes and edges from all classes

4. **Given** A malformed or unreadable class file
   **When** The analyzer encounters it
   **Then** A warning is logged
   **And** The file is skipped
   **And** Analysis continues with remaining files (graceful degradation)

## Tasks / Subtasks

- [x] Task 1: Create ClassAnalyzer (single class parsing) (AC: #1, #2)
  - [x] 1.1 Create `ClassAnalyzer.java` in `com.servicesgraph.core.analysis`
  - [x] 1.2 Implement ASM ClassVisitor to extract class metadata
  - [x] 1.3 Create inner MethodCallVisitor (extends MethodVisitor) to capture INVOKE* opcodes
  - [x] 1.4 Map INVOKE opcodes to Edge callType (INVOKEVIRTUAL, INVOKESTATIC, etc.)
  - [x] 1.5 Build Node for each method discovered
  - [x] 1.6 Build Edge for each method invocation

- [x] Task 2: Create BytecodeAnalyzer (orchestrator) (AC: #3, #4)
  - [x] 2.1 Create `BytecodeAnalyzer.java` in `com.servicesgraph.core.analysis`
  - [x] 2.2 Implement directory traversal for `.class` files
  - [x] 2.3 Implement JAR file traversal (JarFile API)
  - [x] 2.4 Call ClassAnalyzer for each class file
  - [x] 2.5 Aggregate results into single Graph
  - [x] 2.6 Handle errors gracefully with logging

- [x] Task 3: Create AnalysisResult container (AC: #3, #4)
  - [x] 3.1 Create `AnalysisResult.java` in `com.servicesgraph.core.analysis`
  - [x] 3.2 Contains: Graph, analysisStats, warnings list
  - [x] 3.3 Provide summary: classCount, methodCount, edgeCount, warningCount

- [x] Task 4: Create unit tests (AC: #1, #2, #3, #4)
  - [x] 4.1 Create test fixtures: compile simple Java classes to bytecode
  - [x] 4.2 Create `ClassAnalyzerTest.java` with tests for single class
  - [x] 4.3 Create `BytecodeAnalyzerTest.java` with tests for directory/JAR
  - [x] 4.4 Test graceful degradation with corrupted class file

- [x] Task 5: Integration test with real bytecode (AC: #1, #2)
  - [x] 5.1 Analyze `services-graph-annotations` JAR (dogfooding)
  - [x] 5.2 Verify UseCase annotation class is discovered
  - [x] 5.3 Verify call graph edges are correct

## Dev Notes

### ASM Library Usage (ADR-008 - CRITICAL)

**Version:** ASM 9.6 (already in pom.xml: `org.ow2.asm:asm:9.6`)

**ASM API Version Constant:** Use `Opcodes.ASM9` for visitor constructors.

**Key ASM Classes:**
- `ClassReader`: Parses bytecode from byte[] or InputStream
- `ClassVisitor`: Receives events for class structure
- `MethodVisitor`: Receives events for method body instructions

**Performance Flags (CRITICAL):**
```java
// Use these flags for ClassReader.accept() to skip unnecessary info
int flags = ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;
classReader.accept(visitor, flags);
```

- `SKIP_DEBUG`: Skip line number tables, local variable names (not needed for call graph)
- `SKIP_FRAMES`: Skip StackMapFrame verification (not needed for analysis)

**DO NOT USE:** `SKIP_CODE` - this would skip method bodies and we need those for call detection!

### INVOKE Opcodes Reference (CRITICAL)

In `MethodVisitor.visitMethodInsn()`, the `opcode` parameter is one of:

| Opcode | Value | Description | Example |
|--------|-------|-------------|---------|
| `INVOKEVIRTUAL` | 182 | Instance method call | `obj.method()` |
| `INVOKESPECIAL` | 183 | Constructor, private, super | `new Foo()`, `super.method()` |
| `INVOKESTATIC` | 184 | Static method call | `Foo.staticMethod()` |
| `INVOKEINTERFACE` | 185 | Interface method call | `list.add()` |
| `INVOKEDYNAMIC` | 186 | Lambda, method ref | `stream.map(Foo::bar)` |

**For INVOKEDYNAMIC (lambdas):** Use `MethodVisitor.visitInvokeDynamicInsn()` - different signature!

### MethodVisitor Implementation Pattern

```java
public class MethodCallVisitor extends MethodVisitor {
    private final String callerClassName;
    private final String callerMethodName;
    private final String callerMethodDescriptor;
    private final List<MethodCall> calls = new ArrayList<>();

    public MethodCallVisitor(int api, String className, String methodName, String descriptor) {
        super(api); // Pass Opcodes.ASM9
        this.callerClassName = className;
        this.callerMethodName = methodName;
        this.callerMethodDescriptor = descriptor;
    }

    @Override
    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
        // owner is in internal format: "com/example/Foo" -> convert to "com.example.Foo"
        String targetClassName = owner.replace('/', '.');
        calls.add(new MethodCall(targetClassName, name, descriptor, opcodeToCallType(opcode)));
    }

    @Override
    public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
        // For lambdas: bootstrapMethodArguments[1] is usually a Handle to the actual method
        if (bootstrapMethodArguments.length > 1 && bootstrapMethodArguments[1] instanceof Handle handle) {
            String targetClassName = handle.getOwner().replace('/', '.');
            calls.add(new MethodCall(targetClassName, handle.getName(), handle.getDesc(), "INVOKEDYNAMIC"));
        }
    }
}
```

### ClassVisitor Implementation Pattern

```java
public class ClassAnalyzer extends ClassVisitor {
    private String className;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Edge> edges = new ArrayList<>();

    public ClassAnalyzer() {
        super(Opcodes.ASM9);
    }

    @Override
    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
        this.className = name.replace('/', '.'); // Convert internal to canonical
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
        // Create Node for this method
        String nodeId = Node.createId(className, name, descriptor);
        String label = Node.createHumanReadableLabel(className, name, descriptor);
        Node node = new Node(nodeId, label, className, name, descriptor, NodeType.METHOD);
        nodes.add(node);

        // Return MethodVisitor to capture calls
        return new MethodCallVisitor(Opcodes.ASM9, className, name, descriptor);
    }
}
```

### Node ID Format (MUST MATCH Story 1.3)

Node IDs MUST use the format established in Story 1.3:
```
className.methodName(parameterDescriptor)returnDescriptor
```

**Use existing `Node.createId()` method:**
```java
String nodeId = Node.createId(className, methodName, methodDescriptor);
// Example: "com.example.OrderService.process(Lcom/example/Order;)V"
```

### Edge ID Generation

Use existing `Edge.createId()` method:
```java
String sourceId = Node.createId(callerClass, callerMethod, callerDesc);
String targetId = Node.createId(targetClass, targetMethod, targetDesc);
String edgeId = Edge.createId(sourceId, targetId);
// Result: "sourceId->targetId"
```

### File Discovery Patterns

**Directory traversal:**
```java
try (Stream<Path> paths = Files.walk(directory)) {
    paths.filter(p -> p.toString().endsWith(".class"))
         .forEach(this::analyzeClassFile);
}
```

**JAR traversal:**
```java
try (JarFile jar = new JarFile(jarPath.toFile())) {
    jar.stream()
       .filter(e -> e.getName().endsWith(".class"))
       .forEach(entry -> analyzeClassFromJar(jar, entry));
}
```

### Graceful Degradation (NFR-17, NFR-18)

**CRITICAL:** Never crash on malformed files. Log and continue.

```java
try {
    ClassReader reader = new ClassReader(inputStream);
    reader.accept(visitor, flags);
} catch (Exception e) {
    log.warn("Skipping malformed class: {} - {}", path, e.getMessage());
    warnings.add("Skipped: " + path + " - " + e.getMessage());
}
```

### Package Structure

```
services-graph-core/src/main/java/com/servicesgraph/core/
├── analysis/
│   ├── package-info.java          # EXISTS - update Javadoc
│   ├── BytecodeAnalyzer.java      # NEW - main entry point (orchestrator)
│   ├── ClassAnalyzer.java         # NEW - single class visitor (contains inner MethodCallVisitor)
│   └── AnalysisResult.java        # NEW - results container
└── model/
    ├── Graph.java                 # EXISTS - from Story 1.3
    ├── Node.java                  # EXISTS - from Story 1.3
    └── Edge.java                  # EXISTS - from Story 1.3
```

**Note:** `MethodCallVisitor` is implemented as a private inner class of `ClassAnalyzer`
for better encapsulation - it doesn't need to be exposed as a separate public class.

### Test Fixtures Strategy

**Option A (Recommended):** Analyze real compiled classes from project
- Use `services-graph-annotations` module JAR
- Contains `@UseCase` annotation with known structure
- Verify UseCase.java class is discovered with correct methods

**Option B:** Create test sources and compile programmatically
```java
// Create simple Java source
String source = """
    package test;
    public class Caller {
        public void call() { new Callee().target(); }
    }
    """;
// Compile using javax.tools.JavaCompiler
```

**Option C:** Create fixtures in `src/test/resources/fixtures/`
- Commit compiled `.class` files
- Downside: binary files in git, may become stale

### Previous Story Intelligence

**From Story 1.3 (Graph Domain Model):**
- `Node`, `Edge`, `Graph` classes are complete and tested
- Use `Node.createId(className, methodName, descriptor)` for IDs
- Use `Edge.createId(source, target)` for edge IDs
- Use `Node.Builder` for convenient node construction
- `Graph.addNode()` throws on duplicates - check `containsNode()` first
- `Graph.addEdge()` validates source/target exist - add nodes before edges!

**Key Pattern: Add nodes before edges**
```java
// CORRECT order
graph.addNode(callerNode);
graph.addNode(calleeNode);
graph.addEdge(edge); // Both source and target exist

// WRONG - will throw
graph.addEdge(edge); // Source/target don't exist yet!
```

**From Story 1.1 (Maven Multi-Module):**
- `package-info.java` exists in `com.servicesgraph.core.analysis`
- Build: `mvn clean test -pl services-graph-core`
- Full project: `mvn clean install`

### Technology Versions

| Technology | Version | Source |
|------------|---------|--------|
| JDK | 21 LTS | pom.xml |
| ASM | 9.6 | pom.xml |
| JUnit | 5.10.1 | pom.xml |
| AssertJ | 3.24.2 | pom.xml |

### Anti-Patterns to AVOID

1. **DO NOT skip code:** Never use `ClassReader.SKIP_CODE` flag
2. **DO NOT use deprecated ASM versions:** Use `Opcodes.ASM9` not ASM5/ASM6/ASM7
3. **DO NOT crash on errors:** Always catch and log, continue analysis
4. **DO NOT use internal class names:** Convert `com/example/Foo` to `com.example.Foo`
5. **DO NOT add edges before nodes:** Graph.addEdge validates source/target exist
6. **DO NOT analyze java.*:** Skip JDK classes, they bloat the graph
7. **DO NOT use Lombok:** Plain Java only in core module

### Edge Cases to Handle

- **Abstract methods:** Have no body, `visitMethod` called but no `visitMethodInsn`
- **Native methods:** No bytecode body
- **Synthetic methods:** Compiler-generated (bridges, lambdas), include but may flag
- **Static initializers:** Method name is `<clinit>`, include in graph
- **Constructors:** Method name is `<init>`, include in graph
- **Interface default methods:** Have bytecode since Java 8
- **Overloaded methods:** Descriptor differentiates, Node.createId handles this

### Logging Guidelines

| Level | Use For |
|-------|---------|
| INFO | Analysis start/complete, summary stats |
| DEBUG | Each class being analyzed |
| WARN | Skipped files, malformed bytecode |
| ERROR | Never - graceful degradation means no fatal errors |

**Example log output:**
```
INFO  - Starting analysis of /path/to/project/target/classes
DEBUG - Analyzing: com.example.OrderService
DEBUG - Analyzing: com.example.OrderController
WARN  - Skipping malformed class: corrupt.class - Invalid class file header
INFO  - Analysis complete: 42 classes, 156 methods, 287 edges, 1 warning
```

### Verification Commands

```bash
# Run tests for this story
mvn test -pl services-graph-core -Dtest="*AnalyzerTest"

# Run all core module tests
mvn test -pl services-graph-core

# Full build with all tests
mvn clean install
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 1.4] - Story definition
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-008] - ASM decision
- [Source: _bmad-output/project-context.md#Java Rules] - Naming conventions
- [Source: _bmad-output/implementation-artifacts/1-3-implement-graph-domain-model.md] - Previous story
- [Source: ASM Guide](https://www.baeldung.com/java-asm) - ASM tutorial reference
- [Source: ASM FAQ](https://asm.ow2.io/faq.html) - Official ASM documentation

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

None - All tests passed on first run after fixes.

### Completion Notes List

- Task 1: Created `ClassAnalyzer.java` with inner `ClassAnalyzerVisitor` and `MethodCallVisitor` classes. Uses ASM 9.6 with `SKIP_DEBUG | SKIP_FRAMES` flags for performance. Correctly converts internal class names (com/example/Foo) to canonical format (com.example.Foo). Captures all INVOKE* opcodes and INVOKEDYNAMIC for lambdas.

- Task 2: Created `BytecodeAnalyzer.java` as the main orchestrator. Supports both directory traversal (`Files.walk()`) and JAR traversal (`JarFile.stream()`). Auto-detects path type. Creates placeholder nodes for external methods (JDK, third-party) to maintain graph integrity.

- Task 3: Created `AnalysisResult.java` with builder pattern. Contains Graph, classCount, and warnings list. Provides summary string with all statistics.

- Task 4: Created comprehensive unit tests:
  - `ClassAnalyzerTest.java` - 15 tests covering method extraction, call extraction, edge cases (abstract methods, static initializers, constructors)
  - `BytecodeAnalyzerTest.java` - 13 tests covering directory analysis, JAR analysis, graceful degradation with corrupted files

- Task 5: Created `BytecodeAnalyzerIntegrationTest.java` - 5 integration tests that analyze real project modules (services-graph-annotations, services-graph-core) to verify correct bytecode parsing.

All 144 tests pass (including previous story tests).

### Change Log

- 2026-01-24: Implemented bytecode analysis with ASM 9.6 (Story 1.4)
- 2026-01-24: Code review fixes applied:
  - H1: Fixed documentation (MethodCallVisitor is inner class, not separate file)
  - H2: Added tests for INVOKEDYNAMIC (lambda expressions, method references)
  - H3: Added JDK class filtering (java.*, javax.*, sun.*, jdk.*, com.sun.*)
  - M1: Added thread-safety documentation to ClassAnalyzer
  - M2: Fixed weak test assertion in BytecodeAnalyzerTest
  - M3: Removed unused fields in MethodCallVisitor (callerClassName, etc.)
  - M4: Added debug log for edge case in createPlaceholderNode
  - L1: Fixed inconsistent descriptor format in debug logs

### File List

**New Files:**
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/ClassAnalyzer.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/AnalysisResult.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/ClassAnalyzerTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerTest.java
- services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerIntegrationTest.java

**Modified Files:**
- services-graph-core/src/main/java/com/servicesgraph/core/analysis/package-info.java

