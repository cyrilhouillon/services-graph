<script setup lang="ts">
/**
 * FilterIndicator component - Display active filter status in header
 * Story 3.1: Filter Graph by Use Case (AC #2, #3)
 * Enhanced in Story 3.5: "Show shared only" toggle
 */

import { computed } from 'vue'
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { useGraph } from '@/composables/useGraph'
import { useSharedNodes } from '@/composables/useSharedNodes'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'

const { activeUseCaseFilter, clearFilter } = useFilters()
const { graph } = useGraph()
const { showSharedOnly, toggleShowSharedOnly, sharedNodesCount } = useSharedNodes()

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

  const index = graph.value.useCases.findIndex(uc => uc?.id === filterId)
  const uc = graph.value.useCases[index]
  if (index < 0 || !uc || !uc.name) return null

  return {
    name: uc.name,
    color: useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
  }
})
</script>

<template>
  <div class="filter-indicators">
    <!-- Use case filter indicator -->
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

    <!-- Shared nodes toggle (only show if there are shared nodes) -->
    <button
      v-if="sharedNodesCount > 0"
      class="shared-toggle"
      :class="{ active: showSharedOnly }"
      @click="toggleShowSharedOnly"
      :aria-pressed="showSharedOnly"
      :title="showSharedOnly ? 'Show all nodes (press S)' : 'Show shared only (press S)'"
    >
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
        <circle cx="12" cy="12" r="3"/>
        <circle cx="6" cy="6" r="2"/>
        <circle cx="18" cy="6" r="2"/>
        <line x1="8" y1="7" x2="10" y2="10"/>
        <line x1="16" y1="7" x2="14" y2="10"/>
      </svg>
      <span class="toggle-label">Shared</span>
      <span class="toggle-count">{{ sharedNodesCount }}</span>
    </button>
  </div>
</template>

<style scoped>
.filter-indicators {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.filter-indicator {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  background-color: var(--color-surface-elevated);
  border-radius: 16px;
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

/* Shared toggle button */
.shared-toggle {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-3);
  background-color: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  color: var(--color-text-muted);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s ease;
}

.shared-toggle:hover {
  background-color: var(--color-surface);
  color: var(--color-text);
  border-color: var(--color-warning);
}

.shared-toggle:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 2px;
}

.shared-toggle.active {
  background-color: color-mix(in srgb, var(--color-warning) 20%, transparent);
  border-color: var(--color-warning);
  color: var(--color-warning);
}

.toggle-label {
  font-weight: 500;
}

.toggle-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  background-color: var(--color-warning);
  color: #0d1117;
  border-radius: 9px;
  font-size: 10px;
  font-weight: 600;
}
</style>
