---
project_name: 'services-graph'
user_name: 'Cyril'
date: '2026-01-23'
sections_completed: ['technology_stack', 'java_rules', 'vue_rules', 'testing_rules', 'api_rules', 'anti_patterns']
source: 'architecture.md'
status: 'complete'
rule_count: 49
optimized_for_llm: true
---

# Project Context for AI Agents

_Critical rules and patterns for implementing services-graph. Read before writing any code._

---

## Technology Stack & Versions

### Backend Java
| Technology | Version | Notes |
|------------|---------|-------|
| JDK | 21 (LTS) | NOT 22 - use LTS for stability |
| Maven | 3.9+ | Multi-module project |
| Spring Boot | 3.2+ | For CLI serve command |
| Picocli | 4.7+ | CLI framework |
| ASM | 9.6+ | Bytecode analysis |
| Jackson | (via Spring Boot) | JSON serialization |
| JUnit | 5.10+ | Testing |
| AssertJ | 3.24+ | Fluent assertions |

### Frontend Web
| Technology | Version | Notes |
|------------|---------|-------|
| Node.js | 20 LTS | Build only |
| Vue | 3.4+ | Composition API only |
| TypeScript | 5.3+ | Strict mode |
| Vite | 5+ | Build tool |
| Cytoscape.js | 3.28+ | Graph visualization |

---

## Critical Implementation Rules

### Java Rules

**Package naming:**
- Root: `com.servicesgraph` (NOT `fr.cc.digital.factory`)
- Subpackages: lowercase, dot-separated
- Example: `com.servicesgraph.core.analysis`

**Class/Method naming:**
- Classes: `PascalCase` → `BytecodeAnalyzer`
- Methods: `camelCase` → `analyzeClass()`
- Constants: `UPPER_SNAKE_CASE` → `MAX_DEPTH`
- Interfaces: No `I` prefix → `GraphStore` (not `IGraphStore`)

**Module dependencies (strict order):**
```
annotations ← (no deps)
core ← annotations
cli ← core, spring-boot, picocli
maven-plugin ← core, maven-plugin-api
```

**ASM usage:**
- Use `ClassReader` with `SKIP_DEBUG | SKIP_FRAMES` for performance
- Implement `ClassVisitor` and `MethodVisitor` for analysis
- Handle bytecode version ≥52 (Java 8+)

**Spring Boot integration:**
- CLI module only - core must remain Spring-independent
- Use `@ControllerAdvice` for global error handling
- Serve static files from `resources/static/`

### Vue/TypeScript Rules

**File naming:**
- Components: `PascalCase.vue` → `GraphView.vue`
- Composables: `camelCase.ts` → `useGraph.ts`
- Types: `PascalCase.ts` → `Graph.ts`

**Composition API only:**
```typescript
// CORRECT
<script setup lang="ts">
import { ref, computed } from 'vue'
const data = ref<Graph | null>(null)
</script>

// WRONG - no Options API
export default {
  data() { return {} }
}
```

**Composable pattern:**
```typescript
// Always return typed object
export function useGraph(): UseGraphReturn {
  const graph = ref<Graph | null>(null)
  const loading = ref(false)
  const error = ref<Error | null>(null)
  return { graph, loading, error }
}
```

**TypeScript strict mode:**
- `strict: true` in tsconfig.json
- No `any` types - use `unknown` if needed
- All function parameters must be typed

### API & JSON Rules

**JSON field naming:** `camelCase` everywhere
```json
// CORRECT
{"useCaseId": "Order", "entryPoints": [...]}

// WRONG
{"use_case_id": "Order", "entry_points": [...]}
```

**REST endpoints:** Plural nouns
```
GET /api/usecases      (correct)
GET /api/usecase       (wrong)
```

**Graph response format:** Cytoscape.js native
```json
{
  "elements": {
    "nodes": [{"data": {"id": "n1", "label": "..."}}],
    "edges": [{"data": {"source": "n1", "target": "n2"}}]
  }
}
```

