# Story 3.1: Filter Graph by Use Case

Status: done

## Story

As a developer,
I want to filter the graph to show only a specific use case,
So that I can focus on one functional domain without visual noise.

## Acceptance Criteria

1. **Given** I am viewing the full graph
   **When** I click on a use case in the sidebar
   **Then** only nodes belonging to that use case are fully visible
   **And** other nodes are dimmed (opacity reduced to 0.15) but still visible
   **And** edges connecting dimmed nodes are also dimmed

2. **Given** I have a use case filter active
   **When** I view the UI header area
   **Then** a clear indicator shows which use case is currently filtered (e.g., "Filtering: OrderCreation")
   **And** the indicator uses the use case's assigned color

3. **Given** I have a use case filter active
   **When** I click the "Clear filter" button or click the same use case again
   **Then** all nodes return to full visibility
   **And** the filter indicator disappears

4. **Given** I click on "Unassigned" in the sidebar
   **When** the filter is applied
   **Then** only nodes without any use case are fully visible
   **And** annotated nodes are dimmed

5. **Given** I have a filter active
   **When** I click on a different use case in the sidebar
   **Then** the filter switches to the new use case immediately
   **And** only the new use case's nodes are fully visible

6. **Given** I click on a node that belongs to the filtered use case
   **When** I view the node details panel
   **Then** the node selection works normally
   **And** I can still interact with dimmed nodes (select them, view their details)

7. **Given** keyboard navigation is enabled
   **When** I press number keys 1-9
   **Then** the corresponding use case filter toggles (1 = first UC, 2 = second, etc.)
   **And** pressing 0 clears all filters

## Tasks / Subtasks

