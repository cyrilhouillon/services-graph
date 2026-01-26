/**
 * Tests for useOutputPoints composable
 * Story 4.5: Display Output Points per Use Case
 *
 * Tests verify:
 * - Output point identification for a use case (nodes with outputPoint === true)
 * - Sorting alphabetically by label
 * - Reactive updates when filter changes
 * - Count computation
 * - Singleton pattern
 * - Reset function
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { nextTick } from 'vue'
import {
  useOutputPoints,
  _resetOutputPointsState
} from '../useOutputPoints'
import { _resetGraphState } from '../useGraph'
import { _resetFilterState } from '../useFilters'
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

// Mock useFilters
vi.mock('../useFilters', async () => {
  const { ref } = await import('vue')
  const activeFilter = ref<string | null>(null)
  return {
    useFilters: () => ({
      activeUseCaseFilter: activeFilter,
      setFilter: (id: string | null) => { activeFilter.value = id },
      toggleFilter: vi.fn(),
      clearFilter: () => { activeFilter.value = null },
      isFiltered: vi.fn()
    }),
    _resetFilterState: () => {
      activeFilter.value = null
    },
    _setFilterForTesting: (id: string | null) => {
      activeFilter.value = id
    },
    UNASSIGNED_FILTER_ID: '__unassigned__'
  }
})

// Helper to set graph data for testing
async function setTestGraph(graph: Graph | null): Promise<void> {
  const { _setGraphForTesting } = await import('../useGraph')
  _setGraphForTesting(graph)
  await nextTick()
}

// Helper to set active filter
async function setFilter(useCaseId: string | null): Promise<void> {
  const { _setFilterForTesting } = await import('../useFilters')
  _setFilterForTesting(useCaseId)
  await nextTick()
}

// Helper to create a node
function createNode(
  id: string,
  label: string,
  options?: {
    useCases?: string[]
    outputPoint?: boolean
    outputPointType?: string
    type?: 'ENTRY_POINT' | 'METHOD' | 'OUTPUT_POINT'
  }
): Node {
  return {
    data: {
      id,
      label,
      useCases: options?.useCases,
      outputPoint: options?.outputPoint,
      outputPointType: options?.outputPointType,
      type: options?.type
    }
  }
}

// Helper to create a graph with use cases and optional edges
function createGraph(
  nodes: Node[],
  useCases?: Array<{ id: string; nodeIds: string[] }>,
  edges?: Array<{ source: string; target: string }>
): Graph {
  return {
    elements: {
      nodes,
      edges: (edges ?? []).map((e, i) => ({
        data: { id: `e${i}`, source: e.source, target: e.target }
      }))
    },
    useCases: useCases?.map(uc => ({
      id: uc.id,
      name: uc.id,
      nodeIds: uc.nodeIds
    }))
  }
}

describe('useOutputPoints', () => {
  beforeEach(async () => {
    _resetOutputPointsState()
    _resetGraphState()
    _resetFilterState()
    await nextTick()
  })

  describe('outputPointsForActiveUseCase', () => {
    it('should return empty array when no graph loaded', async () => {
      await setTestGraph(null)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toEqual([])
    })

    it('should return empty array when no use case filter active', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1'] }]
      )
      await setTestGraph(graph)
      await setFilter(null)

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toEqual([])
    })

    it('should return output points for active use case', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'Controller.create()', {
            useCases: ['UC1'],
            type: 'ENTRY_POINT'
          }),
          createNode('n2', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          }),
          createNode('n3', 'RabbitTemplate.send()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          }),
          createNode('n4', 'Service.process()', {
            useCases: ['UC1'],
            type: 'METHOD'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2', 'n3', 'n4'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toHaveLength(2)
      expect(outputPointsForActiveUseCase.value.map(op => op.id)).toContain('n2')
      expect(outputPointsForActiveUseCase.value.map(op => op.id)).toContain('n3')
    })

    it('should sort output points alphabetically by label', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'ZebraTemplate.send()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n2', 'AlphaClient.call()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n3', 'MiddleService.invoke()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2', 'n3'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value[0].label).toBe('AlphaClient.call()')
      expect(outputPointsForActiveUseCase.value[1].label).toBe('MiddleService.invoke()')
      expect(outputPointsForActiveUseCase.value[2].label).toBe('ZebraTemplate.send()')
    })

    it('should return correct count', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n2', 'RabbitTemplate.send()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointCount } = useOutputPoints()

      expect(outputPointCount.value).toBe(2)
    })

    it('should return empty array for use case with no output points', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'Controller.handle()', {
            useCases: ['UC1'],
            type: 'ENTRY_POINT'
          }),
          createNode('n2', 'Service.process()', {
            useCases: ['UC1'],
            type: 'METHOD'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase, outputPointCount } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toEqual([])
      expect(outputPointCount.value).toBe(0)
    })

    it('should include both EXTERNAL_CALL and FORCE_INCLUDED types', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n2', 'RabbitTemplate.send()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'FORCE_INCLUDED'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toHaveLength(2)
      const types = outputPointsForActiveUseCase.value.map(op => op.outputPointType)
      expect(types).toContain('EXTERNAL_CALL')
      expect(types).toContain('FORCE_INCLUDED')
    })

    it('should only return output points belonging to the filtered use case', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n2', 'RabbitTemplate.send()', {
            useCases: ['UC2'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [
          { id: 'UC1', nodeIds: ['n1'] },
          { id: 'UC2', nodeIds: ['n2'] }
        ]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toHaveLength(1)
      expect(outputPointsForActiveUseCase.value[0].id).toBe('n1')
    })

    it('should return empty for unknown use case', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1'] }]
      )
      await setTestGraph(graph)
      await setFilter('UNKNOWN')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toEqual([])
    })
  })

  describe('getOutputPointsForUseCase', () => {
    it('should return output points for specified use case', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          }),
          createNode('n2', 'Service.process()', {
            useCases: ['UC1'],
            type: 'METHOD'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1', 'n2'] }]
      )
      await setTestGraph(graph)

      const { getOutputPointsForUseCase } = useOutputPoints()

      const result = getOutputPointsForUseCase('UC1')
      expect(result).toHaveLength(1)
      expect(result[0].id).toBe('n1')
    })

    it('should return empty array for nonexistent use case', async () => {
      const graph = createGraph([], [])
      await setTestGraph(graph)

      const { getOutputPointsForUseCase } = useOutputPoints()

      expect(getOutputPointsForUseCase('NONEXISTENT')).toEqual([])
    })
  })

  describe('singleton pattern', () => {
    it('should share state across multiple calls', async () => {
      const graph = createGraph(
        [
          createNode('n1', 'JdbcTemplate.query()', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['n1'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const instance1 = useOutputPoints()
      const instance2 = useOutputPoints()

      expect(instance1.outputPointsForActiveUseCase).toBe(instance2.outputPointsForActiveUseCase)
      expect(instance1.outputPointCount).toBe(instance2.outputPointCount)
    })
  })

  describe('getDownstreamOutputPoints', () => {
    it('should find output points reachable from a node', async () => {
      const graph = createGraph(
        [
          createNode('entry', 'Controller.create()', { type: 'ENTRY_POINT' }),
          createNode('svc', 'Service.process()', { type: 'METHOD' }),
          createNode('db', 'JdbcTemplate.query()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          }),
          createNode('mq', 'RabbitTemplate.send()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          })
        ],
        [],
        [
          { source: 'entry', target: 'svc' },
          { source: 'svc', target: 'db' },
          { source: 'svc', target: 'mq' }
        ]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      const result = getDownstreamOutputPoints('entry')
      expect(result).toHaveLength(2)
      expect(result.map(op => op.id)).toContain('db')
      expect(result.map(op => op.id)).toContain('mq')
    })

    it('should not include the start node even if it is an output point', async () => {
      const graph = createGraph(
        [
          createNode('op1', 'ExternalA.call()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          }),
          createNode('op2', 'ExternalB.call()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          })
        ],
        [],
        [{ source: 'op1', target: 'op2' }]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      const result = getDownstreamOutputPoints('op1')
      expect(result).toHaveLength(1)
      expect(result[0].id).toBe('op2')
    })

    it('should return empty array when no downstream output points', async () => {
      const graph = createGraph(
        [
          createNode('entry', 'Controller.create()', { type: 'ENTRY_POINT' }),
          createNode('svc', 'Service.process()', { type: 'METHOD' })
        ],
        [],
        [{ source: 'entry', target: 'svc' }]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      expect(getDownstreamOutputPoints('entry')).toEqual([])
    })

    it('should handle cycles without infinite loop', async () => {
      const graph = createGraph(
        [
          createNode('a', 'A.method()', { type: 'METHOD' }),
          createNode('b', 'B.method()', { type: 'METHOD' }),
          createNode('c', 'C.call()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          })
        ],
        [],
        [
          { source: 'a', target: 'b' },
          { source: 'b', target: 'a' }, // cycle
          { source: 'b', target: 'c' }
        ]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      const result = getDownstreamOutputPoints('a')
      expect(result).toHaveLength(1)
      expect(result[0].id).toBe('c')
    })

    it('should return empty when no graph loaded', async () => {
      await setTestGraph(null)

      const { getDownstreamOutputPoints } = useOutputPoints()

      expect(getDownstreamOutputPoints('any')).toEqual([])
    })

    it('should scope results to use case when useCaseId provided', async () => {
      const graph = createGraph(
        [
          createNode('entry', 'Controller.create()', { type: 'ENTRY_POINT' }),
          createNode('svc', 'Service.process()', { type: 'METHOD' }),
          createNode('db', 'JdbcTemplate.query()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          }),
          createNode('mq', 'RabbitTemplate.send()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          })
        ],
        [
          { id: 'UC1', nodeIds: ['entry', 'svc', 'db'] } // UC1 does NOT include 'mq'
        ],
        [
          { source: 'entry', target: 'svc' },
          { source: 'svc', target: 'db' },
          { source: 'svc', target: 'mq' }
        ]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      // Without scoping: both output points reachable
      const allResult = getDownstreamOutputPoints('entry')
      expect(allResult).toHaveLength(2)

      // With scoping to UC1: only 'db' is in UC1's nodeIds
      const scopedResult = getDownstreamOutputPoints('entry', 'UC1')
      expect(scopedResult).toHaveLength(1)
      expect(scopedResult[0].id).toBe('db')
    })

    it('should return all reachable output points when useCaseId is unknown', async () => {
      const graph = createGraph(
        [
          createNode('a', 'A.method()', { type: 'METHOD' }),
          createNode('b', 'B.call()', {
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL',
            type: 'OUTPUT_POINT'
          })
        ],
        [{ id: 'UC1', nodeIds: ['a', 'b'] }],
        [{ source: 'a', target: 'b' }]
      )
      await setTestGraph(graph)

      const { getDownstreamOutputPoints } = useOutputPoints()

      // Unknown use case falls back to unscoped (no matching UC found)
      const result = getDownstreamOutputPoints('a', 'UNKNOWN')
      expect(result).toHaveLength(1)
      expect(result[0].id).toBe('b')
    })
  })

  describe('label fallback', () => {
    it('should use id as fallback when label is empty', async () => {
      const graph = createGraph(
        [
          createNode('org.lib.Template.exec()V', '', {
            useCases: ['UC1'],
            outputPoint: true,
            outputPointType: 'EXTERNAL_CALL'
          })
        ],
        [{ id: 'UC1', nodeIds: ['org.lib.Template.exec()V'] }]
      )
      await setTestGraph(graph)
      await setFilter('UC1')

      const { outputPointsForActiveUseCase } = useOutputPoints()

      expect(outputPointsForActiveUseCase.value).toHaveLength(1)
      expect(outputPointsForActiveUseCase.value[0].label).toBe('org.lib.Template.exec()V')
    })
  })
})
