/**
 * Composable for managing entry point data from the graph
 * Story 3.3: Show Non-Annotated Entry Points (Todo List)
 *
 * Uses singleton pattern to share state across all components
 * that call useEntryPoints() - prevents duplicate calculations.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'

/**
 * Represents an entry point in the graph
 */
export interface EntryPointData {
  /** Unique node identifier */
  nodeId: string
  /** Fully qualified class name */
  className: string
  /** Method name */
  methodName: string
  /** Human-readable label (SimpleClassName.methodName) */
  label: string
  /** Whether this entry point has use case annotations */
  isAnnotated: boolean
}

export interface UseEntryPointsReturn {
  /** All entry points (both annotated and non-annotated) */
  allEntryPoints: ComputedRef<EntryPointData[]>
  /** Entry points that are NOT annotated with use cases */
  nonAnnotatedEntryPoints: ComputedRef<EntryPointData[]>
  /** Entry points that ARE annotated with use cases */
  annotatedEntryPoints: ComputedRef<EntryPointData[]>
  /** Count of non-annotated entry points */
  nonAnnotatedCount: ComputedRef<number>
  /** True if all entry points are annotated (success state) */
  allAnnotated: ComputedRef<boolean>
  /** True if there are any entry points at all */
  hasEntryPoints: ComputedRef<boolean>
}

// Singleton computed refs - shared across all components using useEntryPoints()
let sharedAllEntryPoints: ComputedRef<EntryPointData[]> | null = null
let sharedNonAnnotatedEntryPoints: ComputedRef<EntryPointData[]> | null = null
let sharedAnnotatedEntryPoints: ComputedRef<EntryPointData[]> | null = null
let sharedNonAnnotatedCount: ComputedRef<number> | null = null
let sharedAllAnnotated: ComputedRef<boolean> | null = null
let sharedHasEntryPoints: ComputedRef<boolean> | null = null

/**
 * Provides reactive access to entry point data from the graph.
 * Uses singleton pattern - all components share the same computed state.
 *
 * Entry points are nodes with type === 'ENTRY_POINT' (methods with no callers).
 * Non-annotated entry points are those without any use case associations.
 *
 * @returns Reactive computed entry point collections and status flags
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useEntryPoints } from '@/composables/useEntryPoints'
 * const { nonAnnotatedEntryPoints, nonAnnotatedCount, allAnnotated } = useEntryPoints()
 *
 * // Display todo list of non-annotated entry points
 * if (!allAnnotated.value) {
 *   console.log(`${nonAnnotatedCount.value} entry points need annotations`)
 * }
 * </script>
 * ```
 */
export function useEntryPoints(): UseEntryPointsReturn {
  const { graph } = useGraph()

  // Create singleton computeds only once - all components share the same instances
  if (!sharedAllEntryPoints) {
    sharedAllEntryPoints = computed<EntryPointData[]>(() => {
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
        // Sort alphabetically by label for consistent display
        .sort((a, b) => a.label.localeCompare(b.label))
    })

    sharedNonAnnotatedEntryPoints = computed<EntryPointData[]>(() => {
      return sharedAllEntryPoints!.value.filter(ep => !ep.isAnnotated)
    })

    sharedAnnotatedEntryPoints = computed<EntryPointData[]>(() => {
      return sharedAllEntryPoints!.value.filter(ep => ep.isAnnotated)
    })

    sharedNonAnnotatedCount = computed<number>(() => {
      return sharedNonAnnotatedEntryPoints!.value.length
    })

    sharedAllAnnotated = computed<boolean>(() => {
      return sharedAllEntryPoints!.value.length > 0 && sharedNonAnnotatedCount!.value === 0
    })

    sharedHasEntryPoints = computed<boolean>(() => {
      return sharedAllEntryPoints!.value.length > 0
    })
  }

  return {
    allEntryPoints: sharedAllEntryPoints,
    nonAnnotatedEntryPoints: sharedNonAnnotatedEntryPoints!,
    annotatedEntryPoints: sharedAnnotatedEntryPoints!,
    nonAnnotatedCount: sharedNonAnnotatedCount!,
    allAnnotated: sharedAllAnnotated!,
    hasEntryPoints: sharedHasEntryPoints!
  }
}

/**
 * Reset entry points state - useful for testing
 * @internal
 */
export function _resetEntryPointsState(): void {
  sharedAllEntryPoints = null
  sharedNonAnnotatedEntryPoints = null
  sharedAnnotatedEntryPoints = null
  sharedNonAnnotatedCount = null
  sharedAllAnnotated = null
  sharedHasEntryPoints = null
}
