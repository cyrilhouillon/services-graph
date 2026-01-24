/**
 * Tests for useGraph composable
 */

import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { defineComponent, h } from 'vue'
import { useGraph, _resetGraphState } from '../useGraph'
import type { Graph } from '@/types'

// Test wrapper component that uses the composable
function withSetup<T>(composable: () => T): { result: T; app: ReturnType<typeof mount> } {
  let result!: T
  const TestComponent = defineComponent({
    setup() {
      result = composable()
      return () => h('div')
    }
  })
  const app = mount(TestComponent)
  return { result, app }
}

describe('useGraph', () => {
  const mockGraph: Graph = {
    elements: {
      nodes: [
        {
          data: {
            id: 'com.example.OrderController.create()V',
            label: 'OrderController.create()',
            className: 'com.example.OrderController',
            methodName: 'create',
            type: 'ENTRY_POINT',
            useCases: ['OrderCreation']
          }
        }
      ],
      edges: []
    },
    useCases: [
      {
        id: 'OrderCreation',
        name: 'OrderCreation',
        entryPointId: 'com.example.OrderController.create()V',
        nodeIds: ['com.example.OrderController.create()V']
      }
    ],
    metadata: {
      projectName: 'test-project',
      nodeCount: 1,
      edgeCount: 0
    }
  }

  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState() // Reset singleton state between tests
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('should_load_graph_when_api_returns_data', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value).toEqual(mockGraph)
    expect(result.loading.value).toBe(false)
    expect(result.error.value).toBeNull()
  })

  it('should_set_null_when_api_returns_404', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found'
    })

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value).toBeNull()
    expect(result.error.value).toBeNull() // 404 is not an error, just empty state
    expect(result.loading.value).toBe(false)
  })

  it('should_set_error_when_api_fails', async () => {
    global.fetch = vi.fn().mockRejectedValue(new Error('Network error'))

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value).toBeNull()
    expect(result.error.value).toBeInstanceOf(Error)
    expect(result.error.value?.message).toBe('Network error')
    expect(result.loading.value).toBe(false)
  })

  it('should_set_error_when_api_returns_500', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error'
    })

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value).toBeNull()
    expect(result.error.value).toBeInstanceOf(Error)
    expect(result.error.value?.message).toBe('HTTP 500: Internal Server Error')
    expect(result.loading.value).toBe(false)
  })

  it('should_set_loading_true_while_fetching', async () => {
    let resolvePromise: (value: Response) => void
    const fetchPromise = new Promise<Response>((resolve) => {
      resolvePromise = resolve
    })
    global.fetch = vi.fn().mockReturnValue(fetchPromise)

    const { result } = withSetup(() => useGraph())

    // Initially loading should be true after mount
    await Promise.resolve() // Let onMounted run
    expect(result.loading.value).toBe(true)

    // Resolve the fetch
    resolvePromise!({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    } as Response)

    await flushPromises()
    expect(result.loading.value).toBe(false)
  })

  it('should_refresh_graph_when_refresh_called', async () => {
    const updatedGraph: Graph = {
      ...mockGraph,
      metadata: { ...mockGraph.metadata, nodeCount: 5 }
    }

    global.fetch = vi.fn()
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraph)
      })
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: () => Promise.resolve(updatedGraph)
      })

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value?.metadata?.nodeCount).toBe(1)

    await result.refresh()
    await flushPromises()

    expect(result.graph.value?.metadata?.nodeCount).toBe(5)
    expect(global.fetch).toHaveBeenCalledTimes(2)
  })

  it('should_set_error_when_api_returns_invalid_format', async () => {
    const invalidResponse = { invalid: 'data' } // Missing elements.nodes/edges

    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(invalidResponse)
    })

    const { result } = withSetup(() => useGraph())
    await flushPromises()

    expect(result.graph.value).toBeNull()
    expect(result.error.value).toBeInstanceOf(Error)
    expect(result.error.value?.message).toBe('Invalid graph response format from API')
  })
})
