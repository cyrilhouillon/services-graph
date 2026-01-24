<script setup lang="ts">
/**
 * GraphView component - Cytoscape.js graph visualization
 * Implements Story 2.4: Display Graph with Cytoscape.js
 */

import cytoscape, { type Core, type Stylesheet, type EventObject } from 'cytoscape'
import fcose from 'cytoscape-fcose'
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { useGraph } from '@/composables/useGraph'
import type { Graph, NodeData } from '@/types'

// Register fcose layout extension
cytoscape.use(fcose)

// Use case colors from UX Design Specification
const useCaseColors = [
  '#3fb950', // Green - UC 1
  '#58a6ff', // Blue - UC 2
  '#a371f7', // Purple - UC 3
  '#d29922', // Orange - UC 4
  '#f778ba', // Pink - UC 5
  '#39c5cf'  // Cyan - UC 6
]

// Cytoscape stylesheet
const cytoscapeStyles: Stylesheet[] = [
  {
    selector: 'node',
    style: {
      'label': 'data(label)',
      'text-valign': 'center',
      'text-halign': 'center',
      'font-family': 'JetBrains Mono, Fira Code, monospace',
      'font-size': '10px',
      'color': '#c9d1d9',
      'text-outline-color': '#0d1117',
      'text-outline-width': 1,
      'background-color': '#6e7681', // Default gray for non-annotated
      'width': 50,
      'height': 50,
      'border-width': 0
    }
  },
  {
    selector: 'node[type="ENTRY_POINT"]',
    style: {
      'border-width': 3,
      'border-color': '#3fb950',
      'border-style': 'solid'
    }
  },
  {
    selector: 'node:selected',
    style: {
      'border-width': 3,
      'border-color': '#58a6ff',
      'overlay-color': '#58a6ff',
      'overlay-opacity': 0.15
    }
  },
  {
    selector: 'edge',
    style: {
      'width': 1.5,
      'line-color': '#30363d',
      'target-arrow-color': '#30363d',
      'target-arrow-shape': 'triangle',
      'curve-style': 'bezier',
      'opacity': 0.7,
      'arrow-scale': 0.8
    }
  }
]

// fcose layout configuration for natural clustering
const layoutOptions = {
  name: 'fcose',
  animate: true,
  animationDuration: 150,
  animationEasing: 'ease-out',
  randomize: false,
  fit: true,
  padding: 50,
  nodeRepulsion: 4500,
  idealEdgeLength: 100,
  edgeElasticity: 0.45,
  nestingFactor: 0.1,
  gravity: 0.25,
  numIter: 2500,
  tile: true,
  packComponents: true
}

// Component state
const container = ref<HTMLElement | null>(null)
let cy: Core | null = null

const { graph, loading, error, refresh } = useGraph()
const selectedNode = ref<NodeData | null>(null)
const tooltipNode = ref<{ label: string } | null>(null)
const tooltipPosition = ref({ x: 0, y: 0 })

// Build use case color map from graph data
const useCaseColorMap = computed<Map<string, string>>(() => {
  const map = new Map<string, string>()
  if (graph.value?.useCases) {
    graph.value.useCases.forEach((uc, index) => {
      map.set(uc.id, useCaseColors[index % useCaseColors.length])
    })
  }
  return map
})

// Tooltip positioning style
const tooltipStyle = computed(() => ({
  left: `${tooltipPosition.value.x}px`,
  top: `${tooltipPosition.value.y}px`
}))

/**
 * Get node background color based on use cases
 */
function getNodeColor(useCases: string[] | undefined): string {
  if (!useCases || useCases.length === 0) {
    return '#6e7681' // Gray for non-annotated
  }
  const firstUC = useCases[0]
  return useCaseColorMap.value.get(firstUC) ?? '#6e7681'
}

/**
 * Initialize Cytoscape instance
 */
function initCytoscape(): void {
  if (!container.value) return

  cy = cytoscape({
    container: container.value,
    style: cytoscapeStyles,
    // Enable pan and zoom
    userZoomingEnabled: true,
    userPanningEnabled: true,
    boxSelectionEnabled: false,
    minZoom: 0.1,
    maxZoom: 3
  })

  // Node tap event - selection
  cy.on('tap', 'node', (event: EventObject) => {
    const node = event.target
    selectedNode.value = node.data() as NodeData
  })

  // Canvas tap event - clear selection
  cy.on('tap', (event: EventObject) => {
    if (event.target === cy) {
      selectedNode.value = null
    }
  })

  // Node hover events - tooltip
  cy.on('mouseover', 'node', (event: EventObject) => {
    const node = event.target
    const data = node.data() as NodeData
    const pos = node.renderedPosition()

    // Show full method signature in tooltip
    const fullLabel = data.className
      ? `${data.className}.${data.methodName}()`
      : data.label

    tooltipNode.value = { label: fullLabel }
    tooltipPosition.value = { x: pos.x, y: pos.y - 40 }

    // Apply hover highlight
    node.style('overlay-opacity', 0.1)
    node.style('overlay-color', '#58a6ff')
  })

  cy.on('mouseout', 'node', (event: EventObject) => {
    tooltipNode.value = null

    // Remove hover highlight (unless selected)
    const node = event.target
    if (!node.selected()) {
      node.style('overlay-opacity', 0)
    }
  })
}

