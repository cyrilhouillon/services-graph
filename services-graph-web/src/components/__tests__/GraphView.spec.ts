/**
 * Tests for GraphView component
 */

import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import type { Graph } from '@/types'
import { _resetGraphState } from '@/composables/useGraph'

// Create fresh mock for each test
function createCyMock() {
  return {
    on: vi.fn(),
    elements: vi.fn().mockReturnValue({ remove: vi.fn() }),
    add: vi.fn(),
    layout: vi.fn().mockReturnValue({ run: vi.fn() }),
    destroy: vi.fn()
  }
}

let cyMock = createCyMock()

// Mock Cytoscape.js - we can't test actual rendering in jsdom
vi.mock('cytoscape', () => {
  const cytoscape = vi.fn(() => cyMock)
  cytoscape.use = vi.fn()
  return { default: cytoscape }
})

vi.mock('cytoscape-fcose', () => ({
  default: vi.fn()
}))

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
      },
      {
        data: {
          id: 'com.example.OrderService.process()V',
          label: 'OrderService.process()',
          className: 'com.example.OrderService',
          methodName: 'process',
          type: 'METHOD',
          useCases: ['OrderCreation']
        }
      }
    ],
    edges: [
      {
        data: {
          id: 'e1',
          source: 'com.example.OrderController.create()V',
          target: 'com.example.OrderService.process()V'
        }
      }
    ]
  },
  useCases: [
    {
      id: 'OrderCreation',
      name: 'OrderCreation',
      entryPointId: 'com.example.OrderController.create()V',
      nodeIds: ['com.example.OrderController.create()V', 'com.example.OrderService.process()V']
    }
  ],
  metadata: {
    projectName: 'test-project',
    nodeCount: 2,
    edgeCount: 1
  }
}

describe('GraphView', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState() // Reset singleton state between tests
    // Reset the mock instance for each test
    cyMock = createCyMock()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('should_show_empty_state_when_no_graph_loaded', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found'
    })

    // Dynamic import to get fresh module
    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    expect(wrapper.find('.empty-state').exists()).toBe(true)
    expect(wrapper.text()).toContain('No graph loaded')
    expect(wrapper.text()).toContain('sg analyze')

    wrapper.unmount()
  })

  it('should_show_error_state_when_api_fails', async () => {
    global.fetch = vi.fn().mockRejectedValue(new Error('Network error'))

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    expect(wrapper.find('.error-state').exists()).toBe(true)
    expect(wrapper.text()).toContain('Failed to load graph')
    expect(wrapper.text()).toContain('Network error')
    expect(wrapper.find('.retry-button').exists()).toBe(true)

    wrapper.unmount()
  })

  it('should_show_cytoscape_container_when_graph_loaded', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    // Give time for watcher to run
    await new Promise(resolve => setTimeout(resolve, 10))
    await flushPromises()

    expect(wrapper.find('.cytoscape-container').exists()).toBe(true)
    expect(wrapper.find('.empty-state').exists()).toBe(false)

    wrapper.unmount()
  })

  it('should_show_error_for_500_status', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error'
    })

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    expect(wrapper.find('.error-state').exists()).toBe(true)
    expect(wrapper.text()).toContain('HTTP 500')

    wrapper.unmount()
  })

  it('should_call_refresh_when_retry_button_clicked', async () => {
    let callCount = 0
    global.fetch = vi.fn().mockImplementation(() => {
      callCount++
      if (callCount === 1) {
        return Promise.reject(new Error('Network error'))
      }
      return Promise.resolve({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraph)
      })
    })

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    expect(wrapper.find('.error-state').exists()).toBe(true)

    // Click retry
    await wrapper.find('.retry-button').trigger('click')
    await flushPromises()
    await new Promise(resolve => setTimeout(resolve, 10))
    await flushPromises()

    // Should have called fetch twice
    expect(global.fetch).toHaveBeenCalledTimes(2)

    wrapper.unmount()
  })

  it('should_initialize_cytoscape_on_mount', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()

    // Verify cytoscape was initialized with event handlers
    expect(cyMock.on).toHaveBeenCalled()

    wrapper.unmount()

    // Verify cleanup was called
    expect(cyMock.destroy).toHaveBeenCalled()
  })

  it('should_handle_empty_graph_with_zero_nodes', async () => {
    const emptyGraph: Graph = {
      elements: {
        nodes: [],
        edges: []
      },
      useCases: [],
      metadata: {
        projectName: 'empty-project',
        nodeCount: 0,
        edgeCount: 0
      }
    }

    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(emptyGraph)
    })

    const { default: GraphView } = await import('../GraphView.vue')
    const wrapper = mount(GraphView)
    await flushPromises()
    await new Promise(resolve => setTimeout(resolve, 10))
    await flushPromises()

    // Should still render cytoscape container (empty graph is valid)
    expect(wrapper.find('.cytoscape-container').exists()).toBe(true)
    // Should NOT show empty state (graph exists, just has no nodes)
    expect(wrapper.find('.empty-state').exists()).toBe(false)

    wrapper.unmount()
  })
})
