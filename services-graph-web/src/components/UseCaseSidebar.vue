<script setup lang="ts">
/**
 * UseCaseSidebar component - Display list of use cases with filtering
 * Implements Story 2.5: Display Use Case List in Sidebar
 * Enhanced in Story 3.1: Filter Graph by Use Case
 * Enhanced in Story 3.2: Display Coupling Indicators Between Use Cases
 * Enhanced in Story 3.5: Shared nodes list section
 */

import { computed } from 'vue'
import { useGraph } from '@/composables/useGraph'
import { useFilters, UNASSIGNED_FILTER_ID } from '@/composables/useFilters'
import { useCoupling } from '@/composables/useCoupling'
import { useEntryPoints } from '@/composables/useEntryPoints'
import { useNodeSelection } from '@/composables/useNodeSelection'
import { useOutputPoints } from '@/composables/useOutputPoints'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import type { UseCaseData } from '@/types'
import CouplingIndicator from './CouplingIndicator.vue'
import EntryPointList from './EntryPointList.vue'
import OutputPointList from './OutputPointList.vue'
import SharedNodesList from './SharedNodesList.vue'

const { graph, loading, error } = useGraph()
const { activeUseCaseFilter, toggleFilter } = useFilters()
const { getCouplingForUseCase } = useCoupling()
const { nonAnnotatedEntryPoints, nonAnnotatedCount, allAnnotated, hasEntryPoints } = useEntryPoints()
const { selectNode } = useNodeSelection()
const { outputPointsForActiveUseCase, outputPointCount } = useOutputPoints()

// Sorted use cases (alphabetically by name)
const sortedUseCases = computed<UseCaseData[]>(() => {
  if (!graph.value?.useCases) return []
  return [...graph.value.useCases]
    .filter(uc => uc && uc.name)  // Filter out any invalid use cases
    .sort((a, b) => a.name.localeCompare(b.name))
})

// Count of non-annotated nodes
const unassignedCount = computed<number>(() => {
  if (!graph.value?.elements?.nodes) return 0
  return graph.value.elements.nodes.filter(
    node => !node.data.useCases || node.data.useCases.length === 0
  ).length
})

// Check if graph is loaded but has no use cases and no unassigned nodes
const hasNoUseCases = computed<boolean>(() => {
  return graph.value !== null &&
    sortedUseCases.value.length === 0 &&
    unassignedCount.value === 0
})

/**
 * Get color for use case by its position in the original array (matches graph nodes)
 */
function getUseCaseColor(useCaseId: string): string {
  if (!graph.value?.useCases || useCaseColors.length === 0) return UNASSIGNED_COLOR
  const index = graph.value.useCases.findIndex(uc => uc.id === useCaseId)
  if (index < 0) return UNASSIGNED_COLOR
  return useCaseColors[index % useCaseColors.length] ?? UNASSIGNED_COLOR
}

/**
 * Check if a use case is currently active (filtered)
 */
function isActive(useCaseId: string): boolean {
  return activeUseCaseFilter.value === useCaseId
}

/**
 * Handle click on a use case item - toggle filter
 */
function handleUseCaseClick(useCaseId: string): void {
  toggleFilter(useCaseId)
}

/**
 * Handle click on unassigned item - toggle unassigned filter
 */
function handleUnassignedClick(): void {
  toggleFilter(UNASSIGNED_FILTER_ID)
}

/**
 * Handle click on an entry point - select and center it in the graph
 */
function handleEntryPointSelect(nodeId: string): void {
  selectNode(nodeId, true)
}

/**
 * Handle click on an output point - select and center it in the graph
 */
function handleOutputPointSelect(nodeId: string): void {
  selectNode(nodeId, true)
}
</script>

