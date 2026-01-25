<script setup lang="ts">
/**
 * DepthFilterControl - Slider and input to limit dependency tree depth
 * Story 3.4: View Descendant Dependencies for a Use Case (AC: #4)
 */
import { computed, ref, watch } from 'vue'
import { useDependencyTree } from '@/composables/useDependencyTree'
import { useFilters } from '@/composables/useFilters'

const { maxDepth, depthLimit, setDepthLimit } = useDependencyTree()
const { activeUseCaseFilter } = useFilters()

const localDepth = ref<number | null>(null)

// Sync local state with composable state
watch(depthLimit, (newVal) => {
  localDepth.value = newVal
}, { immediate: true })

// Only show when a use case filter is active
const isVisible = computed(() => activeUseCaseFilter.value !== null)

const sliderMax = computed(() => maxDepth.value || 10)

const displayDepth = computed(() => {
  if (localDepth.value === null) return 'All'
  return localDepth.value.toString()
})

function handleSliderChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const value = parseInt(target.value, 10)
  if (!isNaN(value) && value >= 0 && value <= maxDepth.value) {
    localDepth.value = value
    setDepthLimit(value)
  }
}

function handleInputChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const value = target.value.trim()

  if (value === '' || value.toLowerCase() === 'all') {
    localDepth.value = null
    setDepthLimit(null)
    return
  }

  const num = parseInt(value, 10)
  if (!isNaN(num) && num >= 0 && num <= maxDepth.value) {
    localDepth.value = num
    setDepthLimit(num)
  }
}

function resetDepthLimit(): void {
  localDepth.value = null
  setDepthLimit(null)
}

function incrementDepth(): void {
  const current = localDepth.value ?? maxDepth.value
  if (current < maxDepth.value) {
    const newVal = current + 1
    localDepth.value = newVal
    setDepthLimit(newVal)
  }
}

function decrementDepth(): void {
  const current = localDepth.value ?? maxDepth.value
  if (current > 0) {
    const newVal = current - 1
    localDepth.value = newVal
    setDepthLimit(newVal)
  }
}

// Expose for keyboard shortcuts
defineExpose({ incrementDepth, decrementDepth })
</script>

<template>
  <div v-if="isVisible" class="depth-filter-control">
    <label class="depth-label">
      <span class="label-text">Depth:</span>
      <span class="depth-value">{{ displayDepth }}</span>
      <span class="depth-max">/ {{ maxDepth }}</span>
    </label>

    <div class="depth-slider-container">
      <input
        type="range"
        class="depth-slider"
        :min="0"
        :max="sliderMax"
        :value="localDepth ?? sliderMax"
        @input="handleSliderChange"
        aria-label="Depth limit slider"
      />
    </div>

    <input
      type="text"
      class="depth-input"
      :value="localDepth ?? ''"
      placeholder="All"
      @change="handleInputChange"
      aria-label="Depth limit input"
    />

    <button
      class="reset-button"
      @click="resetDepthLimit"
      :disabled="localDepth === null"
      aria-label="Show all depths"
      title="Show all depths"
    >
      Reset
    </button>
  </div>
</template>

<style scoped>
.depth-filter-control {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-3);
  background-color: var(--color-surface);
  border-radius: 8px;
  font-size: 12px;
}

.depth-label {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  white-space: nowrap;
}

.label-text {
  color: var(--color-text-muted);
}

.depth-value {
  font-family: var(--font-mono);
  font-weight: 600;
  color: var(--color-text);
  min-width: 24px;
}

.depth-max {
  color: var(--color-text-muted);
}

.depth-slider-container {
  flex: 1;
  min-width: 80px;
  max-width: 120px;
}

.depth-slider {
  width: 100%;
  height: 4px;
  border-radius: 2px;
  background: var(--color-border);
  appearance: none;
  cursor: pointer;
}

.depth-slider::-webkit-slider-thumb {
  appearance: none;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--color-info);
  cursor: pointer;
}

.depth-slider::-moz-range-thumb {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--color-info);
  border: none;
  cursor: pointer;
}

.depth-input {
  width: 40px;
  padding: 2px 4px;
  font-family: var(--font-mono);
  font-size: 11px;
  text-align: center;
  background-color: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: 4px;
  color: var(--color-text);
}

.depth-input:focus {
  outline: none;
  border-color: var(--color-info);
}

.depth-input::placeholder {
  color: var(--color-text-muted);
}

.reset-button {
  padding: 2px 8px;
  font-size: 11px;
  background-color: transparent;
  border: 1px solid var(--color-border);
  border-radius: 4px;
  color: var(--color-text-muted);
  cursor: pointer;
  transition: all 0.15s ease;
}

.reset-button:hover:not(:disabled) {
  background-color: var(--color-surface-elevated);
  color: var(--color-text);
}

.reset-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.reset-button:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 1px;
}
</style>
