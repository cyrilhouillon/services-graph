/**
 * Tests for SharedNodesList component
 * Story 3.5: Identify Shared Classes Between Use Cases
 */

import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick, ref, computed } from 'vue'
import SharedNodesList from '../SharedNodesList.vue'
import type { SharedNodeInfo } from '@/composables/useSharedNodes'

// Mock data
let mockSharedNodesData: SharedNodeInfo[] = []

// Mock useSharedNodes
vi.mock('@/composables/useSharedNodes', () => ({
  useSharedNodes: () => ({
    sharedNodes: computed(() => mockSharedNodesData),
    sharedNodesCount: computed(() => mockSharedNodesData.length)
  }),
  _resetSharedNodesState: vi.fn()
}))

// Mock useNodeSelection
const mockSelectNode = vi.fn()
vi.mock('@/composables/useNodeSelection', () => ({
  useNodeSelection: () => ({
    selectNode: mockSelectNode
  })
}))

describe('SharedNodesList', () => {
  beforeEach(() => {
    mockSharedNodesData = []
    mockSelectNode.mockClear()
  })

  function createSharedNode(
    nodeId: string,
    className: string,
    methodName: string,
    useCases: string[]
  ): SharedNodeInfo {
    return {
      nodeId,
      label: `${className}.${methodName}`,
      className,
      methodName,
      useCases,
      useCaseCount: useCases.length
    }
  }

  it('should_not_render_when_no_shared_nodes', () => {
    mockSharedNodesData = []

    const wrapper = mount(SharedNodesList)

    expect(wrapper.find('.shared-nodes-section').exists()).toBe(false)
  })

  it('should_render_section_when_shared_nodes_exist', () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)

    expect(wrapper.find('.shared-nodes-section').exists()).toBe(true)
  })

  it('should_display_shared_count_badge', () => {
    mockSharedNodesData = [
      createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2']),
      createSharedNode('n2', 'ClassB', 'method2', ['UC1', 'UC2', 'UC3'])
    ]

    const wrapper = mount(SharedNodesList)

    expect(wrapper.find('.shared-count').text()).toBe('2')
  })

  it('should_be_collapsed_by_default', () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)

    const content = wrapper.find('.section-content')
    // v-show hides with display:none, not by removing the element
    expect(content.isVisible()).toBe(false)
  })

  it('should_expand_on_header_click', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)

    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    expect(wrapper.find('.section-content').isVisible()).toBe(true)
  })

  it('should_group_nodes_by_class_name', async () => {
    mockSharedNodesData = [
      createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2']),
      createSharedNode('n2', 'ClassA', 'method2', ['UC1', 'UC2']),
      createSharedNode('n3', 'ClassB', 'process', ['UC1', 'UC2'])
    ]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    const groups = wrapper.findAll('.class-group')
    expect(groups).toHaveLength(2)

    // First group should be ClassA with 2 methods
    const classAGroup = groups[0]
    expect(classAGroup.find('.class-name').text()).toBe('ClassA')
    expect(classAGroup.findAll('.shared-node-item')).toHaveLength(2)

    // Second group should be ClassB with 1 method
    const classBGroup = groups[1]
    expect(classBGroup.find('.class-name').text()).toBe('ClassB')
    expect(classBGroup.findAll('.shared-node-item')).toHaveLength(1)
  })

  it('should_display_method_name_with_dot_prefix', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'processOrder', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    expect(wrapper.find('.method-name').text()).toBe('.processOrder')
  })

  it('should_display_use_case_count_badge', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2', 'UC3'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    expect(wrapper.find('.uc-count').text()).toBe('×3')
  })

  it('should_apply_high_coupling_class_for_3_or_more_use_cases', async () => {
    mockSharedNodesData = [
      createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2']),
      createSharedNode('n2', 'ClassB', 'method2', ['UC1', 'UC2', 'UC3'])
    ]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    const badges = wrapper.findAll('.uc-count')
    // First node has 2 UCs - no high-coupling class
    expect(badges[0].classes()).not.toContain('high-coupling')
    // Second node has 3 UCs - has high-coupling class
    expect(badges[1].classes()).toContain('high-coupling')
  })

  it('should_call_selectNode_on_item_click', async () => {
    mockSharedNodesData = [createSharedNode('node-123', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    await wrapper.find('.shared-node-item').trigger('click')

    expect(mockSelectNode).toHaveBeenCalledWith('node-123', true)
  })

  it('should_call_selectNode_on_enter_key', async () => {
    mockSharedNodesData = [createSharedNode('node-456', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    await wrapper.find('.shared-node-item').trigger('keydown', { key: 'Enter' })

    expect(mockSelectNode).toHaveBeenCalledWith('node-456', true)
  })

  it('should_call_selectNode_on_space_key', async () => {
    mockSharedNodesData = [createSharedNode('node-789', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    await wrapper.find('.shared-node-item').trigger('keydown', { key: ' ' })

    expect(mockSelectNode).toHaveBeenCalledWith('node-789', true)
  })

  it('should_have_accessible_aria_labels_on_items', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    const item = wrapper.find('.shared-node-item')
    expect(item.attributes('role')).toBe('button')
    expect(item.attributes('tabindex')).toBe('0')
    expect(item.attributes('aria-label')).toContain('ClassA.method1')
    expect(item.attributes('aria-label')).toContain('2 use cases')
  })

  it('should_have_aria_expanded_attribute_on_header', () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)

    const header = wrapper.find('.section-header')
    expect(header.attributes('aria-expanded')).toBe('false')
  })

  it('should_update_aria_expanded_when_expanded', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)

    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    const header = wrapper.find('.section-header')
    expect(header.attributes('aria-expanded')).toBe('true')
  })

  it('should_show_use_cases_in_title_tooltip', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2', 'UC3'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    const badge = wrapper.find('.uc-count')
    expect(badge.attributes('title')).toBe('UC1, UC2, UC3')
  })

  it('should_have_list_role_on_node_list', async () => {
    mockSharedNodesData = [createSharedNode('n1', 'ClassA', 'method1', ['UC1', 'UC2'])]

    const wrapper = mount(SharedNodesList)
    await wrapper.find('.section-header').trigger('click')
    await nextTick()

    expect(wrapper.find('.node-list').attributes('role')).toBe('list')
  })
})
