/**
 * Tests for useFilters composable
 * Story 3.1: Filter Graph by Use Case
 */

import { describe, it, expect, beforeEach } from 'vitest'
import { useFilters, _resetFilterState, UNASSIGNED_FILTER_ID } from '../useFilters'

describe('useFilters', () => {
  beforeEach(() => {
    _resetFilterState() // Reset singleton state between tests
  })

  it('should_have_null_filter_initially', () => {
    const { activeUseCaseFilter } = useFilters()
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_set_filter_when_setFilter_called', () => {
    const { activeUseCaseFilter, setFilter } = useFilters()

    setFilter('OrderCreation')

    expect(activeUseCaseFilter.value).toBe('OrderCreation')
  })

  it('should_clear_filter_when_setFilter_called_with_null', () => {
    const { activeUseCaseFilter, setFilter } = useFilters()

    setFilter('OrderCreation')
    expect(activeUseCaseFilter.value).toBe('OrderCreation')

    setFilter(null)
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_toggle_filter_on_when_different_id', () => {
    const { activeUseCaseFilter, toggleFilter } = useFilters()

    toggleFilter('OrderCreation')

    expect(activeUseCaseFilter.value).toBe('OrderCreation')
  })

  it('should_toggle_filter_off_when_same_id', () => {
    const { activeUseCaseFilter, toggleFilter } = useFilters()

    toggleFilter('OrderCreation')
    expect(activeUseCaseFilter.value).toBe('OrderCreation')

    toggleFilter('OrderCreation')
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_switch_filter_when_different_id_toggled', () => {
    const { activeUseCaseFilter, toggleFilter } = useFilters()

    toggleFilter('OrderCreation')
    expect(activeUseCaseFilter.value).toBe('OrderCreation')

    toggleFilter('PaymentProcessing')
    expect(activeUseCaseFilter.value).toBe('PaymentProcessing')
  })

  it('should_clear_filter_when_clearFilter_called', () => {
    const { activeUseCaseFilter, setFilter, clearFilter } = useFilters()

    setFilter('OrderCreation')
    expect(activeUseCaseFilter.value).toBe('OrderCreation')

    clearFilter()
    expect(activeUseCaseFilter.value).toBeNull()
  })

  it('should_return_true_when_isFiltered_matches', () => {
    const { setFilter, isFiltered } = useFilters()

    setFilter('OrderCreation')

    expect(isFiltered('OrderCreation')).toBe(true)
    expect(isFiltered('PaymentProcessing')).toBe(false)
  })

  it('should_return_false_when_isFiltered_and_no_filter', () => {
    const { isFiltered } = useFilters()

    expect(isFiltered('OrderCreation')).toBe(false)
  })

  it('should_share_state_between_instances', () => {
    const instance1 = useFilters()
    const instance2 = useFilters()

    instance1.setFilter('OrderCreation')

    expect(instance2.activeUseCaseFilter.value).toBe('OrderCreation')
    expect(instance2.isFiltered('OrderCreation')).toBe(true)
  })

  it('should_handle_unassigned_filter_id', () => {
    const { activeUseCaseFilter, toggleFilter, isFiltered } = useFilters()

    toggleFilter(UNASSIGNED_FILTER_ID)

    expect(activeUseCaseFilter.value).toBe(UNASSIGNED_FILTER_ID)
    expect(isFiltered(UNASSIGNED_FILTER_ID)).toBe(true)
  })

  it('should_toggle_unassigned_filter_off_when_clicked_again', () => {
    const { activeUseCaseFilter, toggleFilter } = useFilters()

    toggleFilter(UNASSIGNED_FILTER_ID)
    expect(activeUseCaseFilter.value).toBe(UNASSIGNED_FILTER_ID)

    toggleFilter(UNASSIGNED_FILTER_ID)
    expect(activeUseCaseFilter.value).toBeNull()
  })
})
