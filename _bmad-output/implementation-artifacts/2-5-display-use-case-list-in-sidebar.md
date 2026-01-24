# Story 2.5: Display Use Case List in Sidebar

Status: done

## Story

As a developer,
I want to see a list of all annotated use cases,
So that I can understand which functional domains exist in my codebase.

## Acceptance Criteria

1. **Given** the graph contains methods annotated with @UseCase
   **When** I view the sidebar
   **Then** a list of all use cases is displayed
   **And** each use case shows its name and method count

2. **Given** the use case list is displayed
   **When** I view the sidebar
   **Then** use cases are sorted alphabetically by name

3. **Given** the graph contains some methods without @UseCase
   **When** I view the sidebar
   **Then** non-annotated methods are indicated as a separate count
   **And** this count appears distinctly (e.g., "Unassigned: X methods")

4. **Given** the sidebar is displayed
   **When** I view the use case list
   **Then** each use case has a colored indicator matching the graph node color
   **And** the color helps identify use cases visually in the graph

5. **Given** the graph is loading
   **When** I view the sidebar
   **Then** a loading skeleton or indicator is shown

6. **Given** no graph is loaded (404 from API)
   **When** I view the sidebar
   **Then** an appropriate empty state is displayed
   **And** the user understands they need to run 'sg analyze' first

## Tasks / Subtasks

