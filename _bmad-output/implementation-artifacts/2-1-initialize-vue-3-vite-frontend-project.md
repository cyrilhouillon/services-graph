# Story 2.1: Initialize Vue 3 + Vite Frontend Project

Status: done

## Story

As a developer,
I want a properly configured Vue 3 frontend project,
So that I can build the graph visualization interface.

## Acceptance Criteria

1. **Given** I run `npm create vite@latest` with vue-ts template
   **When** I run `npm run dev`
   **Then** The development server starts on localhost:5173
   **And** TypeScript strict mode is enabled
   **And** The project structure follows type-based organization (/components, /composables, /types)
   **And** Cytoscape.js is installed as a dependency

2. **Given** The project is initialized
   **When** I inspect tsconfig.json
   **Then** `strict: true` is configured
   **And** All strict mode options are enabled

3. **Given** The project is initialized
   **When** I inspect package.json
   **Then** Vue 3.4+ is installed
   **And** TypeScript 5.3+ is installed
   **And** Vite 5+ is installed
   **And** Cytoscape.js 3.28+ is installed
   **And** @types/cytoscape is installed

4. **Given** The development server is running
   **When** I open http://localhost:5173
   **Then** A placeholder page is displayed
   **And** Hot Module Replacement (HMR) is functional

5. **Given** The project structure is created
   **When** I inspect src/ directory
   **Then** The following directories exist:
   - `/components/` - Vue components
   - `/composables/` - Vue composables (state management)
   - `/types/` - TypeScript interfaces
   - `/api/` - API client
   - `/styles/` - CSS files

## Tasks / Subtasks

