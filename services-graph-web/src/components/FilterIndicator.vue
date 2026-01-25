<script setup lang="ts">
/**
 * FilterIndicator component - Display active filter status in header
 * Story 3.1: Filter Graph by Use Case (AC #2, #3)
 */

import { computed } from 'vue'
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { useGraph } from '@/composables/useGraph'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'

const { activeUseCaseFilter, clearFilter } = useFilters()
const { graph } = useGraph()

/**
 * Computed filter info: name and color for display
 * Returns null if no filter is active
 */
const filterInfo = computed(() => {
  const filterId = activeUseCaseFilter.value
  if (!filterId) return null

  // Handle unassigned filter
  if (filterId === UNASSIGNED_FILTER_ID) {
    return { name: 'Unassigned', color: UNASSIGNED_COLOR }
  }

  // Find use case in graph data
  if (!graph.value?.useCases) return null

  const index = graph.value.useCases.findIndex(uc => uc.id === filterId)
  const uc = graph.value.useCases[index]
  if (index < 0 || !uc) return null

  return {
    name: uc.name,
    color: useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
  }
})
</script>

<template>
  <div v-if="filterInfo" class="filter-indicator" role="status" aria-live="polite">
    <span class="filter-dot" :style="{ backgroundColor: filterInfo.color }" aria-hidden="true"></span>
    <span class="filter-label">Filtering: {{ filterInfo.name }}</span>
    <button
      class="clear-button"
      @click="clearFilter"
      aria-label="Clear filter"
      title="Clear filter (press 0)"
    >
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
        <line x1="18" y1="6" x2="6" y2="18"/>
        <line x1="6" y1="6" x2="18" y2="18"/>
      </svg>
    </button>
  </div>
</template>

<style scoped>
.filter-indicator {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  background-color: var(--color-surface-elevated);
  border-radius: 16px;
  margin-left: var(--space-4);
}

.filter-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.filter-label {
  font-size: 12px;
  color: var(--color-text);
}

.clear-button {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2px;
  background: transparent;
  border: none;
  border-radius: 4px;
  color: var(--color-text-muted);
  cursor: pointer;
  transition: all 0.15s ease;
}

.clear-button:hover {
  color: var(--color-text);
  background-color: var(--color-surface);
}

.clear-button:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 2px;
}
</style>