- [x] Task 1: Update App.vue layout for 3-column structure (AC: #1)
  - [x] 1.1 Modify `.app-main` to use `flex-direction: row`
  - [x] 1.2 Add left sidebar placeholder (240px width per UX spec)
  - [x] 1.3 Keep GraphView as flexible center element
  - [x] 1.4 Reserve space for future right panel (story 2.6)

- [x] Task 2: Create UseCaseSidebar.vue component (AC: #1, #2, #4)
  - [x] 2.1 Create `src/components/UseCaseSidebar.vue` with `<script setup lang="ts">`
  - [x] 2.2 Use `useGraph()` composable to access graph data
  - [x] 2.3 Compute sorted use cases from `graph.value.useCases`
  - [x] 2.4 Display use case name and node count for each item
  - [x] 2.5 Apply use case color indicator (colored dot/badge)

- [x] Task 3: Implement use case color mapping (AC: #4)
  - [x] 3.1 Extract `useCaseColors` array to shared constant `src/constants/colors.ts`
  - [x] 3.2 Import and use in both GraphView and UseCaseSidebar
  - [x] 3.3 Display colored indicator (circle/badge) next to each use case name
  - [x] 3.4 Ensure color index matches graph node colors

- [x] Task 4: Calculate and display non-annotated count (AC: #3)
  - [x] 4.1 Compute count of nodes with empty/missing `useCases` array
  - [x] 4.2 Display "Unassigned" section with method count
  - [x] 4.3 Style distinctly (gray color, separated from UC list)

- [x] Task 5: Implement loading and empty states (AC: #5, #6)
  - [x] 5.1 Show loading skeleton when `loading` is true
  - [x] 5.2 Show empty state message when graph is null (no graph loaded)
  - [x] 5.3 Show instruction to run `sg analyze` in empty state

- [x] Task 6: Style sidebar per UX specification (AC: #1, #4)
  - [x] 6.1 Apply 240px width, full height
  - [x] 6.2 Use `--color-surface` background, `--color-border` right border
  - [x] 6.3 Apply `--font-mono` for method counts
  - [x] 6.4 Add hover state on use case items
  - [x] 6.5 Ensure scroll for long use case lists (`overflow-y: auto`)

- [x] Task 7: Write component tests
  - [x] 7.1 Test UseCaseSidebar renders use cases from graph
  - [x] 7.2 Test use cases are sorted alphabetically
  - [x] 7.3 Test non-annotated count is calculated correctly
  - [x] 7.4 Test loading state display
  - [x] 7.5 Test empty state when no graph

## Dev Notes

### Architecture Compliance

**ADR-019: Vue Composables for State**
- Use existing `useGraph()` composable - DO NOT create separate API call
- Graph data already contains `useCases: UseCaseData[]` and all node data needed
- Share state between GraphView and UseCaseSidebar via same composable

**ADR-021: TypeScript Strict Mode**
- All code must be strictly typed
- Use types from `src/types/` (UseCaseData, NodeData, Graph)
- No `any` types allowed

**ADR-020: Type-based File Structure**
- Components in `/components/`
- Shared constants in `/constants/` (new folder for colors)
- Tests colocated in `__tests__/` folders

**UX-001: 3-column Layout**
- Sidebar: 240px fixed width
- Graph: flexible (takes remaining space)
- Panel: 320px (future story 2.6)
- Total layout matches UX specification

### Critical Implementation Details

**UseCaseSidebar.vue Component Structure:**

```typescript
// src/components/UseCaseSidebar.vue
<script setup lang="ts">
import { computed } from 'vue'
import { useGraph } from '@/composables/useGraph'
import { useCaseColors } from '@/constants/colors'
import type { UseCaseData } from '@/types'

const { graph, loading } = useGraph()

// Sorted use cases (alphabetically by name)
const sortedUseCases = computed<UseCaseData[]>(() => {
  if (!graph.value?.useCases) return []
  return [...graph.value.useCases].sort((a, b) =>
    a.name.localeCompare(b.name)
  )
})

// Count of non-annotated nodes
const unassignedCount = computed<number>(() => {
  if (!graph.value?.elements?.nodes) return 0
  return graph.value.elements.nodes.filter(
    node => !node.data.useCases || node.data.useCases.length === 0
  ).length
})

// Get color for use case by index
function getUseCaseColor(useCaseId: string): string {
  if (!graph.value?.useCases) return '#6e7681'
  const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
  return index >= 0 ? useCaseColors[index % useCaseColors.length] : '#6e7681'
}
</script>

<template>
  <aside class="use-case-sidebar">
    <header class="sidebar-header">
      <h2>Use Cases</h2>
    </header>

    <!-- Loading state -->
    <div v-if="loading" class="sidebar-loading">
      <div class="skeleton-item" v-for="i in 4" :key="i"></div>
    </div>

    <!-- Empty state -->
    <div v-else-if="!graph" class="sidebar-empty">
      <p>No graph loaded</p>
      <p class="text-muted">Run <code>sg analyze</code> to generate</p>
    </div>

    <!-- Use case list -->
    <ul v-else class="use-case-list">
      <li
        v-for="uc in sortedUseCases"
        :key="uc.id"
        class="use-case-item"
      >
        <span
          class="use-case-color"
          :style="{ backgroundColor: getUseCaseColor(uc.id) }"
        ></span>
        <span class="use-case-name">{{ uc.name }}</span>
        <span class="use-case-count">{{ uc.nodeIds.length }}</span>
      </li>

      <!-- Non-annotated section -->
      <li v-if="unassignedCount > 0" class="use-case-item unassigned">
        <span class="use-case-color" style="background-color: #6e7681"></span>
        <span class="use-case-name">Unassigned</span>
        <span class="use-case-count">{{ unassignedCount }}</span>
      </li>
    </ul>
  </aside>
</template>

<style scoped>
.use-case-sidebar {
  width: 240px;
  min-width: 240px;
  height: 100%;
  background-color: var(--color-surface);
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-header {
  padding: var(--space-4);
  border-bottom: 1px solid var(--color-border);
}

.sidebar-header h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

.use-case-list {
  list-style: none;
  margin: 0;
  padding: var(--space-2);
  overflow-y: auto;
  flex: 1;
}

.use-case-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.15s ease;
}

.use-case-item:hover {
  background-color: var(--color-surface-elevated);
}

.use-case-item.unassigned {
  margin-top: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border);
}

.use-case-color {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
}

.use-case-name {
  flex: 1;
  font-size: 13px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.use-case-count {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text-muted);
}

/* Loading skeleton */
.sidebar-loading {
  padding: var(--space-2);
}

.skeleton-item {
  height: 36px;
  background: linear-gradient(90deg, var(--color-surface) 25%, var(--color-surface-elevated) 50%, var(--color-surface) 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
  border-radius: 6px;
  margin-bottom: var(--space-2);
}

@keyframes shimmer {
  0% { background-position: -200% 0; }
  100% { background-position: 200% 0; }
}

/* Empty state */
.sidebar-empty {
  padding: var(--space-6);
  text-align: center;
  color: var(--color-text-muted);
}

.sidebar-empty code {
  background-color: var(--color-surface-elevated);
  padding: 2px 6px;
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 12px;
}

.text-muted {
  color: var(--color-text-muted);
  font-size: 12px;
  margin-top: var(--space-2);
}
</style>
```

**Shared Colors Constant:**

```typescript
// src/constants/colors.ts
export const useCaseColors = [
  '#3fb950', // Green - UC 1
  '#58a6ff', // Blue - UC 2
  '#a371f7', // Purple - UC 3
  '#d29922', // Orange - UC 4
  '#f778ba', // Pink - UC 5
  '#39c5cf', // Cyan - UC 6
]

export const UNASSIGNED_COLOR = '#6e7681'
```

**App.vue Layout Update:**

```vue
<!-- App.vue - Updated layout -->
<template>
  <div class="app">
    <header class="app-header">
      <h1>services-graph</h1>
    </header>
    <main class="app-main">
      <UseCaseSidebar />
      <GraphView class="graph-container" />
      <!-- Future: NodePanel for story 2.6 -->
    </main>
  </div>
</template>

<style>
.app-main {
  flex: 1;
  display: flex;
  flex-direction: row;
  overflow: hidden;
}

.graph-container {
  flex: 1;
  min-width: 0; /* Prevent flex overflow */
}
</style>
```

### Previous Story Intelligence

**From Story 2.4 (Display Graph with Cytoscape.js):**
- `useGraph()` composable already fetches from `/api/graph`
- Graph response includes `useCases: UseCaseData[]` with `id`, `name`, `entryPointId`, `nodeIds`
- Node data includes `useCases?: string[]` array linking nodes to use cases
- Color palette already defined in GraphView.vue - extract to shared constant
- Testing pattern established with Vitest + Vue Test Utils

**From Story 2.2 (REST API):**
- API response format: `{ elements: { nodes, edges }, useCases, metadata }`
- Each UseCase has `nodeIds` array for counting methods
- Non-annotated nodes have empty/undefined `useCases` array

**From UX Design Specification:**
- 3-column layout: sidebar 240px | graph flexible | panel 320px
- Dark theme default with CSS variables
- Use case colors from `--color-uc-1` through `--color-uc-6`
- Gray (`#6e7681`) for non-annotated nodes

### Git Intelligence

Recent commits follow pattern: `[review] X.Y: Story Title`
Expected commit: `[review] 2.5: Display Use Case List in Sidebar`

### Testing Standards

**Composable/Component test pattern:**

```typescript
// src/components/__tests__/UseCaseSidebar.spec.ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import UseCaseSidebar from '../UseCaseSidebar.vue'

const mockGraph = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Method1', useCases: ['uc1'] } },
      { data: { id: 'n2', label: 'Method2', useCases: ['uc2'] } },
      { data: { id: 'n3', label: 'Method3', useCases: [] } }, // Unassigned
    ],
    edges: []
  },
  useCases: [
    { id: 'uc2', name: 'Beta', entryPointId: 'n2', nodeIds: ['n2'] },
    { id: 'uc1', name: 'Alpha', entryPointId: 'n1', nodeIds: ['n1'] },
  ],
  metadata: {}
}

describe('UseCaseSidebar', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('should_render_use_cases_when_graph_loaded', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const items = wrapper.findAll('.use-case-item')
    expect(items.length).toBe(3) // 2 UCs + 1 unassigned
  })

  it('should_sort_use_cases_alphabetically', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const names = wrapper.findAll('.use-case-name')
    expect(names[0].text()).toBe('Alpha') // First alphabetically
    expect(names[1].text()).toBe('Beta')  // Second
  })

  it('should_display_unassigned_count', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const unassigned = wrapper.find('.unassigned')
    expect(unassigned.exists()).toBe(true)
    expect(unassigned.find('.use-case-count').text()).toBe('1')
  })

  it('should_show_loading_skeleton_when_loading', () => {
    global.fetch = vi.fn().mockImplementation(() => new Promise(() => {}))

    const wrapper = mount(UseCaseSidebar)

    expect(wrapper.find('.sidebar-loading').exists()).toBe(true)
    expect(wrapper.findAll('.skeleton-item').length).toBe(4)
  })

  it('should_show_empty_state_when_no_graph', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found'
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    expect(wrapper.find('.sidebar-empty').exists()).toBe(true)
    expect(wrapper.text()).toContain('No graph loaded')
    expect(wrapper.text()).toContain('sg analyze')
  })
})
```

### Package Structure After Implementation

```
services-graph-web/src/
├── components/
│   ├── GraphView.vue              # MODIFIED - Import colors from constants
│   ├── UseCaseSidebar.vue         # NEW - Use case list component
│   └── __tests__/
│       ├── GraphView.spec.ts      # EXISTS
│       └── UseCaseSidebar.spec.ts # NEW - Sidebar tests
├── composables/
│   └── useGraph.ts                # EXISTS - No changes needed
├── constants/
│   └── colors.ts                  # NEW - Shared color constants
├── types/
│   └── (existing types)           # EXISTS - No changes needed
├── styles/
│   └── main.css                   # EXISTS - May add --color-surface-elevated
├── App.vue                        # MODIFIED - 3-column layout
└── main.ts                        # EXISTS
```

### Anti-Patterns to AVOID

1. **DO NOT create separate API call for use cases** - Use existing `useGraph()` composable
2. **DO NOT duplicate color definitions** - Extract to shared constant and import
3. **DO NOT use Options API** - Only Composition API with `<script setup>`
4. **DO NOT use `any` type** - Use proper TypeScript types
5. **DO NOT hardcode colors in CSS** - Use CSS variables where possible
6. **DO NOT forget empty/loading states** - Always handle all states
7. **DO NOT mutate graph data** - Use computed properties for derived state
8. **DO NOT use kebab-case for TS files** - Use `camelCase.ts` (e.g., `colors.ts`)

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No graph loaded (404) | Show empty state with `sg analyze` instruction |
| Graph with 0 use cases | Show empty list with "No use cases found" |
| All nodes unassigned | Show only unassigned count |
| Use case with 0 nodes | Still show with count 0 |
| Long use case name | Truncate with ellipsis |
| Many use cases (>20) | Scroll within sidebar |
| API error | Show error state similar to empty |

### Verification Commands

```bash
# Start dev server (frontend)
cd services-graph-web
npm run dev

# Start backend (in another terminal)
cd services-graph-cli
mvn spring-boot:run

# Run frontend tests
cd services-graph-web
npm test

# Check TypeScript
npm run type-check

# Lint
npm run lint
```

### CSS Variables Reference

From `styles/main.css`:
- `--color-surface`: #161b22 (sidebar background)
- `--color-surface-elevated`: #1f2428 (hover state)
- `--color-border`: #30363d (borders)
- `--color-text`: #c9d1d9 (primary text)
- `--color-text-muted`: #8b949e (secondary text)
- `--space-2`: 8px, `--space-3`: 12px, `--space-4`: 16px
- `--font-mono`: 'JetBrains Mono', 'Fira Code', monospace

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 2.5]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-020]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Layout Specification]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Use Case Accent Colors]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/2-4-display-graph-with-cytoscapejs.md]
- [Source: services-graph-web/src/composables/useGraph.ts]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/components/GraphView.vue]
- [Source: services-graph-web/src/styles/main.css]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A - No debug issues encountered during implementation.