**Error response:** Spring Boot standard (no custom wrapper)
```json
{"timestamp": "...", "status": 404, "error": "Not Found", "message": "...", "path": "..."}
```

### Testing Rules

**Location:** `src/test/java/` mirroring `src/main/java/`

**Naming:** `*Test.java` suffix (not `Test*.java`)

**Method naming:** `should_<expected>_when_<condition>()`
```java
@Test
void should_detect_entry_point_when_rest_controller() { }
```

**Mockito:** Use ONLY when necessary (external dependencies). Prefer real objects.

**Test fixtures:** Place in `src/test/resources/fixtures/`

### Logging Rules

| Level | Use for |
|-------|---------|
| ERROR | Unexpected failures only |
| WARN | Recoverable issues (skipped files) |
| INFO | Key operations (analysis complete) |
| DEBUG | Detailed flow (method visits) |

**Format:** `{className}.{methodName}` for context
```java
log.info("Analysis complete: {} nodes, {} edges", nodeCount, edgeCount);
```

---

## Code Review Requirements

**MANDATORY: Before marking any story as 'done', review against the checklist:**

📋 **`docs/code-review-checklist.md`**

Key checks (non-exhaustive):
- [ ] Edge cases tested (null, empty, boundary values)
- [ ] No `System.out.println` in tests - use assertions
- [ ] Thread-safety documented on public classes
- [ ] Graceful degradation for malformed inputs

_This checklist captures lessons learned from previous epics. Consult it during every code review._

---

## Critical Don't-Miss Rules

### Anti-Patterns to AVOID

```java
// NEVER use snake_case in Java
public void analyze_project() { }  // WRONG

// NEVER use Hungarian notation
public void process(Path pPath) { }  // WRONG

// NEVER put business logic in controllers
@GetMapping("/analyze")
public void analyze() {
  // Complex logic here - WRONG
}
```

```typescript
// NEVER use kebab-case for composable files
// use-graph.ts - WRONG, should be useGraph.ts

// NEVER use any type
const data: any = fetch(...) // WRONG
```

### Security Rules

- Never commit `.env` files or credentials
- Validate all user input paths (prevent path traversal)
- No dynamic class loading from user input

### Performance Rules

- Load graph in memory at startup (ADR-015)
- Backend does ALL computation, frontend only displays
- Use ASM `SKIP_DEBUG | SKIP_FRAMES` flags
- Cytoscape.js handles layout, not custom code

### Edge Cases to Handle

- Malformed `.class` files → log WARN, skip, continue
- Missing source mapping → graceful degradation
- Circular dependencies in call graph → detect and mark
- Empty use case annotation → treat as unnamed

---

## Quick Reference

| What | Convention |
|------|------------|
| Java packages | `com.servicesgraph.*` |
| Java classes | `PascalCase` |
| Java methods | `camelCase` |
| JSON fields | `camelCase` |
| REST endpoints | `/api/plural-nouns` |
| Vue components | `PascalCase.vue` |
| Composables | `camelCase.ts` |
| Tests | `*Test.java` in `src/test/` |
| Date format | ISO 8601 |

---

## Usage Guidelines

**For AI Agents:**
- Read this file before implementing any code
- Follow ALL rules exactly as documented
- When in doubt, prefer the more restrictive option
- Reference architecture.md for detailed ADRs

**For Humans:**
- Keep this file lean and focused on agent needs
- Update when technology stack changes
- Review quarterly for outdated rules
- Remove rules that become obvious over time

**Related Documents:**
- `_bmad-output/planning-artifacts/architecture.md` - Full architecture with 26 ADRs
- `_bmad-output/planning-artifacts/prd.md` - Product requirements
- `docs/code-review-checklist.md` - **MANDATORY** review checklist (lessons learned from Epic 1 & 2)

Last Updated: 2026-01-25
