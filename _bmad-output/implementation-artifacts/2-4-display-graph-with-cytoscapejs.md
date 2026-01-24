# Story 2.4: Display Graph with Cytoscape.js

Status: done

## Story

As a developer,
I want to see my dependency graph rendered visually,
So that I can understand the structure of my codebase at a glance.

## Acceptance Criteria

1. **Given** the server is running and I open the UI
   **When** the page loads
   **Then** the graph is displayed using Cytoscape.js
   **And** nodes represent methods with labels showing class.method
   **And** edges represent call relationships

2. **Given** the graph is loaded
   **When** I view the visualization
   **Then** the layout uses a force-directed algorithm (fcose or cose-bilkent)
   **And** nodes find their natural positions based on connections
   **And** use cases form visible clusters

3. **Given** the graph is displayed
   **When** I interact with the canvas
   **Then** I can pan by dragging on empty canvas
   **And** I can zoom using mouse wheel
   **And** the graph responds smoothly to interactions

4. **Given** the graph contains nodes
   **When** I hover over a node
   **Then** the node is visually highlighted
   **And** a tooltip shows the full method signature

5. **Given** the graph is loaded
   **When** I click on a node
   **Then** the node becomes selected (visual outline)
   **And** the node details are ready to be displayed (story 2.6)

6. **Given** the API returns an error or no graph exists
   **When** the page loads
   **Then** an appropriate empty state message is shown
   **And** the user understands they need to run 'sg analyze' first

## Tasks / Subtasks

