# Story 3.2: Display Coupling Indicators Between Use Cases

Status: done

## Story

As a developer,
I want to see which use cases are coupled through shared code,
So that I can identify unintended dependencies between functional domains.

## Acceptance Criteria

1. **Given** multiple use cases exist in the graph
   **When** I view the use case list in the sidebar
   **Then** each use case shows a coupling indicator (number of shared nodes with other use cases)
   **And** use cases with high coupling (>10 shared nodes) are visually highlighted

2. **Given** a use case has coupling with other use cases
   **When** I view its coupling indicator
   **Then** the indicator shows the total count of shared nodes across all coupled use cases

3. **Given** I hover over a coupling indicator
   **When** the tooltip appears
   **Then** I see a breakdown of which other use cases share code with this one
   **And** for each coupled use case, I see the count of shared nodes

4. **Given** a use case has zero coupling (no shared nodes with any other use case)
   **When** I view the sidebar
   **Then** no coupling indicator is shown for that use case

5. **Given** the graph contains nodes belonging to multiple use cases
   **When** the coupling is calculated
   **Then** the calculation considers all nodes with `useCases.length >= 2`
   **And** each such node contributes to the coupling count between its use cases

6. **Given** I am filtering by a specific use case
   **When** I view another use case's coupling indicator
   **Then** the coupling indicators remain visible and accurate
   **And** they reflect the full graph data (not filtered state)

7. **Given** accessibility requirements
   **When** I interact with coupling indicators
   **Then** the information is accessible via keyboard (focus + tooltip)
   **And** appropriate ARIA labels describe the coupling state

## Tasks / Subtasks

