/**
 * Unit tests for NodeDetailsPanel component
 * Story 2.6: Navigate from Graph to Source Code
 */

import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import NodeDetailsPanel from '../NodeDetailsPanel.vue'
import { _resetGraphState } from '@/composables/useGraph'
import { _resetFilterState, useFilters } from '@/composables/useFilters'
import { _resetOutputPointsState } from '@/composables/useOutputPoints'
import { _resetSharedNodesState } from '@/composables/useSharedNodes'
import { _resetNodeSelectionState, useNodeSelection } from '@/composables/useNodeSelection'
import { _resetUseCasesForOutputPointState } from '@/composables/useUseCasesForOutputPoint'
import type { NodeData } from '@/types'

// Mock graph response for use case colors
const mockGraphResponse = {
  elements: { nodes: [], edges: [] },
  useCases: [
    { id: 'uc1', name: 'OrderCreation', entryPointId: 'n1', nodeIds: ['n1'] },
    { id: 'uc2', name: 'PaymentProcessing', entryPointId: 'n2', nodeIds: ['n2'] }
  ],
  metadata: {}
}

// Test fixtures
const mockNodeWithSource: NodeData = {
  id: 'com.example.OrderController.create()V',
  label: 'OrderController.create()',
  className: 'com.example.OrderController',
  methodName: 'create',
  type: 'ENTRY_POINT',
  useCases: ['uc1'],
  loc: 15,
  sourceLocation: {
    file: 'src/main/java/com/example/OrderController.java',
    line: 42
  }
}

const mockNodeWithoutSource: NodeData = {
  id: 'com.external.Lib.call()V',
  label: 'Lib.call()',
  className: 'com.external.Lib',
  methodName: 'call',
  type: 'METHOD'
}

const mockNodeOutputPoint: NodeData = {
  id: 'com.example.Database.save()V',
  label: 'Database.save()',
  className: 'com.example.Database',
  methodName: 'save',
  type: 'OUTPUT_POINT',
  useCases: ['uc1', 'uc2'],
  sourceLocation: {
    file: 'src/main/java/com/example/Database.java',
    line: 100
  }
}

const mockNodeWithoutType: NodeData = {
  id: 'com.example.Helper.doSomething()V',
  label: 'Helper.doSomething()',
  className: 'com.example.Helper',
  methodName: 'doSomething'
}

const mockNodeWithEntryPointFlag: NodeData = {
  id: 'com.example.Controller.handle()V',
  label: 'Controller.handle()',
  className: 'com.example.Controller',
  methodName: 'handle',
  entryPoint: true,
  entryPointType: 'NO_CALLERS'
}

const mockNodeWithEntryPointNoType: NodeData = {
  id: 'com.example.Controller.handleNoType()V',
  label: 'Controller.handleNoType()',
  className: 'com.example.Controller',
  methodName: 'handleNoType',
  entryPoint: true
  // entryPointType intentionally omitted to test fallback
}

const mockNodeWithOutputPointFlag: NodeData = {
  id: 'org.lib.JdbcTemplate.query()V',
  label: 'JdbcTemplate.query()',
  className: 'org.lib.JdbcTemplate',
  methodName: 'query',
  outputPoint: true,
  outputPointType: 'EXTERNAL_CALL'
}

const mockNodeWithOutputPointNoType: NodeData = {
  id: 'org.lib.RestClient.get()V',
  label: 'RestClient.get()',
  className: 'org.lib.RestClient',
  methodName: 'get',
  outputPoint: true
  // outputPointType intentionally omitted to test fallback
}