### Completion Notes List

- Created `src/constants/colors.ts` with shared `useCaseColors` array and `UNASSIGNED_COLOR` constant
- Created `src/components/UseCaseSidebar.vue` with:
  - Alphabetically sorted use case list via computed property
  - Node count display for each use case (from `nodeIds.length`)
  - Colored circle indicators matching graph node colors
  - Unassigned section showing count of nodes without use cases
  - Loading skeleton animation (4 shimmer items)
  - Empty state with "sg analyze" instruction
  - Error state for API failures
  - "No use cases found" state for empty graphs
  - ARIA labels for accessibility
  - Hover state on use case items (cursor:pointer removed - click to be added in Story 3.1)
  - Scrollable list (`overflow-y: auto`)
- Updated `src/App.vue` with 3-column flex layout structure
- Refactored `src/components/GraphView.vue` to import colors from shared constant
- Refactored `src/composables/useGraph.ts` to singleton pattern (prevents duplicate API calls)
- Created comprehensive test suite with 14 tests covering:
  - Use case rendering and sorting
  - Node counts and unassigned count
  - Loading, empty, and error states
  - Color indicators
  - Edge cases (zero use cases, all nodes assigned, API errors)
  - ARIA accessibility attributes
- All 28 tests passing (7 useGraph + 7 GraphView + 14 UseCaseSidebar)
- TypeScript type-check passes with no errors

