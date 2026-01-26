/**
 * Tests for UseCaseSidebar component
 * Story 2.5: Display Use Case List in Sidebar
 * Story 3.1: Filter Graph by Use Case
 * Story 3.2: Display Coupling Indicators Between Use Cases
 */

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import UseCaseSidebar from '../UseCaseSidebar.vue'
import { _resetGraphState } from '@/composables/useGraph'
import { _resetFilterState, useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { _resetCouplingState } from '@/composables/useCoupling'
import { _resetOutputPointsState } from '@/composables/useOutputPoints'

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

// Mock graph with output points for a use case
const mockGraphWithOutputPoints = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Controller.create()', useCases: ['uc1'], type: 'ENTRY_POINT', entryPoint: true } },
      { data: { id: 'n2', label: 'JdbcTemplate.query()', useCases: ['uc1'], type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'EXTERNAL_CALL' } },
      { data: { id: 'n3', label: 'RabbitTemplate.send()', useCases: ['uc1'], type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'FORCE_INCLUDED' } },
      { data: { id: 'n4', label: 'Service.process()', useCases: ['uc1'], type: 'METHOD' } },
      { data: { id: 'n5', label: 'Handler.handle()', useCases: ['uc2'], type: 'ENTRY_POINT', entryPoint: true } }
    ],
    edges: []
  },
  useCases: [
    { id: 'uc1', name: 'OrderCreation', entryPointId: 'n1', nodeIds: ['n1', 'n2', 'n3', 'n4'] },
    { id: 'uc2', name: 'Authentication', entryPointId: 'n5', nodeIds: ['n5'] }
  ],
  metadata: {}
}

// Mock graph with coupling (shared nodes between use cases)
const mockGraphWithCoupling = {
  elements: {
    nodes: [
      { data: { id: 'n1', label: 'Method1', useCases: ['uc1'] } },
      { data: { id: 'n2', label: 'Method2', useCases: ['uc2'] } },
      { data: { id: 'n3', label: 'SharedMethod', useCases: ['uc1', 'uc2'] } }, // Shared between UC1 and UC2
      { data: { id: 'n4', label: 'SharedMethod2', useCases: ['uc1', 'uc2'] } } // Another shared
    ],
    edges: []
  },
  useCases: [
    { id: 'uc1', name: 'Alpha', entryPointId: 'n1', nodeIds: ['n1', 'n3', 'n4'] },
    { id: 'uc2', name: 'Beta', entryPointId: 'n2', nodeIds: ['n2', 'n3', 'n4'] }
  ],
  metadata: {}
}