- [x] Task 1: Create Vue 3 + Vite project (AC: #1, #2, #3)
  - [x] 1.1 Create `services-graph-web/` directory in project root
  - [x] 1.2 Run `npm create vite@latest . -- --template vue-ts` inside the directory
  - [x] 1.3 Run `npm install` to install base dependencies
  - [x] 1.4 Verify Vite dev server starts with `npm run dev`

- [x] Task 2: Configure TypeScript strict mode (AC: #2)
  - [x] 2.1 Update tsconfig.json with strict mode options
  - [x] 2.2 Add all strict type-checking options
  - [x] 2.3 Verify compilation with no errors

- [x] Task 3: Install Cytoscape.js (AC: #3)
  - [x] 3.1 Run `npm install cytoscape@^3.28`
  - [x] 3.2 Run `npm install -D @types/cytoscape`
  - [x] 3.3 Verify import works in a test file

- [x] Task 4: Create project structure (AC: #5)
  - [x] 4.1 Create `src/components/` directory
  - [x] 4.2 Create `src/composables/` directory
  - [x] 4.3 Create `src/types/` directory
  - [x] 4.4 Create `src/api/` directory
  - [x] 4.5 Create `src/styles/` directory

- [x] Task 5: Setup basic type definitions (AC: #5)
  - [x] 5.1 Create `src/types/Graph.ts` with Graph, Node, Edge interfaces
  - [x] 5.2 Create `src/types/UseCase.ts` with UseCase interface
  - [x] 5.3 Create `src/types/ApiTypes.ts` with API response types

- [x] Task 6: Create placeholder components (AC: #4)
  - [x] 6.1 Update App.vue with basic layout structure
  - [x] 6.2 Create placeholder GraphView.vue component
  - [x] 6.3 Verify HMR works by making a change

- [x] Task 7: Configure styles foundation (AC: #4)
  - [x] 7.1 Create `src/styles/main.css` with CSS variables for dark theme
  - [x] 7.2 Import styles in main.ts
  - [x] 7.3 Apply base dark theme styling

## Dev Notes

### Architecture Decisions

Per ADR-010 from architecture.md:
- Vue 3 with Composition API, build Vite
- Vite: build rapide, HMR instantané, configuration minimale
- Vue 3: réactivité fine, Composition API pour logique réutilisable

Per ADR-011:
- Cytoscape.js for graph visualization (will be used in Story 2.4)

Per ADR-019:
- State management via composables Vue 3 (no Pinia for MVP)

Per ADR-020:
- Type-based file structure (`/components/`, `/composables/`, `/types/`)

Per ADR-021:
- TypeScript strict mode mandatory

Per ADR-022:
- Single-view application (no Vue Router for MVP)

### Project Location

Per architecture.md structure:
```
services-graph/
├── pom.xml                          # Parent POM (existing)
├── services-graph-annotations/      # Existing
├── services-graph-core/             # Existing
├── services-graph-cli/              # Existing
├── services-graph-maven-plugin/     # Existing
└── services-graph-web/              # NEW - This story creates this
    ├── package.json
    ├── vite.config.ts
    ├── tsconfig.json
    ├── index.html
    └── src/
        ├── main.ts
        ├── App.vue
        ├── components/
        ├── composables/
        ├── types/
        ├── api/
        └── styles/
```

### TypeScript Configuration

**tsconfig.json (strict mode):**
```json
{
  "compilerOptions": {
    "target": "ES2020",
    "useDefineForClassFields": true,
    "module": "ESNext",
    "lib": ["ES2020", "DOM", "DOM.Iterable"],
    "skipLibCheck": true,
    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "resolveJsonModule": true,
    "isolatedModules": true,
    "noEmit": true,
    "jsx": "preserve",
    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "noFallthroughCasesInSwitch": true,
    "strictNullChecks": true,
    "strictFunctionTypes": true,
    "strictBindCallApply": true,
    "strictPropertyInitialization": true,
    "noImplicitAny": true,
    "noImplicitThis": true,
    "alwaysStrict": true
  },
  "include": ["src/**/*.ts", "src/**/*.tsx", "src/**/*.vue"],
  "references": [{ "path": "./tsconfig.node.json" }]
}
```

### Type Definitions

**src/types/Graph.ts (Cytoscape.js compatible):**
```typescript
// Matches Cytoscape.js format per ADR-016
export interface Node {
  data: {
    id: string
    label: string
    type?: 'entryPoint' | 'method' | 'outputPoint'
    useCaseIds?: string[]
    loc?: number  // Lines of code
    sourceLocation?: {
      file: string
      line: number
    }
  }
}

export interface Edge {
  data: {
    id: string
    source: string
    target: string
    type?: 'call' | 'inject'
  }
}

export interface GraphElements {
  nodes: Node[]
  edges: Edge[]
}

export interface Graph {
  elements: GraphElements
  metadata?: {
    projectName?: string
    analyzedAt?: string
    useCaseCount?: number
    nodeCount?: number
    edgeCount?: number
  }
}
```

**src/types/UseCase.ts:**
```typescript
export interface UseCase {
  id: string
  entryPoint: string
  nodeCount: number
  coupledWith?: string[]  // IDs of coupled use cases
}
```

**src/types/ApiTypes.ts:**
```typescript
import type { Graph } from './Graph'
import type { UseCase } from './UseCase'

export interface GraphResponse extends Graph {}

export interface UseCasesResponse {
  useCases: UseCase[]
}

export interface ErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
}
```

### Dark Theme CSS Variables

Per UX Design Specification (GitHub Soft Dark):
```css
/* src/styles/main.css */
:root {
  /* Dark theme (default) */
  --color-canvas: #0d1117;
  --color-surface: #161b22;
  --color-surface-elevated: #1f2428;
  --color-border: #30363d;
  --color-text: #c9d1d9;
  --color-text-muted: #8b949e;

  /* Use case accent colors */
  --color-uc-1: #3fb950;
  --color-uc-2: #58a6ff;
  --color-uc-3: #a371f7;
  --color-uc-4: #d29922;
  --color-uc-5: #f778ba;
  --color-uc-6: #39c5cf;
  --color-uc-none: #6e7681;

  /* Semantic colors */
  --color-success: #3fb950;
  --color-warning: #d29922;
  --color-error: #f85149;
  --color-info: #58a6ff;

  /* Typography */
  --font-mono: 'JetBrains Mono', 'Fira Code', monospace;
  --font-sans: 'Inter', system-ui, sans-serif;

  /* Spacing (4px base) */
  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-6: 24px;
  --space-8: 32px;

  /* Border radius */
  --radius: 6px;
}

* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

body {
  font-family: var(--font-sans);
  background-color: var(--color-canvas);
  color: var(--color-text);
  line-height: 1.5;
}

code, pre, .mono {
  font-family: var(--font-mono);
}
```

### Placeholder App.vue

```vue
<script setup lang="ts">
// Placeholder - will be enhanced in Story 2.4
</script>

<template>
  <div class="app-container">
    <header class="app-header">
      <h1>services-graph</h1>
    </header>
    <main class="app-main">
      <p>Graph visualization will be implemented in Story 2.4</p>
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
  color: var(--color-text-muted);
}
</style>
```

### Initialization Commands

```bash
# Navigate to project root
cd services-graph/

# Create web directory and initialize
mkdir services-graph-web
cd services-graph-web

# Create Vite + Vue + TypeScript project
npm create vite@latest . -- --template vue-ts

# Install dependencies
npm install

# Install Cytoscape.js
npm install cytoscape@^3.28
npm install -D @types/cytoscape

# Verify dev server
npm run dev
```

### Project Structure After Implementation

```
services-graph-web/
├── index.html
├── package.json
├── package-lock.json
├── tsconfig.json
├── tsconfig.node.json
├── vite.config.ts
├── .gitignore
└── src/
    ├── main.ts
    ├── App.vue
    ├── vite-env.d.ts
    ├── components/
    │   └── .gitkeep (or placeholder GraphView.vue)
    ├── composables/
    │   └── .gitkeep
    ├── types/
    │   ├── Graph.ts
    │   ├── UseCase.ts
    │   └── ApiTypes.ts
    ├── api/
    │   └── .gitkeep
    └── styles/
        └── main.css
```

### Previous Story Intelligence

**From Epic 1 completion:**
- Backend CLI (`sg analyze`) produces `services-graph.json` file
- JSON format follows Cytoscape.js structure (nodes + edges)
- Graph metadata includes projectName, nodeCount, edgeCount, useCaseCount
- The frontend will consume this JSON via REST API (Story 2.2)

**From Story 1.6 (JSON Persistence):**
- Graph JSON structure:
```json
{
  "elements": {
    "nodes": [{"data": {"id": "...", "label": "...", ...}}],
    "edges": [{"data": {"source": "...", "target": "...", ...}}]
  },
  "metadata": {
    "projectName": "...",
    "analyzedAt": "...",
    "useCaseCount": N,
    "nodeCount": N,
    "edgeCount": N
  }
}
```

**From Story 1.7 (CLI Analyze):**
- CLI module uses Spring Boot
- REST API will be added to CLI module in Story 2.2
- Frontend will be bundled into CLI JAR (ADR-024) in later story

### Technology Versions (CRITICAL)

| Technology | Version | Notes |
|------------|---------|-------|
| Node.js | 20 LTS | Build only, not runtime |
| Vue | 3.4+ | Composition API only |
| TypeScript | 5.3+ | Strict mode mandatory |
| Vite | 5+ | Build tool |
| Cytoscape.js | 3.28+ | Graph visualization |

### Anti-Patterns to AVOID

1. **DO NOT use Options API** - Composition API only (`<script setup>`)
2. **DO NOT install Vue Router** - Single-view app per ADR-022
3. **DO NOT install Pinia** - Use composables per ADR-019
4. **DO NOT use `any` type** - TypeScript strict mode
5. **DO NOT create kebab-case composable files** - Use camelCase (`useGraph.ts`)
6. **DO NOT use snake_case in TypeScript** - Use camelCase everywhere
7. **DO NOT skip strict mode options** - All must be enabled
8. **DO NOT put project outside services-graph/** - It must be at `services-graph/services-graph-web/`

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Node.js not installed | Error message: "Node.js 20+ required" |
| npm create fails | Retry with specific version |
| Port 5173 in use | Vite auto-selects next available port |
| TypeScript errors | Must fix before proceeding - strict mode |

### Verification Commands

```bash
# From services-graph-web/ directory

# Verify TypeScript compilation
npm run build

# Verify dev server
npm run dev

# Verify Cytoscape.js import
# Create a test in any .ts file:
# import cytoscape from 'cytoscape'
# console.log(cytoscape.version)

# Verify structure
ls -la src/
ls -la src/components/
ls -la src/composables/
ls -la src/types/
```

### Future Stories Context

This story is the foundation for:
- **Story 2.2**: REST API for Graph Data (adds API client in `/api/`)
- **Story 2.3**: CLI Serve Command (bundles web into CLI JAR)
- **Story 2.4**: Display Graph with Cytoscape.js (uses Cytoscape.js installed here)
- **Story 2.5**: Display Use Case List in Sidebar (uses composables structure)
- **Story 2.6**: Navigate from Graph to Source Code (uses type definitions)

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 2.1]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-010]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-011]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-019]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-020]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-021]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-022]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Design System Foundation]
- [Source: _bmad-output/planning-artifacts/ux-design-specification.md#Visual Design Foundation]
- [Source: _bmad-output/project-context.md]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

### Completion Notes List

- **Task 1 (Create Vite project):** Created services-graph-web directory, initialized with `npm create vite@latest . -- --template vue-ts`, installed dependencies. Versions: Vue 3.5.24, TypeScript 5.9.3, Vite 7.2.4 - all exceed requirements.
- **Task 2 (TypeScript strict mode):** Enhanced tsconfig.app.json with all strict mode options: strict, strictNullChecks, strictFunctionTypes, strictBindCallApply, strictPropertyInitialization, noImplicitAny, noImplicitThis, alwaysStrict.
- **Task 3 (Cytoscape.js):** Installed cytoscape@3.33.1 and @types/cytoscape@3.21.9. Import verified working via test file.
- **Task 4 (Project structure):** Created directories: components/, composables/, types/, api/, styles/
- **Task 5 (Type definitions):** Created Graph.ts with Node, Edge, GraphElements, GraphMetadata, Graph interfaces matching Cytoscape.js format. Created UseCase.ts and ApiTypes.ts with GraphResponse, UseCasesResponse, ErrorResponse.
- **Task 6 (Placeholder components):** Updated App.vue with dark theme layout, created GraphView.vue placeholder component. Removed default Vite template files (HelloWorld.vue, style.css).
- **Task 7 (Styles foundation):** Created main.css with GitHub Soft Dark theme CSS variables per UX specification. Updated main.ts to import from styles/main.css.
- **Verification:** Build passes with strict TypeScript. All 213 backend tests pass (no regressions).

### Change Log

- 2026-01-24: Initial implementation of Vue 3 + Vite frontend project
- 2026-01-24: Code review fixes - Added .gitkeep files to api/ and composables/ directories, updated File List documentation

### Code Review Notes

**Review Date:** 2026-01-24
**Reviewer:** Claude Opus 4.5 (Adversarial Review)

**Fixed Issues:**
- M1: Updated File List to include all generated files (README.md, public/, .gitkeep files)
- M2: Added .gitkeep files to src/api/ and src/composables/ to ensure git tracks empty directories

**Out of Scope (Recommendations for future):**
- M3: ESLint/Prettier configuration not in AC scope - consider adding in future story for code quality enforcement

### File List

**New Files:**
- services-graph-web/package.json
- services-graph-web/package-lock.json
- services-graph-web/index.html
- services-graph-web/vite.config.ts
- services-graph-web/tsconfig.json
- services-graph-web/tsconfig.app.json
- services-graph-web/tsconfig.node.json
- services-graph-web/.gitignore
- services-graph-web/README.md (Vite template - to be updated)
- services-graph-web/public/vite.svg (Vite template asset)
- services-graph-web/src/main.ts
- services-graph-web/src/App.vue
- services-graph-web/src/vite-env.d.ts
- services-graph-web/src/components/GraphView.vue
- services-graph-web/src/composables/.gitkeep
- services-graph-web/src/api/.gitkeep
- services-graph-web/src/types/Graph.ts
- services-graph-web/src/types/UseCase.ts
- services-graph-web/src/types/ApiTypes.ts
- services-graph-web/src/types/index.ts
- services-graph-web/src/styles/main.css

**Removed Files:**
- services-graph-web/src/components/HelloWorld.vue (default template)
- services-graph-web/src/style.css (replaced by styles/main.css)
- services-graph-web/src/assets/vue.svg (default template asset)

**Generated (not committed):**
- services-graph-web/dist/ (build output)
- services-graph-web/node_modules/ (dependencies)
- services-graph-web/.vscode/ (IDE config)
