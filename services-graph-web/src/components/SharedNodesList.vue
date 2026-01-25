<script setup lang="ts">
/**
 * SharedNodesList component - Displays nodes shared between multiple use cases
 * Story 3.5: Identify Shared Classes Between Use Cases (AC #4)
 *
 * Shows a grouped list of shared nodes, organized by class name,
 * with use case count badges and click-to-select functionality.
 */

import { computed, ref } from 'vue'
import { useSharedNodes, type SharedNodeInfo } from '@/composables/useSharedNodes'
import { useNodeSelection } from '@/composables/useNodeSelection'

const { sharedNodes, sharedNodesCount } = useSharedNodes()
const { selectNode } = useNodeSelection()

// Collapse state
const isExpanded = ref(false)

// Group shared nodes by class name
const groupedByClass = computed<Map<string, SharedNodeInfo[]>>(() => {
  const groups = new Map<string, SharedNodeInfo[]>()

  for (const node of sharedNodes.value) {
    if (!groups.has(node.className)) {
      groups.set(node.className, [])
    }
    groups.get(node.className)!.push(node)
  }

  return groups
})

/**
 * Handle click on a shared node - select it in the graph
 */
function handleNodeClick(nodeId: string): void {
  selectNode(nodeId, true)
}

/**
 * Handle keydown for accessibility
 */
function handleKeydown(event: KeyboardEvent, nodeId: string): void {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    handleNodeClick(nodeId)
  }
}

/**
 * Toggle section expansion
 */
function toggleExpanded(): void {
  isExpanded.value = !isExpanded.value
}
</script>

<template>
  <section class="shared-nodes-section" v-if="sharedNodesCount > 0">
    <!-- Collapsible header -->
    <button
      class="section-header"
      @click="toggleExpanded"
      :aria-expanded="isExpanded"
      aria-controls="shared-nodes-content"
    >
      <span class="header-title">
        <svg
          class="expand-icon"
          :class="{ expanded: isExpanded }"
          width="12"
          height="12"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
        >
          <polyline points="9 18 15 12 9 6"/>
        </svg>
        Shared Nodes
      </span>
      <span class="shared-count" :title="`${sharedNodesCount} nodes shared between use cases`">
        {{ sharedNodesCount }}
      </span>
    </button>

    <!-- Content (expandable) -->
    <div
      v-show="isExpanded"
      id="shared-nodes-content"
      class="section-content"
    >
      <div class="shared-groups">
        <div
          v-for="[className, nodes] in groupedByClass"
          :key="className"
          class="class-group"
        >
          <div class="class-name" :title="className">{{ className }}</div>
          <ul class="node-list" role="list">
            <li
              v-for="node in nodes"
              :key="node.nodeId"
              class="shared-node-item"
              role="button"
              tabindex="0"
              @click="handleNodeClick(node.nodeId)"
              @keydown="handleKeydown($event, node.nodeId)"
              :aria-label="`Select ${node.label}, shared by ${node.useCaseCount} use cases`"
            >
              <span class="method-name">.{{ node.methodName }}</span>
              <span
                class="uc-count"
                :class="{ 'high-coupling': node.useCaseCount >= 3 }"
                :title="node.useCases.join(', ')"
              >
                ×{{ node.useCaseCount }}
              </span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.shared-nodes-section {
  border-top: 1px solid var(--color-border);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: var(--space-3) var(--space-4);
  background: transparent;
  border: none;
  cursor: pointer;
  transition: background-color 0.15s ease;
}

.section-header:hover {
  background-color: var(--color-surface-elevated);
}

.section-header:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.header-title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.expand-icon {
  transition: transform 0.15s ease;
  color: var(--color-text-muted);
}

.expand-icon.expanded {
  transform: rotate(90deg);
}

.shared-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  background-color: var(--color-warning);
  color: #0d1117;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
}

.section-content {
  padding: 0 var(--space-4) var(--space-3);
}

.shared-groups {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.class-group {
  background-color: var(--color-canvas);
  border-radius: 6px;
  padding: var(--space-2);
}

.class-name {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--color-text-muted);
  margin-bottom: var(--space-1);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.node-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.shared-node-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-1) var(--space-2);
  margin: 2px 0;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.15s ease;
}

.shared-node-item:hover {
  background-color: var(--color-surface-elevated);
}

.shared-node-item:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.method-name {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
  min-width: 0;
}

.uc-count {
  flex-shrink: 0;
  margin-left: var(--space-2);
  font-size: 10px;
  font-weight: 600;
  color: var(--color-warning);
  background-color: color-mix(in srgb, var(--color-warning) 15%, transparent);
  padding: 1px 5px;
  border-radius: 8px;
}

.uc-count.high-coupling {
  color: var(--color-error);
  background-color: color-mix(in srgb, var(--color-error) 15%, transparent);
}
</style>
