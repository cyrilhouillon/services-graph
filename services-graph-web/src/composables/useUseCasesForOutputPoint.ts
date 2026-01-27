/**
 * Composable for identifying use cases that reach a specific output point
 * Story 4.6: Show Use Cases per Output Point
 *
 * Given a selected output point node, computes which use cases contain
 * that node in their nodeIds — i.e., which functional domains depend
 * on that external service.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { computed, type ComputedRef, type Ref } from 'vue'
import { useGraph } from './useGraph'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'

export interface OutputPointUseCaseInfo {
  id: string
  name: string
  color: string
}

export interface UseUseCasesForOutputPointReturn {
  /** Use cases that contain the selected output point in their nodeIds */
  useCasesForOutputPoint: ComputedRef<OutputPointUseCaseInfo[]>
  /** Count of use cases for the selected output point */
  useCaseCountForOutputPoint: ComputedRef<number>
  /** Get use cases containing a specific node (by nodeId) */
  useCasesForNode: (nodeId: string) => OutputPointUseCaseInfo[]
}

/**
 * Provides reactive access to use cases for an output point node.
 *
 * Accepts a reactive ref to the selected node. When the selected node
 * is an output point, computes which use cases in graph.useCases
 * contain this node's ID in their nodeIds array.
 *
 * @param selectedNode - Reactive ref to the currently selected node
 * @returns Reactive computed use case collections and count
 */
export function useUseCasesForOutputPoint(
  selectedNode: Ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>
): UseUseCasesForOutputPointReturn {
  const { graph } = useGraph()

  function getUseCaseColor(useCaseId: string): string {
    if (!graph.value?.useCases) return UNASSIGNED_COLOR
    const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
    if (index === -1) return UNASSIGNED_COLOR
    return useCaseColors[index % useCaseColors.length]
  }

  /**
   * Get use cases that contain a specific node in their nodeIds.
   * General-purpose lookup by nodeId — iterates use case nodeIds arrays.
   * @param nodeId - The node ID to look up
   * @returns Sorted array of use case info
   */
  function useCasesForNode(nodeId: string): OutputPointUseCaseInfo[] {
    if (!graph.value?.useCases) return []
    return graph.value.useCases
      .filter(uc => uc.nodeIds.includes(nodeId))
      .map(uc => ({
        id: uc.id,
        name: uc.name || uc.id,
        color: getUseCaseColor(uc.id)
      }))
      .sort((a, b) => a.name.localeCompare(b.name))
  }

  const useCasesForOutputPoint = computed<OutputPointUseCaseInfo[]>(() => {
    const node = selectedNode.value
    if (!node || !node.outputPoint) return []
    if (!graph.value?.useCases) return []

    // Use node.useCases for O(U) lookup instead of iterating all nodeIds arrays
    const nodeUseCaseIds = node.useCases
    if (!nodeUseCaseIds || nodeUseCaseIds.length === 0) return []

    const nodeUcSet = new Set(nodeUseCaseIds)
    return graph.value.useCases
      .filter(uc => nodeUcSet.has(uc.id))
      .map(uc => ({
        id: uc.id,
        name: uc.name || uc.id,
        color: getUseCaseColor(uc.id)
      }))
      .sort((a, b) => a.name.localeCompare(b.name))
  })

  const useCaseCountForOutputPoint = computed<number>(() => useCasesForOutputPoint.value.length)

  return { useCasesForOutputPoint, useCaseCountForOutputPoint, useCasesForNode }
}

/**
 * Reset state - useful for testing
 * @internal
 */
export function _resetUseCasesForOutputPointState(): void {
  // No singleton state to reset - composable creates fresh state per call
  // This function exists for API consistency with other composables
}
