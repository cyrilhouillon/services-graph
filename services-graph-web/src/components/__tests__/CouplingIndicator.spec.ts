/**
 * Tests for CouplingIndicator component
 * Story 3.2: Display Coupling Indicators Between Use Cases
 */

import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, VueWrapper } from '@vue/test-utils'
import { ref } from 'vue'
import CouplingIndicator from '../CouplingIndicator.vue'
import { HIGH_COUPLING_THRESHOLD } from '@/constants/coupling'
import type { CouplingData } from '@/composables/useCoupling'
import type { Graph } from '@/types'

// Mock useGraph for color lookups
vi.mock('@/composables/useGraph', () => {
  const mockGraph = ref<Graph | null>({
    elements: { nodes: [], edges: [] },
    useCases: [
      { id: 'UC1', name: 'Use Case 1', entryPointId: 'e1', nodeIds: [] },
      { id: 'UC2', name: 'Use Case 2', entryPointId: 'e2', nodeIds: [] },
      { id: 'UC3', name: 'Use Case 3', entryPointId: 'e3', nodeIds: [] },
      { id: 'UC4', name: 'Use Case 4', entryPointId: 'e4', nodeIds: [] },
      { id: 'UC5', name: 'Use Case 5', entryPointId: 'e5', nodeIds: [] },
      { id: 'UC6', name: 'Use Case 6', entryPointId: 'e6', nodeIds: [] },
      { id: 'UC7', name: 'Use Case 7', entryPointId: 'e7', nodeIds: [] }
    ]
  })

  return {
    useGraph: () => ({
      graph: mockGraph,
      loading: ref(false),
      error: ref(null),
      refresh: vi.fn()
    })
  }
})

