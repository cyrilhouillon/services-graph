<script setup lang="ts">
/**
 * EntryPointList - Displays non-annotated entry points as a todo list
 * Story 3.3: Show Non-Annotated Entry Points (Todo List)
 *
 * This component renders a scrollable list of entry points that need
 * @UseCase annotations. Clicking an item selects and centers it in the graph.
 */

import type { EntryPointData } from '@/composables/useEntryPoints'

const props = defineProps<{
  entryPoints: EntryPointData[]
}>()

const emit = defineEmits<{
  (e: 'select', nodeId: string): void
}>()

/**
 * Handle click on an entry point item
 */
function handleClick(nodeId: string): void {
  emit('select', nodeId)
}

/**
 * Handle keyboard navigation - Enter or Space selects the item
 */
function handleKeydown(event: KeyboardEvent, nodeId: string): void {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    emit('select', nodeId)
  }
}

/**
 * Truncate long method signatures with ellipsis
 * @param label - The label to truncate
 * @param maxLength - Maximum length before truncation (default: 35)
 */
function truncateLabel(label: string, maxLength: number = 35): string {
  if (label.length <= maxLength) return label
  return label.substring(0, maxLength - 3) + '...'
}
</script>

<template>
  <ul class="entry-point-list" role="list" aria-label="Non-annotated entry points">
    <li
      v-for="ep in entryPoints"
      :key="ep.nodeId"
      class="entry-point-item"
      role="listitem"
      tabindex="0"
      :aria-label="`Entry point: ${ep.label}. Click to select in graph.`"
      @click="handleClick(ep.nodeId)"
      @keydown="handleKeydown($event, ep.nodeId)"
    >
      <span class="entry-point-icon" aria-hidden="true">&#128682;</span>
      <span class="entry-point-label" :title="ep.label">
        {{ truncateLabel(ep.label) }}
      </span>
    </li>
  </ul>
</template>

<style scoped>
.entry-point-list {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 300px;
  overflow-y: auto;
}

.entry-point-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  cursor: pointer;
  border-radius: 4px;
  font-size: 12px;
  color: var(--color-text-muted);
  transition: background-color 0.15s;
}

.entry-point-item:hover {
  background-color: var(--color-surface-elevated);
}

.entry-point-item:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.entry-point-icon {
  font-size: 14px;
  flex-shrink: 0;
}

.entry-point-label {
  font-family: var(--font-mono);
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
