<script setup lang="ts">
/**
 * NodeDetailsPanel component - Displays selected node details
 * Story 2.6: Navigate from Graph to Source Code
 * Enhanced in Story 3.5: Show shared node use cases with click-to-filter
 *
 * Shows method signature, source location with copy-to-clipboard,
 * node type, lines of code, and associated use cases.
 */

import { ref, computed, watch, onUnmounted, toRef } from 'vue'
import { useGraph } from '@/composables/useGraph'
import { useFilters } from '@/composables/useFilters'
import { useSharedNodes } from '@/composables/useSharedNodes'
import { useOutputPoints } from '@/composables/useOutputPoints'
import { useNodeSelection } from '@/composables/useNodeSelection'
import { useUseCasesForOutputPoint } from '@/composables/useUseCasesForOutputPoint'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import OutputPointList from './OutputPointList.vue'
import type { NodeData } from '@/types'

interface Props {
  selectedNode: NodeData | null
}

const props = defineProps<Props>()

const { graph } = useGraph()
const { activeUseCaseFilter, setFilter } = useFilters()
const { isSharedNode } = useSharedNodes()
const { getDownstreamOutputPoints } = useOutputPoints()
const { selectNode } = useNodeSelection()

// Use cases reaching the selected output point
const selectedNodeRef = toRef(props, 'selectedNode')
const { useCasesForOutputPoint, useCaseCountForOutputPoint } = useUseCasesForOutputPoint(selectedNodeRef)

// Copy state management
const copied = ref(false)
let copyTimeout: ReturnType<typeof setTimeout> | null = null

// Full method signature computed from className.methodName()
const fullSignature = computed(() => {
  if (!props.selectedNode) return ''
  const { className, methodName } = props.selectedNode
  if (className && methodName) {
    return `${className}.${methodName}()`
  }
  return props.selectedNode.label || ''
})

// Source location path in format file:line
const sourceLocationPath = computed(() => {
  if (!props.selectedNode?.sourceLocation) return null
  const { file, line } = props.selectedNode.sourceLocation
  return `${file}:${line}`
})

// Node type badge configuration
const nodeTypeBadge = computed(() => {
  const node = props.selectedNode
  if (!node) return null

  // Check for entry point detection (boolean field)
  if (node.entryPoint) {
    return {
      label: `Entry Point (${node.entryPointType || 'detected'})`,
      class: 'badge-entry'
    }
  }

  // Check for output point detection (boolean field)
  if (node.outputPoint) {
    return {
      label: `Output Point (${node.outputPointType || 'detected'})`,
      class: 'badge-output'
    }
  }

  // Fall back to NodeType enum
  switch (node.type) {
    case 'ENTRY_POINT':
      return { label: 'Entry Point', class: 'badge-entry' }
    case 'OUTPUT_POINT':
      return { label: 'Output Point', class: 'badge-output' }
    case 'METHOD':
      return { label: 'Method', class: 'badge-method' }
    default:
      return null
  }
})

// Use case colors for this node
const nodeUseCases = computed(() => {
  if (!props.selectedNode?.useCases || !graph.value?.useCases) return []
  return props.selectedNode.useCases.map(ucId => {
    const uc = graph.value!.useCases?.find(u => u.id === ucId)
    const index = graph.value!.useCases?.findIndex(u => u.id === ucId) ?? -1
    return {
      id: ucId,
      name: uc?.name || ucId,
      color: index >= 0 ? useCaseColors[index % useCaseColors.length] : UNASSIGNED_COLOR
    }
  })
})

// Check if this node is shared (belongs to 2+ use cases)
const nodeIsShared = computed(() => {
  if (!props.selectedNode) return false
  return isSharedNode(props.selectedNode.id)
})

// Downstream output points (only when node is NOT itself an output point and filter is active)
const downstreamOutputPoints = computed<NodeData[]>(() => {
  if (!props.selectedNode || !activeUseCaseFilter.value) return []
  if (props.selectedNode.outputPoint) return []
  return getDownstreamOutputPoints(props.selectedNode.id, activeUseCaseFilter.value)
})

// Handle click on use case badge - filter graph to that use case
function onUseCaseClick(useCaseId: string): void {
  setFilter(useCaseId)
}

// Handle click on downstream output point - select and center in graph
function onOutputPointClick(nodeId: string): void {
  selectNode(nodeId, true)
}

