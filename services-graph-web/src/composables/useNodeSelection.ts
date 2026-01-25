/**
 * Composable for managing node selection across components
 * Story 3.3: Show Non-Annotated Entry Points (Todo List)
 *
 * Provides a shared reactive state for selecting and focusing on graph nodes.
 * Components can request a node to be selected, and GraphView will handle
 * the actual selection and centering via Cytoscape.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { ref, type Ref } from 'vue'

/**
 * Represents a pending node selection request
 */
export interface NodeSelectionRequest {
  /** The node ID to select */
  nodeId: string
  /** Whether to center the view on the node (default: true) */
  center?: boolean
  /** Timestamp to ensure reactivity on repeated selections */
  timestamp: number
}

// Shared state - singleton pattern
const pendingSelection: Ref<NodeSelectionRequest | null> = ref(null)

export interface UseNodeSelectionReturn {
  /** Pending selection request to be handled by GraphView */
  pendingSelection: Ref<NodeSelectionRequest | null>
  /** Request a node to be selected and optionally centered */
  selectNode: (nodeId: string, center?: boolean) => void
  /** Clear the pending selection (called by GraphView after handling) */
  clearPendingSelection: () => void
}

/**
 * Provides shared node selection state and methods.
 *
 * @returns Reactive pending selection and control methods
 *
 * @example
 * ```vue
 * // In sidebar component:
 * <script setup lang="ts">
 * import { useNodeSelection } from '@/composables/useNodeSelection'
 * const { selectNode } = useNodeSelection()
 *
 * function handleEntryPointClick(nodeId: string) {
 *   selectNode(nodeId, true) // Select and center
 * }
 * </script>
 *
 * // In GraphView component:
 * <script setup lang="ts">
 * import { useNodeSelection } from '@/composables/useNodeSelection'
 * import { watch } from 'vue'
 *
 * const { pendingSelection, clearPendingSelection } = useNodeSelection()
 *
 * watch(pendingSelection, (request) => {
 *   if (request && cy) {
 *     const node = cy.$id(request.nodeId)
 *     if (node.length > 0) {
 *       node.select()
 *       if (request.center) cy.center(node)
 *     }
 *     clearPendingSelection()
 *   }
 * })
 * </script>
 * ```
 */
export function useNodeSelection(): UseNodeSelectionReturn {
  /**
   * Request a node to be selected and optionally centered
   * @param nodeId - The node ID to select
   * @param center - Whether to center the view on the node (default: true)
   */
  function selectNode(nodeId: string, center: boolean = true): void {
    pendingSelection.value = {
      nodeId,
      center,
      timestamp: Date.now()
    }
  }

  /**
   * Clear the pending selection after it has been handled
   */
  function clearPendingSelection(): void {
    pendingSelection.value = null
  }

  return {
    pendingSelection,
    selectNode,
    clearPendingSelection
  }
}

/**
 * Reset selection state - useful for testing
 * @internal
 */
export function _resetNodeSelectionState(): void {
  pendingSelection.value = null
}