### Senior Developer Review

**Review Date:** 2026-01-24
**Issues Found:** 3 High, 4 Medium, 2 Low
**Issues Fixed:** 7 (all HIGH and MEDIUM)

**Fixes Applied:**
- H1: Added error state handling in UseCaseSidebar (displays API error messages)
- H2: Refactored useGraph.ts to singleton pattern with `_resetGraphState()` for testing
- H3: Added "No use cases found" message for edge case (graph exists but no UCs)
- M1: Added 4 new tests for error states and accessibility
- M3: Removed cursor:pointer (click interaction deferred to Story 3.1)
- M4: Added ARIA labels (aria-label, role, aria-busy, aria-hidden)
- Updated all test files to reset singleton state between tests

### File List

**New Files:**
- services-graph-web/src/constants/colors.ts
- services-graph-web/src/components/UseCaseSidebar.vue
- services-graph-web/src/components/__tests__/UseCaseSidebar.spec.ts

**Modified Files:**
- services-graph-web/src/App.vue (3-column layout, UseCaseSidebar import)
- services-graph-web/src/components/GraphView.vue (import colors from constants)
- services-graph-web/src/composables/useGraph.ts (singleton pattern, _resetGraphState)
- services-graph-web/src/composables/__tests__/useGraph.spec.ts (reset singleton)
- services-graph-web/src/components/__tests__/GraphView.spec.ts (reset singleton)

