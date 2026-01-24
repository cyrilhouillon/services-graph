/**
 * Composable for fetching and managing graph data
 * Per ADR-019: Use composables pattern for state management
 *
 * Uses singleton pattern to share state across all components
 * that call useGraph() - prevents duplicate API calls.
 */

import { ref, onMounted, type Ref } from 'vue'
import type { Graph } from '@/types'

/**
 * Runtime validation that API response matches expected Graph shape.
 * Prevents runtime errors if backend format changes.
 */
function isValidGraphResponse(data: unknown): data is Graph {
  if (typeof data !== 'object' || data === null) return false

  const obj = data as Record<string, unknown>

  // Must have elements object with nodes and edges arrays
  if (typeof obj.elements !== 'object' || obj.elements === null) return false

  const elements = obj.elements as Record<string, unknown>
  if (!Array.isArray(elements.nodes) || !Array.isArray(elements.edges)) return false

  return true
}

export interface UseGraphReturn {
  graph: Ref<Graph | null>
  loading: Ref<boolean>
  error: Ref<Error | null>
  refresh: () => Promise<void>
}

// Singleton state - shared across all components using useGraph()
const graph = ref<Graph | null>(null)
const loading = ref(false)
const error = ref<Error | null>(null)
let fetchPromise: Promise<void> | null = null
let hasFetched = false

/**
 * Fetch graph data from API (internal, deduped)
 */
async function fetchGraph(): Promise<void> {
  // If already fetching, return existing promise to dedupe
  if (fetchPromise) {
    return fetchPromise
  }

  loading.value = true
  error.value = null

  fetchPromise = (async () => {
    try {
      const response = await fetch('/api/graph')

      if (response.status === 404) {
        // No graph loaded - not an error, just empty state
        // User needs to run 'sg analyze' first
        graph.value = null
        return
      }

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`)
      }

      const data: unknown = await response.json()

      // Basic runtime validation of API response shape
      if (!isValidGraphResponse(data)) {
        throw new Error('Invalid graph response format from API')
      }

      graph.value = data
    } catch (e) {
      error.value = e instanceof Error ? e : new Error(String(e))
      graph.value = null
    } finally {
      loading.value = false
      fetchPromise = null
      hasFetched = true
    }
  })()

  return fetchPromise
}

/**
 * Fetches and manages the dependency graph from the API.
 * Uses singleton pattern - all components share the same state.
 *
 * @returns Reactive state for graph, loading, error, and refresh function
 *
 * @example
 * ```vue
 * <script setup lang="ts">
 * import { useGraph } from '@/composables/useGraph'
 * const { graph, loading, error, refresh } = useGraph()
 * </script>
 * ```
 */
export function useGraph(): UseGraphReturn {
  onMounted(() => {
    // Only fetch if not already fetched or fetching
    if (!hasFetched && !fetchPromise) {
      void fetchGraph()
    }
  })

  return {
    graph,
    loading,
    error,
    refresh: fetchGraph
  }
}

/**
 * Reset graph state - useful for testing
 * @internal
 */
export function _resetGraphState(): void {
  graph.value = null
  loading.value = false
  error.value = null
  fetchPromise = null
  hasFetched = false
}