// Copy source location to clipboard
async function copyToClipboard(): Promise<void> {
  if (!sourceLocationPath.value) return

  try {
    await navigator.clipboard.writeText(sourceLocationPath.value)
    copied.value = true

    if (copyTimeout) clearTimeout(copyTimeout)
    copyTimeout = setTimeout(() => {
      copied.value = false
    }, 2000)
  } catch (err) {
    console.error('Failed to copy:', err)
  }
}

// Reset copy state when node changes
watch(() => props.selectedNode, () => {
  copied.value = false
  if (copyTimeout) {
    clearTimeout(copyTimeout)
    copyTimeout = null
  }
})

// Cleanup timeout on component unmount to prevent memory leaks
onUnmounted(() => {
  if (copyTimeout) {
    clearTimeout(copyTimeout)
    copyTimeout = null
  }
})
</script>

<template>
  <aside class="node-details-panel" aria-label="Node details">
    <header class="panel-header">
      <h2>Node Details</h2>
    </header>

    <!-- Empty state - no selection -->
    <div v-if="!selectedNode" class="panel-empty">
      <div class="empty-icon">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
          <circle cx="12" cy="12" r="10"/>
          <path d="M12 16v-4M12 8h.01"/>
        </svg>
      </div>
      <p class="empty-title">No node selected</p>
      <p class="empty-hint">Click a node in the graph to see its details</p>
    </div>

    <!-- Node details content -->
    <div v-else class="panel-content">
      <!-- Node type badge -->
      <div v-if="nodeTypeBadge" class="node-type-section">
        <span :class="['node-type-badge', nodeTypeBadge.class]">
          {{ nodeTypeBadge.label }}
        </span>
      </div>

      <!-- Method signature -->
      <section class="detail-section">
        <h3 class="section-title">Method Signature</h3>
        <code class="method-signature">{{ fullSignature }}</code>
      </section>

      <!-- Source location -->
      <section class="detail-section">
        <h3 class="section-title">Source Location</h3>
        <div v-if="sourceLocationPath" class="source-location">
          <code class="source-path">{{ sourceLocationPath }}</code>
          <button
            class="copy-button"
            :class="{ copied }"
            @click="copyToClipboard"
            :aria-label="copied ? 'Copied!' : 'Copy to clipboard'"
          >
            <!-- Copy icon -->
            <svg v-if="!copied" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="9" y="9" width="13" height="13" rx="2" ry="2"/>
              <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
            </svg>
            <!-- Checkmark icon -->
            <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="20 6 9 17 4 12"/>
            </svg>
          </button>
        </div>
        <div v-else class="source-unavailable">
          <span class="unavailable-text">Source location unavailable</span>
          <span class="unavailable-hint">Compile with debug info (-g flag)</span>
        </div>
      </section>

      <!-- Lines of code -->
      <section v-if="selectedNode.loc" class="detail-section">
        <h3 class="section-title">Lines of Code</h3>
        <span class="loc-value">{{ selectedNode.loc }}</span>
      </section>

      <!-- Associated use cases (hidden for output points — they show the "Reaching" section instead) -->
      <section v-if="nodeUseCases.length > 0 && !selectedNode.outputPoint" class="detail-section">
        <h3 class="section-title">Use Cases</h3>
        <p v-if="nodeIsShared" class="shared-label">
          Shared across {{ nodeUseCases.length }} use cases
        </p>
        <ul class="use-case-tags">
          <li
            v-for="uc in nodeUseCases"
            :key="uc.id"
            class="use-case-tag clickable"
            role="button"
            tabindex="0"
            @click="onUseCaseClick(uc.id)"
            @keydown.enter="onUseCaseClick(uc.id)"
            @keydown.space.prevent="onUseCaseClick(uc.id)"
            :aria-label="`Filter by ${uc.name}`"
            :title="`Filter graph by ${uc.name}`"
          >
            <span class="tag-color" :style="{ backgroundColor: uc.color }"></span>
            <span class="tag-name">{{ uc.name }}</span>
          </li>
        </ul>
      </section>

      <!-- Use cases reaching this output point (only when selected node IS an output point) -->
      <section v-if="selectedNode.outputPoint && useCasesForOutputPoint.length > 0" class="detail-section">
        <h3 class="section-title">Use Cases Reaching This Output Point ({{ useCaseCountForOutputPoint }})</h3>
        <ul class="use-case-tags">
          <li
            v-for="uc in useCasesForOutputPoint"
            :key="uc.id"
            class="use-case-tag clickable"
            role="button"
            tabindex="0"
            @click="onUseCaseClick(uc.id)"
            @keydown.enter="onUseCaseClick(uc.id)"
            @keydown.space.prevent="onUseCaseClick(uc.id)"
            :aria-label="`Filter by ${uc.name}`"
            :title="`Filter graph by ${uc.name}`"
          >
            <span class="tag-color" :style="{ backgroundColor: uc.color }"></span>
            <span class="tag-name">{{ uc.name }}</span>
          </li>
        </ul>
      </section>
      <section v-else-if="selectedNode.outputPoint" class="detail-section">
        <h3 class="section-title">Use Cases Reaching This Output Point (0)</h3>
        <p class="empty-state-text">No use cases</p>
      </section>

      <!-- Downstream output points (only when UC filter active and node is NOT an output point) -->
      <section v-if="downstreamOutputPoints.length > 0" class="detail-section">
        <h3 class="section-title">Output Points ({{ downstreamOutputPoints.length }})</h3>
        <OutputPointList
          :output-points="downstreamOutputPoints"
          @select="onOutputPointClick"
        />
      </section>
    </div>
  </aside>
