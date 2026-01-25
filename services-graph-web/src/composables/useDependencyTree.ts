/**
 * Composable for bidirectional graph exploration
 * Story 3.4: View Descendant Dependencies for a Use Case
 *
 * Allows exploring the graph in both directions:
 * - Expand children (downstream dependencies - who this node calls)
 * - Expand parents (upstream callers - who calls this node)
 *
 * Uses singleton pattern to share state across all components.
 */

import { ref, computed, watch, type Ref, type ComputedRef } from 'vue'
import { useGraph } from './useGraph'
import { useFilters } from './useFilters'

/**
 * Return type for useDependencyTree composable
 */
export interface UseDependencyTreeReturn {
  /** Set of node IDs whose children are currently shown */
  childrenExpanded: Ref<Set<string>>
  /** Set of node IDs whose parents are currently shown */
  parentsExpanded: Ref<Set<string>>
  /** Map of nodeId -> direct children (outgoing edges: who this node calls) */
  childrenMap: ComputedRef<Map<string, string[]>>
  /** Map of nodeId -> direct parents (incoming edges: who calls this node) */
  parentsMap: ComputedRef<Map<string, string[]>>
  /** Current depth limit (null = no limit) */
  depthLimit: Ref<number | null>
  /** Maximum depth from entry point */
  maxDepth: ComputedRef<number>
  /** Map of nodeId -> depth from entry point */
  depthMap: ComputedRef<Map<string, number>>
  /** Toggle children visibility for a node */
  toggleChildrenExpanded: (nodeId: string) => void
  /** Toggle parents visibility for a node */
  toggleParentsExpanded: (nodeId: string) => void
  /** Check if a node has children (outgoing edges) */
  hasChildren: (nodeId: string) => boolean
  /** Check if a node has parents (incoming edges) */
  hasParents: (nodeId: string) => boolean
  /** Check if a node's children are currently expanded */
  areChildrenExpanded: (nodeId: string) => boolean
  /** Check if a node's parents are currently expanded */
  areParentsExpanded: (nodeId: string) => boolean
  /** Check if a node should be visible */
  isNodeVisible: (nodeId: string) => boolean
  /** Get depth for a node from entry point */
  getDepth: (nodeId: string) => number | undefined
  /** Set depth limit */
  setDepthLimit: (depth: number | null) => void
  /** Expand all children from entry point */
  expandAllChildren: () => void
  /** Collapse all (reset to only entry point visible) */
  collapseAll: () => void
}

// Singleton state - shared across all components
let treeState: {
  childrenExpanded: Ref<Set<string>>
  parentsExpanded: Ref<Set<string>>
  depthLimit: Ref<number | null>
  watchRegistered: boolean
} | null = null

/**
 * Manages bidirectional graph exploration for the currently filtered use case.
 * Uses singleton pattern - all components share the same state.
 */
