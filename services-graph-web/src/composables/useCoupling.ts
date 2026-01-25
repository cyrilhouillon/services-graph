/**
 * Composable for calculating and managing use case coupling data
 * Story 3.2: Display Coupling Indicators Between Use Cases
 *
 * Uses singleton pattern to share state across all components
 * that call useCoupling() - prevents duplicate calculations.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'

/**
 * Represents coupling between one use case and another
 */
export interface CouplingBreakdown {
  /** ID of the coupled use case */
  useCaseId: string
  /** Human-readable name of the coupled use case */
  useCaseName: string
  /** Number of shared nodes between the two use cases */
  sharedCount: number
}

/**
 * Coupling data for a single use case
 */
export interface CouplingData {
  /** Total number of shared nodes across all coupled use cases */
  totalShared: number
  /** Breakdown of coupling per other use case, sorted by count descending */
  breakdown: CouplingBreakdown[]
}

/**
 * Map of use case ID to its coupling data
 */
export type CouplingMap = Map<string, CouplingData>

export interface UseCouplingReturn {
  /** Computed map of all coupling data, keyed by use case ID */
  couplingMap: ComputedRef<CouplingMap>
  /** Get coupling data for a specific use case */
  getCouplingForUseCase: (useCaseId: string) => CouplingData | undefined
}

// Singleton computed ref - shared across all components using useCoupling()
let sharedCouplingMap: ComputedRef<CouplingMap> | null = null

/**
 * Calculates and manages use case coupling data from the graph.
 * Uses singleton pattern - all components share the same computed state.
 *
 * Coupling is calculated by finding nodes that belong to multiple use cases.
 * Each such node contributes to the coupling count between its use cases.
 *
 * @returns Reactive computed coupling map and getter function
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useCoupling } from '@/composables/useCoupling'
 * const { getCouplingForUseCase } = useCoupling()
 *
 * // Get coupling for a specific use case
 * const coupling = getCouplingForUseCase('OrderCreation')
 * if (coupling && coupling.totalShared > 0) {
 *   console.log(`Shares ${coupling.totalShared} nodes with other use cases`)
 * }
 * </script>
 * ```
 */
export function useCoupling(): UseCouplingReturn {
  const { graph } = useGraph()

  // Create singleton computed only once
  if (!sharedCouplingMap) {
    sharedCouplingMap = computed<CouplingMap>(() => {
      const map = new Map<string, CouplingData>()

      // Early return if no graph or no use cases
      if (!graph.value?.elements?.nodes || !graph.value?.useCases) {
        return map
      }

      // Filter out any invalid use cases (must have id and name)
      const useCases = graph.value.useCases.filter(uc => uc && uc.id && uc.name)

      // Initialize all use cases with empty coupling
      for (const uc of useCases) {
        map.set(uc.id, { totalShared: 0, breakdown: [] })
      }

      // Build pair counts: useCaseId -> Map<otherUseCaseId, sharedCount>
      // This tracks how many nodes are shared between each pair of use cases
      const pairCounts = new Map<string, Map<string, number>>()

      // Iterate through all nodes to find coupling points
      for (const node of graph.value.elements.nodes) {
        const nodeUseCases = node.data.useCases

        // Only nodes belonging to 2+ use cases create coupling
        if (!nodeUseCases || nodeUseCases.length < 2) continue

        // This node is a coupling point - increment count for each UC pair
        for (let i = 0; i < nodeUseCases.length; i++) {
          for (let j = i + 1; j < nodeUseCases.length; j++) {
            const ucA = nodeUseCases[i]
            const ucB = nodeUseCases[j]

            // Skip if either use case ID is undefined (shouldn't happen but TypeScript requires check)
            if (ucA === undefined || ucB === undefined) continue

            // Increment ucA -> ucB
            if (!pairCounts.has(ucA)) pairCounts.set(ucA, new Map())
            const mapA = pairCounts.get(ucA)!
            mapA.set(ucB, (mapA.get(ucB) ?? 0) + 1)

            // Increment ucB -> ucA (bidirectional)
            if (!pairCounts.has(ucB)) pairCounts.set(ucB, new Map())
            const mapB = pairCounts.get(ucB)!
            mapB.set(ucA, (mapB.get(ucA) ?? 0) + 1)
          }
        }
      }

      // Build final CouplingData for each use case
      for (const uc of useCases) {
        const pairs = pairCounts.get(uc.id)
        if (!pairs || pairs.size === 0) continue

        const breakdown: CouplingBreakdown[] = []
        let totalShared = 0

        for (const [otherUcId, count] of pairs.entries()) {
          const otherUc = useCases.find(u => u.id === otherUcId)
          breakdown.push({
            useCaseId: otherUcId,
            useCaseName: otherUc?.name ?? otherUcId,
            sharedCount: count
          })
          totalShared += count
        }

        // Sort by count descending for consistent display
        breakdown.sort((a, b) => b.sharedCount - a.sharedCount)

        map.set(uc.id, { totalShared, breakdown })
      }

      return map
    })
  }

  /**
   * Get coupling data for a specific use case
   * @param useCaseId - The use case ID to look up
   * @returns Coupling data if found, undefined otherwise
   */
  function getCouplingForUseCase(useCaseId: string): CouplingData | undefined {
    return sharedCouplingMap!.value.get(useCaseId)
  }

  return {
    couplingMap: sharedCouplingMap,
    getCouplingForUseCase
  }
}

/**
 * Reset coupling state - useful for testing
 * @internal
 */
export function _resetCouplingState(): void {
  sharedCouplingMap = null
}
