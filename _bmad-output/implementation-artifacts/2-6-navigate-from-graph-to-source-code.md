# Story 2.6: Navigate from Graph to Source Code

Status: done

## Story

As a developer,
I want to click on a node and see a link to its source code,
So that I can quickly jump to the relevant code in my IDE.

## Acceptance Criteria

1. **Given** I select a node in the graph
   **When** I view the node details panel
   **Then** the full method signature is displayed (className.methodName())
   **And** the signature uses monospace font for code readability

2. **Given** I have selected a node with source location data
   **When** I view the node details panel
   **Then** a source location link is shown in format `path/to/File.java:lineNumber`
   **And** the path is the relative file path from project root
   **And** the line number corresponds to the method declaration line

3. **Given** I view the source location in the panel
   **When** I click the "Copy" button next to the path
   **Then** the full path with line number is copied to clipboard
   **And** visual feedback indicates success (icon change or toast)

4. **Given** I have selected a node without source location data
   **When** I view the node details panel
   **Then** a placeholder message is shown: "Source location unavailable"
   **And** the copy button is disabled or hidden

5. **Given** no node is selected
   **When** I view the node details panel area
   **Then** a helpful empty state is displayed
   **And** the message instructs to "Click a node to see details"

6. **Given** the graph is loading or not available
   **When** I view the node details panel area
   **Then** appropriate loading or empty states are shown
   **And** consistency with UseCaseSidebar states is maintained

7. **Given** I click away from a selected node (canvas click)
   **When** the selection is cleared
   **Then** the panel reverts to the empty state
   **And** the transition is smooth

## Tasks / Subtasks