export function useDependencyTree(): UseDependencyTreeReturn {
  const { graph } = useGraph()
  const { activeUseCaseFilter } = useFilters()

  // Initialize singleton state if not exists
  if (!treeState) {
    treeState = {
      childrenExpanded: ref<Set<string>>(new Set()),
      parentsExpanded: ref<Set<string>>(new Set()),
      depthLimit: ref<number | null>(null),
      watchRegistered: false
    }
  }

  /**
   * Get entry point ID for current filter
   * Falls back to first nodeId if entryPointId is not specified
   */
  const entryPointId = computed<string | null>(() => {
    const filterId = activeUseCaseFilter.value
    if (!filterId || !graph.value?.useCases) return null

    const useCase = graph.value.useCases.find(uc => uc.id === filterId)
    if (!useCase) return null

    // Use explicit entryPointId if available
    if (useCase.entryPointId) return useCase.entryPointId

    // Fallback: find first node with type ENTRY_POINT in nodeIds
    if (useCase.nodeIds?.length && graph.value.elements?.nodes) {
      const entryNode = graph.value.elements.nodes.find(
        n => useCase.nodeIds.includes(n.data.id) && n.data.type === 'ENTRY_POINT'
      )
      if (entryNode) return entryNode.data.id
    }

    // Last fallback: use first nodeId
    return useCase.nodeIds?.[0] || null
  })

  /**
   * Build children map (node -> who it calls)
   * Direction: source -> target (outgoing edges)
   */
  const childrenMap = computed<Map<string, string[]>>(() => {
    const map = new Map<string, string[]>()
    if (!graph.value?.elements?.edges) return map

    for (const edge of graph.value.elements.edges) {
      const source = edge.data.source
      const target = edge.data.target
      if (!map.has(source)) {
        map.set(source, [])
      }
      map.get(source)!.push(target)
    }
    return map
  })

  /**
   * Build parents map (node -> who calls it)
   * Direction: target -> source (incoming edges)
   */
  const parentsMap = computed<Map<string, string[]>>(() => {
    const map = new Map<string, string[]>()
    if (!graph.value?.elements?.edges) return map

    for (const edge of graph.value.elements.edges) {
      const source = edge.data.source
      const target = edge.data.target
      if (!map.has(target)) {
        map.set(target, [])
      }
      map.get(target)!.push(source)
    }
    return map
  })

  /**
   * Calculate depth from entry point using BFS
   */
  const depthMap = computed<Map<string, number>>(() => {
    const map = new Map<string, number>()
    const entry = entryPointId.value
    if (!entry) return map

    const visited = new Set<string>()
    const queue: Array<{ nodeId: string; depth: number }> = [{ nodeId: entry, depth: 0 }]

    while (queue.length > 0) {
      const { nodeId, depth } = queue.shift()!
      if (visited.has(nodeId)) continue
      visited.add(nodeId)
      map.set(nodeId, depth)

      const children = childrenMap.value.get(nodeId) ?? []
      for (const childId of children) {
        if (!visited.has(childId)) {
          queue.push({ nodeId: childId, depth: depth + 1 })
        }
      }
    }
    return map
  })

  /**
   * Maximum depth in the graph from entry point
   */
  const maxDepth = computed<number>(() => {
    let max = 0
    for (const depth of depthMap.value.values()) {
      if (depth > max) max = depth
    }
    return max
  })

  /**
   * Reset state when filter changes - only register watch once
   */
  if (!treeState.watchRegistered) {
    treeState.watchRegistered = true

    watch(activeUseCaseFilter, (newFilter, oldFilter) => {
      if (treeState) {
        // Only reset if actually changing (not initial mount)
        if (oldFilter !== undefined) {
          treeState.childrenExpanded.value = new Set()
          treeState.parentsExpanded.value = new Set()
          treeState.depthLimit.value = null
        }

        // Auto-expand entry point's children when filter is activated
        if (newFilter) {
          // entryPointId computed will handle the fallback logic
          const entry = entryPointId.value
          if (entry && treeState.childrenExpanded.value.size === 0) {
            treeState.childrenExpanded.value = new Set([entry])
          }
        }
      }
    }, { immediate: true })
  }

  /**
   * Check if node has children (outgoing edges)
   */
  function hasChildren(nodeId: string): boolean {
    const children = childrenMap.value.get(nodeId)
    return (children?.length ?? 0) > 0
  }

  /**
   * Check if node has parents (incoming edges)
   */
  function hasParents(nodeId: string): boolean {
    const parents = parentsMap.value.get(nodeId)
    return (parents?.length ?? 0) > 0
  }

  /**
   * Check if a node's children are expanded
   */
  function areChildrenExpanded(nodeId: string): boolean {
    return treeState?.childrenExpanded.value.has(nodeId) ?? false
  }

  /**
   * Check if a node's parents are expanded
   */
  function areParentsExpanded(nodeId: string): boolean {
    return treeState?.parentsExpanded.value.has(nodeId) ?? false
  }

  /**
   * Toggle children expanded state
   */
  function toggleChildrenExpanded(nodeId: string): void {
    if (!treeState) return
    const newSet = new Set(treeState.childrenExpanded.value)
    if (newSet.has(nodeId)) {
      newSet.delete(nodeId)
    } else {
      newSet.add(nodeId)
    }
    treeState.childrenExpanded.value = newSet
  }

  /**
   * Toggle parents expanded state
   */
  function toggleParentsExpanded(nodeId: string): void {
    if (!treeState) return
    const newSet = new Set(treeState.parentsExpanded.value)
    if (newSet.has(nodeId)) {
      newSet.delete(nodeId)
    } else {
      newSet.add(nodeId)
    }
    treeState.parentsExpanded.value = newSet
  }

  /**
   * Check if a node should be visible based on expansion state
   * Uses iterative approach to avoid stack overflow on cycles
   */
  function isNodeVisible(nodeId: string): boolean {
    if (!treeState || !activeUseCaseFilter.value) return true

    const entry = entryPointId.value

    // Entry point is always visible
    if (nodeId === entry) return true

    // Check depth limit first
    if (treeState.depthLimit.value !== null) {
      const depth = depthMap.value.get(nodeId)
      if (depth !== undefined && depth > treeState.depthLimit.value) {
        return false
      }
    }

    // Build set of all visible nodes iteratively
    const visibleNodes = new Set<string>()
    if (entry) visibleNodes.add(entry)

    let changed = true
    while (changed) {
      changed = false

      // Expand children of nodes that have children expanded
      for (const expandedId of treeState.childrenExpanded.value) {
        if (!visibleNodes.has(expandedId)) continue
        const children = childrenMap.value.get(expandedId) ?? []
        for (const childId of children) {
          if (!visibleNodes.has(childId)) {
            // Check depth limit
            if (treeState.depthLimit.value !== null) {
              const depth = depthMap.value.get(childId)
              if (depth !== undefined && depth > treeState.depthLimit.value) continue
            }
            visibleNodes.add(childId)
            changed = true
          }
        }
      }

      // Expand parents of nodes that have parents expanded
      for (const expandedId of treeState.parentsExpanded.value) {
        if (!visibleNodes.has(expandedId)) continue
        const parents = parentsMap.value.get(expandedId) ?? []
        for (const parentId of parents) {
          if (!visibleNodes.has(parentId)) {
            visibleNodes.add(parentId)
            changed = true
          }
        }
      }
    }

    return visibleNodes.has(nodeId)
  }

  /**
   * Get depth for a node
   */
  function getDepth(nodeId: string): number | undefined {
    return depthMap.value.get(nodeId)
  }

  /**
   * Set depth limit
   */
  function setDepthLimit(depth: number | null): void {
    if (treeState) {
      treeState.depthLimit.value = depth
    }
  }

  /**
   * Expand all children recursively from entry point
   */
  function expandAllChildren(): void {
    if (!treeState) return
    const allNodes = new Set<string>()
    for (const nodeId of depthMap.value.keys()) {
      if (hasChildren(nodeId)) {
        allNodes.add(nodeId)
      }
    }
    treeState.childrenExpanded.value = allNodes
  }

  /**
   * Collapse all - reset to only entry point visible
   */
  function collapseAll(): void {
    if (!treeState) return
    const entry = entryPointId.value
    treeState.childrenExpanded.value = entry ? new Set([entry]) : new Set()
    treeState.parentsExpanded.value = new Set()
  }

  return {
    childrenExpanded: treeState.childrenExpanded,
    parentsExpanded: treeState.parentsExpanded,
    childrenMap,
    parentsMap,
    depthLimit: treeState.depthLimit,
    maxDepth,
    depthMap,
    toggleChildrenExpanded,
    toggleParentsExpanded,
    hasChildren,
    hasParents,
    areChildrenExpanded,
    areParentsExpanded,
    isNodeVisible,
    getDepth,
    setDepthLimit,
    expandAllChildren,
    collapseAll
  }
}

/**
 * Reset dependency tree state - useful for testing
 * @internal
 */
export function _resetDependencyTreeState(): void {
  treeState = null
}
