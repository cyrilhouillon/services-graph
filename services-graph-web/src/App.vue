<script setup lang="ts">
import GraphView from './components/GraphView.vue'
import UseCaseSidebar from './components/UseCaseSidebar.vue'
</script>

<template>
  <div class="app-container">
    <header class="app-header">
      <h1>services-graph</h1>
    </header>
    <main class="app-main">
      <UseCaseSidebar />
      <GraphView class="graph-container" />
      <!-- Future: NodePanel for story 2.6 -->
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