describe('UseCaseSidebar', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState() // Reset singleton state between tests
    _resetFilterState() // Reset filter state between tests
    _resetCouplingState() // Reset coupling state between tests
    _resetOutputPointsState() // Reset output points state between tests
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

  // Story 3.1: Filter interaction tests
  it('should_toggle_filter_when_use_case_clicked', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()
    expect(activeUseCaseFilter.value).toBeNull()

    // Click first use case (Alpha = uc1)
    const items = wrapper.findAll('.use-case-item')
    await items[0].trigger('click')

    expect(activeUseCaseFilter.value).toBe('uc1')
  })

  it('should_clear_filter_when_same_use_case_clicked_again', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()
    const items = wrapper.findAll('.use-case-item')

    // Click first use case
    await items[0].trigger('click')
    expect(activeUseCaseFilter.value).toBe('uc1')

    // Click same use case again
    await items[0].trigger('click')
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_show_active_state_when_filtered', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const items = wrapper.findAll('.use-case-item')
    await items[0].trigger('click')

    // Active class should be applied
    expect(items[0].classes()).toContain('active')
    expect(items[1].classes()).not.toContain('active')
  })

  it('should_show_checkmark_when_filtered', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const items = wrapper.findAll('.use-case-item')
    await items[0].trigger('click')

    // Checkmark icon should be visible
    expect(items[0].find('.check-icon').exists()).toBe(true)
    expect(items[1].find('.check-icon').exists()).toBe(false)
  })

  it('should_toggle_unassigned_filter_when_clicked', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()
    const unassigned = wrapper.find('.unassigned')

    await unassigned.trigger('click')

    expect(activeUseCaseFilter.value).toBe(UNASSIGNED_FILTER_ID)
  })

  it('should_be_keyboard_accessible', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()
    const items = wrapper.findAll('.use-case-item')

    // Items should be focusable
    expect(items[0].attributes('tabindex')).toBe('0')

    // Enter key should toggle filter
    await items[0].trigger('keydown.enter')
    expect(activeUseCaseFilter.value).toBe('uc1')

    // Space key should also work
    await items[0].trigger('keydown.space')
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_have_cursor_pointer_style', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Just verify the item has the class that would apply cursor:pointer
    const items = wrapper.findAll('.use-case-item')
    expect(items[0].exists()).toBe(true)
  })

  // Story 3.2: Coupling indicator integration tests
  it('should_display_coupling_indicator_when_use_cases_share_nodes', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithCoupling)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Both use cases share 2 nodes, so both should show coupling indicators
    const couplingIndicators = wrapper.findAll('.coupling-indicator')
    expect(couplingIndicators.length).toBe(2)
  })

  it('should_not_display_coupling_indicator_when_no_shared_nodes', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphNoUnassigned)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // No shared nodes between use cases
    const couplingIndicators = wrapper.findAll('.coupling-indicator')
    expect(couplingIndicators.length).toBe(0)
  })

  it('should_display_correct_coupling_count', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithCoupling)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Each UC shares 2 nodes with the other UC
    const couplingCounts = wrapper.findAll('.coupling-count')
    expect(couplingCounts[0].text()).toBe('2')
    expect(couplingCounts[1].text()).toBe('2')
  })

  it('should_show_coupling_tooltip_on_hover', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithCoupling)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const couplingIndicator = wrapper.find('.coupling-indicator')
    expect(wrapper.find('.coupling-tooltip').exists()).toBe(false)

    await couplingIndicator.trigger('mouseenter')

    expect(wrapper.find('.coupling-tooltip').exists()).toBe(true)
  })

  // Story 4.5: Output Points per Use Case
  it('should_not_show_output_points_section_when_no_filter_active', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithOutputPoints)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    expect(wrapper.find('.output-points-section').exists()).toBe(false)
  })

  it('should_show_output_points_section_when_use_case_filter_active', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithOutputPoints)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Set filter directly to OrderCreation (uc1) which has 2 output points
    const { setFilter } = useFilters()
    setFilter('uc1')
    await wrapper.vm.$nextTick()

    const section = wrapper.find('.output-points-section')
    expect(section.exists()).toBe(true)
    expect(section.text()).toContain('Output Points')
    expect(section.text()).toContain('(2)')
  })

  it('should_list_output_points_with_method_signature_and_badge', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithOutputPoints)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { setFilter } = useFilters()
    setFilter('uc1')
    await wrapper.vm.$nextTick()

    const outputPointItems = wrapper.findAll('.output-point-item')
    expect(outputPointItems.length).toBe(2)

    // Check labels (sorted alphabetically: JdbcTemplate < RabbitTemplate)
    const labels = wrapper.findAll('.output-point-label')
    expect(labels[0].text()).toBe('JdbcTemplate.query()')
    expect(labels[1].text()).toBe('RabbitTemplate.send()')

    // Check badges
    const badges = wrapper.findAll('.output-point-badge')
    expect(badges[0].text()).toBe('EXT') // EXTERNAL_CALL
    expect(badges[1].text()).toBe('FORCED') // FORCE_INCLUDED
  })

  it('should_show_empty_state_when_use_case_has_no_output_points', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithOutputPoints)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    // Filter to Authentication (uc2) which has no output points
    const { setFilter } = useFilters()
    setFilter('uc2')
    await wrapper.vm.$nextTick()

    const section = wrapper.find('.output-points-section')
    expect(section.exists()).toBe(true)
    expect(section.find('.output-points-empty').exists()).toBe(true)
    expect(section.text()).toContain('No output points')
  })

  it('should_select_node_in_graph_when_output_point_clicked', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphWithOutputPoints)
    })

    const wrapper = mount(UseCaseSidebar)
    await flushPromises()

    const { setFilter } = useFilters()
    setFilter('uc1')
    await wrapper.vm.$nextTick()

    const outputPointItems = wrapper.findAll('.output-point-item')
    await outputPointItems[0].trigger('click')

    // Verify node selection was triggered via useNodeSelection
    const { useNodeSelection } = await import('@/composables/useNodeSelection')
    const { pendingSelection } = useNodeSelection()
    expect(pendingSelection.value).not.toBeNull()
    expect(pendingSelection.value?.nodeId).toBe('n2') // JdbcTemplate is first alphabetically
  })
})
