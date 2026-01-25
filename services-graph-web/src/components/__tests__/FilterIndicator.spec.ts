/**
 * Tests for FilterIndicator component
 * Story 3.1: Filter Graph by Use Case (AC #2, #3)
 */

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import FilterIndicator from '../FilterIndicator.vue'
import { _resetFilterState, useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { _resetGraphState } from '@/composables/useGraph'
import type { Graph } from '@/types'

const mockGraph: Graph = {
  elements: { nodes: [], edges: [] },
  useCases: [
    { id: 'order-creation', name: 'OrderCreation', entryPointId: 'e1', nodeIds: ['n1'] },
    { id: 'payment-processing', name: 'PaymentProcessing', entryPointId: 'e2', nodeIds: ['n2'] }
  ],
  metadata: { projectName: 'test', nodeCount: 2, edgeCount: 0 }
}

describe('FilterIndicator', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetFilterState()
    _resetGraphState()

    // Mock API call for useGraph
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })
  })

  it('should_not_render_when_no_filter_active', async () => {
    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-indicator').exists()).toBe(false)
  })

  it('should_display_use_case_name_when_filtered', async () => {
    // Set filter before mounting
    const { setFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-indicator').exists()).toBe(true)
    expect(wrapper.find('.filter-label').text()).toBe('Filtering: OrderCreation')
  })

  it('should_display_correct_color_dot', async () => {
    const { setFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    const dot = wrapper.find('.filter-dot')
    expect(dot.exists()).toBe(true)
    // Color should be applied via style
    expect(dot.attributes('style')).toContain('background-color')
  })

  it('should_clear_filter_on_button_click', async () => {
    const { setFilter, activeUseCaseFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(activeUseCaseFilter.value).toBe('order-creation')

    const clearButton = wrapper.find('.clear-button')
    await clearButton.trigger('click')

    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_show_unassigned_label_for_unassigned_filter', async () => {
    const { setFilter } = useFilters()
    setFilter(UNASSIGNED_FILTER_ID)

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-label').text()).toBe('Filtering: Unassigned')
  })

  it('should_have_accessible_clear_button', async () => {
    const { setFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    const clearButton = wrapper.find('.clear-button')
    expect(clearButton.attributes('aria-label')).toBe('Clear filter')
    expect(clearButton.attributes('title')).toContain('Clear filter')
  })

  it('should_have_status_role_for_accessibility', async () => {
    const { setFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-indicator').attributes('role')).toBe('status')
    expect(wrapper.find('.filter-indicator').attributes('aria-live')).toBe('polite')
  })

  it('should_hide_when_filter_cleared', async () => {
    const { setFilter, clearFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-indicator').exists()).toBe(true)

    clearFilter()
    await flushPromises()

    expect(wrapper.find('.filter-indicator').exists()).toBe(false)
  })

  it('should_update_when_filter_changes', async () => {
    const { setFilter } = useFilters()
    setFilter('order-creation')

    const wrapper = mount(FilterIndicator)
    await flushPromises()

    expect(wrapper.find('.filter-label').text()).toBe('Filtering: OrderCreation')

    setFilter('payment-processing')
    await flushPromises()

    expect(wrapper.find('.filter-label').text()).toBe('Filtering: PaymentProcessing')
  })
})
