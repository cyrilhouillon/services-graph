# Story 4.6: Show Use Cases per Output Point

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to see which use cases reach a specific output point,
So that I can understand which functional domains depend on an external service.

## Acceptance Criteria

1. **Given** I select an output point node in the graph
   **When** I view the node details panel
   **Then** A list of all use cases that can reach this output point is displayed

2. **Given** I view the use cases for an output point
   **When** I click on a use case name
   **Then** The graph filters to show only that use case (existing filter behavior via `setFilter()`)

## Tasks / Subtasks

- [x] Task 1: Create `useUseCasesForOutputPoint` composable (AC: #1)
  - [x] 1.1 Create `services-graph-web/src/composables/useUseCasesForOutputPoint.ts`
  - [x] 1.2 Implement computed `useCasesForSelectedOutputPoint` — when selected node is an output point, compute which use cases contain this node
  - [x] 1.3 For each matching use case, return `{ id, name, color }` (color from use case index in `graph.useCases`)
  - [x] 1.4 Sort results alphabetically by name
  - [x] 1.5 Follow singleton composable pattern with `_resetUseCasesForOutputPointState()` for testing
  - [x] 1.6 Write unit tests in `composables/__tests__/useUseCasesForOutputPoint.spec.ts`

- [x] Task 2: Add "Use Cases Reaching This Output Point" section to NodeDetailsPanel (AC: #1, #2)
  - [x] 2.1 In `NodeDetailsPanel.vue`, add a NEW section below the existing "Use Cases" section
  - [x] 2.2 Section visible ONLY when the selected node has `outputPoint === true`
  - [x] 2.3 Header: "Use Cases Reaching This Output Point (N)" with count
  - [x] 2.4 List each use case with its color badge and name (same style as existing "Use Cases" section)
  - [x] 2.5 Each use case name is clickable — calls `setFilter(useCaseId)` to filter the graph (same as existing UC badge behavior)
  - [x] 2.6 If no use cases reach the output point, show "No use cases" empty state
  - [x] 2.7 Write unit tests in `components/__tests__/NodeDetailsPanel.spec.ts` (add tests for output point use cases section)

- [x] Task 3: Verify existing tests and no regressions (AC: #1, #2)
  - [x] 3.1 Run all frontend tests — verify all 288 tests pass (17 test files)
  - [x] 3.2 Run TypeScript type check — verify zero errors
  - [x] 3.3 Verify existing NodeDetailsPanel tests still pass after modifications

## Dev Notes

### Architecture Compliance

**ADR-016: REST API with Cytoscape.js format**
- No new backend API endpoint needed. Use case data per output point is derivable from the existing graph response.
- Each node already has `useCases?: string[]` in NodeData.
- The `graph.useCases` array already maps use case IDs to names and nodeIds.
- **The simplest approach**: check which use cases in `graph.useCases` have this output point's `id` in their `nodeIds` array.

**ADR-019: Vue composables for state (no Pinia)**
- Create `useUseCasesForOutputPoint.ts` composable following the exact singleton pattern.

**ADR-020: Type-based file structure**
- New composable in `services-graph-web/src/composables/useUseCasesForOutputPoint.ts`
- Tests in `services-graph-web/src/composables/__tests__/useUseCasesForOutputPoint.spec.ts`

**ADR-021: TypeScript strict mode**
- All new code must be strictly typed — no `any` types
- Return types must be explicit on composable functions

**ADR-022: Single-view application**
- Section appears in the existing NodeDetailsPanel, no new routes needed.

### Critical Implementation Details

**Data Already Available — No Backend Work Required:**

The graph response from `GET /api/graph` already includes:
1. Each node has `useCases?: string[]` listing which use cases it belongs to.
2. `graph.useCases` is an array of `UseCaseData` objects with `{ id, name, entryPointId?, nodeIds[] }`.

To find use cases that reach an output point node:
1. Get the selected node's `id`
2. Iterate `graph.useCases` and check if `useCase.nodeIds.includes(selectedNodeId)`
3. Return matching use cases with their color (derived from index in `graph.useCases` array)

**Alternative approach (simpler):** Just read `selectedNode.data.useCases` directly from the NodeData. This already contains the list of use case IDs this node belongs to. Then map each ID to the full use case data from `graph.useCases`.

**useUseCasesForOutputPoint Composable Implementation:**

```typescript
// services-graph-web/src/composables/useUseCasesForOutputPoint.ts
import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'
import type { UseCaseData } from '../types/Graph'

// Use case colors — same array used in UseCaseSidebar.vue
const UC_COLORS = ['#3fb950', '#58a6ff', '#a371f7', '#d29922', '#f778ba', '#39c5cf']

export interface OutputPointUseCaseInfo {
  id: string
  name: string
  color: string
}

interface UseUseCasesForOutputPointReturn {
  useCasesForNode: (nodeId: string) => OutputPointUseCaseInfo[]
  useCasesForOutputPoint: ComputedRef<OutputPointUseCaseInfo[]>
  useCaseCountForOutputPoint: ComputedRef<number>
}

let sharedState: UseUseCasesForOutputPointReturn | null = null

export function useUseCasesForOutputPoint(
  selectedNodeGetter: () => { id: string; outputPoint?: boolean; useCases?: string[] } | null
): UseUseCasesForOutputPointReturn {
  // Note: Cannot use pure singleton because selectedNode comes from component context
  // Instead, accept a getter function for the selected node
  const { graph } = useGraph()

  function getUseCaseColor(useCaseId: string): string {
    if (!graph.value?.useCases) return '#6e7681'
    const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
    if (index === -1) return '#6e7681'
    return UC_COLORS[index % UC_COLORS.length]
  }

  function useCasesForNode(nodeId: string): OutputPointUseCaseInfo[] {
    if (!graph.value?.useCases) return []
    return graph.value.useCases
      .filter(uc => uc.nodeIds.includes(nodeId))
      .map(uc => ({
        id: uc.id,
        name: uc.name ?? uc.id,
        color: getUseCaseColor(uc.id)
      }))
      .sort((a, b) => a.name.localeCompare(b.name))
  }

  const useCasesForOutputPoint = computed(() => {
    const node = selectedNodeGetter()
    if (!node || !node.outputPoint) return []
    return useCasesForNode(node.id)
  })

  const useCaseCountForOutputPoint = computed(() => useCasesForOutputPoint.value.length)

  return { useCasesForNode, useCasesForOutputPoint, useCaseCountForOutputPoint }
}

export function _resetUseCasesForOutputPointState(): void {
  sharedState = null
}
```

**IMPORTANT: Review the actual composable patterns before implementing.** The above is a guide. The developer MUST:
1. Check how `NodeDetailsPanel.vue` accesses `selectedNode` (it's a prop `selectedNode: NodeData | null`)
2. Check how colors are computed in `UseCaseSidebar.vue` (the `getUseCaseColor` function uses `graph.useCases` index)
3. Decide whether to use a singleton composable or a component-scoped computed (since the input depends on `selectedNode` prop)

**Recommended approach:** Since `NodeDetailsPanel` already computes `nodeUseCases` from the selected node, the simplest implementation is to:
1. Add a computed in the composable that takes a reactive node reference
2. OR simply add a new computed property directly in `NodeDetailsPanel.vue` — no new composable file needed if the logic is simple enough

**If creating a composable:**
- It should accept a `Ref<NodeData | null>` or use `useNodeSelection()` internally
- Check how `useOutputPoints.ts` accesses graph data for the pattern

**NodeDetailsPanel.vue — Add Section:**

The panel already has a "Use Cases" section that shows `node.data.useCases`. For an output point, we need a DIFFERENT section that shows "Use Cases Reaching This Output Point" — which computes the use cases from `graph.useCases` that contain this node in their `nodeIds`.

```vue
<!-- Use Cases Reaching This Output Point (only for output point nodes) -->
<section v-if="selectedNode?.outputPoint && useCasesForOutputPoint.length > 0" class="panel-section">
  <h4 class="section-header">
    Use Cases Reaching This Output Point ({{ useCasesForOutputPoint.length }})
  </h4>
  <div class="use-case-list">
    <button
      v-for="uc in useCasesForOutputPoint"
      :key="uc.id"
      class="use-case-badge"
      :style="{ backgroundColor: uc.color }"
      @click="setFilter(uc.id)"
    >
      {{ uc.name }}
    </button>
  </div>
</section>
<section v-else-if="selectedNode?.outputPoint" class="panel-section">
  <h4 class="section-header">Use Cases Reaching This Output Point (0)</h4>
  <p class="empty-state">No use cases</p>
</section>
```

**Note:** The existing "Use Cases" section already shows `nodeUseCases` derived from `selectedNode.useCases`. The NEW section could potentially replace or complement that section for output point nodes. Check if both sections are needed or if one is redundant.

### Previous Story Intelligence

**From Story 4.5 (Display Output Points per Use Case):**
- Created `useOutputPoints.ts` composable with singleton pattern
- Created `OutputPointList.vue` reusable component
- Added output points section in UseCaseSidebar (visible only when UC filter active)
- Added downstream output points section in NodeDetailsPanel
- Output point nodes have `outputPoint: true` and `outputPointType: "EXTERNAL_CALL"` or `"FORCE_INCLUDED"`
- `useNodeSelection().selectNode(nodeId, true)` pattern for click-to-select
- All 267 frontend tests pass (16 test files)
- Code review fixes included: cached adjacency map, extracted shared OutputPointList component

**From Story 4.4 (Configure Output Point Detection):**
- PatternMatcher utility in `com.servicesgraph.core.analysis.PatternMatcher`
- Total test count: 317 core + 88 CLI + 238 frontend = 643 total
- `outputPointType` values: `"EXTERNAL_CALL"` or `"FORCE_INCLUDED"`

**From Story 4.3 (Detect Output Points):**
- Node model has `outputPoint` boolean and `outputPointType` string
- Frontend types include `outputPoint?: boolean` and `outputPointType?: string` in NodeData
- Frontend already renders output point badge in NodeDetailsPanel

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

**Most relevant commits:**
```
d9b38eb [review] 4.5: Display Output Points per Use Case
e596b00 [review] 4.4: Configure Output Point Detection
c64070c [review] 4.3: Detect Output Points (External Calls)
```

**Files from 4.5 that are relevant:**
- `useOutputPoints.ts` — composable pattern (singleton, computed, graph access)
- `OutputPointList.vue` — reusable list component
- `UseCaseSidebar.vue` — sidebar sections pattern
- `NodeDetailsPanel.vue` — existing panel sections, use case badges, output point sections
- `useNodeSelection.ts` — selection pattern

### Project Structure Notes

```
services-graph-web/
├── src/
│   ├── composables/
│   │   ├── useGraph.ts              # NO CHANGES — data source
│   │   ├── useFilters.ts            # NO CHANGES — setFilter() used
│   │   ├── useNodeSelection.ts      # NO CHANGES — selection pattern
│   │   ├── useOutputPoints.ts       # NO CHANGES — reference pattern
│   │   ├── useUseCasesForOutputPoint.ts  # NEW — use cases per output point
│   │   └── __tests__/
│   │       └── useUseCasesForOutputPoint.spec.ts  # NEW
│   ├── components/
│   │   ├── NodeDetailsPanel.vue     # MODIFY — add "Use Cases Reaching This Output Point" section
│   │   ├── UseCaseSidebar.vue       # NO CHANGES
│   │   ├── OutputPointList.vue      # NO CHANGES
│   │   └── __tests__/
│   │       └── NodeDetailsPanel.spec.ts  # MODIFY — add tests for new section
│   └── types/
│       ├── Graph.ts                 # NO CHANGES — NodeData.useCases and UseCaseData exist
│       └── UseCase.ts              # NO CHANGES

services-graph-core/                 # NO CHANGES — all data already available
services-graph-cli/                  # NO CHANGES — API already serves use case data
```

**Frontend ONLY story** — no backend changes required.

### Library/Framework Requirements

No new dependencies needed. All required libraries already available:
- Vue 3 (Composition API, reactive, computed)
- TypeScript strict mode
- Vitest for testing
- Vue Test Utils for component tests

### Testing Requirements

**Test naming convention:** Vitest `describe`/`it` pattern following existing test files.

**useUseCasesForOutputPoint.spec.ts (new):**

```typescript
describe('useUseCasesForOutputPoint', () => {
  it('should return empty array when no graph loaded', () => {})
  it('should return empty array when selected node is not an output point', () => {})
  it('should return use cases that contain the output point node in their nodeIds', () => {})
  it('should sort use cases alphabetically by name', () => {})
  it('should return correct count', () => {})
  it('should assign correct colors based on use case index in graph.useCases', () => {})
  it('should return empty array when no use cases contain this output point', () => {})
  it('should handle use case with no name (fallback to id)', () => {})
  it('should update reactively when selected node changes', () => {})
  it('should update reactively when graph data changes', () => {})
})
```

**NodeDetailsPanel.spec.ts (add tests):**

```typescript
describe('Use Cases Reaching Output Point Section', () => {
  it('should NOT show section when selected node is not an output point', () => {})
  it('should show section with count when selected node is an output point', () => {})
  it('should list use cases with name and color badge', () => {})
  it('should call setFilter when use case badge is clicked', () => {})
  it('should show "No use cases" empty state when output point has no use cases', () => {})
})
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Selected node is not an output point | Section hidden entirely |
| Output point belongs to 0 use cases | Show "No use cases" empty state |
| Output point belongs to many use cases (10+) | Show scrollable list |
| Graph not yet loaded | Return empty array, no error |
| Use case has no `name` field | Use `id` as fallback display text |
| Selected node changes rapidly | Computed refs automatically recompute |
| Use case `nodeIds` does not contain this output point ID | Not included in list |

### Anti-Patterns to AVOID

1. **DO NOT create a new backend API endpoint** — All data derivable from existing graph response
2. **DO NOT modify Node.java or Graph.java** — Backend model already has all needed fields
3. **DO NOT use `any` types** — TypeScript strict mode is mandatory
4. **DO NOT create a new route** — ADR-022 specifies single-view application
5. **DO NOT use Pinia** — ADR-019 specifies composables only
6. **DO NOT duplicate the existing "Use Cases" section** — The new section is specifically for output point context. The existing section shows `node.data.useCases` which may overlap but has different semantics. Evaluate whether the existing section is sufficient or if a distinct section is needed.
7. **DO NOT modify UseCaseSidebar.vue** — This story's scope is the NodeDetailsPanel when an output point is selected
8. **DO NOT break existing NodeDetailsPanel sections** — Add the new section after the existing "Output Points" section

### Verification Commands

```bash
# Frontend - Run new tests
cd services-graph-web
npx vitest run src/composables/__tests__/useUseCasesForOutputPoint.spec.ts

# Frontend - Run all tests
cd services-graph-web
npm test

# Frontend - Type check
cd services-graph-web
npx vue-tsc --noEmit

# Frontend - Dev server
cd services-graph-web
npm run dev

# Full project build
cd services-graph
mvn clean package
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.6]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016 (REST API Cytoscape format)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019 (Vue composables)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-020 (Type-based structure)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021 (TypeScript strict)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-022 (Single-view)]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Visual Encoding System]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Color System (Use Case Accent Colors)]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-5-display-output-points-per-use-case.md]
- [Source: services-graph-web/src/composables/useOutputPoints.ts — singleton composable pattern]
- [Source: services-graph-web/src/composables/useGraph.ts — graph data source]
- [Source: services-graph-web/src/composables/useFilters.ts — setFilter() for graph filtering]
- [Source: services-graph-web/src/composables/useNodeSelection.ts — node selection pattern]
- [Source: services-graph-web/src/components/NodeDetailsPanel.vue — panel sections and use case badges pattern]
- [Source: services-graph-web/src/types/Graph.ts — NodeData.useCases, UseCaseData interface]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