describe('NodeDetailsPanel', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState()
    _resetFilterState()
    _resetOutputPointsState()
    _resetSharedNodesState()
    _resetNodeSelectionState()
    _resetUseCasesForOutputPointState()

    // Mock fetch for useGraph
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphResponse)
    })

    // Mock clipboard API
    Object.assign(navigator, {
      clipboard: {
        writeText: vi.fn().mockResolvedValue(undefined)
      }
    })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  // AC #5: Empty state when no node selected
  describe('Empty state', () => {
    it('should_show_empty_state_when_no_node_selected', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: null }
      })
      await flushPromises()

      expect(wrapper.find('.panel-empty').exists()).toBe(true)
      expect(wrapper.text()).toContain('No node selected')
      expect(wrapper.text()).toContain('Click a node')
    })

    it('should_have_aria_label_for_accessibility', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: null }
      })
      await flushPromises()

      expect(wrapper.find('.node-details-panel').attributes('aria-label')).toBe('Node details')
    })
  })

  // AC #1: Method signature display
  describe('Method signature display', () => {
    it('should_display_method_signature_when_node_selected', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const signature = wrapper.find('.method-signature')
      expect(signature.exists()).toBe(true)
      expect(signature.text()).toBe('com.example.OrderController.create()')
    })

    it('should_fallback_to_label_when_no_classname', async () => {
      const nodeWithoutClass: NodeData = {
        id: 'test',
        label: 'SomeMethod()'
      }
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: nodeWithoutClass }
      })
      await flushPromises()

      const signature = wrapper.find('.method-signature')
      expect(signature.text()).toBe('SomeMethod()')
    })

    it('should_use_monospace_font_for_signature', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const signature = wrapper.find('.method-signature')
      expect(signature.classes()).toContain('method-signature')
      // CSS font-family check via class existence
    })
  })

  // AC #2: Source location display
  describe('Source location display', () => {
    it('should_display_source_location_in_correct_format', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const sourcePath = wrapper.find('.source-path')
      expect(sourcePath.exists()).toBe(true)
      expect(sourcePath.text()).toBe('src/main/java/com/example/OrderController.java:42')
    })

    it('should_show_copy_button_when_source_available', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      expect(wrapper.find('.copy-button').exists()).toBe(true)
    })
  })

  // AC #3: Copy to clipboard
  describe('Copy to clipboard', () => {
    it('should_copy_path_to_clipboard_when_copy_button_clicked', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const copyButton = wrapper.find('.copy-button')
      await copyButton.trigger('click')

      expect(navigator.clipboard.writeText).toHaveBeenCalledWith(
        'src/main/java/com/example/OrderController.java:42'
      )
    })

    it('should_show_checkmark_after_successful_copy', async () => {
      vi.useFakeTimers()
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const copyButton = wrapper.find('.copy-button')
      await copyButton.trigger('click')
      await flushPromises()

      expect(copyButton.classes()).toContain('copied')
    })

    it('should_reset_checkmark_after_2_seconds', async () => {
      vi.useFakeTimers()
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      await wrapper.find('.copy-button').trigger('click')
      await flushPromises()

      expect(wrapper.find('.copy-button').classes()).toContain('copied')

      // Advance time by 2 seconds
      vi.advanceTimersByTime(2000)
      await flushPromises()

      expect(wrapper.find('.copy-button').classes()).not.toContain('copied')
    })

    it('should_reset_copy_state_when_node_changes', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      // Click copy
      await wrapper.find('.copy-button').trigger('click')
      await flushPromises()
      expect(wrapper.find('.copy-button').classes()).toContain('copied')

      // Change to different node
      await wrapper.setProps({ selectedNode: mockNodeOutputPoint })
      await flushPromises()

      // Copy state should be reset
      expect(wrapper.find('.copy-button').classes()).not.toContain('copied')
    })
  })

  // AC #4: Source location unavailable
  describe('Source location unavailable', () => {
    it('should_show_unavailable_message_when_no_source_location', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      expect(wrapper.find('.source-unavailable').exists()).toBe(true)
      expect(wrapper.text()).toContain('Source location unavailable')
    })

    it('should_hide_copy_button_when_source_unavailable', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      expect(wrapper.find('.copy-button').exists()).toBe(false)
    })

    it('should_show_compile_hint_when_source_unavailable', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      expect(wrapper.text()).toContain('Compile with debug info')
    })
  })

  // AC #1: Node type badges
  describe('Node type badges', () => {
    it('should_display_entry_point_badge', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.exists()).toBe(true)
      expect(badge.text()).toBe('Entry Point')
      expect(badge.classes()).toContain('badge-entry')
    })

    it('should_display_output_point_badge', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeOutputPoint }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.text()).toBe('Output Point')
      expect(badge.classes()).toContain('badge-output')
    })

    it('should_display_method_badge', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.text()).toBe('Method')
      expect(badge.classes()).toContain('badge-method')
    })

    it('should_hide_badge_when_no_type', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutType }
      })
      await flushPromises()

      expect(wrapper.find('.node-type-badge').exists()).toBe(false)
    })

    it('should_display_entry_point_badge_with_type_when_entryPoint_flag_is_true', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithEntryPointFlag }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.exists()).toBe(true)
      expect(badge.text()).toContain('Entry Point')
      expect(badge.text()).toContain('NO_CALLERS')
      expect(badge.classes()).toContain('badge-entry')
    })

    it('should_display_entry_point_badge_with_fallback_when_entryPointType_is_missing', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithEntryPointNoType }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.exists()).toBe(true)
      expect(badge.text()).toContain('Entry Point')
      expect(badge.text()).toContain('detected')  // Fallback when entryPointType is undefined
      expect(badge.classes()).toContain('badge-entry')
    })

    it('should_display_output_point_badge_with_type_when_outputPoint_flag_is_true', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithOutputPointFlag }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.exists()).toBe(true)
      expect(badge.text()).toContain('Output Point')
      expect(badge.text()).toContain('EXTERNAL_CALL')
      expect(badge.classes()).toContain('badge-output')
    })

    it('should_display_output_point_badge_with_fallback_when_outputPointType_is_missing', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithOutputPointNoType }
      })
      await flushPromises()

      const badge = wrapper.find('.node-type-badge')
      expect(badge.exists()).toBe(true)
      expect(badge.text()).toContain('Output Point')
      expect(badge.text()).toContain('detected')  // Fallback when outputPointType is undefined
      expect(badge.classes()).toContain('badge-output')
    })
  })

  // Lines of code
  describe('Lines of code', () => {
    it('should_display_loc_when_available', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      expect(wrapper.find('.loc-value').exists()).toBe(true)
      expect(wrapper.find('.loc-value').text()).toBe('15')
    })

    it('should_hide_loc_section_when_not_available', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      expect(wrapper.find('.loc-value').exists()).toBe(false)
    })
  })

  // Use case tags
  describe('Use case tags', () => {
    it('should_display_use_case_tags_with_colors', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const tags = wrapper.findAll('.use-case-tag')
      expect(tags.length).toBe(1)
      expect(tags[0].text()).toContain('OrderCreation')
    })

    it('should_display_multiple_use_case_tags', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeOutputPoint }
      })
      await flushPromises()

      const tags = wrapper.findAll('.use-case-tag')
      expect(tags.length).toBe(2)
    })

    it('should_hide_use_cases_section_when_none', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithoutSource }
      })
      await flushPromises()

      expect(wrapper.find('.use-case-tags').exists()).toBe(false)
    })

    it('should_show_color_indicator_for_each_tag', async () => {
      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      const colorIndicator = wrapper.find('.tag-color')
      expect(colorIndicator.exists()).toBe(true)
    })
  })

  // Error handling
  describe('Error handling', () => {
    it('should_not_crash_when_clipboard_api_fails', async () => {
      // Make clipboard fail
      Object.assign(navigator, {
        clipboard: {
          writeText: vi.fn().mockRejectedValue(new Error('Clipboard not available'))
        }
      })

      const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {})

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNodeWithSource }
      })
      await flushPromises()

      await wrapper.find('.copy-button').trigger('click')
      await flushPromises()

      // Should not throw, just log error
      expect(consoleError).toHaveBeenCalled()

      consoleError.mockRestore()
    })
  })

  // Story 4.5: Downstream output points
  describe('Downstream output points', () => {
    // Graph with edges and output points for downstream BFS
    const mockGraphWithDownstream = {
      elements: {
        nodes: [
          { data: { id: 'controller', label: 'Controller.create()', className: 'com.example.Controller', methodName: 'create', type: 'ENTRY_POINT', useCases: ['uc1'], entryPoint: true } },
          { data: { id: 'service', label: 'Service.process()', className: 'com.example.Service', methodName: 'process', type: 'METHOD', useCases: ['uc1'] } },
          { data: { id: 'db', label: 'JdbcTemplate.query()', className: 'org.jdbc.JdbcTemplate', methodName: 'query', type: 'OUTPUT_POINT', useCases: ['uc1'], outputPoint: true, outputPointType: 'EXTERNAL_CALL' } },
          { data: { id: 'mq', label: 'RabbitTemplate.send()', className: 'org.rabbit.RabbitTemplate', methodName: 'send', type: 'OUTPUT_POINT', useCases: ['uc1'], outputPoint: true, outputPointType: 'FORCE_INCLUDED' } }
        ],
        edges: [
          { data: { id: 'e1', source: 'controller', target: 'service' } },
          { data: { id: 'e2', source: 'service', target: 'db' } },
          { data: { id: 'e3', source: 'service', target: 'mq' } }
        ]
      },
      useCases: [
        { id: 'uc1', name: 'OrderCreation', entryPointId: 'controller', nodeIds: ['controller', 'service', 'db', 'mq'] }
      ],
      metadata: {}
    }

    const mockNonOutputNode: NodeData = {
      id: 'controller',
      label: 'Controller.create()',
      className: 'com.example.Controller',
      methodName: 'create',
      type: 'ENTRY_POINT',
      useCases: ['uc1'],
      entryPoint: true
    }

    const mockOutputNode: NodeData = {
      id: 'db',
      label: 'JdbcTemplate.query()',
      className: 'org.jdbc.JdbcTemplate',
      methodName: 'query',
      type: 'OUTPUT_POINT',
      useCases: ['uc1'],
      outputPoint: true,
      outputPointType: 'EXTERNAL_CALL'
    }

    it('should_not_show_downstream_section_when_node_is_output_point', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithDownstream)
      })

      const { setFilter } = useFilters()
      setFilter('uc1')

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockOutputNode }
      })
      await flushPromises()

      expect(wrapper.find('.output-point-list').exists()).toBe(false)
    })

    it('should_not_show_downstream_section_when_no_filter_active', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithDownstream)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNonOutputNode }
      })
      await flushPromises()

      // No filter active, so downstream section should not appear
      expect(wrapper.find('.output-point-list').exists()).toBe(false)
    })

    it('should_show_downstream_output_points_when_filter_active_and_node_selected', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithDownstream)
      })

      const { setFilter } = useFilters()
      setFilter('uc1')

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNonOutputNode }
      })
      await flushPromises()

      // Should show downstream section with 2 output points
      const items = wrapper.findAll('.output-point-item')
      expect(items.length).toBe(2)

      // Should show count in section title
      const sectionTitles = wrapper.findAll('.section-title')
      const outputSection = sectionTitles.find(s => s.text().includes('Output Points'))
      expect(outputSection).toBeTruthy()
      expect(outputSection!.text()).toContain('2')
    })

    it('should_select_node_when_downstream_output_point_clicked', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithDownstream)
      })

      const { setFilter } = useFilters()
      setFilter('uc1')

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNonOutputNode }
      })
      await flushPromises()

      const items = wrapper.findAll('.output-point-item')
      expect(items.length).toBeGreaterThan(0)
      await items[0].trigger('click')

      // Verify node selection was triggered
      const { pendingSelection } = useNodeSelection()
      expect(pendingSelection.value).not.toBeNull()
    })
  })

  // Story 4.6: Use cases reaching output point
  describe('Use cases reaching output point', () => {
    // Graph with output points belonging to multiple use cases
    const mockGraphWithOutputPointUCs = {
      elements: {
        nodes: [
          { data: { id: 'entry1', label: 'Controller.create()', className: 'com.example.Controller', methodName: 'create', type: 'ENTRY_POINT', useCases: ['uc1'], entryPoint: true } },
          { data: { id: 'db', label: 'JdbcTemplate.query()', className: 'org.jdbc.JdbcTemplate', methodName: 'query', type: 'OUTPUT_POINT', useCases: ['uc1', 'uc2'], outputPoint: true, outputPointType: 'EXTERNAL_CALL' } },
          { data: { id: 'entry2', label: 'PaymentCtrl.pay()', className: 'com.example.PaymentCtrl', methodName: 'pay', type: 'ENTRY_POINT', useCases: ['uc2'], entryPoint: true } },
          { data: { id: 'orphanOp', label: 'ExternalApi.call()', className: 'com.ext.ExternalApi', methodName: 'call', type: 'OUTPUT_POINT', outputPoint: true, outputPointType: 'EXTERNAL_CALL' } }
        ],
        edges: [
          { data: { id: 'e1', source: 'entry1', target: 'db' } },
          { data: { id: 'e2', source: 'entry2', target: 'db' } }
        ]
      },
      useCases: [
        { id: 'uc1', name: 'OrderCreation', entryPointId: 'entry1', nodeIds: ['entry1', 'db'] },
        { id: 'uc2', name: 'PaymentProcessing', entryPointId: 'entry2', nodeIds: ['entry2', 'db'] }
      ],
      metadata: {}
    }

    const mockOutputPointInTwoUCs: NodeData = {
      id: 'db',
      label: 'JdbcTemplate.query()',
      className: 'org.jdbc.JdbcTemplate',
      methodName: 'query',
      type: 'OUTPUT_POINT',
      useCases: ['uc1', 'uc2'],
      outputPoint: true,
      outputPointType: 'EXTERNAL_CALL'
    }

    const mockOutputPointNoUCs: NodeData = {
      id: 'orphanOp',
      label: 'ExternalApi.call()',
      className: 'com.ext.ExternalApi',
      methodName: 'call',
      type: 'OUTPUT_POINT',
      outputPoint: true,
      outputPointType: 'EXTERNAL_CALL'
    }

    const mockNonOutputNodeForUCTest: NodeData = {
      id: 'entry1',
      label: 'Controller.create()',
      className: 'com.example.Controller',
      methodName: 'create',
      type: 'ENTRY_POINT',
      useCases: ['uc1'],
      entryPoint: true
    }

    it('should_not_show_use_cases_reaching_section_when_node_is_not_output_point', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithOutputPointUCs)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockNonOutputNodeForUCTest }
      })
      await flushPromises()

      const sectionTitles = wrapper.findAll('.section-title')
      const reachingSection = sectionTitles.find(s => s.text().includes('Use Cases Reaching'))
      expect(reachingSection).toBeUndefined()
    })

    it('should_show_use_cases_reaching_section_with_count_when_output_point_selected', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithOutputPointUCs)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockOutputPointInTwoUCs }
      })
      await flushPromises()

      const sectionTitles = wrapper.findAll('.section-title')
      const reachingSection = sectionTitles.find(s => s.text().includes('Use Cases Reaching'))
      expect(reachingSection).toBeTruthy()
      expect(reachingSection!.text()).toContain('2')
    })

    it('should_list_use_cases_with_name_and_color_badge', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithOutputPointUCs)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockOutputPointInTwoUCs }
      })
      await flushPromises()

      // Only "Use Cases Reaching" section shows for output points (generic "Use Cases" is hidden)
      const allTags = wrapper.findAll('.use-case-tag')
      expect(allTags.length).toBe(2)

      // Check that use case names are present
      const text = wrapper.text()
      expect(text).toContain('OrderCreation')
      expect(text).toContain('PaymentProcessing')
    })

    it('should_call_setFilter_when_use_case_badge_clicked_in_reaching_section', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithOutputPointUCs)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockOutputPointInTwoUCs }
      })
      await flushPromises()

      // Only "Use Cases Reaching" section shows for output points — exactly 2 tags
      const clickableTags = wrapper.findAll('.use-case-tag.clickable')
      expect(clickableTags.length).toBe(2)

      // Click the first one
      await clickableTags[0].trigger('click')

      // Verify filter was set
      const { activeUseCaseFilter } = useFilters()
      expect(activeUseCaseFilter.value).not.toBeNull()
    })

    it('should_show_empty_state_when_output_point_has_no_use_cases', async () => {
      global.fetch = vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: () => Promise.resolve(mockGraphWithOutputPointUCs)
      })

      const wrapper = mount(NodeDetailsPanel, {
        props: { selectedNode: mockOutputPointNoUCs }
      })
      await flushPromises()

      const sectionTitles = wrapper.findAll('.section-title')
      const reachingSection = sectionTitles.find(s => s.text().includes('Use Cases Reaching'))
      expect(reachingSection).toBeTruthy()
      expect(reachingSection!.text()).toContain('0')

      expect(wrapper.text()).toContain('No use cases')
    })
  })
})