<template>
  <aside class="use-case-sidebar" aria-label="Use case navigation">
    <header class="sidebar-header">
      <h2>Use Cases</h2>
    </header>

    <!-- Loading state -->
    <div v-if="loading" class="sidebar-loading" aria-busy="true" aria-label="Loading use cases">
      <div class="skeleton-item" v-for="i in 4" :key="i"></div>
    </div>

    <!-- Error state - API failed -->
    <div v-else-if="error" class="sidebar-error">
      <p class="error-title">Failed to load</p>
      <p class="error-message">{{ error.message }}</p>
    </div>

    <!-- Empty state - no graph loaded (404) -->
    <div v-else-if="!graph" class="sidebar-empty">
      <p>No graph loaded</p>
      <p class="text-muted">Run <code>sg analyze</code> to generate</p>
    </div>

    <!-- Empty state - graph loaded but no use cases defined -->
    <div v-else-if="hasNoUseCases" class="sidebar-empty">
      <p>No use cases found</p>
      <p class="text-muted">Add <code>@UseCase</code> annotations to your entry points</p>
    </div>

    <!-- Use case list -->
    <ul v-else class="use-case-list" role="list" aria-label="Use cases">
      <li
        v-for="uc in sortedUseCases"
        :key="uc.id"
        class="use-case-item"
        :class="{ active: isActive(uc.id) }"
        role="listitem"
        tabindex="0"
        @click="handleUseCaseClick(uc.id)"
        @keydown.enter="handleUseCaseClick(uc.id)"
        @keydown.space.prevent="handleUseCaseClick(uc.id)"
      >
        <span
          class="use-case-color"
          :style="{ backgroundColor: getUseCaseColor(uc.id) }"
          aria-hidden="true"
        ></span>
        <span class="use-case-name">{{ uc.name }}</span>
        <span class="use-case-count">{{ uc.nodeIds.length }}</span>
        <CouplingIndicator
          :use-case-id="uc.id"
          :coupling-data="getCouplingForUseCase(uc.id)"
        />
        <!-- Checkmark icon for active state -->
        <svg v-if="isActive(uc.id)" class="check-icon" width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
          <polyline points="20 6 9 17 4 12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </li>

      <!-- Non-annotated section -->
      <li
        v-if="unassignedCount > 0"
        class="use-case-item unassigned"
        :class="{ active: isActive(UNASSIGNED_FILTER_ID) }"
        role="listitem"
        tabindex="0"
        @click="handleUnassignedClick"
        @keydown.enter="handleUnassignedClick"
        @keydown.space.prevent="handleUnassignedClick"
      >
        <span class="use-case-color" :style="{ backgroundColor: UNASSIGNED_COLOR }" aria-hidden="true"></span>
        <span class="use-case-name">Unassigned</span>
        <span class="use-case-count">{{ unassignedCount }}</span>
        <!-- Checkmark icon for active state -->
        <svg v-if="isActive(UNASSIGNED_FILTER_ID)" class="check-icon" width="14" height="14" viewBox="0 0 24 24" aria-hidden="true">
          <polyline points="20 6 9 17 4 12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </li>
    </ul>

    <!-- Shared Nodes Section -->
    <SharedNodesList v-if="!loading && !error && graph" />

    <!-- Output Points Section (only when a use case filter is active) -->
    <section
      v-if="activeUseCaseFilter && activeUseCaseFilter !== UNASSIGNED_FILTER_ID && !loading && !error && graph"
      class="output-points-section"
      aria-label="Output points for selected use case"
    >
      <h3 class="section-header">
        <span>Output Points</span>
        <span class="section-count">({{ outputPointCount }})</span>
      </h3>

      <OutputPointList
        v-if="outputPointCount > 0"
        :output-points="outputPointsForActiveUseCase"
        @select="handleOutputPointSelect"
      />

      <p v-else class="output-points-empty">No output points</p>
    </section>

    <!-- Entry Points Todo Section -->
    <section v-if="hasEntryPoints && !loading && !error && graph" class="entry-points-section">
      <h3 class="section-header">
        <span>Entry Points</span>
        <span class="section-count">({{ nonAnnotatedCount }})</span>
      </h3>

      <!-- Success state: all entry points annotated -->
      <div v-if="allAnnotated" class="all-annotated-message">
        <span class="success-icon" aria-hidden="true">&#10003;</span>
        <span>All entry points are annotated!</span>
      </div>

      <!-- Todo list of non-annotated entry points -->
      <EntryPointList
        v-else
        :entry-points="nonAnnotatedEntryPoints"
        @select="handleEntryPointSelect"
      />
    </section>
  </aside>
</template>

<style scoped>
.use-case-sidebar {
  grid-area: sidebar;
  width: 100%;
  min-height: 0; /* Prevent grid blowout */
  background-color: var(--color-surface);
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-header {
  padding: var(--space-4);
  border-bottom: 1px solid var(--color-border);
}

.sidebar-header h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

.use-case-list {
  list-style: none;
  margin: 0;
  padding: var(--space-2);
  overflow-y: auto;
  flex: 1;
}

.use-case-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.15s ease;
}

.use-case-item:hover {
  background-color: var(--color-surface-elevated);
}

.use-case-item:focus-visible {
  outline: 2px solid var(--color-info);
  outline-offset: -2px;
}

.use-case-item.active {
  background-color: var(--color-surface-elevated);
}

.check-icon {
  flex-shrink: 0;
  color: var(--color-success);
}

.use-case-item.unassigned {
  margin-top: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border);
}

.use-case-color {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
}

.use-case-name {
  flex: 1;
  font-size: 13px;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.use-case-count {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text-muted);
}

/* Loading skeleton */
.sidebar-loading {
  padding: var(--space-2);
}

.skeleton-item {
  height: 36px;
  background: linear-gradient(90deg, var(--color-surface) 25%, var(--color-surface-elevated) 50%, var(--color-surface) 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
  border-radius: 6px;
  margin-bottom: var(--space-2);
}

@keyframes shimmer {
  0% { background-position: -200% 0; }
  100% { background-position: 200% 0; }
}

/* Error state */
.sidebar-error {
  padding: var(--space-6);
  text-align: center;
}

.error-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-error);
  margin-bottom: var(--space-2);
}

.error-message {
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--color-text-muted);
  word-break: break-word;
}

/* Empty state */
.sidebar-empty {
  padding: var(--space-6);
  text-align: center;
  color: var(--color-text-muted);
}

.sidebar-empty code {
  background-color: var(--color-surface-elevated);
  padding: 2px 6px;
  border-radius: 4px;
  font-family: var(--font-mono);
  font-size: 12px;
}

.text-muted {
  color: var(--color-text-muted);
  font-size: 12px;
  margin-top: var(--space-2);
}

/* Output Points Section */
.output-points-section {
  border-top: 1px solid var(--color-border);
  padding: var(--space-3);
}

.output-points-empty {
  font-size: 12px;
  color: var(--color-text-muted);
  margin: 0;
  padding: var(--space-2) var(--space-3);
}

/* Entry Points Section */
.entry-points-section {
  border-top: 1px solid var(--color-border);
  padding: var(--space-3);
  margin-top: auto;
}

.section-header {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-muted);
  margin: 0 0 var(--space-2) 0;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.section-count {
  font-weight: 400;
  color: var(--color-text-muted);
}

.all-annotated-message {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  background-color: rgba(63, 185, 80, 0.1);
  border-radius: 6px;
  font-size: 12px;
  color: var(--color-success);
}

.success-icon {
  font-size: 14px;
}
</style>
