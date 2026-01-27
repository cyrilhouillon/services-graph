/**
 * Tests for useUseCasesForOutputPoint composable
 * Story 4.6: Show Use Cases per Output Point
 *
 * Tests verify:
 * - Use case identification for output point nodes
 * - Sorting alphabetically by name
 * - Correct color assignment from graph.useCases index
 * - Empty states (no graph, non-output-point node, no use cases)
 * - Reactive updates on node and graph changes
 * - General-purpose useCasesForNode lookup
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { ref, nextTick } from 'vue'
import {
  useUseCasesForOutputPoint,
  _resetUseCasesForOutputPointState
} from '../useUseCasesForOutputPoint'
import { _resetGraphState } from '../useGraph'
import type { Graph } from '@/types'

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

// Graph fixture with output points in multiple use cases
function createTestGraph(): Graph {
  return {
    elements: {
      nodes: [
        { data: { id: 'entry1', label: 'Controller.create()', type: 'ENTRY_POINT', useCases: ['OrderCreation'] } },
        { data: { id: 'service1', label: 'Service.process()', type: 'METHOD', useCases: ['OrderCreation'] } },
        { data: { id: 'op1', label: 'JdbcTemplate.query()', type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'EXTERNAL_CALL', useCases: ['OrderCreation', 'PaymentProcessing'] } },
        { data: { id: 'op2', label: 'RestClient.send()', type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'FORCE_INCLUDED', useCases: ['OrderCreation'] } },
        { data: { id: 'entry2', label: 'PaymentController.pay()', type: 'ENTRY_POINT', useCases: ['PaymentProcessing'] } },
        { data: { id: 'op3', label: 'EmailService.send()', type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'EXTERNAL_CALL', useCases: [] } }
      ],
      edges: [
        { data: { id: 'e1', source: 'entry1', target: 'service1' } },
        { data: { id: 'e2', source: 'service1', target: 'op1' } },
        { data: { id: 'e3', source: 'service1', target: 'op2' } },
        { data: { id: 'e4', source: 'entry2', target: 'op1' } }
      ]
    },
    useCases: [
      { id: 'OrderCreation', name: 'Order Creation', entryPointId: 'entry1', nodeIds: ['entry1', 'service1', 'op1', 'op2'] },
      { id: 'PaymentProcessing', name: 'Payment Processing', entryPointId: 'entry2', nodeIds: ['entry2', 'op1'] },
      { id: 'ReportGeneration', name: 'Report Generation', nodeIds: ['report1'] }
    ],
    metadata: {}
  }
}

describe('useUseCasesForOutputPoint', () => {
  beforeEach(() => {
    _resetUseCasesForOutputPointState()
    _resetGraphState()
  })

  it('should return empty array when no graph loaded', async () => {
    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>({
      id: 'op1',
      outputPoint: true
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toEqual([])
  })

  it('should return empty array when selected node is null', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>(null)
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toEqual([])
  })

  it('should return empty array when selected node is not an output point', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>({
      id: 'entry1',
      outputPoint: false
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toEqual([])
  })

  it('should return empty array when output point node has no outputPoint flag', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>({
      id: 'entry1'
      // outputPoint not set
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toEqual([])
  })

  it('should return use cases that contain the output point node in their nodeIds', async () => {
    await setTestGraph(createTestGraph())

    // op1 is in OrderCreation and PaymentProcessing use cases
    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toHaveLength(2)
    const names = useCasesForOutputPoint.value.map(uc => uc.name)
    expect(names).toContain('Order Creation')
    expect(names).toContain('Payment Processing')
  })

  it('should sort use cases alphabetically by name', async () => {
    await setTestGraph(createTestGraph())

    // op1 belongs to OrderCreation and PaymentProcessing
    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    const names = useCasesForOutputPoint.value.map(uc => uc.name)
    expect(names).toEqual(['Order Creation', 'Payment Processing'])
  })

  it('should return correct count', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCaseCountForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCaseCountForOutputPoint.value).toBe(2)
  })

  it('should assign correct colors based on use case index in graph.useCases', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    // OrderCreation is index 0, PaymentProcessing is index 1
    // Colors from useCaseColors constant: index 0 = '#3fb950', index 1 = '#58a6ff'
    const orderUc = useCasesForOutputPoint.value.find(uc => uc.id === 'OrderCreation')
    const paymentUc = useCasesForOutputPoint.value.find(uc => uc.id === 'PaymentProcessing')
    expect(orderUc?.color).toBe('#3fb950')
    expect(paymentUc?.color).toBe('#58a6ff')
  })

  it('should return empty array when no use cases contain this output point', async () => {
    await setTestGraph(createTestGraph())

    // op3 has useCases: [] and is not in any use case nodeIds
    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>({
      id: 'op3',
      outputPoint: true
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toEqual([])
  })

  it('should return single use case for output point in one use case', async () => {
    await setTestGraph(createTestGraph())

    // op2 only belongs to OrderCreation
    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op2',
      outputPoint: true,
      useCases: ['OrderCreation']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toHaveLength(1)
    expect(useCasesForOutputPoint.value[0].name).toBe('Order Creation')
  })

  it('should handle use case with no name (fallback to id)', async () => {
    const graphWithNoName: Graph = {
      elements: {
        nodes: [
          { data: { id: 'op1', label: 'Op.call()', outputPoint: true } }
        ],
        edges: []
      },
      useCases: [
        { id: 'NoNameUC', name: '', nodeIds: ['op1'] }
      ]
    }
    await setTestGraph(graphWithNoName)

    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['NoNameUC']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toHaveLength(1)
    // Should fallback to id when name is empty
    expect(useCasesForOutputPoint.value[0].name).toBe('NoNameUC')
  })

  it('should update reactively when selected node changes', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCasesForOutputPoint.value).toHaveLength(2)

    // Change to op2 (only in one use case)
    selectedNode.value = { id: 'op2', outputPoint: true, useCases: ['OrderCreation'] }
    await nextTick()

    expect(useCasesForOutputPoint.value).toHaveLength(1)
    expect(useCasesForOutputPoint.value[0].name).toBe('Order Creation')
  })

  it('should update reactively when graph data changes', async () => {
    const selectedNode = ref<{ id: string; outputPoint?: boolean; useCases?: string[] } | null>({
      id: 'op1',
      outputPoint: true,
      useCases: ['OrderCreation', 'PaymentProcessing']
    })
    const { useCasesForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    // No graph loaded yet
    expect(useCasesForOutputPoint.value).toEqual([])

    // Now load graph
    await setTestGraph(createTestGraph())

    expect(useCasesForOutputPoint.value).toHaveLength(2)
  })

  it('should return zero count when node is not an output point', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>({
      id: 'entry1',
      outputPoint: false
    })
    const { useCaseCountForOutputPoint } = useUseCasesForOutputPoint(selectedNode)
    await nextTick()

    expect(useCaseCountForOutputPoint.value).toBe(0)
  })

  it('should provide useCasesForNode function for arbitrary node lookup', async () => {
    await setTestGraph(createTestGraph())

    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>(null)
    const { useCasesForNode } = useUseCasesForOutputPoint(selectedNode)

    const result = useCasesForNode('op1')
    expect(result).toHaveLength(2)
    expect(result[0].name).toBe('Order Creation')
    expect(result[1].name).toBe('Payment Processing')
  })

  it('should return empty from useCasesForNode when graph has no use cases', async () => {
    const selectedNode = ref<{ id: string; outputPoint?: boolean } | null>(null)
    const { useCasesForNode } = useUseCasesForOutputPoint(selectedNode)

    const result = useCasesForNode('op1')
    expect(result).toEqual([])
  })
})