</template>

<style scoped>
.node-details-panel {
  grid-area: details;
  width: 100%;
  min-height: 0; /* Prevent grid blowout */
  background-color: var(--color-surface);
  border-left: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-header {
  padding: var(--space-4);
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.panel-header h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

/* Empty state */
.panel-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-6);
  text-align: center;
}

.empty-icon {
  color: var(--color-text-muted);
  opacity: 0.5;
  margin-bottom: var(--space-4);
}

.empty-title {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text);
}

.empty-hint {
  margin: var(--space-2) 0 0;
  font-size: 12px;
  color: var(--color-text-muted);
}

/* Content */
.panel-content {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-4);
}

/* Node type badge */
.node-type-section {
  margin-bottom: var(--space-4);
}

.node-type-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.badge-entry {
  background-color: color-mix(in srgb, var(--color-success) 15%, transparent);
  color: var(--color-success);
}

.badge-output {
  background-color: color-mix(in srgb, var(--color-warning) 15%, transparent);
  color: var(--color-warning);
}

.badge-method {
  background-color: color-mix(in srgb, var(--color-text-muted) 15%, transparent);
  color: var(--color-text-muted);
}

/* Detail sections */
.detail-section {
  margin-bottom: var(--space-4);
}

.section-title {
  margin: 0 0 var(--space-2);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--color-text-muted);
}

/* Method signature */
.method-signature {
  display: block;
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  word-break: break-all;
  line-height: 1.5;
}

/* Source location */
.source-location {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
}

.source-path {
  flex: 1;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-info);
  word-break: break-all;
  line-height: 1.5;
}

.copy-button {
  flex-shrink: 0;
  padding: var(--space-1);
  background: transparent;
  border: none;
  border-radius: 4px;
  color: var(--color-text-muted);
  cursor: pointer;
  transition: all 0.15s ease;
}

.copy-button:hover {
  background-color: var(--color-surface-elevated);
  color: var(--color-text);
}

.copy-button:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 2px;
}

.copy-button.copied {
  color: var(--color-success);
}

/* Source unavailable */
.source-unavailable {
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
}

.unavailable-text {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.unavailable-hint {
  display: block;
  margin-top: var(--space-1);
  font-size: 11px;
  color: var(--color-text-muted);
  opacity: 0.7;
}

/* Lines of code */
.loc-value {
  font-family: var(--font-mono);
  font-size: 14px;
  color: var(--color-text);
}

/* Use case tags */
.use-case-tags {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.use-case-tag {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px 8px;
  background-color: var(--color-canvas);
  border-radius: 12px;
}

.tag-color {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.tag-name {
  font-size: 12px;
  color: var(--color-text);
}

/* Shared label */
.shared-label {
  margin: 0 0 var(--space-2);
  font-size: 11px;
  color: var(--color-warning);
  font-weight: 500;
}

/* Clickable tags */
.use-case-tag.clickable {
  cursor: pointer;
  transition: background-color 0.15s ease, transform 0.1s ease;
}

.use-case-tag.clickable:hover {
  background-color: var(--color-surface-elevated);
  transform: scale(1.02);
}

.use-case-tag.clickable:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: 1px;
}

/* Empty state for sections */
.empty-state-text {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-muted);
}

</style>
