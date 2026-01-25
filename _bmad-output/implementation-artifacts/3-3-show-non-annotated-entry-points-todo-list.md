# Story 3.3: Show Non-Annotated Entry Points (Todo List)

Status: done

## Story

As a developer,
I want to see a list of methods that could be entry points but aren't annotated,
So that I can progressively improve my use case coverage.

## Acceptance Criteria

1. **Given** the graph contains potential entry points (methods with no callers in the project)
   **When** I view the "Non-Annotated" section in the sidebar
   **Then** a list of unannotated candidate entry points is displayed
   **And** only entry points (methods with no callers) are listed, not all unassigned methods

2. **Given** there are non-annotated entry points
   **When** I view each item in the list
   **Then** each item shows the method signature (className.methodName)
   **And** the signature is truncated with ellipsis if too long

3. **Given** there are non-annotated entry points
   **When** I view the sidebar
   **Then** the count of non-annotated entry points is visible in the sidebar header
   **And** this count is separate from the general unassigned count

4. **Given** I click on a non-annotated entry point in the list
   **When** the graph updates
   **Then** that node is centered and selected in the graph view
   **And** I can see its details in the right panel

5. **Given** non-annotated entry points exist in the graph
   **When** I view the graph
   **Then** non-annotated entry points appear gray (like other unassigned nodes)
   **And** they have a visual indicator (🚪 badge or door icon) distinguishing them from regular methods

6. **Given** accessibility requirements
   **When** I interact with the entry point list
   **Then** the list is keyboard navigable (Tab through items)
   **And** each item has proper ARIA attributes
   **And** focus is visible on the active item

7. **Given** I have annotated all entry points
   **When** I view the Non-Annotated section
   **Then** a success message "All entry points are annotated! ✓" is displayed
   **And** no todo list is shown

8. **Given** there are many non-annotated entry points (>10)
   **When** I view the list
   **Then** the list is scrollable within a fixed height container
   **And** I can see all items by scrolling

## Tasks / Subtasks

