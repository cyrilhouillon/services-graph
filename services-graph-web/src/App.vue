<script setup lang="ts">
import GraphView from './components/GraphView.vue'
</script>

<template>
  <div class="app-container">
    <header class="app-header">
      <h1>services-graph</h1>
    </header>
    <main class="app-main">
      <GraphView />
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
  align-items: center;
  justify-content: center;
}
</style>
