<script setup lang="ts">
/**
 * GraphView component placeholder
 * Will be enhanced with Cytoscape.js in Story 2.4
 */

// Cytoscape.js is installed and ready for Story 2.4
const message = 'Cytoscape.js installed and ready'
</script>

<template>
  <div class="graph-view">
    <p class="placeholder-text">Graph visualization will be implemented in Story 2.4</p>
    <p class="version-info">{{ message }}</p>
  </div>
</template>

<style scoped>
.graph-view {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  color: var(--color-text-muted);
}

.placeholder-text {
  font-size: 1rem;
}

.version-info {
  font-size: 0.875rem;
  font-family: var(--font-mono);
  color: var(--color-success);
}
</style>
