<script setup lang="ts">
/**
 * Root App component - 3-column layout
 * Sidebar (240px) | Graph (flexible) | Details Panel (320px)
 * Enhanced in Story 3.1: Filter Graph by Use Case (keyboard shortcuts)
 */

import { ref, computed, onMounted, onUnmounted, type Ref } from 'vue'
import GraphView from './components/GraphView.vue'
import UseCaseSidebar from './components/UseCaseSidebar.vue'
import NodeDetailsPanel from './components/NodeDetailsPanel.vue'
import FilterIndicator from './components/FilterIndicator.vue'
import { useFilters } from './composables/useFilters'
import { useGraph } from './composables/useGraph'
import type { NodeData } from './types'

// Type for GraphView's exposed interface
interface GraphViewExposed {
  selectedNode: Ref<NodeData | null>
}

// Reference to GraphView for accessing selectedNode
const graphViewRef = ref<(InstanceType<typeof GraphView> & GraphViewExposed) | null>(null)

// Selected node from GraphView - reactive access via template ref
const selectedNode = computed<NodeData | null>(() => {
  return graphViewRef.value?.selectedNode?.value ?? null
})

// Keyboard shortcuts for filtering
const { toggleFilter, clearFilter } = useFilters()
const { graph } = useGraph()

/**
 * Handle keyboard shortcuts for filtering
 * Keys 1-9: Toggle filter for corresponding use case (sorted alphabetically)
 * Key 0: Clear all filters
 */
function handleKeydown(event: KeyboardEvent): void {
  // Ignore if typing in an input field
  if (event.target instanceof HTMLInputElement ||
      event.target instanceof HTMLTextAreaElement) {
    return
  }

  const key = event.key

  // Number keys 0-9
  if (/^[0-9]$/.test(key)) {
    event.preventDefault()
    const num = parseInt(key, 10)

    if (num === 0) {
      clearFilter()
    } else if (graph.value?.useCases) {
      // Sort use cases alphabetically (same order as sidebar)
      const sortedUCs = [...graph.value.useCases].sort((a, b) =>
        a.name.localeCompare(b.name)
      )
      const uc = sortedUCs[num - 1]
      if (uc) {
        toggleFilter(uc.id)
      }
    }
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<template>
  <div class="app-container">
    <header class="app-header">
      <h1>services-graph</h1>
      <FilterIndicator />
    </header>
    <main class="app-main">
      <UseCaseSidebar />
      <GraphView ref="graphViewRef" class="graph-container" />
      <NodeDetailsPanel :selectedNode="selectedNode" />
    </main>
  </div>
</template>

<style scoped>
.app-container {
  height: 100vh;
  display: grid;
  grid-template-rows: auto 1fr;
}

.app-header {
  display: flex;
  align-items: center;
  padding: var(--space-4);
  background-color: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.app-header h1 {
  font-size: 1.25rem;
  font-weight: 600;
  margin: 0;
}

.app-main {
  display: grid;
  grid-template-columns: var(--sidebar-width, 240px) 1fr var(--details-width, 320px);
  grid-template-areas: "sidebar graph details";
  overflow: hidden;
  min-height: 0; /* Prevent grid blowout */
}

.graph-container {
  grid-area: graph;
  min-width: 0;
  min-height: 0;
}

/* Responsive: tablet - collapsible sidebars ready */
@media (max-width: 1024px) {
  .app-main {
    grid-template-columns: var(--sidebar-width, 240px) 1fr;
    grid-template-areas: "sidebar graph";
  }

  .app-main:has(.details-visible) {
    grid-template-columns: 1fr var(--details-width, 320px);
    grid-template-areas: "graph details";
  }
}

@media (max-width: 768px) {
  .app-main {
    grid-template-columns: 1fr;
    grid-template-areas: "graph";
  }
}
</style>
