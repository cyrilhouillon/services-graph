/**
 * Composable for identifying and managing shared nodes between use cases
 * Story 3.5: Identify Shared Classes Between Use Cases
 *
 * Uses singleton pattern to share state across all components
 * that call useSharedNodes() - prevents duplicate calculations.
 *
 * Per ADR-019: Use composables pattern for state management
 */

import { ref, computed, type ComputedRef, type Ref } from 'vue'
import { useGraph } from './useGraph'

/**
 * Information about a node shared between multiple use cases
 */
export interface SharedNodeInfo {
  /** Unique node identifier */
  nodeId: string
  /** Full label (e.g., "com.example.OrderService.createOrder") */
  label: string
  /** Class name portion of the label */
  className: string
  /** Method name portion of the label */
  methodName: string
  /** List of use case IDs this node belongs to */
  useCases: string[]
  /** Number of use cases (convenience field) */
  useCaseCount: number
}

export interface UseSharedNodesReturn {
  /** Computed list of shared nodes, sorted by use case count descending */
  sharedNodes: ComputedRef<SharedNodeInfo[]>
  /** Computed count of shared nodes */
  sharedNodesCount: ComputedRef<number>
  /** Reactive state for "show shared only" filter */
  showSharedOnly: Ref<boolean>
  /** Check if a node is shared (belongs to 2+ use cases) */
  isSharedNode: (nodeId: string) => boolean
  /** Get the list of use case IDs for a node */
  getNodeUseCases: (nodeId: string) => string[]
  /** Toggle the showSharedOnly filter */
  toggleShowSharedOnly: () => void
  /** Set showSharedOnly to a specific value */
  setShowSharedOnly: (show: boolean) => void
}

// Singleton state
let sharedNodesState: UseSharedNodesReturn | null = null
let sharedShowSharedOnly: Ref<boolean> | null = null
let sharedNodeUseCasesMap: ComputedRef<Map<string, string[]>> | null = null
let sharedSharedNodes: ComputedRef<SharedNodeInfo[]> | null = null

/**
 * Identifies and manages shared nodes between use cases.
 * Uses singleton pattern - all components share the same computed state.
 *
 * A "shared node" is a node that belongs to 2 or more use cases,
 * indicating coupling between those use cases.
 *
 * @returns Reactive state for shared nodes and filter controls
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useSharedNodes } from '@/composables/useSharedNodes'
 * const { sharedNodes, isSharedNode, toggleShowSharedOnly } = useSharedNodes()
 *
 * // Check if a node is shared
 * if (isSharedNode('nodeId')) {
 *   console.log('This node is shared between use cases')
 * }
 * </script>
 * ```
 */
export function useSharedNodes(): UseSharedNodesReturn {
  // Return existing singleton if already created
  if (sharedNodesState) {
    return sharedNodesState
  }

  const { graph } = useGraph()

  // Create singleton refs and computed
  sharedShowSharedOnly = ref(false)

  // Map: nodeId -> list of use case IDs that include this node
  // Uses node.data.useCases which is populated by the backend
  sharedNodeUseCasesMap = computed<Map<string, string[]>>(() => {
    const map = new Map<string, string[]>()

    if (!graph.value?.elements?.nodes) {
      return map
    }

    for (const node of graph.value.elements.nodes) {
      const useCases = node.data.useCases
      if (useCases && useCases.length > 0) {
        map.set(node.data.id, [...useCases])
      }
    }

    return map
  })

  // Compute shared nodes: nodes appearing in 2+ use cases
  sharedSharedNodes = computed<SharedNodeInfo[]>(() => {
    if (!graph.value?.elements?.nodes) {
      return []
    }

    const result: SharedNodeInfo[] = []

    for (const node of graph.value.elements.nodes) {
      const useCases = node.data.useCases

      // Only include nodes in 2+ use cases
      if (!useCases || useCases.length < 2) {
        continue
      }

      const label = node.data.label || node.data.id
      // Parse className.methodName from label
      const lastDot = label.lastIndexOf('.')
      const className = lastDot > 0 ? label.substring(0, lastDot) : label
      const methodName = lastDot > 0 ? label.substring(lastDot + 1) : label

      result.push({
        nodeId: node.data.id,
        label,
        className,
        methodName,
        useCases: [...useCases],
        useCaseCount: useCases.length
      })
    }

    // Sort by use case count descending, then by label alphabetically
    return result.sort((a, b) => {
      if (b.useCaseCount !== a.useCaseCount) {
        return b.useCaseCount - a.useCaseCount
      }
      return a.label.localeCompare(b.label)
    })
  })

  const sharedNodesCount = computed(() => sharedSharedNodes!.value.length)

  /**
   * Check if a node is shared (belongs to 2+ use cases)
   * @param nodeId - The node ID to check
   * @returns true if the node is shared, false otherwise
   */
  function isSharedNode(nodeId: string): boolean {
    const useCases = sharedNodeUseCasesMap!.value.get(nodeId)
    return useCases !== undefined && useCases.length >= 2
  }

  /**
   * Get the list of use case IDs for a node
   * @param nodeId - The node ID to look up
   * @returns Array of use case IDs, or empty array if none
   */
  function getNodeUseCases(nodeId: string): string[] {
    return sharedNodeUseCasesMap!.value.get(nodeId) ?? []
  }

  /**
   * Toggle the showSharedOnly filter
   */
  function toggleShowSharedOnly(): void {
    sharedShowSharedOnly!.value = !sharedShowSharedOnly!.value
  }

  /**
   * Set showSharedOnly to a specific value
   * @param show - Whether to show shared nodes only
   */
  function setShowSharedOnly(show: boolean): void {
    sharedShowSharedOnly!.value = show
  }

  // Build singleton state object
  sharedNodesState = {
    sharedNodes: sharedSharedNodes,
    sharedNodesCount,
    showSharedOnly: sharedShowSharedOnly,
    isSharedNode,
    getNodeUseCases,
    toggleShowSharedOnly,
    setShowSharedOnly
  }

  return sharedNodesState
}

/**
 * Reset shared nodes state - useful for testing
 * @internal
 */
export function _resetSharedNodesState(): void {
  if (sharedShowSharedOnly) {
    sharedShowSharedOnly.value = false
  }
  sharedNodesState = null
  sharedShowSharedOnly = null
  sharedNodeUseCasesMap = null
  sharedSharedNodes = null
}
