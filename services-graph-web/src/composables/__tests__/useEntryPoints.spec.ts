/**
 * Tests for useEntryPoints composable
 * Story 3.3: Show Non-Annotated Entry Points (Todo List)
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { useEntryPoints, _resetEntryPointsState } from '../useEntryPoints'
import { _resetGraphState } from '../useGraph'
import type { Graph, Node } from '@/types'

// Mock useGraph to control graph state in tests
vi.mock('../useGraph', async () => {
  const actual = await vi.importActual('../useGraph')
  const { ref } = await import('vue')

  let mockGraph = ref<Graph | null>(null)

  return {
    ...actual,
    useGraph: () => ({
      graph: mockGraph,
      loading: ref(false),
      error: ref(null),
      refresh: vi.fn()
    }),
    _setMockGraph: (graph: Graph | null) => {
      mockGraph.value = graph
    },
    _resetGraphState: () => {
      mockGraph.value = null
    }
  }
})

// Import the mock setter after mocking
const { _setMockGraph } = await import('../useGraph') as unknown as {
  _setMockGraph: (graph: Graph | null) => void
}

describe('useEntryPoints', () => {
  beforeEach(() => {
    _resetEntryPointsState()
    _resetGraphState()
  })

  it('should_return_empty_array_when_no_graph', () => {
    _setMockGraph(null)

    const { allEntryPoints, nonAnnotatedEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value).toEqual([])
    expect(nonAnnotatedEntryPoints.value).toEqual([])
  })

  it('should_return_empty_array_when_graph_has_no_nodes', () => {
    const emptyGraph: Graph = {
      elements: { nodes: [], edges: [] },
      useCases: []
    }
    _setMockGraph(emptyGraph)

    const { allEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value).toEqual([])
  })

  it('should_return_empty_array_when_no_entry_points', () => {
    const graphWithNoEntryPoints: Graph = {
      elements: {
        nodes: [
          { data: { id: 'node1', label: 'Node1', type: 'METHOD' } },
          { data: { id: 'node2', label: 'Node2', type: 'METHOD' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graphWithNoEntryPoints)

    const { allEntryPoints, hasEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value).toEqual([])
    expect(hasEntryPoints.value).toBe(false)
  })

  it('should_detect_entry_points_when_nodes_have_type', () => {
    const graphWithEntryPoints: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'EntryPoint1', type: 'ENTRY_POINT', className: 'com.example.Controller', methodName: 'handle' } },
          { data: { id: 'node1', label: 'Node1', type: 'METHOD' } },
          { data: { id: 'ep2', label: 'EntryPoint2', type: 'ENTRY_POINT', className: 'com.example.Listener', methodName: 'onMessage' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graphWithEntryPoints)

    const { allEntryPoints, hasEntryPoints } = useEntryPoints()

    expect(hasEntryPoints.value).toBe(true)
    expect(allEntryPoints.value).toHaveLength(2)
    expect(allEntryPoints.value.map(ep => ep.nodeId)).toContain('ep1')
    expect(allEntryPoints.value.map(ep => ep.nodeId)).toContain('ep2')
  })

  it('should_separate_annotated_from_non_annotated', () => {
    const graphWithMixedEntryPoints: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'AnnotatedEP', type: 'ENTRY_POINT', useCases: ['OrderCreation'] } },
          { data: { id: 'ep2', label: 'NonAnnotatedEP', type: 'ENTRY_POINT', useCases: [] } },
          { data: { id: 'ep3', label: 'AnotherNonAnnotated', type: 'ENTRY_POINT' } }
        ],
        edges: []
      },
      useCases: [{ id: 'OrderCreation', name: 'Order Creation', entryPointId: 'ep1', nodeIds: ['ep1'] }]
    }
    _setMockGraph(graphWithMixedEntryPoints)

    const { annotatedEntryPoints, nonAnnotatedEntryPoints } = useEntryPoints()

    expect(annotatedEntryPoints.value).toHaveLength(1)
    expect(annotatedEntryPoints.value[0].nodeId).toBe('ep1')
    expect(annotatedEntryPoints.value[0].isAnnotated).toBe(true)

    expect(nonAnnotatedEntryPoints.value).toHaveLength(2)
    expect(nonAnnotatedEntryPoints.value.every(ep => !ep.isAnnotated)).toBe(true)
  })

  it('should_return_correct_count', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'EP1', type: 'ENTRY_POINT', useCases: ['UC1'] } },
          { data: { id: 'ep2', label: 'EP2', type: 'ENTRY_POINT' } },
          { data: { id: 'ep3', label: 'EP3', type: 'ENTRY_POINT' } },
          { data: { id: 'method1', label: 'Method1', type: 'METHOD' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const { nonAnnotatedCount, allEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value).toHaveLength(3)
    expect(nonAnnotatedCount.value).toBe(2)
  })

  it('should_return_all_annotated_true_when_all_have_use_cases', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'EP1', type: 'ENTRY_POINT', useCases: ['UC1'] } },
          { data: { id: 'ep2', label: 'EP2', type: 'ENTRY_POINT', useCases: ['UC2'] } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const { allAnnotated, nonAnnotatedCount } = useEntryPoints()

    expect(allAnnotated.value).toBe(true)
    expect(nonAnnotatedCount.value).toBe(0)
  })

  it('should_return_all_annotated_false_when_some_not_annotated', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'EP1', type: 'ENTRY_POINT', useCases: ['UC1'] } },
          { data: { id: 'ep2', label: 'EP2', type: 'ENTRY_POINT' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const { allAnnotated } = useEntryPoints()

    expect(allAnnotated.value).toBe(false)
  })

  it('should_return_all_annotated_false_when_no_entry_points', () => {
    const graph: Graph = {
      elements: { nodes: [], edges: [] },
      useCases: []
    }
    _setMockGraph(graph)

    const { allAnnotated, hasEntryPoints } = useEntryPoints()

    // No entry points means not "all annotated" (nothing to annotate)
    expect(hasEntryPoints.value).toBe(false)
    expect(allAnnotated.value).toBe(false)
  })

  it('should_extract_class_and_method_names', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          {
            data: {
              id: 'com.example.OrderController.create(Lcom/example/Order;)V',
              label: 'OrderController.create(Order)',
              type: 'ENTRY_POINT',
              className: 'com.example.OrderController',
              methodName: 'create'
            }
          }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const { allEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value).toHaveLength(1)
    expect(allEntryPoints.value[0].className).toBe('com.example.OrderController')
    expect(allEntryPoints.value[0].methodName).toBe('create')
    expect(allEntryPoints.value[0].label).toBe('OrderController.create(Order)')
  })

  it('should_sort_entry_points_alphabetically_by_label', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep3', label: 'ZetaController.process', type: 'ENTRY_POINT' } },
          { data: { id: 'ep1', label: 'AlphaController.handle', type: 'ENTRY_POINT' } },
          { data: { id: 'ep2', label: 'BetaListener.onEvent', type: 'ENTRY_POINT' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const { allEntryPoints } = useEntryPoints()

    expect(allEntryPoints.value[0].label).toBe('AlphaController.handle')
    expect(allEntryPoints.value[1].label).toBe('BetaListener.onEvent')
    expect(allEntryPoints.value[2].label).toBe('ZetaController.process')
  })

  it('should_use_singleton_pattern_for_shared_state', () => {
    const graph: Graph = {
      elements: {
        nodes: [
          { data: { id: 'ep1', label: 'EP1', type: 'ENTRY_POINT' } }
        ],
        edges: []
      },
      useCases: []
    }
    _setMockGraph(graph)

    const result1 = useEntryPoints()
    const result2 = useEntryPoints()

    // All computed refs should be the same instance across calls
    expect(result1.allEntryPoints).toBe(result2.allEntryPoints)
    expect(result1.nonAnnotatedEntryPoints).toBe(result2.nonAnnotatedEntryPoints)
    expect(result1.annotatedEntryPoints).toBe(result2.annotatedEntryPoints)
    expect(result1.nonAnnotatedCount).toBe(result2.nonAnnotatedCount)
    expect(result1.allAnnotated).toBe(result2.allAnnotated)
    expect(result1.hasEntryPoints).toBe(result2.hasEntryPoints)
  })
})