- [x] Task 1: Calculate coupling data from graph (AC: #2, #5)
  - [x] 1.1 Create `src/composables/useCoupling.ts` composable
  - [x] 1.2 Implement `computeCouplingMap()` function that builds coupling data from graph nodes
  - [x] 1.3 Define `CouplingData` interface in composable (reuse `UseCaseData` from `@/types` for name lookup)
  - [x] 1.4 Build coupling map by iterating nodes with `useCases.length >= 2`
  - [x] 1.5 For each multi-UC node, increment coupling count between all pairs
  - [x] 1.6 Cache computed coupling to avoid recalculation on every render
  - [x] 1.7 Re-compute when graph changes (watch graph ref)

- [x] Task 2: Create CouplingIndicator component (AC: #1, #2, #4)
  - [x] 2.1 Create `src/components/CouplingIndicator.vue` component
  - [x] 2.2 Props: `useCaseId: string`, `couplingData: CouplingData | undefined`
  - [x] 2.3 Display total shared count as a badge (e.g., "🔗 12")
  - [x] 2.4 Show nothing (empty render) when `totalShared === 0`
  - [x] 2.5 Add visual highlighting for high coupling (>10) - different badge color
  - [x] 2.6 Use subtle styling: small badge, doesn't dominate

- [x] Task 3: Implement tooltip for coupling breakdown (AC: #3)
  - [x] 3.1 Add hover tooltip to CouplingIndicator
  - [x] 3.2 Tooltip content: "Coupled with: {UC1}: 5 nodes, {UC2}: 3 nodes, ..."
  - [x] 3.3 Show use case names with their colors (color dots)
  - [x] 3.4 Sort breakdown by count descending
  - [x] 3.5 Truncate if >5 coupled use cases: "... and 3 more"
  - [x] 3.6 Use CSS-only tooltip or simple v-show div (avoid heavy tooltip library)

- [x] Task 4: Integrate CouplingIndicator into UseCaseSidebar (AC: #1, #6)
  - [x] 4.1 Import `useCoupling()` composable in UseCaseSidebar
  - [x] 4.2 Import `CouplingIndicator` component
  - [x] 4.3 Add `<CouplingIndicator>` after the node count in each use case item
  - [x] 4.4 Pass `useCaseId` and `couplingData` props
  - [x] 4.5 Ensure layout doesn't break with new element (flexbox gap)

- [x] Task 5: Keyboard accessibility (AC: #7)
  - [x] 5.1 Make CouplingIndicator focusable (tabindex="0")
  - [x] 5.2 Show tooltip on focus (not just hover)
  - [x] 5.3 Add `aria-label` describing coupling: "12 shared nodes with other use cases"
  - [x] 5.4 Add `role="img"` to the icon (🔗)

- [x] Task 6: Write comprehensive tests
  - [x] 6.1 Create test graph scenarios via inline `createTestGraph()` helper:
    - No coupling (each node belongs to only 1 UC)
    - Low coupling (1-5 shared nodes between UCs)
    - High coupling (>10 shared nodes - triggers highlight)
    - Note: Used inline helper pattern consistent with other test files instead of separate fixture files
  - [x] 6.2 Test useCoupling composable (empty graph, single UC, multi-UC)
  - [x] 6.3 Test coupling calculation algorithm correctness
  - [x] 6.4 Test CouplingIndicator rendering (zero coupling, normal, high)
  - [x] 6.5 Test tooltip content generation
  - [x] 6.6 Test accessibility attributes (aria-label, focusable, aria-describedby)
  - [x] 6.7 Test integration with UseCaseSidebar
  - [x] 6.8 Test reactivity (should_update_when_graph_changes)

## Dev Notes

### Architecture Compliance

**ADR-019: Vue Composables for State**
- Create `useCoupling()` composable with same pattern as `useGraph()` and `useFilters()`
- Coupling is derived state from graph - compute once, cache result
- Re-compute when graph changes

**ADR-021: TypeScript Strict Mode**
- All code strictly typed
- Define `CouplingData`, `CouplingBreakdown` interfaces in the composable file
- Reuse existing `UseCaseData` from `@/types` for use case name lookup (don't duplicate)
- No `any` types

**ADR-020: Type-based File Structure**
- Composable in `/composables/useCoupling.ts`
- Component in `/components/CouplingIndicator.vue`
- Types can be in composable file or `/types/Coupling.ts`

**UX Design (from ux-design-specification.md)**
- Coupling indicators should be subtle, not dominating the sidebar
- FR13 requirement: "Le développeur peut voir les indicateurs de couplage entre use cases"
- Tooltip shows breakdown per use case

### Critical Implementation Details

**useCoupling.ts Composable:**

```typescript
// src/composables/useCoupling.ts
import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'

export interface CouplingBreakdown {
  useCaseId: string
  useCaseName: string
  sharedCount: number
}

export interface CouplingData {
  totalShared: number
  breakdown: CouplingBreakdown[]
}

export type CouplingMap = Map<string, CouplingData>

export interface UseCouplingReturn {
  couplingMap: ComputedRef<CouplingMap>
  getCouplingForUseCase: (useCaseId: string) => CouplingData | undefined
}

export function useCoupling(): UseCouplingReturn {
  const { graph } = useGraph()

  const couplingMap = computed<CouplingMap>(() => {
    const map = new Map<string, CouplingData>()
    if (!graph.value?.elements?.nodes || !graph.value?.useCases) {
      return map
    }

    // Initialize all use cases with empty coupling
    for (const uc of graph.value.useCases) {
      map.set(uc.id, { totalShared: 0, breakdown: [] })
    }

    // Count shared nodes between use cases
    // Build a map: useCaseId -> Map<otherUseCaseId, sharedCount>
    const pairCounts = new Map<string, Map<string, number>>()

    for (const node of graph.value.elements.nodes) {
      const nodeUseCases = node.data.useCases
      if (!nodeUseCases || nodeUseCases.length < 2) continue

      // This node belongs to multiple use cases - it's a coupling point
      // Increment count for each pair
      for (let i = 0; i < nodeUseCases.length; i++) {
        for (let j = i + 1; j < nodeUseCases.length; j++) {
          const ucA = nodeUseCases[i]
          const ucB = nodeUseCases[j]

          // Skip if either use case ID is undefined (TypeScript strict mode check)
          if (ucA === undefined || ucB === undefined) continue

          // Increment for ucA -> ucB
          if (!pairCounts.has(ucA)) pairCounts.set(ucA, new Map())
          const mapA = pairCounts.get(ucA)!
          mapA.set(ucB, (mapA.get(ucB) ?? 0) + 1)

          // Increment for ucB -> ucA
          if (!pairCounts.has(ucB)) pairCounts.set(ucB, new Map())
          const mapB = pairCounts.get(ucB)!
          mapB.set(ucA, (mapB.get(ucA) ?? 0) + 1)
        }
      }
    }

    // Build final CouplingData for each use case
    for (const uc of graph.value.useCases) {
      const pairs = pairCounts.get(uc.id)
      if (!pairs || pairs.size === 0) continue

      const breakdown: CouplingBreakdown[] = []
      let totalShared = 0

      for (const [otherUcId, count] of pairs.entries()) {
        const otherUc = graph.value.useCases.find(u => u.id === otherUcId)
        breakdown.push({
          useCaseId: otherUcId,
          useCaseName: otherUc?.name ?? otherUcId,
          sharedCount: count
        })
        totalShared += count
      }

      // Sort by count descending
      breakdown.sort((a, b) => b.sharedCount - a.sharedCount)

      map.set(uc.id, { totalShared, breakdown })
    }

    return map
  })

  function getCouplingForUseCase(useCaseId: string): CouplingData | undefined {
    return couplingMap.value.get(useCaseId)
  }

  return {
    couplingMap,
    getCouplingForUseCase
  }
}
```

**CouplingIndicator.vue Component:**

```vue
<script setup lang="ts">
/**
 * CouplingIndicator - Shows coupling badge and tooltip for a use case
 * Implements Story 3.2: Display Coupling Indicators Between Use Cases
 */
import { computed, ref } from 'vue'
import type { CouplingData, CouplingBreakdown } from '@/composables/useCoupling'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import { useGraph } from '@/composables/useGraph'

const props = defineProps<{
  useCaseId: string
  couplingData: CouplingData | undefined
}>()

const { graph } = useGraph()
const showTooltip = ref(false)

const isHighCoupling = computed(() => {
  return (props.couplingData?.totalShared ?? 0) > 10
})

const ariaLabel = computed(() => {
  const total = props.couplingData?.totalShared ?? 0
  if (total === 0) return ''
  return `${total} shared node${total === 1 ? '' : 's'} with other use cases`
})

// Get color for a use case by its ID
function getUseCaseColor(useCaseId: string): string {
  if (!graph.value?.useCases) return UNASSIGNED_COLOR
  const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
  if (index < 0) return UNASSIGNED_COLOR
  return useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
}

// Truncate breakdown if too many items
const displayBreakdown = computed<CouplingBreakdown[]>(() => {
  if (!props.couplingData?.breakdown) return []
  return props.couplingData.breakdown.slice(0, 5)
})

const hasMoreItems = computed(() => {
  if (!props.couplingData?.breakdown) return false
  return props.couplingData.breakdown.length > 5
})

const moreItemsCount = computed(() => {
  if (!props.couplingData?.breakdown) return 0
  return props.couplingData.breakdown.length - 5
})

function handleFocus(): void {
  showTooltip.value = true
}

function handleBlur(): void {
  showTooltip.value = false
}

function handleMouseEnter(): void {
  showTooltip.value = true
}

function handleMouseLeave(): void {
  showTooltip.value = false
}
</script>

<template>
  <div
    v-if="couplingData && couplingData.totalShared > 0"
    class="coupling-indicator"
    :class="{ 'high-coupling': isHighCoupling }"
    tabindex="0"
    role="img"
    :aria-label="ariaLabel"
    @mouseenter="handleMouseEnter"
    @mouseleave="handleMouseLeave"
    @focus="handleFocus"
    @blur="handleBlur"
  >
    <span class="coupling-icon" aria-hidden="true">🔗</span>
    <span class="coupling-count">{{ couplingData.totalShared }}</span>

    <!-- Tooltip -->
    <div v-if="showTooltip" class="coupling-tooltip" role="tooltip">
      <div class="tooltip-header">Coupled with:</div>
      <ul class="tooltip-list">
        <li
          v-for="item in displayBreakdown"
          :key="item.useCaseId"
          class="tooltip-item"
        >
          <span
            class="tooltip-dot"
            :style="{ backgroundColor: getUseCaseColor(item.useCaseId) }"
            aria-hidden="true"
          ></span>
          <span class="tooltip-name">{{ item.useCaseName }}</span>
          <span class="tooltip-count">{{ item.sharedCount }}</span>
        </li>
      </ul>
      <div v-if="hasMoreItems" class="tooltip-more">
        ...and {{ moreItemsCount }} more
      </div>
    </div>
  </div>
</template>

<style scoped>
.coupling-indicator {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 6px;
  background-color: var(--color-surface);
  border-radius: 10px;
  font-size: 11px;
  color: var(--color-text-muted);
  cursor: default;
  flex-shrink: 0;
}

.coupling-indicator:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 1px;
}

.coupling-indicator.high-coupling {
  background-color: rgba(210, 153, 34, 0.2); /* warning color with opacity */
  color: var(--color-warning);
}

.coupling-icon {
  font-size: 10px;
}

.coupling-count {
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 500;
}

/* Tooltip */
.coupling-tooltip {
  position: absolute;
  left: 100%;
  top: 50%;
  transform: translateY(-50%);
  margin-left: 8px;
  min-width: 180px;
  max-width: 240px;
  padding: var(--space-2) var(--space-3);
  background-color: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  z-index: 100;
}

.tooltip-header {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-text-muted);
  margin-bottom: var(--space-2);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.tooltip-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.tooltip-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 3px 0;
}

.tooltip-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.tooltip-name {
  flex: 1;
  font-size: 12px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tooltip-count {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--color-text-muted);
}

.tooltip-more {
  font-size: 11px;
  color: var(--color-text-muted);
  font-style: italic;
  padding-top: var(--space-1);
  border-top: 1px solid var(--color-border);
  margin-top: var(--space-2);
}

/* Tooltip positioning: positioned to right of badge.
   Sidebar is 240px fixed width, tooltip is 180-240px.
   This fits within typical screen widths (1024px+).
   For MVP, accept potential overflow on very narrow viewports. */
</style>
```

**UseCaseSidebar Integration:**

```vue
<!-- Add to UseCaseSidebar.vue -->
<script setup lang="ts">
// Add imports
import { useCoupling } from '@/composables/useCoupling'
import CouplingIndicator from './CouplingIndicator.vue'

// Add composable
const { getCouplingForUseCase } = useCoupling()
</script>

<template>
  <!-- In the use case item, after count, before checkmark -->
  <li
    v-for="uc in sortedUseCases"
    :key="uc.id"
    class="use-case-item"
    ...
  >
    <span class="use-case-color" ...></span>
    <span class="use-case-name">{{ uc.name }}</span>
    <span class="use-case-count">{{ uc.nodeIds.length }}</span>
    <CouplingIndicator
      :use-case-id="uc.id"
      :coupling-data="getCouplingForUseCase(uc.id)"
    />
    <svg v-if="isActive(uc.id)" class="check-icon" ...></svg>
  </li>
</template>
```

### Previous Story Intelligence

**From Story 3.1 (Filter Graph by Use Case):**
- `useFilters()` composable pattern established - follow same pattern for `useCoupling()`
- UseCaseSidebar already has flexbox layout with gaps - CouplingIndicator fits naturally
- `useCaseColors` and `UNASSIGNED_COLOR` available in `/constants/colors.ts`
- Keyboard accessibility pattern established (tabindex, focus-visible)
- Test patterns established: composable tests + component tests

**From Story 2.5 (Display Use Case List in Sidebar):**
- UseCaseSidebar structure: color dot, name, count - add coupling after count
- `getUseCaseColor()` function exists - can reuse pattern
- Sorting by alphabetically - maintain same order

**Graph Data Structure:**
- `node.data.useCases: string[]` - array of use case IDs
- Nodes with `useCases.length >= 2` are coupling points
- `graph.value.useCases: UseCaseData[]` provides name lookup

### Git Intelligence

**Recent commit pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 3.2: Display Coupling Indicators Between Use Cases`

**Files to create:**
- `src/composables/useCoupling.ts`
- `src/composables/__tests__/useCoupling.spec.ts`
- `src/components/CouplingIndicator.vue`
- `src/components/__tests__/CouplingIndicator.spec.ts`

**Files to modify:**
- `src/components/UseCaseSidebar.vue` (add CouplingIndicator import and usage)
- `src/components/__tests__/UseCaseSidebar.spec.ts` (add coupling integration tests)

### Project Structure Notes

Per architecture.md project structure:
```
services-graph-web/src/
├── components/
│   ├── UseCaseSidebar.vue         # MODIFY - add CouplingIndicator
│   ├── CouplingIndicator.vue      # NEW - coupling badge + tooltip
│   └── __tests__/
│       ├── CouplingIndicator.spec.ts  # NEW
│       └── UseCaseSidebar.spec.ts     # MODIFY
├── composables/
│   ├── useGraph.ts                # EXISTS - provides graph data
│   ├── useFilters.ts              # EXISTS - filter state
│   ├── useCoupling.ts             # NEW - coupling calculation
│   └── __tests__/
│       └── useCoupling.spec.ts    # NEW
└── constants/
    └── colors.ts                  # EXISTS - has useCaseColors
```

### Anti-Patterns to AVOID

1. **DO NOT create backend API endpoint for coupling** - Calculate coupling client-side from existing graph data (performance is fine for typical graph sizes)
2. **DO NOT mutate graph data** - Coupling is derived/computed state
3. **DO NOT use heavy tooltip library** - CSS-only or simple v-show div
4. **DO NOT make coupling indicator dominate the sidebar** - Keep it subtle (small badge)
5. **DO NOT recalculate coupling on every render** - Use `computed()` for automatic caching
6. **DO NOT forget accessibility** - Must be focusable and have aria-label
7. **DO NOT show coupling=0** - Only display when there's actual coupling

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Graph has only 1 use case | No coupling possible, no indicators shown |
| Graph has no use cases | Sidebar shows empty state, no indicators |
| Node belongs to all use cases | Contributes to coupling between all pairs |
| Use case name is very long | Truncate in tooltip with ellipsis |
| More than 5 coupled use cases | Show top 5 + "...and N more" |
| Filter is active | Coupling still calculated on full graph |
| High coupling threshold | > 10 shared nodes = highlighted |
| Tooltip positioning edge | Position to right of badge; if sidebar is narrow or near screen edge, tooltip may overflow - accept this for MVP (sidebar is fixed 240px, tooltip 180-240px fits in remaining space) |

### Testing Standards

**Test naming convention:** `should_<expected>_when_<condition>()`

**useCoupling.spec.ts:**
```typescript
describe('useCoupling', () => {
  beforeEach(() => {
    _resetGraphState()
  })

  it('should_return_empty_map_when_no_graph', () => {})
  it('should_return_empty_coupling_when_single_use_case', () => {})
  it('should_calculate_coupling_when_node_in_two_use_cases', () => {})
  it('should_calculate_correct_count_when_multiple_shared_nodes', () => {})
  it('should_be_bidirectional_when_use_cases_share_nodes', () => {})
  it('should_sort_breakdown_by_count_descending', () => {})
  it('should_return_undefined_for_unknown_use_case', () => {})
  it('should_update_when_graph_changes', () => {})
})
```

**CouplingIndicator.spec.ts:**
```typescript
describe('CouplingIndicator', () => {
  it('should_not_render_when_coupling_is_zero', () => {})
  it('should_not_render_when_coupling_data_undefined', () => {})
  it('should_display_total_shared_count', () => {})
  it('should_highlight_when_high_coupling', () => {})
  it('should_show_tooltip_on_hover', () => {})
  it('should_show_tooltip_on_focus', () => {})
  it('should_display_breakdown_in_tooltip', () => {})
  it('should_truncate_breakdown_when_more_than_5', () => {})
  it('should_have_accessible_aria_label', () => {})
  it('should_be_keyboard_focusable', () => {})
})
```

### CSS Variables Reference

From existing styles:
- `--color-surface`: Background for badge
- `--color-surface-elevated`: Tooltip background
- `--color-border`: Tooltip border
- `--color-text-muted`: Secondary text
- `--color-warning`: #d29922 - High coupling highlight
- `--color-info`: #58a6ff - Focus outline
- `--font-mono`: JetBrains Mono - For counts
- `--space-1` to `--space-4`: Spacing scale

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

- [Source: _bmad-output/planning-artifacts/epics.md#Story 3.2]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#FR13]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/3-1-filter-graph-by-use-case.md]
- [Source: services-graph-web/src/components/UseCaseSidebar.vue]
- [Source: services-graph-web/src/composables/useGraph.ts]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/constants/colors.ts]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

None - implementation proceeded without issues.

### Completion Notes List

- Created `useCoupling.ts` composable following singleton pattern (same as `useFilters()` and `useGraph()`)
- Implemented bidirectional coupling calculation: nodes with `useCases.length >= 2` contribute to coupling between all pairs
- Created `CouplingIndicator.vue` component with:
  - Badge display with link emoji and count
  - High coupling highlighting (>10 shared nodes)
  - Hover/focus tooltip with breakdown per coupled use case
  - Color dots matching use case colors in sidebar
  - Truncation for >5 coupled use cases
- Full accessibility: tabindex="0", aria-label, role="img", role="tooltip"
- Integrated into UseCaseSidebar after node count, before checkmark
- 133 tests pass (14 new for useCoupling, 23 new for CouplingIndicator, 4 new integration tests)
- TypeScript strict mode verified with vue-tsc

### File List

**New Files:**
- services-graph-web/src/composables/useCoupling.ts
- services-graph-web/src/composables/__tests__/useCoupling.spec.ts
- services-graph-web/src/components/CouplingIndicator.vue
- services-graph-web/src/components/__tests__/CouplingIndicator.spec.ts
- services-graph-web/src/constants/coupling.ts (coupling threshold constants)

**Modified Files:**
- services-graph-web/src/components/UseCaseSidebar.vue (added CouplingIndicator import and usage)
- services-graph-web/src/components/__tests__/UseCaseSidebar.spec.ts (added coupling integration tests)

