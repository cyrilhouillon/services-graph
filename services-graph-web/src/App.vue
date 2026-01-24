<script setup lang="ts">
/**
 * Root App component - 3-column layout
 * Sidebar (240px) | Graph (flexible) | Details Panel (320px)
 */

import { ref, computed } from 'vue'
import GraphView from './components/GraphView.vue'
import UseCaseSidebar from './components/UseCaseSidebar.vue'
import NodeDetailsPanel from './components/NodeDetailsPanel.vue'
import type { NodeData } from './types'

// Reference to GraphView for accessing selectedNode
const graphViewRef = ref<InstanceType<typeof GraphView> | null>(null)

// Selected node from GraphView - reactive access via template ref
// Note: defineExpose returns the ref itself, so we access .value to get the actual NodeData
const selectedNode = computed<NodeData | null>(() => {
  return graphViewRef.value?.selectedNode?.value ?? null
})
</script>

<template>
  <div class="app-container">
    <header class="app-header">
      <h1>services-graph</h1>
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
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-header {
  padding: var(--space-4);
  background-color: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.app-header h1 {
  font-size: 1.25rem;
  font-weight: 600;
}

.app-main {
  flex: 1;
  display: flex;
  flex-direction: row;
  overflow: hidden;
}

.graph-container {
  flex: 1;
  min-width: 0; /* Prevent flex overflow */
}
</style>
