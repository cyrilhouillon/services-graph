/**
 * Composable for managing use case filter state
 * Story 3.1: Filter Graph by Use Case
 *
 * Uses singleton pattern to share filter state across all components
 * that call useFilters() - enables coordination between sidebar,
 * graph view, and filter indicator.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { ref, type Ref } from 'vue'

/**
 * Special filter ID for unassigned nodes (nodes without any use case)
 */
export const UNASSIGNED_FILTER_ID = '__unassigned__'

interface FilterState {
  activeUseCaseFilter: Ref<string | null>
}

// Singleton state - shared across all components using useFilters()
let filterState: FilterState | null = null

export interface UseFiltersReturn {
  /** Currently active use case filter (null = no filter) */
  activeUseCaseFilter: Ref<string | null>
  /** Set filter to specific use case ID or null to clear */
  setFilter: (useCaseId: string | null) => void
  /** Toggle filter: if same ID, clear; if different, set */
  toggleFilter: (useCaseId: string) => void
  /** Clear the active filter */
  clearFilter: () => void
  /** Check if a specific use case ID is currently filtered */
  isFiltered: (useCaseId: string) => boolean
}

/**
 * Manages use case filter state for the graph visualization.
 * Uses singleton pattern - all components share the same state.
 *
 * @returns Reactive state and functions for filter management
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useFilters } from '@/composables/useFilters'
 * const { activeUseCaseFilter, toggleFilter, clearFilter } = useFilters()
 * </script>
 * ```
 */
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

/**
 * Reset filter state - useful for testing
 * @internal
 */
export function _resetFilterState(): void {
  filterState = null
}