No errors encountered during implementation.

### Completion Notes List

- Created `useUseCasesForOutputPoint` composable that accepts a `Ref<NodeData | null>` and computes use cases containing the selected output point node
- Composable uses `node.useCases` for O(U) lookup via Set, assigns colors from shared `useCaseColors` constant, sorts alphabetically by name
- Added "Use Cases Reaching This Output Point (N)" section to `NodeDetailsPanel.vue` — visible only when `selectedNode.outputPoint === true`
- Generic "Use Cases" section hidden for output point nodes to avoid duplicate display
- Each use case badge is clickable and calls `setFilter(useCaseId)` to filter the graph (reusing existing filter behavior)
- Empty state ("No use cases") shown when output point has zero matching use cases
- 16 new composable unit tests covering: empty states, use case matching, sorting, color assignment, reactivity, fallback for missing name
- 5 new component tests covering: section visibility for non-output nodes, section header with count, use case list with badges, click-to-filter, empty state
- All 288 frontend tests pass (17 test files) — zero regressions
- TypeScript strict mode check passes with zero errors
- No backend changes needed — all data already available in graph response

### Code Review Fixes Applied

- [H1] Hid generic "Use Cases" section for output point nodes — avoids duplicate display with "Reaching" section
- [M1] Optimized composable computed to use `node.useCases` for O(U) Set-based lookup instead of iterating all `nodeIds` arrays
- [M2] Tightened weak test assertions from `>= 2` to exact count `toBe(2)`
- [M3] Fixed misleading "Singleton pattern" reference in test header comment

### File List

- `services-graph-web/src/composables/useUseCasesForOutputPoint.ts` (NEW)
- `services-graph-web/src/composables/__tests__/useUseCasesForOutputPoint.spec.ts` (NEW)
- `services-graph-web/src/components/NodeDetailsPanel.vue` (MODIFIED)
- `services-graph-web/src/components/__tests__/NodeDetailsPanel.spec.ts` (MODIFIED)