/**
 * Tests for useSharedNodes composable
 * Story 3.5: Identify Shared Classes Between Use Cases
 *
 * Tests verify:
 * - Shared node identification (nodes in 2+ use cases)
 * - Sorting by use case count
 * - Helper functions (isSharedNode, getNodeUseCases)
 * - showSharedOnly toggle
 * - Singleton pattern
 * - Reset function
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { nextTick } from 'vue'
import {
  useSharedNodes,
  _resetSharedNodesState,
  type SharedNodeInfo
} from '../useSharedNodes'
import { _resetGraphState } from '../useGraph'
import type { Graph, Node } from '@/types'

// Mock useGraph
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
    _setGraphForTesting: (g: Graph | null) => {
      graphRef.value = g
    }
  }
})

// Helper to set graph data for testing
async function setTestGraph(graph: Graph | null): Promise<void> {
  const { _setGraphForTesting } = await import('../useGraph')
  _setGraphForTesting(graph)
  await nextTick()
}

// Helper to create a node with use cases
function createNode(id: string, label: string, useCases?: string[]): Node {
  return {
    data: {
      id,
      label,
      useCases
    }
  }
}

// Helper to create a basic graph with use cases
function createGraph(nodes: Node[], useCaseIds: string[] = []): Graph {
  return {
    elements: {
      nodes,
      edges: []
    },
    useCases: useCaseIds.map(id => ({
      id,
      name: id,
      nodeIds: []
    }))
  }
}

describe('useSharedNodes', () => {
  beforeEach(async () => {
    _resetSharedNodesState()
    _resetGraphState()
    await nextTick()
  })

  describe('sharedNodes computation', () => {
    it('should_return_empty_array_when_no_graph', async () => {
      await setTestGraph(null)

      const { sharedNodes, sharedNodesCount } = useSharedNodes()

      expect(sharedNodes.value).toEqual([])
      expect(sharedNodesCount.value).toBe(0)
    })

    it('should_return_empty_array_when_no_use_cases_on_nodes', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method1'),
        createNode('n2', 'ClassA.method2')
      ])
      await setTestGraph(graph)

      const { sharedNodes, sharedNodesCount } = useSharedNodes()

      expect(sharedNodes.value).toEqual([])
      expect(sharedNodesCount.value).toBe(0)
    })

    it('should_return_empty_array_when_no_shared_nodes', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method1', ['UC1']),
        createNode('n2', 'ClassA.method2', ['UC2']),
        createNode('n3', 'ClassB.method1', ['UC3'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value).toEqual([])
    })

    it('should_identify_nodes_in_exactly_two_use_cases', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method1', ['UC1', 'UC2']),
        createNode('n2', 'ClassB.method1', ['UC1'])
      ])
      await setTestGraph(graph)

      const { sharedNodes, sharedNodesCount } = useSharedNodes()

      expect(sharedNodesCount.value).toBe(1)
      expect(sharedNodes.value[0]).toMatchObject({
        nodeId: 'n1',
        label: 'ClassA.method1',
        className: 'ClassA',
        methodName: 'method1',
        useCaseCount: 2
      })
      expect(sharedNodes.value[0].useCases).toContain('UC1')
      expect(sharedNodes.value[0].useCases).toContain('UC2')
    })

    it('should_identify_nodes_in_three_or_more_use_cases', async () => {
      const graph = createGraph([
        createNode('n1', 'SharedService.process', ['UC1', 'UC2', 'UC3']),
        createNode('n2', 'AnotherService.call', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value.length).toBe(2)
      const tripleShared = sharedNodes.value.find(n => n.nodeId === 'n1')
      expect(tripleShared?.useCaseCount).toBe(3)
    })

    it('should_sort_by_use_case_count_descending', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method', ['UC1', 'UC2']),
        createNode('n2', 'ClassB.method', ['UC1', 'UC2', 'UC3', 'UC4']),
        createNode('n3', 'ClassC.method', ['UC1', 'UC2', 'UC3'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value.length).toBe(3)
      expect(sharedNodes.value[0].useCaseCount).toBe(4) // n2
      expect(sharedNodes.value[1].useCaseCount).toBe(3) // n3
      expect(sharedNodes.value[2].useCaseCount).toBe(2) // n1
    })

    it('should_sort_alphabetically_when_same_count', async () => {
      const graph = createGraph([
        createNode('n1', 'Zebra.method', ['UC1', 'UC2']),
        createNode('n2', 'Alpha.method', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value.length).toBe(2)
      expect(sharedNodes.value[0].label).toBe('Alpha.method')
      expect(sharedNodes.value[1].label).toBe('Zebra.method')
    })

    it('should_parse_className_and_methodName_from_label', async () => {
      const graph = createGraph([
        createNode('n1', 'com.example.OrderService.createOrder', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value[0].className).toBe('com.example.OrderService')
      expect(sharedNodes.value[0].methodName).toBe('createOrder')
    })

    it('should_handle_label_without_dot', async () => {
      const graph = createGraph([
        createNode('n1', 'TopLevelFunction', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { sharedNodes } = useSharedNodes()

      expect(sharedNodes.value[0].className).toBe('TopLevelFunction')
      expect(sharedNodes.value[0].methodName).toBe('TopLevelFunction')
    })
  })

  describe('isSharedNode function', () => {
    it('should_return_true_for_shared_node', async () => {
      const graph = createGraph([
        createNode('shared', 'ClassA.method', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { isSharedNode } = useSharedNodes()

      expect(isSharedNode('shared')).toBe(true)
    })

    it('should_return_false_for_single_uc_node', async () => {
      const graph = createGraph([
        createNode('single', 'ClassA.method', ['UC1'])
      ])
      await setTestGraph(graph)

      const { isSharedNode } = useSharedNodes()

      expect(isSharedNode('single')).toBe(false)
    })

    it('should_return_false_for_node_without_use_cases', async () => {
      const graph = createGraph([
        createNode('none', 'ClassA.method')
      ])
      await setTestGraph(graph)

      const { isSharedNode } = useSharedNodes()

      expect(isSharedNode('none')).toBe(false)
    })

    it('should_return_false_for_unknown_node', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { isSharedNode } = useSharedNodes()

      expect(isSharedNode('unknown')).toBe(false)
    })
  })

  describe('getNodeUseCases function', () => {
    it('should_return_correct_use_cases', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method', ['UC1', 'UC2', 'UC3'])
      ])
      await setTestGraph(graph)

      const { getNodeUseCases } = useSharedNodes()

      const useCases = getNodeUseCases('n1')
      expect(useCases).toHaveLength(3)
      expect(useCases).toContain('UC1')
      expect(useCases).toContain('UC2')
      expect(useCases).toContain('UC3')
    })

    it('should_return_empty_array_for_node_without_use_cases', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method')
      ])
      await setTestGraph(graph)

      const { getNodeUseCases } = useSharedNodes()

      expect(getNodeUseCases('n1')).toEqual([])
    })

    it('should_return_empty_array_for_unknown_node', async () => {
      const graph = createGraph([])
      await setTestGraph(graph)

      const { getNodeUseCases } = useSharedNodes()

      expect(getNodeUseCases('unknown')).toEqual([])
    })
  })

  describe('showSharedOnly toggle', () => {
    it('should_start_with_showSharedOnly_false', async () => {
      await setTestGraph(createGraph([]))

      const { showSharedOnly } = useSharedNodes()

      expect(showSharedOnly.value).toBe(false)
    })

    it('should_toggle_showSharedOnly_state', async () => {
      await setTestGraph(createGraph([]))

      const { showSharedOnly, toggleShowSharedOnly } = useSharedNodes()

      expect(showSharedOnly.value).toBe(false)
      toggleShowSharedOnly()
      expect(showSharedOnly.value).toBe(true)
      toggleShowSharedOnly()
      expect(showSharedOnly.value).toBe(false)
    })

    it('should_set_showSharedOnly_to_specific_value', async () => {
      await setTestGraph(createGraph([]))

      const { showSharedOnly, setShowSharedOnly } = useSharedNodes()

      setShowSharedOnly(true)
      expect(showSharedOnly.value).toBe(true)
      setShowSharedOnly(false)
      expect(showSharedOnly.value).toBe(false)
    })
  })

  describe('singleton pattern', () => {
    it('should_share_state_across_multiple_calls', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const instance1 = useSharedNodes()
      const instance2 = useSharedNodes()

      // Toggle in one instance
      instance1.toggleShowSharedOnly()

      // Should reflect in other instance
      expect(instance2.showSharedOnly.value).toBe(true)
    })
  })

  describe('reset function', () => {
    it('should_reset_state', async () => {
      const graph = createGraph([
        createNode('n1', 'ClassA.method', ['UC1', 'UC2'])
      ])
      await setTestGraph(graph)

      const { showSharedOnly, toggleShowSharedOnly } = useSharedNodes()
      toggleShowSharedOnly()
      expect(showSharedOnly.value).toBe(true)

      _resetSharedNodesState()
      const { showSharedOnly: newShowSharedOnly } = useSharedNodes()

      expect(newShowSharedOnly.value).toBe(false)
    })
  })
})
