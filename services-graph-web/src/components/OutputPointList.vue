<script setup lang="ts">
/**
 * OutputPointList - Displays a list of output point nodes
 * Story 4.5: Display Output Points per Use Case
 *
 * Shared component used by UseCaseSidebar (use case output points)
 * and NodeDetailsPanel (downstream output points).
 * Clicking an item emits a select event for graph navigation.
 */

import type { NodeData } from '@/types'

defineProps<{
  outputPoints: NodeData[]
}>()

const emit = defineEmits<{
  (e: 'select', nodeId: string): void
}>()

function handleSelect(nodeId: string): void {
  emit('select', nodeId)
}

function badgeText(outputPointType?: string): string {
  return outputPointType === 'FORCE_INCLUDED' ? 'FORCED' : 'EXT'
}
</script>

<template>
  <ul class="output-point-list" role="list">
    <li
      v-for="op in outputPoints"
      :key="op.id"
      class="output-point-item"
      role="listitem"
      tabindex="0"
      :title="op.id"
      @click="handleSelect(op.id)"
      @keydown.enter="handleSelect(op.id)"
      @keydown.space.prevent="handleSelect(op.id)"
    >
      <span class="output-point-badge">{{ badgeText(op.outputPointType) }}</span>
      <span class="output-point-label">{{ op.label }}</span>
    </li>
  </ul>
</template>

<style scoped>
.output-point-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 200px;
  overflow-y: auto;
}

.output-point-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-1) var(--space-2);
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  transition: background-color 0.15s ease;
}

.output-point-item:hover {
  background-color: var(--color-surface-elevated);
}

.output-point-item:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.output-point-badge {
  flex-shrink: 0;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 600;
  padding: 1px 4px;
  border-radius: 3px;
  background-color: rgba(210, 153, 34, 0.15);
  color: var(--color-warning, #d29922);
  text-transform: uppercase;
}

.output-point-label {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
