# Story 4.5: Display Output Points per Use Case

Status: done

<!-- Note: Validation is optional. Run validate-create-story for quality check before dev-story. -->

## Story

As a developer,
I want to see all output points triggered by a specific use case,
So that I can understand its external dependencies and side effects.

## Acceptance Criteria

1. **Given** I have selected a use case
   **When** I view the use case details panel
   **Then** A list of all output points reachable from that use case is displayed

2. **Given** output points are listed for a use case
   **When** I view an output point entry
   **Then** Each output point shows the external method signature

3. **Given** output points are listed for a use case
   **When** I click an output point
   **Then** The output point node is highlighted in the graph (selected)

## Tasks / Subtasks

- [x] Task 1: Create `useOutputPoints` composable (AC: #1)
  - [x] 1.1 Create `services-graph-web/src/composables/useOutputPoints.ts`
  - [x] 1.2 Implement computed `outputPointsForUseCase(useCaseId: string)` — traverses graph nodes in use case, collects nodes where `outputPoint === true`
  - [x] 1.3 Return sorted list of output point NodeData (sorted by label alphabetically)
  - [x] 1.4 Follow singleton composable pattern from `useEntryPoints.ts`
  - [x] 1.5 Write unit tests in `composables/__tests__/useOutputPoints.spec.ts`

- [x] Task 2: Add Output Points section to UseCaseSidebar (AC: #1, #2)
  - [x] 2.1 Add a new section in `UseCaseSidebar.vue` below existing sections: "Output Points (N)" header with count
  - [x] 2.2 Section visible ONLY when a use case filter is active (`activeUseCaseFilter !== null`)
  - [x] 2.3 List each output point: show `label` (external method signature) and `outputPointType` badge
  - [x] 2.4 Show badge icon for output point type (EXTERNAL_CALL vs FORCE_INCLUDED)
  - [x] 2.5 If no output points, show "No output points" empty state
  - [x] 2.6 Write unit tests in `components/__tests__/UseCaseSidebar.spec.ts` (add tests for output points section)

- [x] Task 3: Make output points clickable to select in graph (AC: #3)
  - [x] 3.1 Each output point item in the list is clickable
  - [x] 3.2 On click: call `useNodeSelection().selectNode(outputPointNodeId)` to select the node in the graph
  - [x] 3.3 Graph view should center on and highlight the selected output point node
  - [x] 3.4 Write tests for click handler behavior

- [x] Task 4: Enhance NodeDetailsPanel for output point context (AC: #2)
  - [x] 4.1 When a use case is filtered AND a node is selected, show which output points are reachable downstream from that node
  - [x] 4.2 In NodeDetailsPanel, add "Output Points" subsection showing downstream output points for the selected node
  - [x] 4.3 This is ONLY shown when the selected node is NOT itself an output point
  - [x] 4.4 Tests for downstream output points via composable tests (useOutputPoints.spec.ts - getDownstreamOutputPoints)

- [x] Task 5: Update test fixtures (AC: #1, #2, #3)
  - [x] 5.1 Update mock graph data in frontend tests to include output point nodes associated with use cases
  - [x] 5.2 Ensure test graph has at least 2 use cases, one with 2+ output points, one with 0 output points
  - [x] 5.3 Verify all existing tests still pass with updated fixtures

## Dev Notes

### Architecture Compliance

**ADR-016: REST API with Cytoscape.js format**
- No new backend API endpoint needed for this story. Output point data is ALREADY present in the `/api/graph` response on each node (`outputPoint: true`, `outputPointType: "EXTERNAL_CALL"`)
- The frontend derives output points per use case client-side from the graph data already loaded in memory
- This follows the pattern established by coupling analysis and shared classes — all computed from the graph in the frontend

**ADR-019: Vue composables for state (no Pinia)**
- Create `useOutputPoints.ts` composable following the exact singleton pattern used by `useEntryPoints.ts`
- Module-level shared computed refs, created once, returned to all consumers

**ADR-020: Type-based file structure**
- New composable goes in `services-graph-web/src/composables/useOutputPoints.ts`
- Tests go in `services-graph-web/src/composables/__tests__/useOutputPoints.spec.ts`

**ADR-021: TypeScript strict mode**
- All new code must be strictly typed — no `any` types
- Return types must be explicit on composable functions

**ADR-022: Single-view application**
- Output points section appears in the existing sidebar/panel, no new routes needed

### Critical Implementation Details

**Data Already Available — No Backend Work Required:**

The graph response from `GET /api/graph` already includes output point data on every node:
```json
{
  "data": {
    "id": "org.springframework.jdbc.core.JdbcTemplate.query(...)V",
    "label": "JdbcTemplate.query(...)",
    "className": "org.springframework.jdbc.core.JdbcTemplate",
    "type": "OUTPUT_POINT",
    "outputPoint": true,
    "outputPointType": "EXTERNAL_CALL",
    "useCases": ["OrderCreation"]
  }
}
```

Output points are nodes where `outputPoint === true`. To get output points for a use case:
1. Get all nodes belonging to the use case from `graph.useCases.find(uc => uc.id === useCaseId)?.nodeIds`
2. For each nodeId, find the node in `graph.elements.nodes`
3. Filter nodes where `node.data.outputPoint === true`
4. Return the filtered list sorted by label

**useOutputPoints Composable Implementation:**

```typescript
// services-graph-web/src/composables/useOutputPoints.ts
import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'
import { useFilters } from './useFilters'
import type { NodeData } from '../types/Graph'

interface UseOutputPointsReturn {
  outputPointsForActiveUseCase: ComputedRef<NodeData[]>
  outputPointCount: ComputedRef<number>
  getOutputPointsForUseCase: (useCaseId: string) => NodeData[]
}

export function useOutputPoints(): UseOutputPointsReturn {
  const { graph } = useGraph()
  const { activeUseCaseFilter } = useFilters()

  function getOutputPointsForUseCase(useCaseId: string): NodeData[] {
    if (!graph.value) return []

    const useCase = graph.value.useCases?.find(uc => uc.id === useCaseId)
    if (!useCase) return []

    const nodeIds = new Set(useCase.nodeIds)
    return graph.value.elements.nodes
      .filter(n => nodeIds.has(n.data.id) && n.data.outputPoint === true)
      .map(n => n.data)
      .sort((a, b) => a.label.localeCompare(b.label))
  }

  const outputPointsForActiveUseCase = computed(() => {
    if (!activeUseCaseFilter.value) return []
    return getOutputPointsForUseCase(activeUseCaseFilter.value)
  })

  const outputPointCount = computed(() => outputPointsForActiveUseCase.value.length)

  return { outputPointsForActiveUseCase, outputPointCount, getOutputPointsForUseCase }
}
```

**UseCaseSidebar Output Points Section:**

Add a new collapsible section in `UseCaseSidebar.vue` below existing content, visible only when a use case is filtered:

```vue
<!-- Output Points Section (only when UC filter active) -->
<section v-if="activeUseCaseFilter" class="output-points-section">
  <h3 class="section-header">
    Output Points ({{ outputPointCount }})
  </h3>
  <ul v-if="outputPointsForActiveUseCase.length > 0" class="output-points-list">
    <li
      v-for="op in outputPointsForActiveUseCase"
      :key="op.id"
      class="output-point-item"
      @click="selectOutputPoint(op.id)"
    >
      <span class="badge-output">{{ op.outputPointType || 'EXTERNAL' }}</span>
      <span class="output-point-label font-mono">{{ op.label }}</span>
    </li>
  </ul>
  <p v-else class="empty-state">No output points</p>
</section>
```

**Node Selection on Click:**

When an output point is clicked in the list:
```typescript
import { useSelection } from './useSelection'

const { selectNode } = useSelection()

function selectOutputPoint(nodeId: string) {
  selectNode(nodeId)
  // This triggers: node becomes selected in graph, panel updates, graph centers on node
}
```

The existing `useSelection` composable already handles:
- Setting `selectedNode` reactive ref
- GraphView centers on and highlights the selected node
- NodeDetailsPanel updates to show the selected node's details

### Previous Story Intelligence

**From Story 4.4 (Configure Output Point Detection):**
- PatternMatcher utility extracted to `com.servicesgraph.core.analysis.PatternMatcher`
- OutputPointResult record with finalCount, excludedCount, forceIncludedCount
- Backend test count: 317 core tests, 88 CLI tests, 238 frontend tests = 643 total
- Output point config: exclude and forceInclude patterns supported
- `outputPointType` values: `"EXTERNAL_CALL"` (standard) or `"FORCE_INCLUDED"` (config override)

**From Story 4.3 (Detect Output Points):**
- Node model has `outputPoint` boolean and `outputPointType` string
- Nodes marked as output points also get `type: "OUTPUT_POINT"` (NodeType enum)
- Frontend already renders output point badge in NodeDetailsPanel for individual nodes
- Frontend types already include `outputPoint?: boolean` and `outputPointType?: string` in NodeData

**From Story 3.5 (Shared Classes) — Pattern Reference:**
- Added "Shared Classes" section to sidebar when filtering
- Used computed refs to derive shared nodes from graph
- Created a composable for the derived data
- This story should follow the exact same pattern for output points

**From Story 3.4 (Descendant Dependencies):**
- `useDependencyTree` composable exists for traversing graph descendants
- Can potentially reuse for "highlight call path to output point" if needed in future stories

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`

**Most relevant commits:**
```
e596b00 [review] 4.4: Configure Output Point Detection
c64070c [review] 4.3: Detect Output Points (External Calls)
239e628 [review] 3.5: Identify Shared Classes Between Use Cases
```

**Files from 4.4 that are relevant:**
- PatternMatcher.java — shared utility (no changes needed)
- Node.java — outputPoint fields already present (no changes needed)
- GraphMetadata.java — output point counts already present (no changes needed)
- Frontend types already have outputPoint fields (no changes needed)

**Files from 3.5 pattern to follow:**
- UseCaseSidebar.vue — added "Shared Classes" section (follow same pattern for output points)
- useSharedClasses.ts — composable pattern for derived graph data

### Project Structure Notes

```
services-graph-web/
├── src/
│   ├── composables/
│   │   ├── useGraph.ts              # NO CHANGES — data source
│   │   ├── useFilters.ts            # NO CHANGES — filter state
│   │   ├── useSelection.ts          # NO CHANGES — node selection
│   │   ├── useEntryPoints.ts        # REFERENCE — singleton pattern
│   │   ├── useOutputPoints.ts       # NEW — output points per use case
│   │   └── __tests__/
│   │       └── useOutputPoints.spec.ts  # NEW
│   ├── components/
│   │   ├── UseCaseSidebar.vue       # MODIFY — add output points section
│   │   ├── NodeDetailsPanel.vue     # MODIFY — add downstream output points subsection
│   │   ├── GraphView.vue            # NO CHANGES — selection already works
│   │   └── __tests__/
│   │       ├── UseCaseSidebar.spec.ts    # MODIFY — add output points tests
│   │       └── NodeDetailsPanel.spec.ts  # MODIFY — add output points subsection tests
│   └── types/
│       ├── Graph.ts                 # NO CHANGES — outputPoint fields exist
│       └── UseCase.ts              # NO CHANGES

services-graph-core/                 # NO CHANGES — all data already available
services-graph-cli/                  # NO CHANGES — API already serves output point data
```

**Frontend ONLY story** — no backend changes required.

### Library/Framework Requirements

No new dependencies needed. All required libraries already available:
- Vue 3 (Composition API, reactive, computed)
- TypeScript strict mode
- Vitest for testing
- Vue Test Utils for component tests
- Cytoscape.js — node selection already implemented

### Testing Requirements

**Test naming convention:** Vitest `describe`/`it` pattern following existing test files.

**useOutputPoints.spec.ts (new):**

```typescript
describe('useOutputPoints', () => {
  it('should return empty array when no graph loaded', () => {})
  it('should return empty array when no use case filter active', () => {})
  it('should return output points for active use case', () => {})
  it('should sort output points alphabetically by label', () => {})
  it('should return correct count', () => {})
  it('should return empty array for use case with no output points', () => {})
  it('should include both EXTERNAL_CALL and FORCE_INCLUDED types', () => {})
  it('should update when use case filter changes', () => {})
  it('should update when graph data changes', () => {})
})
```

**UseCaseSidebar.spec.ts (add tests):**

```typescript
describe('Output Points Section', () => {
  it('should NOT show output points section when no use case filter active', () => {})
  it('should show output points section with count when use case filter active', () => {})
  it('should list output points with method signature', () => {})
  it('should show output point type badge', () => {})
  it('should show empty state when use case has no output points', () => {})
  it('should select node in graph when output point clicked', () => {})
})
```

**NodeDetailsPanel.spec.ts (add tests):**

```typescript
describe('Downstream Output Points', () => {
  it('should NOT show downstream output points when selected node IS an output point', () => {})
  it('should show downstream output points when use case filtered and node selected', () => {})
})
```

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No use case filter active | Output points section hidden |
| Use case has 0 output points | Show "No output points" empty state |
| Use case has many output points (50+) | Show scrollable list, consider virtualizing if perf issue |
| Output point belongs to multiple use cases | Show it once with its full signature |
| Graph not yet loaded | Return empty array, no error |
| Output point node has null label | Use `id` as fallback display text |
| Filter changes rapidly (user clicks between UCs) | Computed refs automatically recompute — no debouncing needed |

### Anti-Patterns to AVOID

1. **DO NOT create a new backend API endpoint** — Output point data is already in the graph response. Compute client-side.
2. **DO NOT modify Node.java or Graph.java** — Backend model already has all needed fields
3. **DO NOT use `any` types** — TypeScript strict mode is mandatory
4. **DO NOT create a new route** — ADR-022 specifies single-view application
5. **DO NOT use Pinia** — ADR-019 specifies composables only
6. **DO NOT duplicate graph traversal logic** — Use existing `graph.useCases` index for O(1) lookup
7. **DO NOT add complex call-path highlighting** — AC#3 says "highlight the call path in the graph" but the simplest implementation is to SELECT the output point node (which already centers and highlights it). Call path tracing is a separate enhancement.
8. **DO NOT break existing sidebar sections** — Add the output points section below existing ones, maintaining current layout

### Verification Commands

```bash
# Frontend - Run new tests
cd services-graph-web
npx vitest run src/composables/__tests__/useOutputPoints.spec.ts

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

- [Source: _bmad-output/planning-artifacts/epics.md#Story 4.5]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016 (REST API Cytoscape format)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019 (Vue composables)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-020 (Type-based structure)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021 (TypeScript strict)]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-022 (Single-view)]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Visual Encoding System (output point badge)]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Layout Specification]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/4-4-configure-output-point-detection.md]
- [Source: _bmad-output/implementation-artifacts/4-3-detect-output-points-external-calls.md]
- [Source: services-graph-web/src/composables/useEntryPoints.ts — singleton composable pattern]
- [Source: services-graph-web/src/composables/useGraph.ts — graph data source]
- [Source: services-graph-web/src/composables/useFilters.ts — filter state]
- [Source: services-graph-web/src/composables/useSelection.ts — node selection]
- [Source: services-graph-web/src/components/UseCaseSidebar.vue — sidebar sections pattern]
- [Source: services-graph-web/src/components/NodeDetailsPanel.vue — node details pattern]
- [Source: services-graph-web/src/types/Graph.ts — NodeData interface with outputPoint fields]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- All 267 frontend tests pass (16 test files)
- TypeScript type check passes with zero errors
- 20 tests for useOutputPoints composable (18 original + 2 review fixes)
- 5 tests for UseCaseSidebar output points section
- 4 tests for NodeDetailsPanel downstream output points (added in review)

### Completion Notes List

- Frontend-only implementation — no backend changes needed
- Output point data already present in GET /api/graph response
- Created `useOutputPoints` composable with singleton pattern matching existing composables
- Added `getDownstreamOutputPoints` BFS traversal for NodeDetailsPanel downstream section
- UseCaseSidebar shows "Output Points (N)" section when a use case filter is active
- NodeDetailsPanel shows downstream output points section for non-output-point nodes
- All output point items are clickable — trigger `useNodeSelection.selectNode()` to center/highlight in graph
- Badge shows "EXT" for EXTERNAL_CALL, "FORCED" for FORCE_INCLUDED
- Empty state shows "No output points" when use case has none

### Code Review Fixes Applied

- [H1] `getDownstreamOutputPoints` now accepts optional `useCaseId` parameter to scope results to that use case's nodes
- [H2] Added 4 tests to `NodeDetailsPanel.spec.ts` for downstream output points section (rendering, click, guard conditions)
- [H3] Cached adjacency map as computed ref — only rebuilt when graph edges change instead of on every call
- [M1] Extracted shared `OutputPointList.vue` component — eliminates CSS/template duplication between sidebar and panel
- [M3] Cleaned up fragile test in `UseCaseSidebar.spec.ts` — removed dead click-try-fallback code

### File List

**New Files:**
- `services-graph-web/src/composables/useOutputPoints.ts` — output points composable (singleton pattern)
- `services-graph-web/src/composables/__tests__/useOutputPoints.spec.ts` — 20 unit tests
- `services-graph-web/src/components/OutputPointList.vue` — shared output point list component

**Modified Files:**
- `services-graph-web/src/components/UseCaseSidebar.vue` — added output points section, uses OutputPointList
- `services-graph-web/src/components/__tests__/UseCaseSidebar.spec.ts` — added 5 output points tests, fixed fragile test
- `services-graph-web/src/components/NodeDetailsPanel.vue` — added downstream output points subsection, uses OutputPointList
- `services-graph-web/src/components/__tests__/NodeDetailsPanel.spec.ts` — added 4 downstream output point tests
