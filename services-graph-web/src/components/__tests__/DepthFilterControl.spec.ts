/**
 * Tests for DepthFilterControl component
 * Story 3.4: View Descendant Dependencies for a Use Case
 */

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import DepthFilterControl from '../DepthFilterControl.vue'
import { _resetFilterState, useFilters } from '@/composables/useFilters'
import { _resetDependencyTreeState, useDependencyTree } from '@/composables/useDependencyTree'
import { _resetGraphState } from '@/composables/useGraph'
import type { Graph, UseCaseData, Node, Edge } from '@/types'

// Mock useGraph to provide controlled graph data
vi.mock('@/composables/useGraph', async () => {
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
  const { _setTestGraph } = await import('@/composables/useGraph') as { _setTestGraph: (g: Graph | null) => void }
  _setTestGraph(graph)
  await flushPromises()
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

describe('DepthFilterControl', () => {
  beforeEach(async () => {
    _resetDependencyTreeState()
    _resetFilterState()
    const { _resetGraphState: reset } = await import('@/composables/useGraph')
    reset()
  })

  it('should_not_render_when_no_filter_active', async () => {
    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-filter-control').exists()).toBe(false)

    wrapper.unmount()
  })

  it('should_render_when_filter_active', async () => {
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
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-filter-control').exists()).toBe(true)

    wrapper.unmount()
  })

  it('should_display_all_when_no_depth_limit', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' }
      ],
      edges: [],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-value').text()).toBe('All')

    wrapper.unmount()
  })

  it('should_display_current_depth_limit', async () => {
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
    await flushPromises()

    const { setDepthLimit } = useDependencyTree()
    setDepthLimit(2)
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-value').text()).toBe('2')

    wrapper.unmount()
  })

  it('should_display_max_depth', async () => {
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
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-max').text()).toBe('/ 2')

    wrapper.unmount()
  })

  it('should_update_depth_on_slider_change', async () => {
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
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    const slider = wrapper.find('.depth-slider')
    await slider.setValue('1')
    await slider.trigger('input')
    await flushPromises()

    const { depthLimit } = useDependencyTree()
    expect(depthLimit.value).toBe(1)

    wrapper.unmount()
  })

  it('should_reset_to_all_on_reset_button', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' }
      ],
      edges: [],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await flushPromises()

    const { setDepthLimit } = useDependencyTree()
    setDepthLimit(1)
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-value').text()).toBe('1')

    await wrapper.find('.reset-button').trigger('click')
    await flushPromises()

    expect(wrapper.find('.depth-value').text()).toBe('All')

    const { depthLimit } = useDependencyTree()
    expect(depthLimit.value).toBeNull()

    wrapper.unmount()
  })

  it('should_disable_reset_when_already_all', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' }
      ],
      edges: [],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    const resetButton = wrapper.find('.reset-button')
    expect(resetButton.attributes('disabled')).toBeDefined()

    wrapper.unmount()
  })

  it('should_have_accessible_aria_labels', async () => {
    await setTestGraph(createTestGraph({
      nodes: [
        { id: 'entry', label: 'Entry', useCases: ['TestUC'], type: 'ENTRY_POINT' }
      ],
      edges: [],
      useCases: [{ id: 'TestUC', name: 'Test UC', entryPointId: 'entry', nodeIds: ['entry'] }]
    }))

    const { setFilter } = useFilters()
    setFilter('TestUC')
    await flushPromises()

    const wrapper = mount(DepthFilterControl)
    await flushPromises()

    expect(wrapper.find('.depth-slider').attributes('aria-label')).toBe('Depth limit slider')
    expect(wrapper.find('.depth-input').attributes('aria-label')).toBe('Depth limit input')
    expect(wrapper.find('.reset-button').attributes('aria-label')).toBe('Show all depths')

    wrapper.unmount()
  })
})
