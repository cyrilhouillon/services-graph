/**
 * Composable for identifying output points per use case
 * Story 4.5: Display Output Points per Use Case
 *
 * Uses singleton pattern to share state across all components
 * that call useOutputPoints() - prevents duplicate calculations.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { computed, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'
import { useFilters } from './useFilters'
import type { NodeData } from '@/types'

export interface UseOutputPointsReturn {
  /** Output points for the currently active use case filter */
  outputPointsForActiveUseCase: ComputedRef<NodeData[]>
  /** Count of output points for the active use case */
  outputPointCount: ComputedRef<number>
  /** Get output points for a specific use case by ID */
  getOutputPointsForUseCase: (useCaseId: string) => NodeData[]
  /** Get output points reachable downstream from a specific node, optionally scoped to a use case */
  getDownstreamOutputPoints: (nodeId: string, useCaseId?: string) => NodeData[]
}

// Singleton state
let sharedState: UseOutputPointsReturn | null = null

/**
 * Provides reactive access to output points per use case.
 * Uses singleton pattern - all components share the same computed state.
 *
 * Output points are nodes where `outputPoint === true`, indicating
 * external method calls outside the analyzed codebase.
 *
 * @returns Reactive computed output point collections and count
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useOutputPoints } from '@/composables/useOutputPoints'
 * const { outputPointsForActiveUseCase, outputPointCount } = useOutputPoints()
 * </script>
 * ```
 */
export function useOutputPoints(): UseOutputPointsReturn {
  if (sharedState) {
    return sharedState
  }

  const { graph } = useGraph()
  const { activeUseCaseFilter } = useFilters()

  /**
   * Get output points for a specific use case
   * @param useCaseId - The use case ID to look up
   * @returns Sorted array of output point NodeData
   */
  function getOutputPointsForUseCase(useCaseId: string): NodeData[] {
    if (!graph.value?.elements?.nodes || !graph.value?.useCases) return []

    const useCase = graph.value.useCases.find(uc => uc.id === useCaseId)
    if (!useCase) return []

    const nodeIds = new Set(useCase.nodeIds)
    return graph.value.elements.nodes
      .filter(n => nodeIds.has(n.data.id) && n.data.outputPoint === true)
      .map(n => ({
        ...n.data,
        label: n.data.label || n.data.id
      }))
      .sort((a, b) => a.label.localeCompare(b.label))
  }

  const outputPointsForActiveUseCase = computed<NodeData[]>(() => {
    if (!activeUseCaseFilter.value) return []
    return getOutputPointsForUseCase(activeUseCaseFilter.value)
  })

  const outputPointCount = computed<number>(() => outputPointsForActiveUseCase.value.length)

  // Cached adjacency map: only rebuilt when graph edges change
  const adjacencyMap = computed<Map<string, string[]>>(() => {
    if (!graph.value?.elements?.edges) return new Map()
    const map = new Map<string, string[]>()
    for (const edge of graph.value.elements.edges) {
      const src = edge.data.source
      if (!map.has(src)) {
        map.set(src, [])
      }
      map.get(src)!.push(edge.data.target)
    }
    return map
  })

  /**
   * Get output points reachable downstream from a specific node via BFS.
   * Follows outgoing edges (source -> target) to find all reachable output points.
   * @param nodeId - The starting node ID
   * @param useCaseId - Optional use case ID to scope results to that use case's nodes
   * @returns Sorted array of downstream output point NodeData
   */
  function getDownstreamOutputPoints(nodeId: string, useCaseId?: string): NodeData[] {
    if (!graph.value?.elements) return []

    const adjacency = adjacencyMap.value

    // BFS to find all reachable nodes
    const visited = new Set<string>()
    const queue = [nodeId]
    visited.add(nodeId)

    while (queue.length > 0) {
      const current = queue.shift()!
      const targets = adjacency.get(current) ?? []
      for (const target of targets) {
        if (!visited.has(target)) {
          visited.add(target)
          queue.push(target)
        }
      }
    }

    // When useCaseId provided, scope results to that use case's nodes
    let scopeNodeIds: Set<string> | null = null
    if (useCaseId && graph.value.useCases) {
      const useCase = graph.value.useCases.find(uc => uc.id === useCaseId)
      if (useCase) {
        scopeNodeIds = new Set(useCase.nodeIds)
      }
    }

    // Collect output points from reachable set (excluding the start node itself)
    const nodeMap = new Map(graph.value.elements.nodes.map(n => [n.data.id, n.data]))
    const outputPoints: NodeData[] = []
    for (const reachableId of visited) {
      if (reachableId === nodeId) continue
      if (scopeNodeIds && !scopeNodeIds.has(reachableId)) continue
      const data = nodeMap.get(reachableId)
      if (data?.outputPoint === true) {
        outputPoints.push({ ...data, label: data.label || data.id })
      }
    }

    return outputPoints.sort((a, b) => a.label.localeCompare(b.label))
  }

  sharedState = {
    outputPointsForActiveUseCase,
    outputPointCount,
    getOutputPointsForUseCase,
    getDownstreamOutputPoints
  }

  return sharedState
}

/**
 * Reset output points state - useful for testing
 * @internal
 */
export function _resetOutputPointsState(): void {
  sharedState = null
}