- [x] Task 1: Create NodeDetailsPanel.vue component (AC: #1, #2, #5)
  - [x] 1.1 Create `src/components/NodeDetailsPanel.vue` with `<script setup lang="ts">`
  - [x] 1.2 Define props for `selectedNode: NodeData | null`
  - [x] 1.3 Display full method signature from `className.methodName()`
  - [x] 1.4 Display source location in format `file:line`
  - [x] 1.5 Implement empty state when no node selected
  - [x] 1.6 Handle missing sourceLocation gracefully

- [x] Task 2: Implement copy-to-clipboard functionality (AC: #3, #4)
  - [x] 2.1 Add copy button next to source location path
  - [x] 2.2 Use `navigator.clipboard.writeText()` for copy action
  - [x] 2.3 Show visual feedback on successful copy (checkmark icon)
  - [x] 2.4 Reset feedback after 2 seconds
  - [x] 2.5 Disable/hide copy button when source location unavailable

- [x] Task 3: Integrate with App.vue layout (AC: #1, #5, #6)
  - [x] 3.1 Import NodeDetailsPanel in App.vue
  - [x] 3.2 Add panel as third column (320px width per UX spec)
  - [x] 3.3 Get selectedNode from GraphView via template ref
  - [x] 3.4 Pass selectedNode to NodeDetailsPanel as prop
  - [x] 3.5 Panel shows empty state appropriately (loading/error handled by GraphView)

- [x] Task 4: Handle node selection events from GraphView (AC: #7)
  - [x] 4.1 Verify GraphView exposes `selectedNode` via defineExpose
  - [x] 4.2 Use template ref to access GraphView's selectedNode
  - [x] 4.3 Create computed or watch to react to selection changes
  - [x] 4.4 Ensure canvas click clears selection (already implemented)

- [x] Task 5: Display additional node metadata (AC: #1)
  - [x] 5.1 Show node type badge (ENTRY_POINT, METHOD, OUTPUT_POINT)
  - [x] 5.2 Show lines of code (LOC) if available
  - [x] 5.3 Show associated use cases with color indicators
  - [x] 5.4 Format method descriptor for display if available

- [x] Task 6: Style panel per UX specification (AC: #1, #5)
  - [x] 6.1 Apply 320px width, full height
  - [x] 6.2 Use `--color-surface` background
  - [x] 6.3 Add left border with `--color-border`
  - [x] 6.4 Apply `--font-mono` for code elements
  - [x] 6.5 Use GitHub Soft Dark theme colors
  - [x] 6.6 Ensure consistent spacing with sidebar

- [x] Task 7: Write component tests
  - [x] 7.1 Test NodeDetailsPanel renders method signature when node selected
  - [x] 7.2 Test source location display format (file:line)
  - [x] 7.3 Test copy button functionality (mock clipboard API)
  - [x] 7.4 Test empty state when no node selected
  - [x] 7.5 Test unavailable source location state
  - [x] 7.6 Test node type badge display
  - [x] 7.7 Test use case color indicators

## Dev Notes

### Architecture Compliance

**ADR-019: Vue Composables for State**
- Use existing `useGraph()` composable - DO NOT create new API calls
- Node selection state managed at App.vue level via GraphView template ref
- Share graph data context for use case colors

**ADR-021: TypeScript Strict Mode**
- All code must be strictly typed
- Use types from `src/types/` (NodeData, Graph)
- No `any` types allowed

**ADR-020: Type-based File Structure**
- Components in `/components/`
- Tests colocated in `__tests__/` folders

**UX-001: 3-column Layout**
- Sidebar: 240px (left) - already implemented
- Graph: flexible (center)
- Panel: 320px (right) - this story

### Critical Implementation Details

**NodeDetailsPanel.vue Component Structure:**

```typescript
// src/components/NodeDetailsPanel.vue
<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useGraph } from '@/composables/useGraph'
import { useCaseColors, UNASSIGNED_COLOR } from '@/constants/colors'
import type { NodeData } from '@/types'

interface Props {
  selectedNode: NodeData | null
}

const props = defineProps<Props>()

const { graph } = useGraph()

// Copy state
const copied = ref(false)
let copyTimeout: ReturnType<typeof setTimeout> | null = null

// Full method signature
const fullSignature = computed(() => {
  if (!props.selectedNode) return ''
  const { className, methodName } = props.selectedNode
  if (className && methodName) {
    return `${className}.${methodName}()`
  }
  return props.selectedNode.label || ''
})

// Source location path
const sourceLocationPath = computed(() => {
  if (!props.selectedNode?.sourceLocation) return null
  const { file, line } = props.selectedNode.sourceLocation
  return `${file}:${line}`
})

// Node type badge class
const nodeTypeBadge = computed(() => {
  const type = props.selectedNode?.type
  switch (type) {
    case 'ENTRY_POINT': return { label: 'Entry Point', class: 'badge-entry' }
    case 'OUTPUT_POINT': return { label: 'Output Point', class: 'badge-output' }
    case 'METHOD': return { label: 'Method', class: 'badge-method' }
    default: return null
  }
})

// Use case colors for this node
const nodeUseCases = computed(() => {
  if (!props.selectedNode?.useCases || !graph.value?.useCases) return []
  return props.selectedNode.useCases.map(ucId => {
    const uc = graph.value!.useCases?.find(u => u.id === ucId)
    const index = graph.value!.useCases?.findIndex(u => u.id === ucId) ?? -1
    return {
      id: ucId,
      name: uc?.name || ucId,
      color: index >= 0 ? useCaseColors[index % useCaseColors.length] : UNASSIGNED_COLOR
    }
  })
})

// Copy to clipboard
async function copyToClipboard() {
  if (!sourceLocationPath.value) return

  try {
    await navigator.clipboard.writeText(sourceLocationPath.value)
    copied.value = true

    if (copyTimeout) clearTimeout(copyTimeout)
    copyTimeout = setTimeout(() => {
      copied.value = false
    }, 2000)
  } catch (err) {
    console.error('Failed to copy:', err)
  }
}

// Reset copy state when node changes
watch(() => props.selectedNode, () => {
  copied.value = false
  if (copyTimeout) clearTimeout(copyTimeout)
})
</script>

<template>
  <aside class="node-details-panel" aria-label="Node details">
    <header class="panel-header">
      <h2>Node Details</h2>
    </header>

    <!-- Empty state - no selection -->
    <div v-if="!selectedNode" class="panel-empty">
      <div class="empty-icon">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
          <circle cx="12" cy="12" r="10"/>
          <path d="M12 16v-4M12 8h.01"/>
        </svg>
      </div>
      <p class="empty-title">No node selected</p>
      <p class="empty-hint">Click a node in the graph to see its details</p>
    </div>

    <!-- Node details content -->
    <div v-else class="panel-content">
      <!-- Node type badge -->
      <div v-if="nodeTypeBadge" class="node-type-section">
        <span :class="['node-type-badge', nodeTypeBadge.class]">
          {{ nodeTypeBadge.label }}
        </span>
      </div>

      <!-- Method signature -->
      <section class="detail-section">
        <h3 class="section-title">Method Signature</h3>
        <code class="method-signature">{{ fullSignature }}</code>
      </section>

      <!-- Source location -->
      <section class="detail-section">
        <h3 class="section-title">Source Location</h3>
        <div v-if="sourceLocationPath" class="source-location">
          <code class="source-path">{{ sourceLocationPath }}</code>
          <button
            class="copy-button"
            :class="{ copied }"
            @click="copyToClipboard"
            :aria-label="copied ? 'Copied!' : 'Copy to clipboard'"
          >
            <!-- Copy icon -->
            <svg v-if="!copied" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <rect x="9" y="9" width="13" height="13" rx="2" ry="2"/>
              <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
            </svg>
            <!-- Checkmark icon -->
            <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="20 6 9 17 4 12"/>
            </svg>
          </button>
        </div>
        <div v-else class="source-unavailable">
          <span class="unavailable-text">Source location unavailable</span>
          <span class="unavailable-hint">Compile with debug info (-g flag)</span>
        </div>
      </section>

      <!-- Lines of code -->
      <section v-if="selectedNode.loc" class="detail-section">
        <h3 class="section-title">Lines of Code</h3>
        <span class="loc-value">{{ selectedNode.loc }}</span>
      </section>

      <!-- Associated use cases -->
      <section v-if="nodeUseCases.length > 0" class="detail-section">
        <h3 class="section-title">Use Cases</h3>
        <ul class="use-case-tags">
          <li
            v-for="uc in nodeUseCases"
            :key="uc.id"
            class="use-case-tag"
          >
            <span class="tag-color" :style="{ backgroundColor: uc.color }"></span>
            <span class="tag-name">{{ uc.name }}</span>
          </li>
        </ul>
      </section>
    </div>
  </aside>
</template>

<style scoped>
.node-details-panel {
  width: 320px;
  min-width: 320px;
  height: 100%;
  background-color: var(--color-surface);
  border-left: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.panel-header {
  padding: var(--space-4);
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.panel-header h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

/* Empty state */
.panel-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-6);
  text-align: center;
}

.empty-icon {
  color: var(--color-text-muted);
  opacity: 0.5;
  margin-bottom: var(--space-4);
}

.empty-title {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text);
}

.empty-hint {
  margin: var(--space-2) 0 0;
  font-size: 12px;
  color: var(--color-text-muted);
}

/* Content */
.panel-content {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-4);
}

/* Node type badge */
.node-type-section {
  margin-bottom: var(--space-4);
}

.node-type-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.badge-entry {
  background-color: rgba(63, 185, 80, 0.15);
  color: #3fb950;
}

.badge-output {
  background-color: rgba(210, 153, 34, 0.15);
  color: #d29922;
}

.badge-method {
  background-color: rgba(139, 148, 158, 0.15);
  color: #8b949e;
}

/* Detail sections */
.detail-section {
  margin-bottom: var(--space-4);
}

.section-title {
  margin: 0 0 var(--space-2);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--color-text-muted);
}

/* Method signature */
.method-signature {
  display: block;
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-text);
  word-break: break-all;
  line-height: 1.5;
}

/* Source location */
.source-location {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
}

.source-path {
  flex: 1;
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--color-info);
  word-break: break-all;
  line-height: 1.5;
}

.copy-button {
  flex-shrink: 0;
  padding: var(--space-1);
  background: transparent;
  border: none;
  border-radius: 4px;
  color: var(--color-text-muted);
  cursor: pointer;
  transition: all 0.15s ease;
}

.copy-button:hover {
  background-color: var(--color-surface-elevated);
  color: var(--color-text);
}

.copy-button.copied {
  color: var(--color-success);
}

/* Source unavailable */
.source-unavailable {
  padding: var(--space-3);
  background-color: var(--color-canvas);
  border-radius: var(--radius);
}

.unavailable-text {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.unavailable-hint {
  display: block;
  margin-top: var(--space-1);
  font-size: 11px;
  color: var(--color-text-muted);
  opacity: 0.7;
}

/* Lines of code */
.loc-value {
  font-family: var(--font-mono);
  font-size: 14px;
  color: var(--color-text);
}

/* Use case tags */
.use-case-tags {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.use-case-tag {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px 8px;
  background-color: var(--color-canvas);
  border-radius: 12px;
}

.tag-color {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.tag-name {
  font-size: 12px;
  color: var(--color-text);
}
</style>
```

**App.vue Layout Update:**

```vue
<!-- App.vue - Updated with 3-column layout -->
<script setup lang="ts">
import { ref, computed } from 'vue'
import UseCaseSidebar from './components/UseCaseSidebar.vue'
import GraphView from './components/GraphView.vue'
import NodeDetailsPanel from './components/NodeDetailsPanel.vue'
import { useGraph } from './composables/useGraph'
import type { NodeData } from './types'

// Graph state for consistent loading/error handling
const { loading, error } = useGraph()

// Reference to GraphView for accessing selectedNode
const graphViewRef = ref<InstanceType<typeof GraphView> | null>(null)

// Selected node from GraphView
const selectedNode = computed<NodeData | null>(() => {
  return graphViewRef.value?.selectedNode ?? null
})
</script>

<template>
  <div class="app">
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

<style>
/* Existing styles remain unchanged */
.app {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: var(--color-canvas);
  color: var(--color-text);
}

.app-header {
  padding: var(--space-4);
  border-bottom: 1px solid var(--color-border);
  background-color: var(--color-surface);
  flex-shrink: 0;
}

.app-header h1 {
  margin: 0;
  font-size: 16px;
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
```

### Previous Story Intelligence

**From Story 2.5 (Display Use Case List in Sidebar):**
- `useGraph()` composable uses singleton pattern - call in any component
- `useCaseColors` array in `src/constants/colors.ts` - reuse for tag colors
- UseCaseSidebar styling patterns - header, content, empty/loading states
- 3-column layout already started in App.vue
- CSS variable system established for consistent theming

**From Story 2.4 (Display Graph with Cytoscape.js):**
- GraphView.vue exposes `selectedNode` via `defineExpose()`
- Node selection via `cy.on('tap', 'node', ...)` already implemented
- Canvas tap clears selection (via `cy.on('tap', ...)`
- Node data includes `className`, `methodName`, `type`, `useCases`, `loc`
- Tooltip shows full signature on hover

**From Story 2.2 (REST API):**
- API returns `sourceLocation: { file: string, line: number }` on nodes
- Backend will populate this from bytecode analysis (FR4)
- May be null if compiled without debug info

### Git Intelligence

**Recent commits pattern:** `[review] X.Y: Story Title`
**Expected commit:** `[review] 2.6: Navigate from Graph to Source Code`

**Files changed in recent stories:**
- App.vue - Layout modifications
- New component files in /components/
- Test files in /components/__tests__/
- Composables updates when needed

### API Data Context

**NodeData with sourceLocation example:**

```json
{
  "data": {
    "id": "com.example.OrderController.createOrder()V",
    "label": "OrderController.createOrder()",
    "className": "com.example.OrderController",
    "methodName": "createOrder",
    "methodDescriptor": "()V",
    "type": "ENTRY_POINT",
    "useCases": ["OrderCreation"],
    "loc": 25,
    "sourceLocation": {
      "file": "src/main/java/com/example/OrderController.java",
      "line": 42
    }
  }
}
```

**When sourceLocation is unavailable:**

```json
{
  "data": {
    "id": "com.example.ExternalLib.call()V",
    "label": "ExternalLib.call()",
    "className": "com.example.ExternalLib",
    "methodName": "call",
    "type": "METHOD"
    // sourceLocation field absent or null
  }
}
```

### Testing Standards

**Component test pattern:**

```typescript
// src/components/__tests__/NodeDetailsPanel.spec.ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import NodeDetailsPanel from '../NodeDetailsPanel.vue'
import { _resetGraphState } from '@/composables/useGraph'
import type { NodeData } from '@/types'

const mockGraphResponse = {
  elements: { nodes: [], edges: [] },
  useCases: [
    { id: 'uc1', name: 'OrderCreation', entryPointId: 'n1', nodeIds: ['n1'] }
  ],
  metadata: {}
}

const mockNodeWithSource: NodeData = {
  id: 'com.example.OrderController.create()V',
  label: 'OrderController.create()',
  className: 'com.example.OrderController',
  methodName: 'create',
  type: 'ENTRY_POINT',
  useCases: ['uc1'],
  loc: 15,
  sourceLocation: {
    file: 'src/main/java/com/example/OrderController.java',
    line: 42
  }
}

const mockNodeWithoutSource: NodeData = {
  id: 'com.external.Lib.call()V',
  label: 'Lib.call()',
  className: 'com.external.Lib',
  methodName: 'call',
  type: 'METHOD'
}

describe('NodeDetailsPanel', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    _resetGraphState()

    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve(mockGraphResponse)
    })

    // Mock clipboard API
    Object.assign(navigator, {
      clipboard: {
        writeText: vi.fn().mockResolvedValue(undefined)
      }
    })
  })

  it('should_show_empty_state_when_no_node_selected', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: null }
    })
    await flushPromises()

    expect(wrapper.find('.panel-empty').exists()).toBe(true)
    expect(wrapper.text()).toContain('No node selected')
    expect(wrapper.text()).toContain('Click a node')
  })

  it('should_display_method_signature_when_node_selected', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const signature = wrapper.find('.method-signature')
    expect(signature.exists()).toBe(true)
    expect(signature.text()).toBe('com.example.OrderController.create()')
  })

  it('should_display_source_location_in_correct_format', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const sourcePath = wrapper.find('.source-path')
    expect(sourcePath.exists()).toBe(true)
    expect(sourcePath.text()).toBe('src/main/java/com/example/OrderController.java:42')
  })

  it('should_copy_path_to_clipboard_when_copy_button_clicked', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const copyButton = wrapper.find('.copy-button')
    await copyButton.trigger('click')

    expect(navigator.clipboard.writeText).toHaveBeenCalledWith(
      'src/main/java/com/example/OrderController.java:42'
    )
  })

  it('should_show_checkmark_after_successful_copy', async () => {
    vi.useFakeTimers()
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const copyButton = wrapper.find('.copy-button')
    await copyButton.trigger('click')
    await flushPromises()

    expect(copyButton.classes()).toContain('copied')

    // After 2 seconds, should reset
    vi.advanceTimersByTime(2000)
    await flushPromises()

    expect(wrapper.find('.copy-button').classes()).not.toContain('copied')
    vi.useRealTimers()
  })

  it('should_show_unavailable_message_when_no_source_location', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithoutSource }
    })
    await flushPromises()

    expect(wrapper.find('.source-unavailable').exists()).toBe(true)
    expect(wrapper.text()).toContain('Source location unavailable')
    expect(wrapper.find('.copy-button').exists()).toBe(false)
  })

  it('should_display_node_type_badge', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const badge = wrapper.find('.node-type-badge')
    expect(badge.exists()).toBe(true)
    expect(badge.text()).toBe('Entry Point')
    expect(badge.classes()).toContain('badge-entry')
  })

  it('should_display_loc_when_available', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    expect(wrapper.find('.loc-value').exists()).toBe(true)
    expect(wrapper.find('.loc-value').text()).toBe('15')
  })

  it('should_display_use_case_tags_with_colors', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    const tags = wrapper.findAll('.use-case-tag')
    expect(tags.length).toBe(1)
    expect(tags[0].text()).toContain('OrderCreation')
  })

  it('should_have_aria_label_for_accessibility', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: null }
    })
    await flushPromises()

    expect(wrapper.find('.node-details-panel').attributes('aria-label')).toBe('Node details')
  })

  it('should_reset_copy_state_when_node_changes', async () => {
    const wrapper = mount(NodeDetailsPanel, {
      props: { selectedNode: mockNodeWithSource }
    })
    await flushPromises()

    // Click copy
    await wrapper.find('.copy-button').trigger('click')
    await flushPromises()
    expect(wrapper.find('.copy-button').classes()).toContain('copied')

    // Change node
    await wrapper.setProps({ selectedNode: mockNodeWithoutSource })
    await flushPromises()

    // Select new node with source
    await wrapper.setProps({ selectedNode: mockNodeWithSource })
    await flushPromises()

    // Copy state should be reset
    expect(wrapper.find('.copy-button').classes()).not.toContain('copied')
  })
})
```

### Package Structure After Implementation

```
services-graph-web/src/
├── components/
│   ├── GraphView.vue              # EXISTS - Exposes selectedNode
│   ├── UseCaseSidebar.vue         # EXISTS
│   ├── NodeDetailsPanel.vue       # NEW - Node details panel
│   └── __tests__/
│       ├── GraphView.spec.ts      # EXISTS
│       ├── UseCaseSidebar.spec.ts # EXISTS
│       └── NodeDetailsPanel.spec.ts # NEW - Panel tests
├── composables/
│   └── useGraph.ts                # EXISTS - No changes needed
├── constants/
│   └── colors.ts                  # EXISTS - Reuse colors
├── types/
│   └── Graph.ts                   # EXISTS - NodeData already has sourceLocation
├── App.vue                        # MODIFIED - Add NodeDetailsPanel
└── main.ts                        # EXISTS
```

### Anti-Patterns to AVOID

1. **DO NOT create separate API call** - Use existing useGraph() data
2. **DO NOT duplicate color constants** - Import from constants/colors.ts
3. **DO NOT use Options API** - Only Composition API with `<script setup>`
4. **DO NOT use `any` type** - Use proper TypeScript types
5. **DO NOT hardcode colors** - Use CSS variables
6. **DO NOT forget accessibility** - Add ARIA labels
7. **DO NOT use synchronous clipboard API** - Use async navigator.clipboard
8. **DO NOT forget to clean up timeouts** - Reset on node change

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| No node selected | Show empty state with instruction |
| Node without sourceLocation | Show "Source location unavailable" message |
| Node without className/methodName | Fall back to label field |
| Node without useCases | Hide "Use Cases" section |
| Node without LOC | Hide "Lines of Code" section |
| Node without type | Hide type badge |
| Clipboard API fails | Log error, don't crash |
| Very long file path | Word break with `word-break: break-all` |
| Many use cases (>10) | Flex wrap with gap |

### Verification Commands

```bash
# Start dev server (frontend)
cd services-graph-web
npm run dev

# Start backend (in another terminal)
cd services-graph-cli
mvn spring-boot:run

# Run frontend tests
cd services-graph-web
npm test

# Check TypeScript
npm run type-check

# Lint
npm run lint
```

### CSS Variables Reference

From `styles/main.css`:
- `--color-canvas`: #0d1117 (deepest background)
- `--color-surface`: #161b22 (panel background)
- `--color-surface-elevated`: #1f2428 (hover state)
- `--color-border`: #30363d (borders)
- `--color-text`: #c9d1d9 (primary text)
- `--color-text-muted`: #8b949e (secondary text)
- `--color-info`: #58a6ff (links, info)
- `--color-success`: #3fb950 (success feedback)
- `--space-1` through `--space-8`: Spacing scale (4px base)
- `--font-mono`: 'JetBrains Mono', 'Fira Code', monospace
- `--radius`: 6px (border radius)

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 2.6]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-020]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Layout Specification]
- [Source: _bmad-output/project-context.md]
- [Source: _bmad-output/implementation-artifacts/2-5-display-use-case-list-in-sidebar.md]
- [Source: _bmad-output/implementation-artifacts/2-4-display-graph-with-cytoscapejs.md]
- [Source: services-graph-web/src/composables/useGraph.ts]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/components/GraphView.vue]
- [Source: services-graph-web/src/components/UseCaseSidebar.vue]
- [Source: services-graph-web/src/constants/colors.ts]
- [Source: services-graph-web/src/styles/main.css]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

N/A - No debug issues encountered during implementation.

### Completion Notes List

- Created `src/components/NodeDetailsPanel.vue` with:
  - Full method signature display (`className.methodName()`) with fallback to label
  - Source location display in `file:line` format
  - Copy-to-clipboard with async navigator.clipboard API
  - Visual feedback (checkmark icon) for 2 seconds after successful copy
  - Copy state reset when node changes
  - Empty state with icon, title, and hint text
  - Source location unavailable state with compile hint
  - Node type badges (Entry Point, Output Point, Method) with distinct colors
  - Lines of code display when available
  - Use case tags with color indicators from shared constants
  - ARIA labels for accessibility
  - Consistent styling with UseCaseSidebar (320px width, CSS variables)

- Updated `src/App.vue` with:
  - 3-column layout: UseCaseSidebar | GraphView | NodeDetailsPanel
  - Template ref to GraphView for accessing selectedNode
  - Computed property for reactive selectedNode access
  - Removed placeholder comment for story 2.6

- Created comprehensive test suite with 25 tests:
  - Empty state tests (2 tests)
  - Method signature display tests (3 tests)
  - Source location display tests (2 tests)
  - Copy to clipboard tests (4 tests)
  - Source location unavailable tests (3 tests)
  - Node type badge tests (4 tests)
  - Lines of code tests (2 tests)
  - Use case tags tests (4 tests)
  - Error handling tests (1 test)

- All 53 tests passing (7 useGraph + 7 GraphView + 14 UseCaseSidebar + 25 NodeDetailsPanel)
- TypeScript type-check passes with no errors
- Implementation follows all ADRs: ADR-019 (composables), ADR-020 (file structure), ADR-021 (strict types)

**Code Review Fixes Applied:**
- Added `onUnmounted` cleanup for copyTimeout to prevent memory leaks
- Fixed template ref reactivity: `graphViewRef.value?.selectedNode?.value` instead of `.selectedNode`
- Added `:focus-visible` styles for copy button accessibility
- Replaced hardcoded badge colors with CSS variables using `color-mix()`

### File List

**New Files:**
- services-graph-web/src/components/NodeDetailsPanel.vue
- services-graph-web/src/components/__tests__/NodeDetailsPanel.spec.ts

**Modified Files:**
- services-graph-web/src/App.vue (3-column layout, NodeDetailsPanel integration)
