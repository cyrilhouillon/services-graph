<script setup lang="ts">
/**
 * GraphView component - Cytoscape.js graph visualization
 * Implements Story 2.4: Display Graph with Cytoscape.js
 * Enhanced in Story 3.1: Filter Graph by Use Case
 * Enhanced in Story 3.4: Bidirectional graph exploration (expand parents/children)
 * Enhanced in Story 3.5: Shared node visual distinction
 */

import cytoscape, { type Core, type EventObject } from 'cytoscape'
import fcose from 'cytoscape-fcose'
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { useGraph } from '@/composables/useGraph'
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { useNodeSelection } from '@/composables/useNodeSelection'
import { useDependencyTree } from '@/composables/useDependencyTree'
import { useSharedNodes } from '@/composables/useSharedNodes'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import type { Graph, NodeData } from '@/types'

// Register fcose layout extension
cytoscape.use(fcose)

// Cytoscape stylesheet
const cytoscapeStyles: cytoscape.StylesheetJsonBlock[] = [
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
      'background-color': '#6e7681',
      'width': 50,
      'height': 50,
      'border-width': 0
    }
  },
  {
    // Entry points: methods with no callers in the analyzed codebase
    // Both node[type="ENTRY_POINT"] and node[?entryPoint] are set together
    // by BytecodeAnalyzer for backwards compatibility
    selector: 'node[?entryPoint], node[type="ENTRY_POINT"]',
    style: {
      'border-width': 3,
      'border-color': '#238636',  // GitHub success green
      'border-style': 'solid'
    }
  },
  {
    // Output points: external methods with no implementation in the project
    // Both node[type="OUTPUT_POINT"] and node[?outputPoint] are set together
    // by BytecodeAnalyzer for consistency
    selector: 'node[?outputPoint], node[type="OUTPUT_POINT"]',
    style: {
      'border-width': 3,
      'border-color': '#d29922',  // GitHub warning orange
      'border-style': 'dashed'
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

// fcose layout configuration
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
const { activeUseCaseFilter, clearFilter } = useFilters()
const { pendingSelection, clearPendingSelection } = useNodeSelection()
const {
  depthMap,
  maxDepth,
  depthLimit,
  childrenExpanded,
  parentsExpanded,
  isNodeVisible,
  getDepth,
  hasChildren,
  hasParents,
  areChildrenExpanded,
  areParentsExpanded,
  toggleChildrenExpanded,
  toggleParentsExpanded
} = useDependencyTree()

const {
  isSharedNode,
  getNodeUseCases,
  showSharedOnly
} = useSharedNodes()

const selectedNode = ref<NodeData | null>(null)
const tooltipNode = ref<{ label: string; depth?: number } | null>(null)
const tooltipPosition = ref({ x: 0, y: 0 })

// Hovered node for expand controls
const hoveredNodeId = ref<string | null>(null)
const hoveredNodePosition = ref({ x: 0, y: 0 })

// Build use case color map from graph data
const useCaseColorMap = computed<Map<string, string>>(() => {
  const map = new Map<string, string>()
  if (graph.value?.useCases && useCaseColors.length > 0) {
    graph.value.useCases.forEach((uc, index) => {
      map.set(uc.id, useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR)
    })
  }
  return map
})

// Computed properties for hovered node expand controls
// Show expand controls on hover if the node has neighbors (no filter required)
const showExpandControls = computed(() => {
  if (!hoveredNodeId.value) return false
  return hasChildren(hoveredNodeId.value) || hasParents(hoveredNodeId.value)
})

const hoveredHasChildren = computed(() => hoveredNodeId.value ? hasChildren(hoveredNodeId.value) : false)
const hoveredHasParents = computed(() => hoveredNodeId.value ? hasParents(hoveredNodeId.value) : false)
const hoveredChildrenExpanded = computed(() => hoveredNodeId.value ? areChildrenExpanded(hoveredNodeId.value) : false)
const hoveredParentsExpanded = computed(() => hoveredNodeId.value ? areParentsExpanded(hoveredNodeId.value) : false)

// Tooltip positioning style
const tooltipStyle = computed(() => ({
  left: `${tooltipPosition.value.x}px`,
  top: `${tooltipPosition.value.y}px`
}))

// Expand controls positioning style
const expandControlsStyle = computed(() => ({
  left: `${hoveredNodePosition.value.x}px`,
  top: `${hoveredNodePosition.value.y + 35}px`
}))

/**
 * Get node background color based on use cases
 */
function getNodeColor(useCases: string[] | undefined): string {
  const firstUC = useCases?.[0]
  if (!firstUC) return UNASSIGNED_COLOR
  return useCaseColorMap.value.get(firstUC) ?? UNASSIGNED_COLOR
}

/**
 * Get depth-based color for a node
 */
function getDepthColor(depth: number, max: number): string {
  if (max === 0) return '#58a6ff'
  const ratio = depth / max
  const r = Math.round(88 + ratio * (120 - 88))
  const g = Math.round(166 + ratio * (140 - 166))
  const b = Math.round(255 + ratio * (180 - 255))
  return `rgb(${r}, ${g}, ${b})`
}

/**
 * Get border styling for shared nodes based on use case count
 * - 2 use cases: orange (#d29922) warning border
 * - 3+ use cases: red (#f85149) error border
 */
function getSharedNodeBorderStyle(useCaseCount: number): { width: number; color: string } {
  if (useCaseCount >= 3) {
    return { width: 4, color: '#f85149' } // Red for high coupling
  }
  return { width: 3, color: '#d29922' } // Orange for moderate coupling
}

/**
 * Initialize Cytoscape instance
 */
function initCytoscape(): void {
  if (!container.value) return

  cy = cytoscape({
    container: container.value,
    style: cytoscapeStyles,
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

  // Node hover events - show expand controls
  cy.on('mouseover', 'node', (event: EventObject) => {
    const node = event.target
    const data = node.data() as NodeData
    const pos = node.renderedPosition()

    // Set hovered node for expand controls
    hoveredNodeId.value = data.id
    hoveredNodePosition.value = { x: pos.x, y: pos.y }

    // Show tooltip
    const fullLabel = data.className
      ? `${data.className}.${data.methodName}()`
      : data.label
    const nodeDepth = getDepth(data.id)
    tooltipNode.value = { label: fullLabel, depth: nodeDepth }
    tooltipPosition.value = { x: pos.x, y: pos.y - 40 }

    // Apply hover highlight
    node.style('overlay-opacity', 0.1)
    node.style('overlay-color', '#58a6ff')
  })

  cy.on('mouseout', 'node', (event: EventObject) => {
    // Delay hiding to allow clicking on expand controls
    setTimeout(() => {
      // Only hide if mouse isn't over expand controls
      const controls = document.querySelector('.expand-controls:hover')
      if (!controls) {
        hoveredNodeId.value = null
        tooltipNode.value = null
      }
    }, 100)

    const node = event.target
    if (!node.selected()) {
      node.style('overlay-opacity', 0)
    }
  })

  // Update node positions on viewport changes (pan/zoom)
  cy.on('viewport', () => {
    if (hoveredNodeId.value && cy) {
      const node = cy.$id(hoveredNodeId.value)
      if (node.length > 0) {
        const pos = node.renderedPosition()
        hoveredNodePosition.value = { x: pos.x, y: pos.y }
        tooltipPosition.value = { x: pos.x, y: pos.y - 40 }
      }
    }
  })
}

/**
 * Handle expand children button click
 */
function onExpandChildren(): void {
  if (hoveredNodeId.value) {
    toggleChildrenExpanded(hoveredNodeId.value)
  }
}

/**
 * Handle expand parents button click
 */
function onExpandParents(): void {
  if (hoveredNodeId.value) {
    toggleParentsExpanded(hoveredNodeId.value)
  }
}

/**
 * Hide expand controls when mouse leaves
 */
function onExpandControlsLeave(): void {
  hoveredNodeId.value = null
  tooltipNode.value = null
}

/**
 * Update graph with data
 */
function updateGraph(graphData: Graph): void {
  if (!cy) return

  cy.elements().remove()

  const nodes = graphData.elements.nodes.map((node) => ({
    data: {
      ...node.data,
      label: node.data.label.length > 25
        ? node.data.label.substring(0, 22) + '...'
        : node.data.label
    },
    style: {
      'background-color': getNodeColor(node.data.useCases)
    }
  }))

  const edges = graphData.elements.edges.map((edge) => {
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

  cy.add([...nodes, ...edges])
  cy.layout(layoutOptions).run()

  // Apply shared node styling after layout
  setTimeout(() => {
    applySharedNodeStyling()
  }, 200)
}

onMounted(() => {
  initCytoscape()
  if (graph.value) {
    updateGraph(graph.value)
  }
})

// Watch for graph data changes
watch(graph, (newGraph) => {
  if (newGraph) {
    updateGraph(newGraph)
    clearFilter()
  }
})

/**
 * Check if a node matches the current filter
 */
function nodeMatchesFilter(node: cytoscape.NodeSingular, filterId: string | null): boolean {
  if (filterId === null) return true
  const useCases = node.data('useCases') as string[] | undefined
  if (filterId === UNASSIGNED_FILTER_ID) {
    return !useCases || useCases.length === 0
  }
  return useCases?.includes(filterId) ?? false
}

/**
 * Apply filter effect to graph nodes and edges
 */
function applyFilter(filterId: string | null): void {
  if (!cy) return

  const cyInstance = cy

  cyInstance.batch(() => {
    cyInstance.nodes().forEach(node => {
      const matches = nodeMatchesFilter(node, filterId)
      node.animate({
        style: { opacity: matches ? 1 : 0.15 },
        duration: 150,
        easing: 'ease-out'
      })
    })

    cyInstance.edges().forEach(edge => {
      const sourceMatches = nodeMatchesFilter(edge.source(), filterId)
      const targetMatches = nodeMatchesFilter(edge.target(), filterId)
      const bothDimmed = !sourceMatches && !targetMatches
      edge.animate({
        style: { opacity: bothDimmed ? 0.15 : 0.7 },
        duration: 150,
        easing: 'ease-out'
      })
    })
  })
}

// Watch for filter changes
watch(activeUseCaseFilter, (filterId) => {
  applyFilter(filterId)
})

/**
 * Apply depth-based styling to nodes
 */
function applyDepthStyling(): void {
  if (!cy) return

  const cyInstance = cy
  const filterId = activeUseCaseFilter.value

  cyInstance.batch(() => {
    if (!filterId || depthMap.value.size === 0) {
      cyInstance.nodes().forEach(node => {
        node.removeData('depth')
      })
      return
    }

    cyInstance.nodes().forEach(node => {
      const nodeId = node.id()
      const depth = getDepth(nodeId)

      if (depth !== undefined) {
        node.data('depth', depth)
        const color = getDepthColor(depth, maxDepth.value)
        node.animate({
          style: {
            'border-width': depth === 0 ? 3 : 2,
            'border-color': depth === 0 ? '#3fb950' : color,
            'border-opacity': 0.8
          },
          duration: 150,
          easing: 'ease-out'
        })
      }
    })
  })
}

/**
 * Apply visibility based on expansion state
 */
function applyVisibility(): void {
  if (!cy || !graph.value) return

  const cyInstance = cy
  const filterId = activeUseCaseFilter.value

  if (!filterId) return

  try {
    cyInstance.batch(() => {
      cyInstance.nodes().forEach(node => {
        const nodeId = node.id()
        if (!nodeId) return

        const visible = isNodeVisible(nodeId)

        if (!visible) {
          node.animate({
            style: { opacity: 0 },
            duration: 150,
            easing: 'ease-out'
          })
        } else {
          const matches = nodeMatchesFilter(node, filterId)
          node.animate({
            style: { opacity: matches ? 1 : 0.15 },
            duration: 150,
            easing: 'ease-out'
          })
        }
      })

      cyInstance.edges().forEach(edge => {
        const sourceId = edge.source()?.id()
        const targetId = edge.target()?.id()
        if (!sourceId || !targetId) return

        const sourceVisible = isNodeVisible(sourceId)
        const targetVisible = isNodeVisible(targetId)
        const bothVisible = sourceVisible && targetVisible

        edge.animate({
          style: { opacity: bothVisible ? 0.7 : 0 },
          duration: 150,
          easing: 'ease-out'
        })
      })
    })
  } catch (e) {
    console.error('Error in applyVisibility:', e)
  }
}

// Watch for depth map changes
watch([depthMap, maxDepth], () => {
  applyDepthStyling()
}, { deep: true })

// Watch for depth limit changes
watch(depthLimit, () => {
  applyVisibility()
})

/**
 * Apply shared node styling (border and badge)
 */
function applySharedNodeStyling(): void {
  if (!cy) return

  const cyInstance = cy

  cyInstance.batch(() => {
    cyInstance.nodes().forEach(node => {
      const nodeId = node.id()
      const useCases = getNodeUseCases(nodeId)
      const shared = useCases.length >= 2

      if (shared) {
        const { width, color } = getSharedNodeBorderStyle(useCases.length)
        node.data('sharedCount', useCases.length)
        node.addClass('shared-node')

        // Apply shared node border (only if not depth-styled entry point)
        const depth = getDepth(nodeId)
        if (depth !== 0) {
          // Preserve dashed border for output points to keep their visual identity
          const isOutput = node.data('outputPoint') === true || node.data('type') === 'OUTPUT_POINT'
          node.animate({
            style: {
              'border-width': width,
              'border-color': color,
              'border-style': isOutput ? 'dashed' : 'double'
            },
            duration: 150,
            easing: 'ease-out'
          })
        }
      } else {
        node.removeData('sharedCount')
        node.removeClass('shared-node')
      }
    })
  })
}

/**
 * Apply "show shared only" filter effect
 */
function applyShowSharedOnlyFilter(): void {
  if (!cy) return

  const cyInstance = cy
  const filterId = activeUseCaseFilter.value

  cyInstance.batch(() => {
    cyInstance.nodes().forEach(node => {
      const nodeId = node.id()
      const shared = isSharedNode(nodeId)

      if (showSharedOnly.value) {
        // When "show shared only" is active
        if (!shared) {
          node.animate({
            style: { opacity: 0.15 },
            duration: 150,
            easing: 'ease-out'
          })
        } else {
          // Combine with UC filter if active
          const matches = nodeMatchesFilter(node, filterId)
          node.animate({
            style: { opacity: matches ? 1 : 0.4 },
            duration: 150,
            easing: 'ease-out'
          })
        }
      } else {
        // When "show shared only" is off, respect other filters
        const matches = nodeMatchesFilter(node, filterId)
        const visible = isNodeVisible(nodeId)

        if (!visible) {
          node.animate({
            style: { opacity: 0 },
            duration: 150,
            easing: 'ease-out'
          })
        } else {
          node.animate({
            style: { opacity: matches ? 1 : 0.15 },
            duration: 150,
            easing: 'ease-out'
          })
        }
      }
    })

    // Update edge visibility
    cyInstance.edges().forEach(edge => {
      const sourceId = edge.source()?.id()
      const targetId = edge.target()?.id()
      if (!sourceId || !targetId) return

      const sourceShared = isSharedNode(sourceId)
      const targetShared = isSharedNode(targetId)

      if (showSharedOnly.value) {
        const bothShared = sourceShared && targetShared
        edge.animate({
          style: { opacity: bothShared ? 0.7 : 0.1 },
          duration: 150,
          easing: 'ease-out'
        })
      } else {
        const sourceVisible = isNodeVisible(sourceId)
        const targetVisible = isNodeVisible(targetId)
        const bothVisible = sourceVisible && targetVisible
        edge.animate({
          style: { opacity: bothVisible ? 0.7 : 0 },
          duration: 150,
          easing: 'ease-out'
        })
      }
    })
  })
}

// Watch for "show shared only" filter changes
watch(showSharedOnly, () => {
  applyShowSharedOnlyFilter()
})

// Watch for expansion changes - use computed for stable change detection
const expansionKey = computed(() => {
  const childrenIds = [...childrenExpanded.value].sort().join(',')
  const parentsIds = [...parentsExpanded.value].sort().join(',')
  return `${childrenIds}|${parentsIds}`
})

watch(expansionKey, () => {
  applyVisibility()
})

// Watch for node selection requests
watch(pendingSelection, (request) => {
  if (!request || !cy) return

  const node = cy.$id(request.nodeId)
  if (node.length > 0) {
    cy.nodes().unselect()
    node.select()
    selectedNode.value = node.data() as NodeData

    if (request.center !== false) {
      cy.animate({
        center: { eles: node },
        duration: 200,
        easing: 'ease-out'
      })
    }
  }
  clearPendingSelection()
})

onUnmounted(() => {
  cy?.destroy()
  cy = null
})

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

    <!-- Empty state -->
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
      <span v-if="tooltipNode.depth !== undefined" class="depth-badge">[{{ tooltipNode.depth }}]</span>
      {{ tooltipNode.label }}
    </div>

    <!-- Expand controls overlay -->
    <div
      v-if="showExpandControls"
      class="expand-controls"
      :style="expandControlsStyle"
      @mouseleave="onExpandControlsLeave"
    >
      <button
        v-if="hoveredHasParents"
        class="expand-btn expand-parents"
        :class="{ active: hoveredParentsExpanded }"
        @click="onExpandParents"
        :title="hoveredParentsExpanded ? 'Hide callers' : 'Show callers'"
      >
        ▲
      </button>
      <button
        v-if="hoveredHasChildren"
        class="expand-btn expand-children"
        :class="{ active: hoveredChildrenExpanded }"
        @click="onExpandChildren"
        :title="hoveredChildrenExpanded ? 'Hide dependencies' : 'Show dependencies'"
      >
        ▼
      </button>
    </div>
  </div>
</template>

<style scoped>
.graph-container {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 0;
  background-color: var(--color-canvas);
}

.cytoscape-container {
  position: absolute;
  inset: 0;
}

/* Loading state */
.loading-state {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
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
  to { transform: rotate(360deg); }
}

/* Error state */
.error-state {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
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
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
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
}

.depth-badge {
  display: inline-block;
  padding: 1px 4px;
  margin-right: 4px;
  background-color: var(--color-info);
  color: #0d1117;
  border-radius: 3px;
  font-size: 10px;
  font-weight: 600;
}

/* Expand controls */
.expand-controls {
  position: absolute;
  display: flex;
  gap: 4px;
  transform: translateX(-50%);
  z-index: 101;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}

.expand-btn {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: 4px;
  color: var(--color-text-muted);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s ease;
}

.expand-btn:hover {
  background: var(--color-info);
  color: #0d1117;
  border-color: var(--color-info);
}

.expand-btn.active {
  background: var(--color-info);
  color: #0d1117;
  border-color: var(--color-info);
}

.expand-btn.active:hover {
  background: var(--color-error);
  border-color: var(--color-error);
}
</style>