/**
 * Update graph with data
 */
function updateGraph(graphData: Graph): void {
  if (!cy) return

  // Clear existing elements
  cy.elements().remove()

  // Transform nodes with colors
  const nodes = graphData.elements.nodes.map((node) => ({
    data: {
      ...node.data,
      // Truncate label for display
      label: node.data.label.length > 25
        ? node.data.label.substring(0, 22) + '...'
        : node.data.label
    },
    style: {
      'background-color': getNodeColor(node.data.useCases)
    }
  }))

  // Transform edges with colors matching source node
  const edges = graphData.elements.edges.map((edge) => {
    // Find source node to get its use case color
    const sourceNode = graphData.elements.nodes.find(n => n.data.id === edge.data.source)
    const edgeColor = sourceNode ? getNodeColor(sourceNode.data.useCases) : '#30363d'

    return {
      data: edge.data,
      style: {
        'line-color': edgeColor,
        'target-arrow-color': edgeColor
      }
    }
  })

  // Add elements
  cy.add([...nodes, ...edges])

  // Run layout
  cy.layout(layoutOptions).run()
}

onMounted(() => {
  initCytoscape()

  // If graph is already loaded, update
  if (graph.value) {
    updateGraph(graph.value)
  }
})

// Watch for graph data changes
watch(graph, (newGraph) => {
  if (newGraph) {
    updateGraph(newGraph)
  }
})

onUnmounted(() => {
  cy?.destroy()
  cy = null
})

// Expose selectedNode for parent components
defineExpose({
  selectedNode
})
</script>

<template>
  <div class="graph-container">
    <!-- Loading state -->
    <div v-if="loading" class="loading-state">
      <div class="loading-spinner"></div>
      <p>Loading graph...</p>
    </div>

    <!-- Error state -->
    <div v-else-if="error" class="error-state">
      <p class="error-title">Failed to load graph</p>
      <p class="error-message">{{ error.message }}</p>
      <button class="retry-button" @click="refresh">Retry</button>
    </div>

    <!-- Empty state - no graph loaded -->
    <div v-else-if="!graph" class="empty-state">
      <p class="empty-title">No graph loaded</p>
      <p class="empty-message">
        Run <code>sg analyze</code> to generate the dependency graph, then <code>sg serve</code> to view it.
      </p>
    </div>

    <!-- Graph canvas -->
    <div
      v-show="graph && !loading && !error"
      ref="container"
      class="cytoscape-container"
    ></div>

    <!-- Tooltip overlay -->
    <div
      v-if="tooltipNode"
      class="node-tooltip"
      :style="tooltipStyle"
    >
      {{ tooltipNode.label }}
    </div>
  </div>
</template>

<style scoped>
.graph-container {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 400px;
  background-color: var(--color-canvas);
}

.cytoscape-container {
  width: 100%;
  height: 100%;
}

/* Loading state */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: var(--space-4);
  color: var(--color-text-muted);
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid var(--color-border);
  border-top-color: var(--color-info);
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* Error state */
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: var(--space-3);
  color: var(--color-text-muted);
}

.error-title {
  font-size: 1.125rem;
  font-weight: 600;
  color: var(--color-error);
}

.error-message {
  font-family: var(--font-mono);
  font-size: 0.875rem;
}

.retry-button {
  margin-top: var(--space-2);
  padding: var(--space-2) var(--space-4);
  background-color: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  color: var(--color-text);
  font-size: 0.875rem;
  cursor: pointer;
  transition: background-color 0.15s;
}

.retry-button:hover {
  background-color: var(--color-surface-elevated);
}

/* Empty state */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: var(--space-3);
  color: var(--color-text-muted);
  text-align: center;
  padding: var(--space-8);
}

.empty-title {
  font-size: 1.25rem;
  font-weight: 600;
  color: var(--color-text);
}

.empty-message {
  font-size: 0.9375rem;
  max-width: 400px;
  line-height: 1.6;
}

.empty-message code {
  background-color: var(--color-surface);
  padding: 2px 6px;
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 0.875rem;
}

/* Tooltip */
.node-tooltip {
  position: absolute;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  padding: var(--space-1) var(--space-2);
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  pointer-events: none;
  transform: translateX(-50%);
  white-space: nowrap;
  z-index: 100;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
  /* Smooth appearance transition */
  opacity: 1;
  transition: opacity 0.15s ease-in-out;
}
</style>
