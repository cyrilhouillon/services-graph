/**
 * Tests for useDependencyTree composable
 * Story 3.4: Bidirectional graph exploration
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { nextTick } from 'vue'
import {
  useDependencyTree,
  _resetDependencyTreeState
} from '../useDependencyTree'
import { _resetFilterState, useFilters } from '../useFilters'
import { _resetGraphState } from '../useGraph'
import type { Graph, UseCaseData, Node, Edge } from '@/types'

// Mock useGraph to provide controlled graph data
vi.mock('../useGraph', async () => {
  const { ref } = await import('vue')
  const graphRef = ref<Graph | null>(null)
  return {
    useGraph: () => ({
      graph: graphRef,
      loading: ref(false),
      error: ref(null),
      refresh: vi.fn()
    }),
    _resetGraphState: () => {
      graphRef.value = null
    },
    _setTestGraph: (graph: Graph | null) => {
      graphRef.value = graph
    }
  }
})

// Helper to get the mock function for setting test graph
async function setTestGraph(graph: Graph | null): Promise<void> {
  const { _setTestGraph } = await import('../useGraph') as { _setTestGraph: (g: Graph | null) => void }
  _setTestGraph(graph)
  await nextTick()
}

// Helper to create test graph data
function createTestGraph(options: {
  nodes: Array<{ id: string; label: string; useCases?: string[]; type?: string }>
  edges: Array<{ source: string; target: string }>
  useCases?: UseCaseData[]
}): Graph {
  const nodes: Node[] = options.nodes.map(n => ({
    data: {
      id: n.id,
      label: n.label,
      useCases: n.useCases,
      type: n.type as 'ENTRY_POINT' | 'METHOD' | undefined
    }
  }))

  const edges: Edge[] = options.edges.map((e, i) => ({
    data: {
      id: `e${i}`,
      source: e.source,
      target: e.target
    }
  }))

  return {
    elements: { nodes, edges },
    useCases: options.useCases ?? []
  }
}

describe('useDependencyTree', () => {
  beforeEach(async () => {
    _resetDependencyTreeState()
    _resetFilterState()
    const { _resetGraphState: reset } = await import('../useGraph')
    reset()
  })

  it('should_return_empty_maps_when_no_filter_active', async () => {
    await setTestGraph(createTestGraph({
      nodes: [{ id: 'n1', label: 'Node1' }],
      edges: []
    }))

    const { childrenMap, parentsMap, depthMap } = useDependencyTree()

    // Maps should be populated from graph edges, but depthMap needs filter
    expect(depthMap.value.size).toBe(0) // No filter = no depth calculation
  })

  it('should_build_children_map_from_edges', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'a', label: 'A' },
        { id: 'b', label: 'B' },
        { id: 'c', label: 'C' }
      ],
      edges: [
        { source: 'a', target: 'b' },
        { source: 'a', target: 'c' }
      ]
    }))

    const { childrenMap } = useDependencyTree()

    expect(childrenMap.value.get('a')).toContain('b')
    expect(childrenMap.value.get('a')).toContain('c')
    expect(childrenMap.value.get('b')).toBeUndefined()
  })

  it('should_build_parents_map_from_edges', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'a', label: 'A' },
        { id: 'b', label: 'B' },
        { id: 'c', label: 'C' }
      ],
      edges: [
        { source: 'a', target: 'b' },
        { source: 'a', target: 'c' }
      ]
    }))

    const { parentsMap } = useDependencyTree()

    expect(parentsMap.value.get('b')).toContain('a')
    expect(parentsMap.value.get('c')).toContain('a')
    expect(parentsMap.value.get('a')).toBeUndefined()
  })

  it('should_calculate_depth_when_filter_active', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] },
        { id: 'child2', label: 'Child2', useCases: ['TestUC'] }
      ],
      edges: [
        { source: 'entry', target: 'child1' },
        { source: 'child1', target: 'child2' }
      ],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1', 'child2'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { depthMap, getDepth, maxDepth } = useDependencyTree()

    expect(depthMap.value.size).toBe(3)
    expect(getDepth('entry')).toBe(0)
    expect(getDepth('child1')).toBe(1)
    expect(getDepth('child2')).toBe(2)
    expect(maxDepth.value).toBe(2)
  })

  it('should_handle_circular_references_without_infinite_loop', async () => {
    // entry -> child1 -> child2 -> entry (circular)
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] },
        { id: 'child2', label: 'Child2', useCases: ['TestUC'] }
      ],
      edges: [
        { source: 'entry', target: 'child1' },
        { source: 'child1', target: 'child2' },
        { source: 'child2', target: 'entry' }
      ],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1', 'child2'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { depthMap, getDepth } = useDependencyTree()

    // Should complete without infinite loop
    expect(depthMap.value.size).toBe(3)
    expect(getDepth('entry')).toBe(0)
  })

  it('should_return_correct_max_depth', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] },
        { id: 'child2', label: 'Child2', useCases: ['TestUC'] }
      ],
      edges: [
        { source: 'entry', target: 'child1' },
        { source: 'child1', target: 'child2' }
      ],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1', 'child2'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { maxDepth } = useDependencyTree()

    expect(maxDepth.value).toBe(2)
  })

  it('should_check_hasChildren_correctly', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'parent', label: 'Parent' },
        { id: 'child', label: 'Child' }
      ],
      edges: [{ source: 'parent', target: 'child' }]
    }))

    const { hasChildren } = useDependencyTree()

    expect(hasChildren('parent')).toBe(true)
    expect(hasChildren('child')).toBe(false)
  })

  it('should_check_hasParents_correctly', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'parent', label: 'Parent' },
        { id: 'child', label: 'Child' }
      ],
      edges: [{ source: 'parent', target: 'child' }]
    }))

    const { hasParents } = useDependencyTree()

    expect(hasParents('parent')).toBe(false)
    expect(hasParents('child')).toBe(true)
  })

  it('should_toggle_children_expanded', async () => {
    await setTestGraph(createTestGraph({
      nodes: [{ id: 'n1', label: 'Node1' }],
      edges: []
    }))

    const { childrenExpanded, toggleChildrenExpanded, areChildrenExpanded } = useDependencyTree()

    expect(areChildrenExpanded('n1')).toBe(false)

    toggleChildrenExpanded('n1')
    expect(areChildrenExpanded('n1')).toBe(true)
    expect(childrenExpanded.value.has('n1')).toBe(true)

    toggleChildrenExpanded('n1')
    expect(areChildrenExpanded('n1')).toBe(false)
  })

  it('should_toggle_parents_expanded', async () => {
    await setTestGraph(createTestGraph({
      nodes: [{ id: 'n1', label: 'Node1' }],
      edges: []
    }))

    const { parentsExpanded, toggleParentsExpanded, areParentsExpanded } = useDependencyTree()

    expect(areParentsExpanded('n1')).toBe(false)

    toggleParentsExpanded('n1')
    expect(areParentsExpanded('n1')).toBe(true)
    expect(parentsExpanded.value.has('n1')).toBe(true)

    toggleParentsExpanded('n1')
    expect(areParentsExpanded('n1')).toBe(false)
  })

  it('should_make_entry_point_always_visible', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] }
      ],
      edges: [{ source: 'entry', target: 'child1' }],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { isNodeVisible } = useDependencyTree()

    // Entry point is always visible
    expect(isNodeVisible('entry')).toBe(true)
  })

  it('should_show_children_when_parent_expanded', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] }
      ],
      edges: [{ source: 'entry', target: 'child1' }],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { isNodeVisible, toggleChildrenExpanded } = useDependencyTree()

    // Initially child1 is visible because entry's children are auto-expanded
    expect(isNodeVisible('child1')).toBe(true)

    // Toggle off entry's children
    toggleChildrenExpanded('entry')

    // Child should no longer be visible
    expect(isNodeVisible('child1')).toBe(false)

    // Toggle back on
    toggleChildrenExpanded('entry')
    expect(isNodeVisible('child1')).toBe(true)
  })

  it('should_show_parents_when_child_expands_parents', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'parent', label: 'Parent', useCases: ['TestUC'] },
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' }
      ],
      edges: [{ source: 'parent', target: 'entry' }],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['parent', 'entry'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { isNodeVisible, toggleParentsExpanded } = useDependencyTree()

    // Parent is not visible initially (only entry and its children are expanded)
    expect(isNodeVisible('parent')).toBe(false)

    // Expand entry's parents
    toggleParentsExpanded('entry')

    // Now parent should be visible
    expect(isNodeVisible('parent')).toBe(true)
  })

  it('should_respect_depth_limit', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] },
        { id: 'child2', label: 'Child2', useCases: ['TestUC'] }
      ],
      edges: [
        { source: 'entry', target: 'child1' },
        { source: 'child1', target: 'child2' }
      ],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1', 'child2'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { isNodeVisible, setDepthLimit, expandAllChildren } = useDependencyTree()

    // Expand all children first
    expandAllChildren()

    // All visible initially
    expect(isNodeVisible('entry')).toBe(true)
    expect(isNodeVisible('child1')).toBe(true)
    expect(isNodeVisible('child2')).toBe(true)

    // Set depth limit to 1
    setDepthLimit(1)

    // child2 (depth 2) should be hidden
    expect(isNodeVisible('entry')).toBe(true)
    expect(isNodeVisible('child1')).toBe(true)
    expect(isNodeVisible('child2')).toBe(false)
  })

  it('should_reset_state_when_filter_changes', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry1', label: 'Entry1', useCases: ['UC1'], type: 'ENTRY_POINT' },
        { id: 'entry2', label: 'Entry2', useCases: ['UC2'], type: 'ENTRY_POINT' }
      ],
      edges: [],
      useCases: [
        { id: 'UC1', name: 'UC1', entryPointId: 'entry1', nodeIds: ['entry1'] },
        { id: 'UC2', name: 'UC2', entryPointId: 'entry2', nodeIds: ['entry2'] }
      ]
    }))

    const { setFilter } = useFilters()
    setFilter('UC1')
    await nextTick()

    const { depthLimit, childrenExpanded, parentsExpanded, setDepthLimit, toggleParentsExpanded } = useDependencyTree()

    // Set some state
    setDepthLimit(5)
    toggleParentsExpanded('entry1')

    expect(depthLimit.value).toBe(5)
    expect(parentsExpanded.value.has('entry1')).toBe(true)

    // Change filter
    setFilter('UC2')
    await nextTick()

    // State should be reset
    expect(depthLimit.value).toBeNull()
    expect(parentsExpanded.value.size).toBe(0)
    // childrenExpanded should have entry2 (auto-expanded)
    expect(childrenExpanded.value.has('entry2')).toBe(true)
  })

  it('should_share_state_between_instances', async () => {
    await setTestGraph(createTestGraph({
      nodes: [{ id: 'n1', label: 'Node1' }],
      edges: []
    }))

    const instance1 = useDependencyTree()
    const instance2 = useDependencyTree()

    instance1.setDepthLimit(3)

    expect(instance2.depthLimit.value).toBe(3)
  })

  it('should_expand_all_children', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] }
      ],
      edges: [{ source: 'entry', target: 'child1' }],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { childrenExpanded, expandAllChildren, collapseAll } = useDependencyTree()

    // Collapse first
    collapseAll()

    // Only entry should be expanded (from collapseAll behavior)
    expect(childrenExpanded.value.size).toBe(1)

    // Expand all
    expandAllChildren()

    // Both entry (has children) should be expanded
    expect(childrenExpanded.value.has('entry')).toBe(true)
  })

  it('should_collapse_all', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] }
      ],
      edges: [{ source: 'entry', target: 'child1' }],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { childrenExpanded, parentsExpanded, expandAllChildren, toggleParentsExpanded, collapseAll } = useDependencyTree()

    expandAllChildren()
    toggleParentsExpanded('child1')

    expect(childrenExpanded.value.size).toBeGreaterThan(0)
    expect(parentsExpanded.value.size).toBe(1)

    collapseAll()

    // Only entry should remain in childrenExpanded
    expect(childrenExpanded.value.size).toBe(1)
    expect(childrenExpanded.value.has('entry')).toBe(true)
    expect(parentsExpanded.value.size).toBe(0)
  })

  it('should_calculate_minimum_depth_for_node_with_multiple_paths', async () => {
    // entry -> child1 -> grandchild
    // entry -> grandchild (shorter path)
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' },
        { id: 'child1', label: 'Child1', useCases: ['TestUC'] },
        { id: 'grandchild', label: 'Grandchild', useCases: ['TestUC'] }
      ],
      edges: [
        { source: 'entry', target: 'child1' },
        { source: 'child1', target: 'grandchild' },
        { source: 'entry', target: 'grandchild' }
      ],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry', 'child1', 'grandchild'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await nextTick()

    const { getDepth } = useDependencyTree()

    // BFS ensures minimum depth
    expect(getDepth('grandchild')).toBe(1)
  })
})