- [x] Task 1: Implement useGraph composable (AC: #1, #6)
  - [x] 1.1 Create `src/composables/useGraph.ts` with typed interface
  - [x] 1.2 Implement fetch from `/api/graph` with loading/error states
  - [x] 1.3 Handle 404 response with "No graph loaded" state
  - [x] 1.4 Parse response into Graph type from `types/Graph.ts`
  - [x] 1.5 Export reactive refs: `graph`, `loading`, `error`

- [x] Task 2: Configure Cytoscape.js with force-directed layout (AC: #1, #2)
  - [x] 2.1 Install cytoscape-fcose extension: `npm install cytoscape-fcose`
  - [x] 2.2 Register fcose layout in GraphView.vue
  - [x] 2.3 Configure layout options for natural clustering
  - [x] 2.4 Set animation duration for layout transitions (150ms)

- [x] Task 3: Implement GraphView.vue with Cytoscape integration (AC: #1, #2, #3)
  - [x] 3.1 Create Cytoscape instance with container ref
  - [x] 3.2 Transform Graph data to Cytoscape elements format
  - [x] 3.3 Apply force-directed layout on data load
  - [x] 3.4 Handle component lifecycle (mount/unmount cleanup)
  - [x] 3.5 Enable pan and zoom with default settings

- [x] Task 4: Implement node styling and visual encoding (AC: #1, #4)
  - [x] 4.1 Define base node style (shape, size, colors)
  - [x] 4.2 Apply use case colors to nodes based on useCases array
  - [x] 4.3 Style entry point nodes differently (badge or border)
  - [x] 4.4 Style non-annotated nodes as gray
  - [x] 4.5 Add hover state with opacity and cursor change

- [x] Task 5: Implement edge styling (AC: #1)
  - [x] 5.1 Define edge style (bezier curves, arrow)
  - [x] 5.2 Apply colors matching source node use case
  - [x] 5.3 Style edges for visibility (opacity, width)

- [x] Task 6: Implement node selection (AC: #5)
  - [x] 6.1 Handle `tap` event on nodes
  - [x] 6.2 Apply selected state styling (cyan outline, glow)
  - [x] 6.3 Store selected node in reactive state
  - [x] 6.4 Clear selection on canvas click

- [x] Task 7: Implement tooltip on hover (AC: #4)
  - [x] 7.1 Handle `mouseover`/`mouseout` events on nodes
  - [x] 7.2 Show tooltip with full method signature (className.methodName)
  - [x] 7.3 Position tooltip near cursor
  - [x] 7.4 Use CSS transition for smooth appearance

- [x] Task 8: Implement empty and error states (AC: #6)
  - [x] 8.1 Create EmptyState component for no graph
  - [x] 8.2 Display "No graph loaded" with instruction to run `sg analyze`
  - [x] 8.3 Handle API error with retry option
  - [x] 8.4 Show loading skeleton while fetching

- [x] Task 9: Write component tests
  - [x] 9.1 Test useGraph composable with mock API
  - [x] 9.2 Test GraphView renders with mock data
  - [x] 9.3 Test empty state when no graph
  - [x] 9.4 Test error state handling

## Dev Notes

### Architecture Compliance

**ADR-011: Cytoscape.js for Graph Visualization**
- Use Cytoscape.js as the primary visualization library
- Leverage force-directed layouts (fcose preferred for performance)
- Use native Cytoscape.js data format from API

**ADR-016: REST API with Cytoscape.js Format**
- API returns native format: `{ elements: { nodes: [...], edges: [...] }, metadata: {...}, useCases: [...] }`
- Transform useCases array for color mapping

**ADR-019: Vue Composables for State**
- Use composables pattern: `useGraph()` returns `{ graph, loading, error }`
- No Pinia - reactive refs + provide/inject if needed

**ADR-021: TypeScript Strict Mode**
- All code must be strictly typed
- Use types from `src/types/Graph.ts` (already exists)
- No `any` types allowed

### Critical Implementation Details

**Cytoscape.js Setup Pattern:**

```typescript
// GraphView.vue
<script setup lang="ts">
import cytoscape, { Core, NodeSingular } from 'cytoscape'
import fcose from 'cytoscape-fcose'
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useGraph } from '@/composables/useGraph'
import type { Graph, Node } from '@/types'

// Register fcose layout
cytoscape.use(fcose)

const container = ref<HTMLElement | null>(null)
let cy: Core | null = null

const { graph, loading, error } = useGraph()
const selectedNode = ref<Node | null>(null)

onMounted(() => {
  if (!container.value) return

  cy = cytoscape({
    container: container.value,
    style: cytoscapeStyles,
    layout: { name: 'fcose' },
    // Enable pan and zoom
    userZoomingEnabled: true,
    userPanningEnabled: true,
    boxSelectionEnabled: false,
  })

  // Event handlers
  cy.on('tap', 'node', (event) => {
    const node = event.target
    selectedNode.value = node.data() as Node
  })

  cy.on('tap', (event) => {
    if (event.target === cy) {
      selectedNode.value = null
    }
  })
})

// Watch for graph data changes
watch(graph, (newGraph) => {
  if (!cy || !newGraph) return
  cy.elements().remove()
  cy.add(newGraph.elements)
  cy.layout({ name: 'fcose', animate: true, animationDuration: 150 }).run()
})

onUnmounted(() => {
  cy?.destroy()
})
</script>
```

**fcose Layout Configuration:**

```typescript
const layoutOptions = {
  name: 'fcose',
  animate: true,
  animationDuration: 150,
  animationEasing: 'ease-out',
  randomize: false,
  fit: true,
  padding: 50,
  // Node repulsion
  nodeRepulsion: 4500,
  // Ideal edge length
  idealEdgeLength: 100,
  // Edge elasticity
  edgeElasticity: 0.45,
  // Nesting factor
  nestingFactor: 0.1,
  // Gravity
  gravity: 0.25,
  // Number of iterations
  numIter: 2500,
  // Tile disconnected
  tile: true,
  // Packing
  packComponents: true,
}
```

**Node Styling (Cytoscape stylesheet):**

```typescript
const cytoscapeStyles: cytoscape.Stylesheet[] = [
  {
    selector: 'node',
    style: {
      'label': 'data(label)',
      'text-valign': 'center',
      'text-halign': 'center',
      'font-family': 'JetBrains Mono, monospace',
      'font-size': '10px',
      'color': '#c9d1d9',
      'background-color': '#6e7681', // Default gray for non-annotated
      'width': 40,
      'height': 40,
      'border-width': 0,
    }
  },
  {
    selector: 'node[type="ENTRY_POINT"]',
    style: {
      'border-width': 2,
      'border-color': '#3fb950',
      'border-style': 'solid',
    }
  },
  {
    selector: 'node:selected',
    style: {
      'border-width': 3,
      'border-color': '#58a6ff',
      'overlay-opacity': 0.1,
    }
  },
  {
    selector: 'node:hover', // Note: Cytoscape uses mouseover event, not CSS hover
    style: {
      'overlay-opacity': 0.1,
    }
  },
  {
    selector: 'edge',
    style: {
      'width': 1.5,
      'line-color': '#30363d',
      'target-arrow-color': '#30363d',
      'target-arrow-shape': 'triangle',
      'curve-style': 'bezier',
      'opacity': 0.7,
    }
  }
]
```

**Use Case Color Mapping:**

From UX Design: Apply distinct colors per use case.

```typescript
const useCaseColors = [
  '#3fb950', // Green - UC 1
  '#58a6ff', // Blue - UC 2
  '#a371f7', // Purple - UC 3
  '#d29922', // Orange - UC 4
  '#f778ba', // Pink - UC 5
  '#39c5cf', // Cyan - UC 6
]

// Apply colors based on useCases array in node data
function getNodeColor(useCases: string[] | undefined, useCaseMap: Map<string, number>): string {
  if (!useCases || useCases.length === 0) return '#6e7681' // Gray for non-annotated
  const firstUC = useCases[0]
  const index = useCaseMap.get(firstUC) ?? 0
  return useCaseColors[index % useCaseColors.length]
}
```

### useGraph Composable Pattern

```typescript
// src/composables/useGraph.ts
import { ref, onMounted } from 'vue'
import type { Graph } from '@/types'

interface UseGraphReturn {
  graph: Ref<Graph | null>
  loading: Ref<boolean>
  error: Ref<Error | null>
  refresh: () => Promise<void>
}

export function useGraph(): UseGraphReturn {
  const graph = ref<Graph | null>(null)
  const loading = ref(false)
  const error = ref<Error | null>(null)

  async function fetchGraph() {
    loading.value = true
    error.value = null

    try {
      const response = await fetch('/api/graph')

      if (response.status === 404) {
        // No graph loaded - not an error, just empty state
        graph.value = null
        return
      }

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`)
      }

      const data = await response.json()
      graph.value = data as Graph
    } catch (e) {
      error.value = e instanceof Error ? e : new Error(String(e))
      graph.value = null
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    fetchGraph()
  })

  return {
    graph,
    loading,
    error,
    refresh: fetchGraph,
  }
}
```

### Tooltip Implementation

Cytoscape.js doesn't have native tooltips. Use a positioned div overlay:

```vue
<template>
  <div class="graph-container">
    <div ref="container" class="cytoscape-container"></div>

    <!-- Tooltip overlay -->
    <div
      v-if="tooltipNode"
      class="node-tooltip"
      :style="tooltipStyle"
    >
      {{ tooltipNode.label }}
    </div>
  </div>
</template>

<script setup lang="ts">
const tooltipNode = ref<{ label: string } | null>(null)
const tooltipPosition = ref({ x: 0, y: 0 })

// In onMounted, add event handlers:
cy.on('mouseover', 'node', (event) => {
  const node = event.target
  tooltipNode.value = { label: node.data('label') }
  const pos = node.renderedPosition()
  tooltipPosition.value = { x: pos.x, y: pos.y - 30 }
})

cy.on('mouseout', 'node', () => {
  tooltipNode.value = null
})

const tooltipStyle = computed(() => ({
  left: `${tooltipPosition.value.x}px`,
  top: `${tooltipPosition.value.y}px`,
}))
</script>

<style scoped>
.node-tooltip {
  position: absolute;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  padding: var(--space-1) var(--space-2);
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  pointer-events: none;
  transform: translateX(-50%);
  white-space: nowrap;
  z-index: 100;
}
</style>
```

### Package Structure After Implementation

```
services-graph-web/src/
├── components/
│   ├── GraphView.vue         # ENHANCED - Full Cytoscape implementation
│   └── EmptyState.vue        # NEW - Empty/error state component
├── composables/
│   └── useGraph.ts           # NEW - Graph data fetching
├── types/
│   ├── Graph.ts              # EXISTS - Already has correct types
│   ├── UseCase.ts            # EXISTS
│   ├── ApiTypes.ts           # EXISTS
│   └── index.ts              # EXISTS
├── api/
│   └── client.ts             # OPTIONAL - API helper (or use fetch directly)
├── styles/
│   └── main.css              # EXISTS - CSS variables defined
├── App.vue                   # EXISTS - Minor updates for layout
└── main.ts                   # EXISTS
```

### Previous Story Intelligence

**From Story 2.3 (CLI Serve):**
- Server runs on port 8080, serves static files from `resources/static/`
- API endpoint `/api/graph` returns 404 if no graph loaded
- CORS configured for localhost:5173 (dev mode)
- When running `sg serve`, frontend served at same origin (no CORS issues)

**From Story 2.2 (REST API):**
- GraphController returns `Graph` object in Cytoscape.js format
- Format: `{ elements: { nodes: [...], edges: [...] }, useCases: [...], metadata: {...} }`
- Test fixture at `services-graph-cli/src/test/resources/fixtures/test-graph.json` shows exact format
- Node data includes: `id`, `label`, `className`, `methodName`, `type`, `useCases`

**From Story 2.1 (Vue Frontend):**
- Project initialized with Vue 3 + Vite + TypeScript
- Cytoscape.js already installed as dependency
- CSS variables defined in `main.css` (dark theme)
- TypeScript types for Graph, Node, Edge exist
- Composition API only (`<script setup>`)

### Git Intelligence

Recent commits follow pattern:
- Clean separation: composables in `/composables/`, types in `/types/`
- Tests expected for composables
- Integration tests for API calls
- Components use `<script setup lang="ts">` pattern

Commit pattern to follow: `[story] 2.4: Display Graph with Cytoscape.js`

### Testing Standards

**Composable test pattern:**
```typescript
// src/composables/__tests__/useGraph.spec.ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { useGraph } from '../useGraph'
import { flushPromises } from '@vue/test-utils'

describe('useGraph', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('should_load_graph_when_api_returns_data', async () => {
    const mockGraph = { elements: { nodes: [], edges: [] } }
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const { graph, loading, error } = useGraph()
    await flushPromises()

    expect(graph.value).toEqual(mockGraph)
    expect(loading.value).toBe(false)
    expect(error.value).toBeNull()
  })

  it('should_set_null_when_api_returns_404', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found'
    })

    const { graph, error } = useGraph()
    await flushPromises()

    expect(graph.value).toBeNull()
    expect(error.value).toBeNull() // 404 is not an error, just empty
  })

  it('should_set_error_when_api_fails', async () => {
    global.fetch = vi.fn().mockRejectedValue(new Error('Network error'))

    const { graph, error } = useGraph()
    await flushPromises()

    expect(graph.value).toBeNull()
    expect(error.value?.message).toBe('Network error')
  })
})
```

### Anti-Patterns to AVOID

1. **DO NOT use Options API** - Only Composition API with `<script setup>`
2. **DO NOT use `any` type** - Use proper TypeScript types from `src/types/`
3. **DO NOT put business logic in components** - Keep in composables
4. **DO NOT use inline styles** - Use CSS variables and scoped styles
5. **DO NOT forget to cleanup Cytoscape** - Call `cy.destroy()` in `onUnmounted`
6. **DO NOT use kebab-case for composable files** - Use `useGraph.ts` not `use-graph.ts`
7. **DO NOT hardcode colors** - Use CSS variables from theme
8. **DO NOT block the main thread** - Layout animation should be async
9. **DO NOT forget empty states** - Always handle no data case

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No graph file exists | Show "No graph loaded" message with `sg analyze` instruction |
| API returns 500 | Show error message with Retry button |
| Graph has 0 nodes | Show "Empty graph" message |
| Graph has nodes but 0 edges | Render nodes without connections |
| Large graph (>1000 nodes) | fcose handles this, may need nodeRepulsion tuning |
| Node label too long | Truncate with ellipsis in node, full in tooltip |
| Multiple use cases per node | Use first UC color (future: gradient) |

### Verification Commands

```bash
# Start dev server (frontend)
cd services-graph-web
npm run dev

