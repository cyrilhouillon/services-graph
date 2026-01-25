<script setup lang="ts">
/**
 * CouplingIndicator - Shows coupling badge and tooltip for a use case
 * Story 3.2: Display Coupling Indicators Between Use Cases
 *
 * Displays a small badge showing the number of shared nodes between
 * this use case and other use cases. Includes a tooltip with breakdown.
 */
import { computed, ref } from 'vue'
import type { CouplingData, CouplingBreakdown } from '@/composables/useCoupling'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import { HIGH_COUPLING_THRESHOLD, MAX_BREAKDOWN_ITEMS } from '@/constants/coupling'
import { useGraph } from '@/composables/useGraph'

const props = defineProps<{
  /** The use case ID - used for unique tooltip ID */
  useCaseId: string
  /** Coupling data from useCoupling composable */
  couplingData: CouplingData | undefined
}>()

const { graph } = useGraph()
const showTooltip = ref(false)

/**
 * Computed tooltip ID for aria-describedby linking
 */
const tooltipId = computed(() => `coupling-tooltip-${props.useCaseId}`)

/**
 * Whether this use case has high coupling (above threshold)
 */
const isHighCoupling = computed(() => {
  return (props.couplingData?.totalShared ?? 0) > HIGH_COUPLING_THRESHOLD
})

/**
 * Accessible label describing the coupling state
 */
const ariaLabel = computed(() => {
  const total = props.couplingData?.totalShared ?? 0
  if (total === 0) return ''
  return `${total} shared node${total === 1 ? '' : 's'} with other use cases`
})

/**
 * Get color for a use case by its ID (matches graph node colors)
 */
function getUseCaseColor(useCaseId: string): string {
  if (!graph.value?.useCases) return UNASSIGNED_COLOR
  const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
  if (index < 0) return UNASSIGNED_COLOR
  return useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
}

/**
 * Truncated breakdown for display (max 5 items)
 */
const displayBreakdown = computed<CouplingBreakdown[]>(() => {
  if (!props.couplingData?.breakdown) return []
  return props.couplingData.breakdown.slice(0, MAX_BREAKDOWN_ITEMS)
})

/**
 * Whether there are more items than displayed
 */
const hasMoreItems = computed(() => {
  if (!props.couplingData?.breakdown) return false
  return props.couplingData.breakdown.length > MAX_BREAKDOWN_ITEMS
})

/**
 * Count of additional items not shown
 */
const moreItemsCount = computed(() => {
  if (!props.couplingData?.breakdown) return 0
  return props.couplingData.breakdown.length - MAX_BREAKDOWN_ITEMS
})

function handleFocus(): void {
  showTooltip.value = true
}

function handleBlur(): void {
  showTooltip.value = false
}

function handleMouseEnter(): void {
  showTooltip.value = true
}

function handleMouseLeave(): void {
  showTooltip.value = false
}
</script>

<template>
  <div
    v-if="couplingData && couplingData.totalShared > 0"
    class="coupling-indicator"
    :class="{ 'high-coupling': isHighCoupling }"
    tabindex="0"
    role="img"
    :aria-label="ariaLabel"
    :aria-describedby="showTooltip ? tooltipId : undefined"
    @mouseenter="handleMouseEnter"
    @mouseleave="handleMouseLeave"
    @focus="handleFocus"
    @blur="handleBlur"
  >
    <span class="coupling-icon" aria-hidden="true">&#x1F517;</span>
    <span class="coupling-count">{{ couplingData.totalShared }}</span>

    <!-- Tooltip with coupling breakdown -->
    <div v-if="showTooltip" :id="tooltipId" class="coupling-tooltip" role="tooltip">
      <div class="tooltip-header">Coupled with:</div>
      <ul class="tooltip-list">
        <li
          v-for="item in displayBreakdown"
          :key="item.useCaseId"
          class="tooltip-item"
        >
          <span
            class="tooltip-dot"
            :style="{ backgroundColor: getUseCaseColor(item.useCaseId) }"
            aria-hidden="true"
          ></span>
          <span class="tooltip-name">{{ item.useCaseName }}</span>
          <span class="tooltip-count">{{ item.sharedCount }}</span>
        </li>
      </ul>
      <div v-if="hasMoreItems" class="tooltip-more">
        ...and {{ moreItemsCount }} more
      </div>
    </div>
  </div>
</template>

<style scoped>
.coupling-indicator {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 6px;
  background-color: var(--color-surface);
  border-radius: 10px;
  font-size: 11px;
  color: var(--color-text-muted);
  cursor: default;
  flex-shrink: 0;
}

.coupling-indicator:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 1px;
}

.coupling-indicator.high-coupling {
  background-color: rgba(210, 153, 34, 0.2);
  color: var(--color-warning);
}

.coupling-icon {
  font-size: 10px;
}

.coupling-count {
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 500;
}

/* Tooltip */
.coupling-tooltip {
  position: absolute;
  left: 100%;
  top: 50%;
  transform: translateY(-50%);
  margin-left: 8px;
  min-width: 180px;
  max-width: 240px;
  padding: var(--space-2) var(--space-3);
  background-color: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  z-index: 100;
}

.tooltip-header {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-text-muted);
  margin-bottom: var(--space-2);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.tooltip-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.tooltip-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 3px 0;
}

.tooltip-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.tooltip-name {
  flex: 1;
  font-size: 12px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tooltip-count {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--color-text-muted);
}

.tooltip-more {
  font-size: 11px;
  color: var(--color-text-muted);
  font-style: italic;
  padding-top: var(--space-1);
  border-top: 1px solid var(--color-border);
  margin-top: var(--space-2);
}
</style>