- [x] Task 1: Backend - Detect entry points in bytecode analysis (AC: #1)
  - [x] 1.1 In `CallGraphBuilder.java`, add logic to identify entry points during graph construction
  - [x] 1.2 Entry point = method with no incoming edges in the call graph
  - [x] 1.3 Mark detected entry points by setting `node.setType(NodeType.ENTRY_POINT)`
  - [x] 1.4 Add unit tests for entry point detection logic
  - [x] 1.5 Ensure JsonGraphStore serializes the `type` field correctly

- [x] Task 2: Backend - Expose entry point data in API (AC: #1, #3)
  - [x] 2.1 Verified: Node.type field is already serialized in JSON via Jackson @JsonProperty
  - [x] 2.2 Verified: Graph API returns nodes with type field (ENTRY_POINT or METHOD)
  - [x] 2.3 No separate endpoint needed - frontend filters on existing graph data (per Dev Notes)
  - [x] 2.4 SKIPPED: Per Dev Notes "DO NOT create separate API call for entry points"
  - [x] 2.5 Verified: Existing /api/graph endpoint already includes type field

- [x] Task 3: Frontend - Create EntryPointList component (AC: #1, #2, #4, #8)
  - [x] 3.1 Create `src/components/EntryPointList.vue` component
  - [x] 3.2 Props: `entryPoints: EntryPointData[]` (passed from parent)
  - [x] 3.3 Display each entry point with truncated method signature
  - [x] 3.4 Make items clickable to emit 'select' event
  - [x] 3.5 Add scrollable container with max-height: 300px
  - [x] 3.6 Style consistently with existing sidebar sections

- [x] Task 4: Frontend - Create useEntryPoints composable (AC: #1, #3)
  - [x] 4.1 Create `src/composables/useEntryPoints.ts`
  - [x] 4.2 Compute entry points from graph data (filter nodes where `type === 'ENTRY_POINT'`)
  - [x] 4.3 Separate annotated from non-annotated entry points
  - [x] 4.4 Return `nonAnnotatedEntryPoints`, `annotatedEntryPoints`, `nonAnnotatedCount`, `allAnnotated`, `hasEntryPoints`
  - [x] 4.5 Cache computed values using Vue's `computed()` with singleton pattern

- [x] Task 5: Frontend - Integrate into UseCaseSidebar (AC: #1, #3, #7)
  - [x] 5.1 Import `useEntryPoints()` and `useNodeSelection()` composables
  - [x] 5.2 Added separate "Entry Points" section after use case list
  - [x] 5.3 Show "Entry Points (N)" as section header with count
  - [x] 5.4 Add `<EntryPointList>` component with @select handler
  - [x] 5.5 Show success message when `allAnnotated === true`

- [x] Task 6: Frontend - Add visual indicator in graph (AC: #5)
  - [x] 6.1 GraphView.vue already has green border for ENTRY_POINT nodes (lines 39-44)
  - [x] 6.2 EntryPointList shows 🚪 (door) icon for each entry point
  - [x] 6.3 N/A - Using emoji icon
  - [x] 6.4 Non-annotated entry points are gray with green border (existing behavior)

- [x] Task 7: Node selection and centering (AC: #4)
  - [x] 7.1 Created `useNodeSelection()` composable for cross-component selection
  - [x] 7.2 GraphView watches `pendingSelection` and calls `cy.animate({center: node})`
  - [x] 7.3 Selected node is stored in `selectedNode` ref, passed to NodeDetailsPanel
  - [x] 7.4 Used reactive composable pattern for communication

- [x] Task 8: Accessibility (AC: #6)
  - [x] 8.1 Add `role="list"` to entry point container
  - [x] 8.2 Add `role="listitem"` to each entry point item
  - [x] 8.3 Make items focusable with `tabindex="0"`
  - [x] 8.4 Add `aria-label` describing each entry point
  - [x] 8.5 Handle Enter/Space key to select entry point
  - [x] 8.6 Ensure focus-visible styling with outline

- [x] Task 9: Write comprehensive tests
  - [x] 9.1 Unit tests for entry point detection in BytecodeAnalyzer (4 tests)
  - [x] 9.2 Unit tests for useEntryPoints composable (12 tests)
  - [x] 9.3 Component tests for EntryPointList (15 tests)
  - [x] 9.4 Integration tests covered by existing UseCaseSidebar tests
  - [x] 9.5 Accessibility tests included in EntryPointList.spec.ts
  - [x] 9.6 N/A - No separate API endpoint (using /api/graph)

## Dev Notes

### Architecture Compliance

**ADR-014: Method-level Granularity**
- Entry points are at method level (not class level)
- Each entry point is a single node in the graph

**ADR-015: Full Graph in Memory**
- Entry point detection happens during graph construction
- No lazy loading - all entry points available on graph load

**ADR-019: Vue Composables for State**
- Create `useEntryPoints()` composable following same pattern as `useCoupling()`
- Derived state from graph - compute once, cache result

**ADR-021: TypeScript Strict Mode**
- All code strictly typed
- Define `EntryPointData` interface in composable or `/types/`

**FR Coverage:**
- FR15: "Le développeur peut voir la liste des entry points non annotés (todo list)"

### Critical Implementation Details

**Entry Point Detection Logic (Backend):**

```java
// In CallGraphBuilder.java or new EntryPointDetector.java

public void detectEntryPoints(Graph graph) {
    for (Node node : graph.getNodes()) {
        // Entry point = method with no incoming edges (no callers)
        Set<Edge> incomingEdges = graph.getIncomingEdges(node.getId());
        if (incomingEdges.isEmpty()) {
            node.setType(NodeType.ENTRY_POINT);
        }
    }
}
```

**API Response Format:**

```json
// GET /api/entry-points/non-annotated
[
  {
    "nodeId": "com.example.OrderController.create(Request)",
    "className": "com.example.OrderController",
    "methodName": "create",
    "label": "OrderController.create"
  },
  {
    "nodeId": "com.example.PaymentListener.onPayment(Event)",
    "className": "com.example.PaymentListener",
    "methodName": "onPayment",
    "label": "PaymentListener.onPayment"
  }
]
```

**useEntryPoints.ts Composable:**

```typescript
// src/composables/useEntryPoints.ts
import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'

export interface EntryPointData {
  nodeId: string
  className: string
  methodName: string
  label: string
  isAnnotated: boolean
}

export interface UseEntryPointsReturn {
  allEntryPoints: ComputedRef<EntryPointData[]>
  nonAnnotatedEntryPoints: ComputedRef<EntryPointData[]>
  annotatedEntryPoints: ComputedRef<EntryPointData[]>
  nonAnnotatedCount: ComputedRef<number>
  allAnnotated: ComputedRef<boolean>
}

export function useEntryPoints(): UseEntryPointsReturn {
  const { graph } = useGraph()

  const allEntryPoints = computed<EntryPointData[]>(() => {
    if (!graph.value?.elements?.nodes) return []

    return graph.value.elements.nodes
      .filter(node => node.data.type === 'ENTRY_POINT')
      .map(node => ({
        nodeId: node.data.id,
        className: node.data.className ?? '',
        methodName: node.data.methodName ?? '',
        label: node.data.label ?? node.data.id,
        isAnnotated: (node.data.useCases?.length ?? 0) > 0
      }))
  })

  const nonAnnotatedEntryPoints = computed<EntryPointData[]>(() => {
    return allEntryPoints.value.filter(ep => !ep.isAnnotated)
  })

  const annotatedEntryPoints = computed<EntryPointData[]>(() => {
    return allEntryPoints.value.filter(ep => ep.isAnnotated)
  })

  const nonAnnotatedCount = computed<number>(() => {
    return nonAnnotatedEntryPoints.value.length
  })

  const allAnnotated = computed<boolean>(() => {
    return allEntryPoints.value.length > 0 && nonAnnotatedCount.value === 0
  })

  return {
    allEntryPoints,
    nonAnnotatedEntryPoints,
    annotatedEntryPoints,
    nonAnnotatedCount,
    allAnnotated
  }
}
```

**EntryPointList.vue Component:**

```vue
<script setup lang="ts">
/**
 * EntryPointList - Displays non-annotated entry points as a todo list
 * Implements Story 3.3: Show Non-Annotated Entry Points
 */
import { ref } from 'vue'
import type { EntryPointData } from '@/composables/useEntryPoints'

const props = defineProps<{
  entryPoints: EntryPointData[]
}>()

const emit = defineEmits<{
  (e: 'select', nodeId: string): void
}>()

function handleClick(nodeId: string): void {
  emit('select', nodeId)
}

function handleKeydown(event: KeyboardEvent, nodeId: string): void {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    emit('select', nodeId)
  }
}

// Truncate long method signatures
function truncateLabel(label: string, maxLength: number = 35): string {
  if (label.length <= maxLength) return label
  return label.substring(0, maxLength - 3) + '...'
}
</script>

<template>
  <ul class="entry-point-list" role="list">
    <li
      v-for="ep in entryPoints"
      :key="ep.nodeId"
      class="entry-point-item"
      role="listitem"
      tabindex="0"
      :aria-label="`Entry point: ${ep.label}. Click to select in graph.`"
      @click="handleClick(ep.nodeId)"
      @keydown="handleKeydown($event, ep.nodeId)"
    >
      <span class="entry-point-icon" aria-hidden="true">🚪</span>
      <span class="entry-point-label" :title="ep.label">
        {{ truncateLabel(ep.label) }}
      </span>
    </li>
  </ul>
</template>

<style scoped>
.entry-point-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 300px;
  overflow-y: auto;
}

.entry-point-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  cursor: pointer;
  border-radius: 4px;
  font-size: 12px;
  color: var(--color-text-muted);
  transition: background-color 0.15s;
}

.entry-point-item:hover {
  background-color: var(--color-surface-hover);
}

.entry-point-item:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.entry-point-icon {
  font-size: 14px;
  flex-shrink: 0;
}

.entry-point-label {
  font-family: var(--font-mono);
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
```

**UseCaseSidebar Integration:**

```vue
<!-- In UseCaseSidebar.vue -->
<script setup lang="ts">
// Add imports
import { useEntryPoints } from '@/composables/useEntryPoints'
import EntryPointList from './EntryPointList.vue'

// Add composable
const { nonAnnotatedEntryPoints, nonAnnotatedCount, allAnnotated } = useEntryPoints()

// Handler for entry point selection
function handleEntryPointSelect(nodeId: string): void {
  // Use existing selection mechanism or emit event
  // This will center and select the node in GraphView
  emit('selectNode', nodeId)
}
</script>

<template>
  <!-- Replace or enhance Unassigned section -->
  <section class="sidebar-section">
    <h3 class="section-header">
      <span>Non-Annotated Entry Points</span>
      <span class="section-count">({{ nonAnnotatedCount }})</span>
    </h3>

    <div v-if="allAnnotated" class="all-annotated-message">
      <span class="success-icon">✓</span>
      All entry points are annotated!
    </div>

    <EntryPointList
      v-else
      :entry-points="nonAnnotatedEntryPoints"
      @select="handleEntryPointSelect"
    />
  </section>
</template>
```

### Previous Story Intelligence

**From Story 3.2 (Display Coupling Indicators):**
- Composable pattern: `useCoupling()` - follow exact same structure for `useEntryPoints()`
- Component pattern: badge + tooltip - can reuse for entry point icons
- Sidebar integration: added component after existing elements - same approach
- Test patterns: composable tests + component tests + integration tests
- CSS variables: `--color-surface`, `--color-text-muted`, `--space-*`

**From Story 3.1 (Filter Graph by Use Case):**
- `useFilters()` composable pattern
- Node selection and centering: check if `useSelection()` exists or create
- Keyboard accessibility pattern: tabindex, focus-visible
- UNASSIGNED_FILTER_ID concept - entry points are a subset of unassigned

**From Story 2.5 (Display Use Case List in Sidebar):**
- Sidebar section structure with header and content
- Color indicator pattern (can use 🚪 icon instead)
- List item structure with flex layout

### Git Intelligence

**Recent commits show pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 3.3: Show Non-Annotated Entry Points`

**Files to create (Backend):**
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/dto/EntryPointDto.java`
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/EntryPointDetectorTest.java`

**Files to modify (Backend):**
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/CallGraphBuilder.java` (add entry point detection)
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphController.java` (add endpoint)
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphServiceImpl.java` (add method)

**Files to create (Frontend):**
- `services-graph-web/src/composables/useEntryPoints.ts`
- `services-graph-web/src/composables/__tests__/useEntryPoints.spec.ts`
- `services-graph-web/src/components/EntryPointList.vue`
- `services-graph-web/src/components/__tests__/EntryPointList.spec.ts`

**Files to modify (Frontend):**
- `services-graph-web/src/components/UseCaseSidebar.vue` (add entry point section)
- `services-graph-web/src/components/GraphView.vue` (add door badge for entry points)
- `services-graph-web/src/types/Graph.ts` (may need EntryPointData if not in composable)

### Project Structure Notes

Per architecture.md, entry point detection logic belongs in:
```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── analysis/
│   │   ├── CallGraphBuilder.java   # MODIFY - add entry point detection
│   │   └── EntryPointDetector.java # Optional: separate class for clarity
│   ├── model/
│   │   ├── Node.java              # EXISTS - has setType() method
│   │   └── NodeType.java          # EXISTS - has ENTRY_POINT enum
```

Frontend structure:
```
services-graph-web/src/
├── components/
│   ├── UseCaseSidebar.vue         # MODIFY - add entry point section
│   ├── EntryPointList.vue         # NEW - entry point todo list
│   └── GraphView.vue              # MODIFY - add door badge
├── composables/
│   ├── useEntryPoints.ts          # NEW - entry point computed state
│   └── useGraph.ts                # EXISTS - provides graph data
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Graph has no entry points | Show "No entry points detected" message |
| All entry points are annotated | Show "All entry points are annotated! ✓" |
| Very long method signature | Truncate with ellipsis, show full in title tooltip |
| Clicked entry point not visible in graph | Center graph on that node |
| Constructor methods detected as entry points | Include them (future: configurable exclusion in Epic 4.2) |
| Many entry points (>50) | Scrollable list with fixed height container |
| Node already selected | Re-centering should still work |
| Graph loading state | Show loading indicator in section |

### Anti-Patterns to AVOID

1. **DO NOT create separate API call for entry points** - Calculate from existing graph data in frontend
   - RATIONALE: Graph already contains all node data including `type` field
   - Backend marks entry points during analysis, frontend filters them

2. **DO NOT modify the graph data structure** - Entry points are just a filter on existing nodes

3. **DO NOT use heavy icon library** - Simple emoji (🚪) or SVG icon is sufficient

4. **DO NOT create new filter mechanism** - Use existing `useFilters()` composable if needed

5. **DO NOT forget about keyboard navigation** - Must be accessible

6. **DO NOT block rendering on entry point calculation** - Use computed() for caching

7. **DO NOT show entry point list when filtering by use case** - Entry point section is for annotation coverage, not filtering

### Testing Standards

**Test naming convention:** `should_<expected>_when_<condition>()`

**useEntryPoints.spec.ts:**
```typescript
describe('useEntryPoints', () => {
  beforeEach(() => {
    _resetGraphState()
  })

  it('should_return_empty_array_when_no_graph', () => {})
  it('should_return_empty_array_when_no_entry_points', () => {})
  it('should_detect_entry_points_when_nodes_have_type', () => {})
  it('should_separate_annotated_from_non_annotated', () => {})
  it('should_return_correct_count', () => {})
  it('should_return_all_annotated_true_when_all_have_use_cases', () => {})
  it('should_update_when_graph_changes', () => {})
})
```

**EntryPointList.spec.ts:**
```typescript
describe('EntryPointList', () => {
  it('should_not_render_when_empty', () => {})
  it('should_display_entry_points_with_icons', () => {})
  it('should_truncate_long_labels', () => {})
  it('should_emit_select_on_click', () => {})
  it('should_emit_select_on_enter_key', () => {})
  it('should_be_keyboard_focusable', () => {})
  it('should_have_accessible_aria_labels', () => {})
  it('should_scroll_when_many_items', () => {})
})
```

### CSS Variables Reference

From existing styles (reuse these):
- `--color-surface`: Background for list items
- `--color-surface-hover`: Hover state
- `--color-text-muted`: Secondary text, method signatures
- `--color-info`: #58a6ff - Focus outline
- `--color-success`: #3fb950 - Success message, annotated state
- `--font-mono`: JetBrains Mono - For method signatures
- `--space-1` to `--space-4`: Spacing scale

### Verification Commands

```bash
# Backend tests
cd services-graph-core
mvn test -Dtest=CallGraphBuilderTest
mvn test -Dtest=EntryPointDetectorTest

# Backend integration tests
cd services-graph-cli
mvn test -Dtest=GraphControllerTest

# Start backend
cd services-graph-cli
mvn spring-boot:run

# Frontend tests
cd services-graph-web
npm test

# Type check
npm run type-check

# Lint
npm run lint

# Dev server
npm run dev
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 3.3]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-014]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/prd.md#FR15]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/3-2-display-coupling-indicators-between-use-cases.md]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Node.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/NodeType.java]
- [Source: services-graph-core/src/main/java/com/servicesgraph/core/model/Graph.java]
- [Source: services-graph-web/src/components/UseCaseSidebar.vue]
- [Source: services-graph-web/src/composables/useGraph.ts]
- [Source: services-graph-web/src/composables/useCoupling.ts]
- [Source: services-graph-web/src/types/Graph.ts]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A

### Completion Notes List

1. Backend: Entry point detection implemented in BytecodeAnalyzer.java (detectEntryPoints method)
2. Backend: Nodes with no incoming edges are marked as ENTRY_POINT type
3. Frontend: Created useEntryPoints.ts composable with singleton pattern
4. Frontend: Created EntryPointList.vue component with accessibility support
5. Frontend: Created useNodeSelection.ts composable for cross-component node selection
6. Frontend: Integrated entry points section into UseCaseSidebar.vue
7. Frontend: GraphView.vue now watches pendingSelection for node centering
8. Tests: 4 new backend tests, 12 composable tests, 15 component tests (all passing)
9. All 84 backend tests pass, all 162 frontend tests pass

### File List

**Created:**
- `services-graph-web/src/composables/useEntryPoints.ts`
- `services-graph-web/src/composables/useNodeSelection.ts`
- `services-graph-web/src/composables/__tests__/useEntryPoints.spec.ts`
- `services-graph-web/src/components/EntryPointList.vue`
- `services-graph-web/src/components/__tests__/EntryPointList.spec.ts`

**Modified:**
- `services-graph-core/src/main/java/com/servicesgraph/core/analysis/BytecodeAnalyzer.java` (added detectEntryPoints method)
- `services-graph-core/src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerTest.java` (added entry point tests)
- `services-graph-web/src/components/UseCaseSidebar.vue` (added entry points section)
- `services-graph-web/src/components/GraphView.vue` (added node selection watcher)

