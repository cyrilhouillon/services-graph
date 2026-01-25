/**
 * Tests for App component
 * Story 3.1: Filter Graph by Use Case (keyboard shortcuts)
 */

import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import App from '../App.vue'
import { _resetGraphState } from '@/composables/useGraph'
import { _resetFilterState, useFilters } from '@/composables/useFilters'
import { _resetDependencyTreeState, useDependencyTree } from '@/composables/useDependencyTree'
import type { Graph } from '@/types'

// Mock cytoscape
vi.mock('cytoscape', () => {
  const cytoscape = vi.fn(() => ({
    on: vi.fn(),
    elements: vi.fn().mockReturnValue({ remove: vi.fn() }),
    add: vi.fn(),
    layout: vi.fn().mockReturnValue({ run: vi.fn() }),
    destroy: vi.fn(),
    batch: vi.fn((cb: () => void) => cb()),
    nodes: vi.fn(() => ({ forEach: vi.fn() })),
    edges: vi.fn(() => ({ forEach: vi.fn() }))
  }))
  cytoscape.use = vi.fn()
  return { default: cytoscape }
})

vi.mock('cytoscape-fcose', () => ({
  default: vi.fn()
}))

const mockGraph: Graph = {
  elements: { nodes: [], edges: [] },
  useCases: [
    { id: 'beta-uc', name: 'Beta', entryPointId: 'e1', nodeIds: ['n1'] },
    { id: 'alpha-uc', name: 'Alpha', entryPointId: 'e2', nodeIds: ['n2'] },
    { id: 'gamma-uc', name: 'Gamma', entryPointId: 'e3', nodeIds: ['n3'] }
  ],
  metadata: { projectName: 'test', nodeCount: 3, edgeCount: 0 }
}

describe('App keyboard shortcuts', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState()
    _resetFilterState()
    _resetDependencyTreeState()

    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraph)
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('should_toggle_filter_when_number_key_pressed', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()
    expect(activeUseCaseFilter.value).toBeNull()

    // Simulate pressing '1' key (should be first alphabetically = Alpha)
    const event = new KeyboardEvent('keydown', { key: '1' })
    window.dispatchEvent(event)
    await flushPromises()

    // Should be 'alpha-uc' because use cases are sorted alphabetically
    expect(activeUseCaseFilter.value).toBe('alpha-uc')

    wrapper.unmount()
  })

  it('should_clear_filter_when_0_pressed', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter, setFilter } = useFilters()

    // Set a filter first
    setFilter('alpha-uc')
    expect(activeUseCaseFilter.value).toBe('alpha-uc')

    // Press '0' to clear
    const event = new KeyboardEvent('keydown', { key: '0' })
    window.dispatchEvent(event)
    await flushPromises()

    expect(activeUseCaseFilter.value).toBeNull()

    wrapper.unmount()
  })

  it('should_toggle_filter_off_when_same_key_pressed_twice', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()

    // Press '1' to set filter
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '1' }))
    await flushPromises()
    expect(activeUseCaseFilter.value).toBe('alpha-uc')

    // Press '1' again to toggle off
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '1' }))
    await flushPromises()
    expect(activeUseCaseFilter.value).toBeNull()

    wrapper.unmount()
  })

  it('should_switch_filter_when_different_number_pressed', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()

    // Press '1' for Alpha
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '1' }))
    await flushPromises()
    expect(activeUseCaseFilter.value).toBe('alpha-uc')

    // Press '2' for Beta
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '2' }))
    await flushPromises()
    expect(activeUseCaseFilter.value).toBe('beta-uc')

    wrapper.unmount()
  })

  it('should_ignore_keys_when_typing_in_input', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()

    // Create a mock input element as the target
    const input = document.createElement('input')
    const event = new KeyboardEvent('keydown', { key: '1' })
    Object.defineProperty(event, 'target', { value: input })
    window.dispatchEvent(event)
    await flushPromises()

    // Should NOT set filter because we're in an input
    expect(activeUseCaseFilter.value).toBeNull()

    wrapper.unmount()
  })

  it('should_ignore_number_keys_beyond_use_case_count', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()

    // Press '9' (we only have 3 use cases)
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '9' }))
    await flushPromises()

    // Should remain null - no use case at index 8
    expect(activeUseCaseFilter.value).toBeNull()

    wrapper.unmount()
  })

  it('should_sort_use_cases_alphabetically_for_shortcuts', async () => {
    const wrapper = mount(App)
    await flushPromises()

    const { activeUseCaseFilter } = useFilters()

    // mockGraph has: Beta, Alpha, Gamma (order in array)
    // Alphabetically: Alpha (1), Beta (2), Gamma (3)

    window.dispatchEvent(new KeyboardEvent('keydown', { key: '3' }))
    await flushPromises()

    // Key 3 should be Gamma (third alphabetically)
    expect(activeUseCaseFilter.value).toBe('gamma-uc')

    wrapper.unmount()
  })

  it('should_reset_depth_to_all_with_a_key_when_filter_active', async () => {
    // Set up depth limit first
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(2)
    expect(depthLimit.value).toBe(2)

    const wrapper = mount(App)
    await flushPromises()

    const { setFilter } = useFilters()

    // Activate filter
    setFilter('alpha-uc')
    await flushPromises()

    // Press 'a' to reset depth
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'a' }))
    await flushPromises()

    expect(depthLimit.value).toBeNull()

    wrapper.unmount()
  })

  it('should_ignore_depth_shortcuts_when_no_filter_active', async () => {
    // Set up depth limit first
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(3)
    expect(depthLimit.value).toBe(3)

    const wrapper = mount(App)
    await flushPromises()

    // No filter active - press 'a' which should be ignored
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'a' }))
    await flushPromises()

    // Depth should remain unchanged because no filter is active
    expect(depthLimit.value).toBe(3)

    wrapper.unmount()
  })

  it('should_ignore_plus_key_when_no_filter_active', async () => {
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(2)

    const wrapper = mount(App)
    await flushPromises()

    // No filter active - press '+' which should be ignored
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '+' }))
    await flushPromises()

    // Depth should remain unchanged
    expect(depthLimit.value).toBe(2)

    wrapper.unmount()
  })

  it('should_ignore_minus_key_when_no_filter_active', async () => {
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(2)

    const wrapper = mount(App)
    await flushPromises()

    // No filter active - press '-' which should be ignored
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '-' }))
    await flushPromises()

    // Depth should remain unchanged
    expect(depthLimit.value).toBe(2)

    wrapper.unmount()
  })

  it('should_ignore_equals_key_when_no_filter_active', async () => {
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(2)

    const wrapper = mount(App)
    await flushPromises()

    // No filter active - press '=' which should be ignored
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '=' }))
    await flushPromises()

    // Depth should remain unchanged
    expect(depthLimit.value).toBe(2)

    wrapper.unmount()
  })

  it('should_ignore_underscore_key_when_no_filter_active', async () => {
    const { setDepthLimit, depthLimit } = useDependencyTree()
    setDepthLimit(2)

    const wrapper = mount(App)
    await flushPromises()

    // No filter active - press '_' which should be ignored
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '_' }))
    await flushPromises()

    // Depth should remain unchanged
    expect(depthLimit.value).toBe(2)

    wrapper.unmount()
  })
})
