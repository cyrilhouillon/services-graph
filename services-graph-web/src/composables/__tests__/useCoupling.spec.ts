/**
 * Tests for useCoupling composable
 * Story 3.2: Display Coupling Indicators Between Use Cases
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { useCoupling, _resetCouplingState, type CouplingData } from '../useCoupling'
import { _resetGraphState } from '../useGraph'
import type { Graph, UseCaseData, Node } from '@/types'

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

/**
 * Helper to create test graph with specified coupling scenarios
 */
function createTestGraph(options: {
  useCases: { id: string; name: string }[]
  nodes: { id: string; useCases: string[] }[]
}): Graph {
  const useCases: UseCaseData[] = options.useCases.map(uc => ({
    id: uc.id,
    name: uc.name,
    entryPointId: `entry-${uc.id}`,
    nodeIds: options.nodes
      .filter(n => n.useCases.includes(uc.id))
      .map(n => n.id)
  }))

  const nodes: Node[] = options.nodes.map(n => ({
    data: {
      id: n.id,
      label: n.id,
      useCases: n.useCases.length > 0 ? n.useCases : undefined
    }
  }))

  return {
    elements: {
      nodes,
      edges: []
    },
    useCases
  }
}

describe('useCoupling', () => {
  beforeEach(() => {
    _resetCouplingState()
    _resetGraphState()
  })

  describe('when no graph loaded', () => {
    it('should_return_empty_map_when_no_graph', () => {
      _setMockGraph(null)

      const { couplingMap, getCouplingForUseCase } = useCoupling()

      expect(couplingMap.value.size).toBe(0)
      expect(getCouplingForUseCase('any')).toBeUndefined()
    })
  })

  describe('when single use case', () => {
    it('should_return_empty_coupling_when_single_use_case', () => {
      const graph = createTestGraph({
        useCases: [{ id: 'UC1', name: 'Use Case 1' }],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC1'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()
      const coupling = getCouplingForUseCase('UC1')

      expect(coupling).toBeDefined()
      expect(coupling!.totalShared).toBe(0)
      expect(coupling!.breakdown).toHaveLength(0)
    })
  })

  describe('when multiple use cases with no shared nodes', () => {
    it('should_return_zero_coupling_when_no_shared_nodes', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC1'] },
          { id: 'n3', useCases: ['UC2'] },
          { id: 'n4', useCases: ['UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      expect(getCouplingForUseCase('UC1')!.totalShared).toBe(0)
      expect(getCouplingForUseCase('UC2')!.totalShared).toBe(0)
    })
  })

  describe('when nodes belong to multiple use cases', () => {
    it('should_calculate_coupling_when_node_in_two_use_cases', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC1', 'UC2'] }, // Shared node
          { id: 'n3', useCases: ['UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      expect(uc1Coupling.totalShared).toBe(1)
      expect(uc1Coupling.breakdown).toHaveLength(1)
      expect(uc1Coupling.breakdown[0].useCaseId).toBe('UC2')
      expect(uc1Coupling.breakdown[0].sharedCount).toBe(1)
    })

    it('should_calculate_correct_count_when_multiple_shared_nodes', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC1', 'UC2'] }, // Shared 1
          { id: 'n3', useCases: ['UC1', 'UC2'] }, // Shared 2
          { id: 'n4', useCases: ['UC1', 'UC2'] }, // Shared 3
          { id: 'n5', useCases: ['UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      expect(uc1Coupling.totalShared).toBe(3)
      expect(uc1Coupling.breakdown[0].sharedCount).toBe(3)
    })

    it('should_be_bidirectional_when_use_cases_share_nodes', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1', 'UC2'] },
          { id: 'n2', useCases: ['UC1', 'UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      const uc2Coupling = getCouplingForUseCase('UC2')!

      // Both should report same coupling count
      expect(uc1Coupling.totalShared).toBe(uc2Coupling.totalShared)
      expect(uc1Coupling.totalShared).toBe(2)
    })

    it('should_handle_node_in_three_use_cases', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' },
          { id: 'UC3', name: 'Use Case 3' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1', 'UC2', 'UC3'] } // Shared by all 3
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      // UC1 shares with UC2 (1 node) + UC3 (1 node) = 2 total
      expect(uc1Coupling.totalShared).toBe(2)
      expect(uc1Coupling.breakdown).toHaveLength(2)
    })
  })

  describe('sorting and breakdown', () => {
    it('should_sort_breakdown_by_count_descending', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' },
          { id: 'UC3', name: 'Use Case 3' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1', 'UC2'] },
          { id: 'n2', useCases: ['UC1', 'UC3'] },
          { id: 'n3', useCases: ['UC1', 'UC3'] },
          { id: 'n4', useCases: ['UC1', 'UC3'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      // UC1 shares 1 with UC2, 3 with UC3 - UC3 should be first
      expect(uc1Coupling.breakdown[0].useCaseId).toBe('UC3')
      expect(uc1Coupling.breakdown[0].sharedCount).toBe(3)
      expect(uc1Coupling.breakdown[1].useCaseId).toBe('UC2')
      expect(uc1Coupling.breakdown[1].sharedCount).toBe(1)
    })

    it('should_include_use_case_name_in_breakdown', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Order Creation' },
          { id: 'UC2', name: 'Payment Processing' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1', 'UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const uc1Coupling = getCouplingForUseCase('UC1')!
      expect(uc1Coupling.breakdown[0].useCaseName).toBe('Payment Processing')
    })
  })

  describe('unknown use case', () => {
    it('should_return_undefined_for_unknown_use_case', () => {
      const graph = createTestGraph({
        useCases: [{ id: 'UC1', name: 'Use Case 1' }],
        nodes: [{ id: 'n1', useCases: ['UC1'] }]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      expect(getCouplingForUseCase('UNKNOWN')).toBeUndefined()
    })
  })

  describe('singleton behavior', () => {
    it('should_share_state_between_instances', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1', 'UC2'] }
        ]
      })
      _setMockGraph(graph)

      const instance1 = useCoupling()
      const instance2 = useCoupling()

      // Both should return the same coupling map reference
      expect(instance1.couplingMap.value).toBe(instance2.couplingMap.value)
    })
  })

  describe('reactivity', () => {
    it('should_update_when_graph_changes', () => {
      // Start with no coupling
      const graphNoCoupling = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC2'] }
        ]
      })
      _setMockGraph(graphNoCoupling)

      const { getCouplingForUseCase } = useCoupling()

      // Initially no coupling
      expect(getCouplingForUseCase('UC1')!.totalShared).toBe(0)

      // Now add a shared node by updating the graph
      const graphWithCoupling = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: ['UC2'] },
          { id: 'n3', useCases: ['UC1', 'UC2'] } // New shared node
        ]
      })
      _setMockGraph(graphWithCoupling)

      // Coupling should now be detected (computed re-evaluates)
      expect(getCouplingForUseCase('UC1')!.totalShared).toBe(1)
    })
  })

  describe('edge cases', () => {
    it('should_handle_empty_use_cases_array', () => {
      const graph: Graph = {
        elements: {
          nodes: [{ data: { id: 'n1', label: 'n1' } }],
          edges: []
        },
        useCases: []
      }
      _setMockGraph(graph)

      const { couplingMap } = useCoupling()

      expect(couplingMap.value.size).toBe(0)
    })

    it('should_handle_nodes_without_useCases_property', () => {
      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: [
          { id: 'n1', useCases: ['UC1'] },
          { id: 'n2', useCases: [] }, // No use cases
          { id: 'n3', useCases: ['UC2'] }
        ]
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      // No coupling since n2 doesn't belong to any UC
      expect(getCouplingForUseCase('UC1')!.totalShared).toBe(0)
      expect(getCouplingForUseCase('UC2')!.totalShared).toBe(0)
    })

    it('should_handle_high_coupling_scenario', () => {
      // Create graph with >10 shared nodes (high coupling)
      const sharedNodes = Array.from({ length: 15 }, (_, i) => ({
        id: `shared-${i}`,
        useCases: ['UC1', 'UC2']
      }))

      const graph = createTestGraph({
        useCases: [
          { id: 'UC1', name: 'Use Case 1' },
          { id: 'UC2', name: 'Use Case 2' }
        ],
        nodes: sharedNodes
      })
      _setMockGraph(graph)

      const { getCouplingForUseCase } = useCoupling()

      const coupling = getCouplingForUseCase('UC1')!
      expect(coupling.totalShared).toBe(15)
      expect(coupling.totalShared).toBeGreaterThan(10) // High coupling threshold
    })
  })
})
