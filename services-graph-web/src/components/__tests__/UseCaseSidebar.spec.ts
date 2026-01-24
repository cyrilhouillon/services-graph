/**
 * Tests for UseCaseSidebar component
 * Story 2.5: Display Use Case List in Sidebar
 */

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import UseCaseSidebar from '../UseCaseSidebar.vue'
import { _resetGraphState } from '@/composables/useGraph'

// Mock graph data with use cases in non-alphabetical order
const mockGraph = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Method1', useCases: ['uc1'] } },
      { data: { id: 'n2', label: 'Method2', useCases: ['uc2'] } },
      { data: { id: 'n3', label: 'Method3', useCases: [] } } // Unassigned
    ],
    edges: []
  },
  useCases: [
    { id: 'uc2', name: 'Beta', entryPointId: 'n2', nodeIds: ['n2'] },
    { id: 'uc1', name: 'Alpha', entryPointId: 'n1', nodeIds: ['n1'] }
  ],
  metadata: {}
}

// Mock graph with all nodes having use cases (no unassigned)
const mockGraphNoUnassigned = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Method1', useCases: ['uc1'] } },
      { data: { id: 'n2', label: 'Method2', useCases: ['uc2'] } }
    ],
    edges: []
  },
  useCases: [
    { id: 'uc1', name: 'Alpha', entryPointId: 'n1', nodeIds: ['n1'] },
    { id: 'uc2', name: 'Beta', entryPointId: 'n2', nodeIds: ['n2'] }
  ],
  metadata: {}
}

// Mock graph with zero use cases
const mockGraphNoUseCases = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Method1', useCases: [] } }
    ],
    edges: []
  },
  useCases: [],
  metadata: {}
}

describe('UseCaseSidebar', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState() // Reset singleton state between tests
  })

  it('should_render_use_cases_when_graph_loaded', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const items = wrapper.findAll('.use-case-item')
    expect(items.length).toBe(3) // 2 UCs + 1 unassigned
  })

  it('should_sort_use_cases_alphabetically', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const names = wrapper.findAll('.use-case-name')
    expect(names[0].text()).toBe('Alpha') // First alphabetically
    expect(names[1].text()).toBe('Beta')  // Second alphabetically
    expect(names[2].text()).toBe('Unassigned') // Last
  })

  it('should_display_correct_node_counts', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const counts = wrapper.findAll('.use-case-count')
    // Alpha has 1 node, Beta has 1 node, Unassigned has 1
    expect(counts[0].text()).toBe('1')
    expect(counts[1].text()).toBe('1')
    expect(counts[2].text()).toBe('1')
  })

  it('should_display_unassigned_count', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const unassigned = wrapper.find('.unassigned')
    expect(unassigned.exists()).toBe(true)
    expect(unassigned.find('.use-case-count').text()).toBe('1')
  })

  it('should_not_show_unassigned_when_all_nodes_have_use_cases', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphNoUnassigned)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const unassigned = wrapper.find('.unassigned')
    expect(unassigned.exists()).toBe(false)

    const items = wrapper.findAll('.use-case-item')
    expect(items.length).toBe(2) // Only 2 UCs, no unassigned
  })

  it('should_show_loading_skeleton_when_loading', async () => {
    // Create a promise that never resolves to simulate loading
    global.fetch = vi.fn().mockImplementation(() => new Promise(() => {}))

    const wrapper = mount(UseCaseSidebar)

    // Wait for onMounted to trigger fetchGraph which sets loading=true
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.sidebar-loading').exists()).toBe(true)
    expect(wrapper.findAll('.skeleton-item').length).toBe(4)
  })

  it('should_show_empty_state_when_no_graph', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 404,
      statusText: 'Not Found'
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    expect(wrapper.find('.sidebar-empty').exists()).toBe(true)
    expect(wrapper.text()).toContain('No graph loaded')
    expect(wrapper.text()).toContain('sg analyze')
  })

  it('should_display_color_indicators_for_use_cases', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const colorIndicators = wrapper.findAll('.use-case-color')
    expect(colorIndicators.length).toBe(3) // 2 UCs + 1 unassigned

    // Each should have a background color style
    colorIndicators.forEach(indicator => {
      const style = indicator.attributes('style')
      expect(style).toContain('background-color')
    })
  })

  it('should_handle_graph_with_zero_use_cases', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphNoUseCases)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Should show only unassigned since there are no use cases
    const items = wrapper.findAll('.use-case-item')
    expect(items.length).toBe(1)

    const unassigned = wrapper.find('.unassigned')
    expect(unassigned.exists()).toBe(true)
    expect(unassigned.find('.use-case-count').text()).toBe('1')
  })

  it('should_show_header_with_use_cases_title', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const header = wrapper.find('.sidebar-header h2')
    expect(header.exists()).toBe(true)
    expect(header.text()).toBe('Use Cases')
  })

  it('should_show_error_state_when_api_fails', async () => {
    global.fetch = vi.fn().mockRejectedValue(new Error('Network error'))

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    expect(wrapper.find('.sidebar-error').exists()).toBe(true)
    expect(wrapper.find('.error-title').text()).toBe('Failed to load')
    expect(wrapper.find('.error-message').text()).toBe('Network error')
  })

  it('should_show_error_state_when_api_returns_500', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 500,
      statusText: 'Internal Server Error'
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    expect(wrapper.find('.sidebar-error').exists()).toBe(true)
    expect(wrapper.find('.error-message').text()).toContain('500')
  })

  it('should_show_no_use_cases_message_when_graph_has_zero_use_cases_and_all_assigned', async () => {
    // Graph exists but has no use cases defined and no unassigned nodes
    const mockGraphAllAssignedNoUC = {
      elements: {
        nodes: [
          { data: { id: 'n1', label: 'Method1', useCases: ['uc1'] } } // Has UC but UC not in useCases array
        ],
        edges: []
      },
      useCases: [], // No use cases defined
      metadata: {}
    }

    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphAllAssignedNoUC)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Should show "No use cases found" message
    expect(wrapper.find('.sidebar-empty').exists()).toBe(true)
    expect(wrapper.text()).toContain('No use cases found')
    expect(wrapper.text()).toContain('@UseCase')
  })

  it('should_have_aria_labels_for_accessibility', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Check ARIA attributes
    expect(wrapper.find('aside').attributes('aria-label')).toBe('Use case navigation')
    expect(wrapper.find('.use-case-list').attributes('role')).toBe('list')
    expect(wrapper.find('.use-case-list').attributes('aria-label')).toBe('Use cases')
  })
})