describe('CouplingIndicator', () => {
  function createWrapper(
    useCaseId: string,
    couplingData: CouplingData | undefined
  ): VueWrapper {
    return mount(CouplingIndicator, {
      props: {
        useCaseId,
        couplingData
      }
    })
  }

  // Use exported constant for threshold tests
  const ABOVE_THRESHOLD = HIGH_COUPLING_THRESHOLD + 1
  const AT_THRESHOLD = HIGH_COUPLING_THRESHOLD

  describe('rendering', () => {
    it('should_not_render_when_coupling_data_undefined', () => {
      const wrapper = createWrapper('UC1', undefined)

      expect(wrapper.find('.coupling-indicator').exists()).toBe(false)
    })

    it('should_not_render_when_coupling_is_zero', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 0,
        breakdown: []
      })

      expect(wrapper.find('.coupling-indicator').exists()).toBe(false)
    })

    it('should_render_when_coupling_exists', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      expect(wrapper.find('.coupling-indicator').exists()).toBe(true)
    })

    it('should_display_total_shared_count', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 12,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 12 }
        ]
      })

      expect(wrapper.find('.coupling-count').text()).toBe('12')
    })

    it('should_display_link_emoji_icon', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      const icon = wrapper.find('.coupling-icon')
      expect(icon.exists()).toBe(true)
      expect(icon.text()).toContain('\u{1F517}') // Link emoji
    })
  })

  describe('high coupling highlighting', () => {
    it('should_not_highlight_when_coupling_at_threshold', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: AT_THRESHOLD, // Exactly at threshold, not above
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: AT_THRESHOLD }
        ]
      })

      expect(wrapper.find('.coupling-indicator').classes()).not.toContain('high-coupling')
    })

    it('should_highlight_when_high_coupling', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: ABOVE_THRESHOLD, // Above threshold
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: ABOVE_THRESHOLD }
        ]
      })

      expect(wrapper.find('.coupling-indicator').classes()).toContain('high-coupling')
    })

    it('should_highlight_when_very_high_coupling', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 50,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 50 }
        ]
      })

      expect(wrapper.find('.coupling-indicator').classes()).toContain('high-coupling')
    })
  })

  describe('tooltip', () => {
    it('should_not_show_tooltip_initially', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      expect(wrapper.find('.coupling-tooltip').exists()).toBe(false)
    })

    it('should_show_tooltip_on_hover', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      expect(wrapper.find('.coupling-tooltip').exists()).toBe(true)
    })

    it('should_hide_tooltip_on_mouse_leave', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')
      expect(wrapper.find('.coupling-tooltip').exists()).toBe(true)

      await wrapper.find('.coupling-indicator').trigger('mouseleave')
      expect(wrapper.find('.coupling-tooltip').exists()).toBe(false)
    })

    it('should_show_tooltip_on_focus', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('focus')

      expect(wrapper.find('.coupling-tooltip').exists()).toBe(true)
    })

    it('should_hide_tooltip_on_blur', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('focus')
      expect(wrapper.find('.coupling-tooltip').exists()).toBe(true)

      await wrapper.find('.coupling-indicator').trigger('blur')
      expect(wrapper.find('.coupling-tooltip').exists()).toBe(false)
    })

    it('should_display_breakdown_in_tooltip', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 8,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 },
          { useCaseId: 'UC3', useCaseName: 'Use Case 3', sharedCount: 3 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      const items = wrapper.findAll('.tooltip-item')
      expect(items).toHaveLength(2)

      expect(items[0].find('.tooltip-name').text()).toBe('Use Case 2')
      expect(items[0].find('.tooltip-count').text()).toBe('5')

      expect(items[1].find('.tooltip-name').text()).toBe('Use Case 3')
      expect(items[1].find('.tooltip-count').text()).toBe('3')
    })

    it('should_display_color_dots_in_tooltip', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      const dot = wrapper.find('.tooltip-dot')
      expect(dot.exists()).toBe(true)
      expect(dot.attributes('style')).toContain('background-color')
    })

    it('should_truncate_breakdown_when_more_than_5', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 21,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 },
          { useCaseId: 'UC3', useCaseName: 'Use Case 3', sharedCount: 4 },
          { useCaseId: 'UC4', useCaseName: 'Use Case 4', sharedCount: 4 },
          { useCaseId: 'UC5', useCaseName: 'Use Case 5', sharedCount: 3 },
          { useCaseId: 'UC6', useCaseName: 'Use Case 6', sharedCount: 3 },
          { useCaseId: 'UC7', useCaseName: 'Use Case 7', sharedCount: 2 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      const items = wrapper.findAll('.tooltip-item')
      expect(items).toHaveLength(5) // Only 5 shown

      const moreText = wrapper.find('.tooltip-more')
      expect(moreText.exists()).toBe(true)
      expect(moreText.text()).toContain('1 more')
    })

    it('should_not_show_more_text_when_5_or_fewer', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 15,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 },
          { useCaseId: 'UC3', useCaseName: 'Use Case 3', sharedCount: 4 },
          { useCaseId: 'UC4', useCaseName: 'Use Case 4', sharedCount: 3 },
          { useCaseId: 'UC5', useCaseName: 'Use Case 5', sharedCount: 2 },
          { useCaseId: 'UC6', useCaseName: 'Use Case 6', sharedCount: 1 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      expect(wrapper.find('.tooltip-more').exists()).toBe(false)
    })
  })

  describe('accessibility', () => {
    it('should_have_accessible_aria_label', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      const indicator = wrapper.find('.coupling-indicator')
      expect(indicator.attributes('aria-label')).toBe('5 shared nodes with other use cases')
    })

    it('should_have_singular_aria_label_for_one_node', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 1,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 1 }
        ]
      })

      const indicator = wrapper.find('.coupling-indicator')
      expect(indicator.attributes('aria-label')).toBe('1 shared node with other use cases')
    })

    it('should_be_keyboard_focusable', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      const indicator = wrapper.find('.coupling-indicator')
      expect(indicator.attributes('tabindex')).toBe('0')
    })

    it('should_have_img_role', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      const indicator = wrapper.find('.coupling-indicator')
      expect(indicator.attributes('role')).toBe('img')
    })

    it('should_have_tooltip_role', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      const tooltip = wrapper.find('.coupling-tooltip')
      expect(tooltip.attributes('role')).toBe('tooltip')
    })

    it('should_hide_icon_from_screen_readers', () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      const icon = wrapper.find('.coupling-icon')
      expect(icon.attributes('aria-hidden')).toBe('true')
    })

    it('should_have_aria_describedby_when_tooltip_visible', async () => {
      const wrapper = createWrapper('UC1', {
        totalShared: 5,
        breakdown: [
          { useCaseId: 'UC2', useCaseName: 'Use Case 2', sharedCount: 5 }
        ]
      })

      // Initially no aria-describedby
      expect(wrapper.find('.coupling-indicator').attributes('aria-describedby')).toBeUndefined()

      // Show tooltip
      await wrapper.find('.coupling-indicator').trigger('mouseenter')

      // Now should have aria-describedby pointing to tooltip
      const indicatorAttrs = wrapper.find('.coupling-indicator').attributes()
      expect(indicatorAttrs['aria-describedby']).toBe('coupling-tooltip-UC1')

      // Tooltip should have matching id
      const tooltip = wrapper.find('.coupling-tooltip')
      expect(tooltip.attributes('id')).toBe('coupling-tooltip-UC1')
    })
  })
})
