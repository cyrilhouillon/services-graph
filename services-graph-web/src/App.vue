<script setup lang="ts">
/**
 * Root App component - 3-column layout
 * Sidebar (240px) | Graph (flexible) | Details Panel (320px)
 * Enhanced in Story 3.1: Filter Graph by Use Case (keyboard shortcuts)
 * Enhanced in Story 3.4: View Descendant Dependencies (depth control shortcuts)
 * Enhanced in Story 3.5: Toggle shared nodes filter (keyboard shortcut 's')
 */

import { ref, computed, onMounted, onUnmounted, type Ref } from 'vue'
import GraphView from './components/GraphView.vue'
import UseCaseSidebar from './components/UseCaseSidebar.vue'
import NodeDetailsPanel from './components/NodeDetailsPanel.vue'
import FilterIndicator from './components/FilterIndicator.vue'
import DepthFilterControl from './components/DepthFilterControl.vue'
import { useFilters } from './composables/useFilters'
import { useGraph } from './composables/useGraph'
import { useDependencyTree } from './composables/useDependencyTree'
import { useSharedNodes } from './composables/useSharedNodes'
import type { NodeData } from './types'

// Type for GraphView's exposed interface
interface GraphViewExposed {
  selectedNode: Ref<NodeData | null>
}

// Type for DepthFilterControl's exposed interface
interface DepthControlExposed {
  incrementDepth: () => void
  decrementDepth: () => void
}

// Graph statistics computed from metadata
const graphStats = computed(() => {
  if (!graph.value?.metadata) return null
  const m = graph.value.metadata
  return {
    nodes: m.nodeCount ?? graph.value.elements.nodes.length,
    edges: m.edgeCount ?? graph.value.elements.edges.length,
    entryPoints: m.entryPointCount ?? 0,
    outputPoints: m.outputPointCount ?? 0
  }
})

// Reference to GraphView for accessing selectedNode
const graphViewRef = ref<(InstanceType<typeof GraphView> & GraphViewExposed) | null>(null)

// Reference to DepthFilterControl for keyboard shortcuts
const depthControlRef = ref<(InstanceType<typeof DepthFilterControl> & DepthControlExposed) | null>(null)

// Selected node from GraphView - reactive access via template ref
const selectedNode = computed<NodeData | null>(() => {
  return graphViewRef.value?.selectedNode?.value ?? null
})

// Keyboard shortcuts for filtering
const { toggleFilter, clearFilter, activeUseCaseFilter } = useFilters()
const { graph } = useGraph()
const { setDepthLimit } = useDependencyTree()
const { toggleShowSharedOnly, sharedNodesCount } = useSharedNodes()

/**
 * Handle keyboard shortcuts for filtering and depth control
 * Keys 1-9: Toggle filter for corresponding use case (sorted alphabetically)
 * Key 0: Clear all filters
 * Keys +/=: Increase depth limit (when filter active)
 * Keys -/_: Decrease depth limit (when filter active)
 * Key A: Show all depths (reset depth limit)
 * Key S: Toggle "show shared only" filter
 */
function handleKeydown(event: KeyboardEvent): void {
  // Ignore if typing in an input field
  if (event.target instanceof HTMLInputElement ||
      event.target instanceof HTMLTextAreaElement) {
    return
  }

  const key = event.key

  // Toggle shared nodes filter: S or s
  if (key === 's' || key === 'S') {
    // Only toggle if there are shared nodes
    if (sharedNodesCount.value > 0) {
      event.preventDefault()
      toggleShowSharedOnly()
    }
    return
  }

  // Number keys 0-9
  if (/^[0-9]$/.test(key)) {
    event.preventDefault()
    const num = parseInt(key, 10)

    if (num === 0) {
      clearFilter()
    } else if (graph.value?.useCases) {
      // Sort use cases alphabetically (same order as sidebar)
      const sortedUCs = [...graph.value.useCases].sort((a, b) =>
        (a?.name ?? '').localeCompare(b?.name ?? '')
      )
      const uc = sortedUCs[num - 1]
      if (uc) {
        toggleFilter(uc.id)
      }
    }
    return
  }

  // Depth control shortcuts (only when filter is active)
  if (activeUseCaseFilter.value) {
    // Increase depth: + or =
    if (key === '+' || key === '=') {
      event.preventDefault()
      depthControlRef.value?.incrementDepth()
      return
    }

    // Decrease depth: - or _
    if (key === '-' || key === '_') {
      event.preventDefault()
      depthControlRef.value?.decrementDepth()
      return
    }

    // Reset to all depths: A or a
    if (key === 'a' || key === 'A') {
      event.preventDefault()
      setDepthLimit(null)
      return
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
      <div v-if="graphStats" class="graph-stats">
        <span class="stat">{{ graphStats.nodes }} nodes</span>
        <span class="stat-sep">|</span>
        <span class="stat">{{ graphStats.edges }} edges</span>
        <span class="stat-sep">|</span>
        <span class="stat entry-points">{{ graphStats.entryPoints }} entry points</span>
        <span class="stat-sep">|</span>
        <span class="stat output-points">{{ graphStats.outputPoints }} output points</span>
      </div>
      <div class="header-controls">
        <FilterIndicator />
        <DepthFilterControl ref="depthControlRef" />
      </div>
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

.header-controls {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-left: var(--space-4);
}

.graph-stats {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-left: var(--space-4);
  font-size: 0.8125rem;
  color: var(--color-text-muted);
}

.stat {
  font-family: var(--font-mono);
}

.stat.entry-points {
  color: #238636; /* GitHub success green for entry points */
}

.stat.output-points {
  color: #d29922; /* GitHub warning orange for output points */
}

.stat-sep {
  color: var(--color-border);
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