- [x] Task 1: Create useFilters composable (AC: #1, #3, #5)
  - [x] 1.1 Create `src/composables/useFilters.ts` with singleton pattern
  - [x] 1.2 Define `activeUseCaseFilter: Ref<string | null>` state
  - [x] 1.3 Implement `setFilter(useCaseId: string | null)` function
  - [x] 1.4 Implement `toggleFilter(useCaseId: string)` for same-click-clears behavior
  - [x] 1.5 Implement `clearFilter()` function
  - [x] 1.6 Export all state and functions

- [x] Task 2: Update UseCaseSidebar for click interaction (AC: #1, #3, #4, #5)
  - [x] 2.1 Import and use `useFilters()` composable
  - [x] 2.2 Add click handler to use case items calling `toggleFilter(uc.id)`
  - [x] 2.3 Add click handler to "Unassigned" item with special ID `__unassigned__`
  - [x] 2.4 Add `cursor: pointer` to `.use-case-item` CSS
  - [x] 2.5 Add visual indication for active filter (background highlight, checkmark icon)
  - [x] 2.6 Add `:focus-visible` styles for accessibility

- [x] Task 3: Implement graph filtering in GraphView (AC: #1, #4, #6)
  - [x] 3.1 Import `useFilters()` composable in GraphView.vue
  - [x] 3.2 Watch `activeUseCaseFilter` for changes
  - [x] 3.3 Apply dimming effect using Cytoscape `cy.batch()` for performance
  - [x] 3.4 Set `opacity: 0.15` on nodes NOT matching filter
  - [x] 3.5 Set `opacity: 0.15` on edges where BOTH source and target are dimmed
  - [x] 3.6 Maintain node selection functionality on dimmed nodes
  - [x] 3.7 Handle `__unassigned__` filter specially (nodes with empty useCases)

- [x] Task 4: Create FilterIndicator component (AC: #2, #3)
  - [x] 4.1 Create `src/components/FilterIndicator.vue` component
  - [x] 4.2 Display current filter name with use case color dot
  - [x] 4.3 Add "×" clear button to remove filter
  - [x] 4.4 Show/hide based on `activeUseCaseFilter` state
  - [x] 4.5 Position in header area (after title)

- [x] Task 5: Update App.vue with filter indicator (AC: #2)
  - [x] 5.1 Import FilterIndicator component
  - [x] 5.2 Add to header area after title
  - [x] 5.3 Ensure proper layout with flexbox

- [x] Task 6: Implement keyboard shortcuts (AC: #7)
  - [x] 6.1 Add global keydown listener in App.vue or dedicated composable
  - [x] 6.2 Map keys 1-9 to use case filters by sorted order
  - [x] 6.3 Map key 0 to `clearFilter()`
  - [x] 6.4 Only activate when focus is not on input elements
  - [x] 6.5 Show keyboard hints in FilterIndicator tooltip

- [x] Task 7: Smooth filter transitions (AC: #1, #5)
  - [x] 7.1 Use Cytoscape animation API for opacity transitions (150ms)
  - [x] 7.2 Apply easing function `ease-out`
  - [x] 7.3 Ensure transitions don't block interaction

- [x] Task 8: Write comprehensive tests
  - [x] 8.1 Test useFilters composable (set, toggle, clear)
  - [x] 8.2 Test UseCaseSidebar click interactions
  - [x] 8.3 Test GraphView filtering behavior
  - [x] 8.4 Test FilterIndicator display and clear button
  - [x] 8.5 Test keyboard shortcuts (mock events)
  - [x] 8.6 Test edge dimming logic

## Dev Notes

### Architecture Compliance

**ADR-019: Vue Composables for State**
- Create `useFilters()` composable with singleton pattern (same as `useGraph()`)
- Share filter state across UseCaseSidebar, GraphView, FilterIndicator
- No prop drilling - use composable injection

**ADR-021: TypeScript Strict Mode**
- All code must be strictly typed
- Define `FilterState` interface if needed
- No `any` types allowed

**ADR-020: Type-based File Structure**
- Composables in `/composables/`
- Components in `/components/`
- Types in `/types/`

**UX-001: 3-column Layout**
- FilterIndicator goes in header, not sidebar
- Header height is 48px per UX spec

**UX-015: Filter Transitions**
- "Filter transitions in 150ms" - explicit requirement

### Critical Implementation Details

**useFilters.ts Composable Pattern:**

```typescript
// src/composables/useFilters.ts
import { ref, type Ref } from 'vue'

// Special ID for unassigned nodes filter
export const UNASSIGNED_FILTER_ID = '__unassigned__'

interface FilterState {
  activeUseCaseFilter: Ref<string | null>
}

// Singleton state
let filterState: FilterState | null = null

export interface UseFiltersReturn {
  activeUseCaseFilter: Ref<string | null>
  setFilter: (useCaseId: string | null) => void
  toggleFilter: (useCaseId: string) => void
  clearFilter: () => void
  isFiltered: (useCaseId: string) => boolean
}

export function useFilters(): UseFiltersReturn {
  if (!filterState) {
    filterState = {
      activeUseCaseFilter: ref<string | null>(null)
    }
  }

  function setFilter(useCaseId: string | null): void {
    filterState!.activeUseCaseFilter.value = useCaseId
  }

  function toggleFilter(useCaseId: string): void {
    if (filterState!.activeUseCaseFilter.value === useCaseId) {
      filterState!.activeUseCaseFilter.value = null
    } else {
      filterState!.activeUseCaseFilter.value = useCaseId
    }
  }

  function clearFilter(): void {
    filterState!.activeUseCaseFilter.value = null
  }

  function isFiltered(useCaseId: string): boolean {
    return filterState!.activeUseCaseFilter.value === useCaseId
  }

  return {
    activeUseCaseFilter: filterState.activeUseCaseFilter,
    setFilter,
    toggleFilter,
    clearFilter,
    isFiltered
  }
}

// For testing: reset singleton state
export function _resetFilterState(): void {
  filterState = null
}
```

**GraphView Filtering Implementation:**

```typescript
// In GraphView.vue - Add to existing script setup
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'

const { activeUseCaseFilter } = useFilters()

// Watch filter changes and apply visual effects
watch(activeUseCaseFilter, (filterId) => {
  if (!cy) return

  cy.batch(() => {
    if (filterId === null) {
      // Clear filter - restore all opacity
      cy.nodes().style('opacity', 1)
      cy.edges().style('opacity', 0.7) // Default edge opacity
    } else if (filterId === UNASSIGNED_FILTER_ID) {
      // Filter to unassigned nodes only
      cy.nodes().forEach(node => {
        const useCases = node.data('useCases') as string[] | undefined
        const isUnassigned = !useCases || useCases.length === 0
        node.style('opacity', isUnassigned ? 1 : 0.15)
      })
      applyEdgeDimming()
    } else {
      // Filter to specific use case
      cy.nodes().forEach(node => {
        const useCases = node.data('useCases') as string[] | undefined
        const belongsToFilter = useCases?.includes(filterId) ?? false
        node.style('opacity', belongsToFilter ? 1 : 0.15)
      })
      applyEdgeDimming()
    }
  })
})

function applyEdgeDimming(): void {
  if (!cy) return
  cy.edges().forEach(edge => {
    const sourceOpacity = edge.source().style('opacity')
    const targetOpacity = edge.target().style('opacity')
    // Edge is dimmed if BOTH endpoints are dimmed
    const bothDimmed = parseFloat(sourceOpacity) < 1 && parseFloat(targetOpacity) < 1
    edge.style('opacity', bothDimmed ? 0.15 : 0.7)
  })
}
```

**UseCaseSidebar Click Handling:**

```typescript
// In UseCaseSidebar.vue - Add to script setup
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'

const { activeUseCaseFilter, toggleFilter } = useFilters()

function handleUseCaseClick(useCaseId: string): void {
  toggleFilter(useCaseId)
}

function handleUnassignedClick(): void {
  toggleFilter(UNASSIGNED_FILTER_ID)
}

// Computed for active state styling
function isActive(useCaseId: string): boolean {
  return activeUseCaseFilter.value === useCaseId
}
```

**Template updates for UseCaseSidebar:**
```vue
<li
  v-for="uc in sortedUseCases"
  :key="uc.id"
  class="use-case-item"
  :class="{ active: isActive(uc.id) }"
  role="listitem"
  tabindex="0"
  @click="handleUseCaseClick(uc.id)"
  @keydown.enter="handleUseCaseClick(uc.id)"
  @keydown.space.prevent="handleUseCaseClick(uc.id)"
>
  <!-- existing content + checkmark when active -->
  <svg v-if="isActive(uc.id)" class="check-icon" width="14" height="14" viewBox="0 0 24 24">
    <polyline points="20 6 9 17 4 12" fill="none" stroke="currentColor" stroke-width="2"/>
  </svg>
</li>
```

**FilterIndicator.vue Component:**

```typescript
// src/components/FilterIndicator.vue
<script setup lang="ts">
import { computed } from 'vue'
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { useGraph } from '@/composables/useGraph'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'

const { activeUseCaseFilter, clearFilter } = useFilters()
const { graph } = useGraph()

const filterInfo = computed(() => {
  const filterId = activeUseCaseFilter.value
  if (!filterId) return null

  if (filterId === UNASSIGNED_FILTER_ID) {
    return { name: 'Unassigned', color: UNASSIGNED_COLOR }
  }

  if (!graph.value?.useCases) return null

  const index = graph.value.useCases.findIndex(uc => uc.id === filterId)
  if (index < 0) return null

  const uc = graph.value.useCases[index]
  return {
    name: uc.name,
    color: useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
  }
})
</script>

<template>
  <div v-if="filterInfo" class="filter-indicator">
    <span class="filter-dot" :style="{ backgroundColor: filterInfo.color }"></span>
    <span class="filter-label">Filtering: {{ filterInfo.name }}</span>
    <button
      class="clear-button"
      @click="clearFilter"
      aria-label="Clear filter"
      title="Clear filter (press 0)"
    >
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <line x1="18" y1="6" x2="6" y2="18"/>
        <line x1="6" y1="6" x2="18" y2="18"/>
      </svg>
    </button>
  </div>
</template>

<style scoped>
.filter-indicator {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  background-color: var(--color-surface-elevated);
  border-radius: 16px;
  margin-left: var(--space-4);
}

.filter-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.filter-label {
  font-size: 12px;
  color: var(--color-text);
}

.clear-button {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2px;
  background: transparent;
  border: none;
  border-radius: 4px;
  color: var(--color-text-muted);
  cursor: pointer;
  transition: all 0.15s ease;
}

.clear-button:hover {
  color: var(--color-text);
  background-color: var(--color-surface);
}

.clear-button:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 2px;
}
</style>
```

**Keyboard Shortcuts Implementation:**

```typescript
// In App.vue - Add keyboard listener
import { onMounted, onUnmounted } from 'vue'
import { useFilters } from './composables/useFilters'
import { useGraph } from './composables/useGraph'

const { setFilter, clearFilter } = useFilters()
const { graph } = useGraph()

function handleKeydown(event: KeyboardEvent): void {
  // Ignore if typing in input
  if (event.target instanceof HTMLInputElement ||
      event.target instanceof HTMLTextAreaElement) {
    return
  }

  const key = event.key

  // Number keys 0-9
  if (/^[0-9]$/.test(key)) {
    event.preventDefault()
    const num = parseInt(key, 10)

    if (num === 0) {
      clearFilter()
    } else if (graph.value?.useCases) {
      // Sort use cases alphabetically (same as sidebar)
      const sortedUCs = [...graph.value.useCases].sort((a, b) =>
        a.name.localeCompare(b.name)
      )
      const uc = sortedUCs[num - 1]
      if (uc) {
        setFilter(uc.id)
      }
    }
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
})
```

### Previous Story Intelligence

**From Story 2.6 (Navigate from Graph to Source Code):**
- 3-column layout already implemented (sidebar 240px | graph flex | panel 320px)
- Header with title exists in App.vue - add FilterIndicator there
- Template ref pattern for component communication
- CSS variable system fully established

**From Story 2.5 (Display Use Case List in Sidebar):**
- UseCaseSidebar already has use case list with colors
- `sortedUseCases` computed already sorts alphabetically - use same order for keyboard shortcuts
- Comment in CSS: `cursor:pointer removed - click interaction will be added in Story 3.1`
- `UNASSIGNED_COLOR` already defined in constants

**From Story 2.4 (Display Graph with Cytoscape.js):**
- GraphView uses `cy.batch()` for performance - use for filter application
- Node opacity manipulation via `node.style('opacity', value)`
- Edge default opacity is 0.7 (not 1) - restore to this value
- `useCaseColorMap` computed provides color lookup

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 3.1: Filter Graph by Use Case`

**Files to create:**
- `src/composables/useFilters.ts`
- `src/components/FilterIndicator.vue`
- `src/components/__tests__/FilterIndicator.spec.ts`
- `src/composables/__tests__/useFilters.spec.ts`

**Files to modify:**
- `src/components/UseCaseSidebar.vue` (add click handling, active state)
- `src/components/GraphView.vue` (add filter watching, opacity logic)
- `src/App.vue` (add FilterIndicator, keyboard shortcuts)

### Project Structure Notes

Per architecture.md project structure:
```
services-graph-web/src/
├── components/
│   ├── GraphView.vue              # MODIFY - add filter watching
│   ├── UseCaseSidebar.vue         # MODIFY - add click handling
│   ├── NodeDetailsPanel.vue       # EXISTS - no changes
│   ├── FilterIndicator.vue        # NEW - filter display
│   └── __tests__/
│       ├── FilterIndicator.spec.ts # NEW
│       └── ...
├── composables/
│   ├── useGraph.ts                # EXISTS - no changes
│   ├── useFilters.ts              # NEW - filter state management
│   └── __tests__/
│       └── useFilters.spec.ts     # NEW
├── constants/
│   └── colors.ts                  # EXISTS - has UNASSIGNED_COLOR
├── types/
│   └── Graph.ts                   # EXISTS - no changes needed
└── App.vue                        # MODIFY - keyboard shortcuts, FilterIndicator
```

### Anti-Patterns to AVOID

1. **DO NOT create API endpoint for filtering** - All filtering is client-side using existing graph data
2. **DO NOT use prop drilling for filter state** - Use composable singleton pattern
3. **DO NOT use direct DOM manipulation** - Use Cytoscape API exclusively
4. **DO NOT forget to handle edge dimming** - Edges need opacity update too
5. **DO NOT use `setInterval` for animations** - Use Cytoscape's built-in animation
6. **DO NOT duplicate color lookup logic** - Reuse from existing composables/constants
7. **DO NOT forget keyboard accessibility** - Items must be focusable and keyboard-operable

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No use cases in graph | Filtering disabled, only "Unassigned" shows |
| All nodes are unassigned | Unassigned filter shows all at full opacity |
| Filter then graph reloads | Clear filter on graph change |
| Multiple quick filter clicks | Debounce not needed - state is synchronous |
| Node belongs to multiple UCs | Show at full opacity if ANY matches filter |
| Empty use case ID | Treat as unassigned |
| Filter ID not found | Clear filter gracefully |
| Keyboard shortcut > 9 UCs | Keys 1-9 only, ignore higher numbers |

### Testing Standards

**Test naming convention:** `should_<expected>_when_<condition>()`

**useFilters.spec.ts:**
```typescript
describe('useFilters', () => {
  beforeEach(() => {
    _resetFilterState()
  })

  it('should_have_null_filter_initially', () => {})
  it('should_set_filter_when_setFilter_called', () => {})
  it('should_toggle_filter_on_when_different_id', () => {})
  it('should_toggle_filter_off_when_same_id', () => {})
  it('should_clear_filter_when_clearFilter_called', () => {})
  it('should_return_true_when_isFiltered_matches', () => {})
  it('should_share_state_between_instances', () => {})
})
```

**FilterIndicator.spec.ts:**
```typescript
describe('FilterIndicator', () => {
  it('should_not_render_when_no_filter_active', () => {})
  it('should_display_use_case_name_when_filtered', () => {})
  it('should_display_correct_color_dot', () => {})
  it('should_clear_filter_on_button_click', () => {})
  it('should_show_unassigned_label_for_unassigned_filter', () => {})
  it('should_have_accessible_clear_button', () => {})
})
```

### CSS Variables Reference

From `styles/main.css` and existing components:
- `--color-surface-elevated`: #1f2428 (active state background)
- `--color-info`: #58a6ff (focus indicator)
- `--color-success`: #3fb950 (checkmark color option)
- `--space-1` to `--space-4`: Spacing scale
- Filter transition: 150ms per UX-015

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

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 3.1]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#UX-015]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Keyboard Shortcuts]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/2-5-display-use-case-list-in-sidebar.md]
- [Source: _bmad-output/implementation-artifacts/2-6-navigate-from-graph-to-source-code.md]
- [Source: services-graph-web/src/components/GraphView.vue]
- [Source: services-graph-web/src/components/UseCaseSidebar.vue]
- [Source: services-graph-web/src/composables/useGraph.ts]
- [Source: services-graph-web/src/constants/colors.ts]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A - No debug issues encountered during implementation.

### Completion Notes List

**Code Review Fixes (2026-01-25):**
- Fixed H1: Changed keyboard shortcuts from `setFilter` to `toggleFilter` in App.vue (AC #7 compliance)
- Fixed M4: Refactored edge dimming to use `nodeMatchesFilter()` function, eliminating setTimeout race condition
- Fixed M1/M3: Added 4 filter-related tests to GraphView.spec.ts
- Fixed M2: Created App.spec.ts with 7 keyboard shortcut tests
- Total tests increased from 81 to 92

- Created `src/composables/useFilters.ts` with:
  - Singleton pattern matching existing `useGraph()` composable
  - `activeUseCaseFilter: Ref<string | null>` state
  - `setFilter()`, `toggleFilter()`, `clearFilter()`, `isFiltered()` functions
  - `UNASSIGNED_FILTER_ID` constant for unassigned nodes filter
  - `_resetFilterState()` for testing

- Updated `src/components/UseCaseSidebar.vue` with:
  - Click handlers on use case items and unassigned row
  - Keyboard accessibility (Enter/Space keys, tabindex)
  - Active state with background highlight and checkmark icon
  - `:focus-visible` styles for keyboard navigation
  - `cursor: pointer` CSS

- Updated `src/components/GraphView.vue` with:
  - Filter watching via `watch(activeUseCaseFilter, ...)`
  - `applyFilter()` function using Cytoscape `cy.batch()` for performance
  - `applyEdgeDimming()` function - dims edges if BOTH endpoints are dimmed
  - Smooth 150ms animated transitions with ease-out easing
  - Clear filter on graph change to avoid stale state

- Created `src/components/FilterIndicator.vue` with:
  - Displays "Filtering: {name}" with color dot
  - Clear button (×) with keyboard accessibility
  - ARIA attributes for screen readers (role="status", aria-live="polite")
  - Positioned in header via flexbox

- Updated `src/App.vue` with:
  - FilterIndicator in header after title
  - Keyboard shortcuts (0-9) for filter navigation
  - Sorted use cases alphabetically (same as sidebar)
  - Input field detection to avoid conflicts

- Created comprehensive tests:
  - `src/composables/__tests__/useFilters.spec.ts` (12 tests)
  - `src/components/__tests__/FilterIndicator.spec.ts` (9 tests)
  - Updated `UseCaseSidebar.spec.ts` with 7 new filter interaction tests

- All 81 tests passing
- TypeScript type-check passes (vue-tsc --noEmit)

### File List

**New Files:**
- services-graph-web/src/composables/useFilters.ts
- services-graph-web/src/composables/__tests__/useFilters.spec.ts
- services-graph-web/src/components/FilterIndicator.vue
- services-graph-web/src/components/__tests__/FilterIndicator.spec.ts
- services-graph-web/src/__tests__/App.spec.ts (keyboard shortcut tests)

**Modified Files:**
- services-graph-web/src/components/UseCaseSidebar.vue (click handling, active state, keyboard accessibility)
- services-graph-web/src/components/GraphView.vue (filter watching, opacity logic, nodeMatchesFilter function)
- services-graph-web/src/components/__tests__/GraphView.spec.ts (4 filter behavior tests)
- services-graph-web/src/components/__tests__/UseCaseSidebar.spec.ts (7 new tests)
- services-graph-web/src/App.vue (FilterIndicator, keyboard toggle shortcuts, header flexbox)