# Start backend (in another terminal)
cd services-graph-cli
mvn spring-boot:run

# Or use sg serve after analyze
java -jar target/services-graph-cli-1.0.0-SNAPSHOT.jar analyze --project /path/to/project
java -jar target/services-graph-cli-1.0.0-SNAPSHOT.jar serve

# Open browser
# http://localhost:5173 (dev mode)
# http://localhost:8080 (production via sg serve)

# Run frontend tests
cd services-graph-web
npm test
```

### Dependencies

**Already installed (from Story 2.1):**
- cytoscape: ^3.28+
- @types/cytoscape: type definitions

**To install:**
```bash
npm install cytoscape-fcose
```

No additional backend dependencies needed.

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 2.4]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-011]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/2-3-create-cli-serve-command.md]
- [Source: _bmad-output/implementation-artifacts/2-2-implement-rest-api-for-graph-data.md]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/App.vue]
- [Source: services-graph-web/src/components/GraphView.vue]
- [Source: services-graph-cli/src/test/resources/fixtures/test-graph.json]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

### Completion Notes List

- Implemented `useGraph` composable with typed interface, fetch from `/api/graph`, loading/error states, and 404 handling
- Updated `types/Graph.ts` to match actual API response format (useCases array, ENTRY_POINT type, className/methodName fields)
- Installed vitest, @vue/test-utils, jsdom for frontend testing; configured Vite for testing
- Installed cytoscape-fcose for force-directed layout
- Enhanced `GraphView.vue` with full Cytoscape.js integration:
  - fcose layout with natural clustering
  - Node styling with use case colors (6-color palette)
  - Entry point border styling (green)
  - Selected state styling (cyan outline)
  - Hover highlighting with tooltip showing full method signature
  - Pan/zoom enabled with min/max zoom limits
  - Component lifecycle management (destroy on unmount)
- Implemented empty state for 404 (no graph), error state with retry button, loading spinner
- Created 6 tests for useGraph composable and 6 tests for GraphView component (12 total, all passing)

### File List

**New Files:**
- services-graph-web/src/composables/useGraph.ts
- services-graph-web/src/composables/__tests__/useGraph.spec.ts
- services-graph-web/src/components/__tests__/GraphView.spec.ts

**Modified Files:**
- services-graph-web/src/types/Graph.ts (added UseCaseData, updated NodeData fields)
- services-graph-web/src/types/index.ts (export UseCaseData)
- services-graph-web/src/components/GraphView.vue (full Cytoscape.js implementation)
- services-graph-web/vite.config.ts (added @ alias, vitest config, vitest type reference)
- services-graph-web/package.json (added test scripts, vitest, @vue/test-utils, jsdom, cytoscape-fcose)
- services-graph-web/package-lock.json (dependency lock file updated)

### Code Review Fixes Applied

**HIGH severity fixes:**
1. Edge colors now match source node use case (Task 5.2)
2. Added CSS transition for tooltip smooth appearance (Task 7.4)
3. Added test for empty graph with 0 nodes edge case

**MEDIUM severity fixes:**
1. Added runtime validation of API response shape in useGraph
2. Added vitest type reference to vite.config.ts
3. Cleaned up Windows `nul` artifact files

**Notes:**
- EmptyState is inline in GraphView.vue (not separate component) - this is acceptable
- Cytoscape.js stylesheets don't support CSS variables; hardcoded colors are intentional
- cytoscape.use(fcose) at module level is the recommended pattern

