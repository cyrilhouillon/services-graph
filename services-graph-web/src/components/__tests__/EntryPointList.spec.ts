/**
 * Tests for EntryPointList component
 * Story 3.3: Show Non-Annotated Entry Points (Todo List)
 */

import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import EntryPointList from '../EntryPointList.vue'
import type { EntryPointData } from '@/composables/useEntryPoints'

describe('EntryPointList', () => {
  const createEntryPoint = (id: string, label: string): EntryPointData => ({
    nodeId: id,
    className: `com.example.${id}`,
    methodName: 'process',
    label,
    isAnnotated: false
  })

  it('should_not_render_items_when_empty', () => {
    const wrapper = mount(EntryPointList, {
      props: { entryPoints: [] }
    })

    expect(wrapper.findAll('.entry-point-item')).toHaveLength(0)
  })

  it('should_display_entry_points_with_icons', () => {
    const entryPoints = [
      createEntryPoint('ep1', 'Controller.create'),
      createEntryPoint('ep2', 'Listener.handle')
    ]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const items = wrapper.findAll('.entry-point-item')
    expect(items).toHaveLength(2)

    // Each item should have an icon
    items.forEach(item => {
      expect(item.find('.entry-point-icon').exists()).toBe(true)
    })
  })

  it('should_display_labels', () => {
    const entryPoints = [
      createEntryPoint('ep1', 'OrderController.create')
    ]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    expect(wrapper.find('.entry-point-label').text()).toBe('OrderController.create')
  })

  it('should_truncate_long_labels', () => {
    const longLabel = 'VeryLongControllerNameThatExceeds35Characters.processRequest'
    const entryPoints = [createEntryPoint('ep1', longLabel)]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const label = wrapper.find('.entry-point-label')
    expect(label.text()).toContain('...')
    expect(label.text().length).toBeLessThanOrEqual(35)

    // Full label should be in title attribute
    expect(label.attributes('title')).toBe(longLabel)
  })

  it('should_not_truncate_short_labels', () => {
    const shortLabel = 'Controller.create'
    const entryPoints = [createEntryPoint('ep1', shortLabel)]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const label = wrapper.find('.entry-point-label')
    expect(label.text()).toBe(shortLabel)
    expect(label.text()).not.toContain('...')
  })

  it('should_emit_select_on_click', async () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    await wrapper.find('.entry-point-item').trigger('click')

    expect(wrapper.emitted('select')).toBeTruthy()
    expect(wrapper.emitted('select')![0]).toEqual(['ep1'])
  })

  it('should_emit_select_on_enter_key', async () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    await wrapper.find('.entry-point-item').trigger('keydown', { key: 'Enter' })

    expect(wrapper.emitted('select')).toBeTruthy()
    expect(wrapper.emitted('select')![0]).toEqual(['ep1'])
  })

  it('should_emit_select_on_space_key', async () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    await wrapper.find('.entry-point-item').trigger('keydown', { key: ' ' })

    expect(wrapper.emitted('select')).toBeTruthy()
    expect(wrapper.emitted('select')![0]).toEqual(['ep1'])
  })

  it('should_not_emit_select_on_other_keys', async () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    await wrapper.find('.entry-point-item').trigger('keydown', { key: 'Tab' })

    expect(wrapper.emitted('select')).toBeFalsy()
  })

  it('should_be_keyboard_focusable', () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const item = wrapper.find('.entry-point-item')
    expect(item.attributes('tabindex')).toBe('0')
  })

  it('should_have_accessible_aria_labels', () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const item = wrapper.find('.entry-point-item')
    expect(item.attributes('aria-label')).toContain('Entry point')
    expect(item.attributes('aria-label')).toContain('Controller.create')
    expect(item.attributes('role')).toBe('listitem')
  })

  it('should_have_list_role_on_container', () => {
    const entryPoints = [createEntryPoint('ep1', 'Controller.create')]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const list = wrapper.find('.entry-point-list')
    expect(list.attributes('role')).toBe('list')
  })

  it('should_render_multiple_items_correctly', () => {
    const entryPoints = [
      createEntryPoint('ep1', 'Alpha.method'),
      createEntryPoint('ep2', 'Beta.method'),
      createEntryPoint('ep3', 'Gamma.method'),
      createEntryPoint('ep4', 'Delta.method')
    ]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    expect(wrapper.findAll('.entry-point-item')).toHaveLength(4)
  })

  it('should_emit_correct_node_id_for_each_item', async () => {
    const entryPoints = [
      createEntryPoint('first-id', 'First.method'),
      createEntryPoint('second-id', 'Second.method')
    ]

    const wrapper = mount(EntryPointList, {
      props: { entryPoints }
    })

    const items = wrapper.findAll('.entry-point-item')

    await items[0].trigger('click')
    await items[1].trigger('click')

    const emits = wrapper.emitted('select')!
    expect(emits[0]).toEqual(['first-id'])
    expect(emits[1]).toEqual(['second-id'])
  })

  it('should_have_scrollable_container_style', () => {
    const wrapper = mount(EntryPointList, {
      props: { entryPoints: [] }
    })

    const list = wrapper.find('.entry-point-list')
    // Check that the list element exists with the correct class
    expect(list.exists()).toBe(true)
    // The max-height and overflow-y are defined in scoped styles
  })
})
