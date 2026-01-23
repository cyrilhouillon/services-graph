---
stepsCompleted: [1, 2, 3, 4, 5, 6, 7, 8]
inputDocuments: ['_bmad-output/planning-artifacts/prd.md']
workflowType: 'architecture'
project_name: 'services-graph'
user_name: 'Cyril'
date: '2026-01-23'
lastStep: 8
status: 'complete'
completedAt: '2026-01-23'
---

# Architecture Decision Document

_This document builds collaboratively through step-by-step discovery. Sections are appended as we work through each architectural decision together._

## Project Context Analysis

### Requirements Overview

**Functional Requirements:**
28 FRs organisées en 7 domaines fonctionnels :
- **Analyse de Code** (FR1-FR5) : Bytecode parsing, call graph construction, entry/output point detection, source mapping, Spring DI integration
- **Gestion des Annotations** (FR6-FR9) : @UseCase annotation system with zero runtime dependency constraint
- **Navigation et Visualisation** (FR10-FR17) : Web-based graph visualization with filtering, coupling indicators, source navigation
- **Analyse d'Impact** (FR16-FR17) : Dependency traversal, shared service identification
- **Gestion des Output Points** (FR18-FR22) : External dependency detection and configuration
- **Intégration Build** (FR23-FR25) : Maven plugin + CLI commands (sg analyze, sg serve)
- **Persistance et Configuration** (FR26-FR28) : JSON graph storage, configurable analysis scope

**Non-Functional Requirements:**
- **Performance** : Full analysis <5 min for ~10K classes/1M LOC, incremental <30 sec
- **Maintenabilité** : Unit tests mandatory, functional pure code, KISS principle, solo-dev readable in 6 months
- **Fiabilité** : Graceful degradation on malformed codebases, tolerable false positives
- **Compatibilité** : Java 8+ bytecode (v52+), JDK 17+ runtime, Maven 3.x (MVP), Gradle 7+ (post-MVP)

**Scale & Complexity:**
- Primary domain: Backend Java tooling + Web visualization
- Complexity level: Medium-High
- Estimated architectural components: 4 modules (core, cli, plugins, web)

### Technical Constraints & Dependencies

**Pre-decided ADRs from PRD:**
| ADR | Decision |
|-----|----------|
| ADR-001 | Bytecode analysis + source mapping mandatory |
| ADR-002 | services-graph-core + services-graph-plugins + separate Web project |
| ADR-003 | JSON persistence + GraphStore abstraction |
| ADR-004 | Spring integrated, extensible by design (no plugin system) |
| ADR-005 | Picocli CLI + programmatic API |

**Technical Constraints:**
- Zero runtime dependency for @UseCase annotations in target projects
- Backend performs all heavy computation (graph traversal, filtering, aggregation)
- Frontend receives only display-ready data
- Cross-platform JVM execution

### Cross-Cutting Concerns Identified

- **Bytecode ↔ Source Mapping** : Affects analysis, visualization, and navigation
- **Graph Performance** : Impacts analysis speed, UI responsiveness, and incremental updates
- **Extensibility** : Spring-based extension points without formal plugin system
- **Error Handling** : Graceful degradation across all components
- **Configuration** : Shared config model for CLI, plugins, and programmatic API

## Starter Template Evaluation

### Primary Technology Domain

**Dual-stack project:**
- **Backend Java** : CLI tool + Maven plugin + analysis core
- **Frontend Web** : Single-page application pour visualisation de graphes

### Technology Stack Decisions

Les ADRs suivants complètent les ADR-001 à ADR-005 définis dans le PRD.

#### ADR-006: Maven Multi-Module Build

**Decision:** Utiliser Maven multi-module pour le projet Java.

**Rationale:**
- Cohérent avec le plugin Maven cible (ADR-002)
- Structure claire : parent POM + modules enfants
- Gestion centralisée des versions de dépendances
- Familiarité de l'équipe

**Modules:**
- `services-graph-parent` (POM parent)
- `services-graph-core` (analyse + modèle)
- `services-graph-cli` (Picocli CLI)
- `services-graph-maven-plugin` (Maven plugin)
- `services-graph-annotations` (annotations @UseCase, zero-dep)

#### ADR-007: JDK 21 LTS

**Decision:** Cibler JDK 21 pour l'exécution.

**Rationale:**
- Version LTS (Long Term Support) - support jusqu'en 2031
- Virtual threads (Project Loom) disponibles si besoin de parallélisme
- Pattern matching, record patterns, séquenced collections
- Compatibilité avec l'écosystème entreprise actuel

#### ADR-008: ASM pour l'analyse bytecode

**Decision:** Utiliser ASM (pas ByteBuddy) pour l'analyse bytecode.

**Rationale:**
- ASM est un parser bytecode optimisé pour la lecture - notre use case principal
- Performance maximale pour parcourir des milliers de classes
- ByteBuddy (construit sur ASM) ajoute une abstraction inutile pour de l'analyse sans génération
- Utilisé par des outils similaires : Jacoco, Gradle, analyseurs statiques
- Contrôle fin sur le parsing du call graph

**Trade-offs:**
- Courbe d'apprentissage plus raide (opcodes JVM)
- Nécessite compréhension du format class file

#### ADR-009: JUnit 5 + AssertJ, Mockito minimal

**Decision:** JUnit 5 avec AssertJ pour les assertions. Mockito autorisé uniquement si nécessaire.

**Rationale:**
- JUnit 5 : standard moderne, parameterized tests, nested tests
- AssertJ : assertions fluides et lisibles
- Préférer les tests sans mocks (tests unitaires purs, tests d'intégration)
- Mockito uniquement pour isoler les dépendances externes non testables

#### ADR-010: Vue 3 + Vite pour le frontend

**Decision:** Vue 3 avec Composition API, build Vite.

**Rationale:**
- Vite : build rapide, HMR instantané, configuration minimale
- Vue 3 : réactivité fine, Composition API pour logique réutilisable
- Écosystème mature : Vue Router, Pinia (state management si besoin)
- Bonne intégration avec Cytoscape.js (bindings disponibles)

**Project setup:**
```bash
npm create vite@latest services-graph-web -- --template vue-ts
```

#### ADR-011: Cytoscape.js pour la visualisation de graphes

**Decision:** Utiliser Cytoscape.js pour la visualisation du call graph.

**Rationale:**
- Conçu pour l'analyse de réseaux et graphes de dépendances
- Performance WebGL pour graphes moyens/grands (~10K éléments)
- Algorithmes de layout intégrés (hiérarchique, dagre, force-directed)
- API de filtering/selection native - correspond aux FRs de filtrage par use case
- Extensible via extensions (tooltips, context menus, export)

**Alternatives considérées:**
- D3.js : trop bas niveau, courbe d'apprentissage raide pour les graphes
- vis-network : performance limitée sur grands graphes
- Sigma.js : à considérer si >10K nodes (WebGL natif)

#### ADR-012: CSS pur, Tailwind si nécessaire

**Decision:** Commencer avec CSS pur bien structuré. Tailwind autorisé si la complexité UI augmente.

**Rationale:**
- UI minimaliste (cf. PRD) - CSS pur suffisant pour le MVP
- Évite une dépendance supplémentaire au démarrage
- Structure CSS modulaire par composant Vue (scoped styles)
- Migration vers Tailwind possible si l'UI se complexifie en Phase 2

### Project Structure

```
services-graph/
├── pom.xml                          # Parent POM
├── services-graph-annotations/      # @UseCase annotation (zero-dep JAR)
├── services-graph-core/             # Bytecode analysis, graph model
├── services-graph-cli/              # Picocli CLI (sg analyze, sg serve)
├── services-graph-maven-plugin/     # Maven plugin
└── services-graph-web/              # Vue 3 + Vite + Cytoscape.js
    ├── package.json
    ├── vite.config.ts
    └── src/
```

### Initialization Commands

**Backend Java:**
```bash
mvn archetype:generate -DgroupId=com.example -DartifactId=services-graph -DarchetypeArtifactId=maven-archetype-quickstart -DinteractiveMode=false
# Puis restructuration manuelle en multi-module
```

**Frontend Web:**
```bash
npm create vite@latest services-graph-web -- --template vue-ts
cd services-graph-web
npm install cytoscape @types/cytoscape
```

**Note:** L'initialisation du projet (structure Maven + Vue) sera la première story d'implémentation.

## Core Architectural Decisions

### Decision Priority Analysis

**Critical Decisions (Block Implementation):**
- Modèle de graphe et granularité
- Format API pour le frontend
- Packaging CLI + Web

**Important Decisions (Shape Architecture):**
- State management frontend
- Structure des composants
- Configuration utilisateur

**Deferred Decisions (Post-MVP):**
- Native image GraalVM
- Caching avancé (LRU)
- GraphQL (si besoins complexes émergent)

### Data Architecture

#### ADR-013: Modèle de graphe hybride

**Decision:** Modèle hybride avec graphe plat (nodes + edges) et métadonnées hiérarchiques.

**Rationale:**
- Graphe plat optimal pour Cytoscape.js (format natif)
- Métadonnées hiérarchiques (package → class → method) pour navigation et filtrage
- Flexibilité pour différentes vues (flat graph vs tree explorer)

**Structure:**
```json
{
  "nodes": [...],
  "edges": [...],
  "hierarchy": {
    "packages": {
      "com.example": {
        "classes": ["OrderService", "OrderRepository"]
      }
    }
  },
  "useCases": {...},
  "metadata": {...}
}
```

#### ADR-014: Granularité méthode

**Decision:** Les nodes du graphe sont au niveau méthode.

**Rationale:**
- Précision nécessaire pour le call graph (qui appelle qui)
- Permet de tracer les dépendances exactes entre use cases
- Agrégation au niveau classe possible côté UI si besoin

**Trade-offs:**
- Graphe plus volumineux (~10x plus de nodes qu'au niveau classe)
- Nécessite optimisation UI pour grands graphes

#### ADR-015: Chargement complet en mémoire

**Decision:** Le graphe JSON est chargé entièrement en mémoire au démarrage de `sg serve`.

**Rationale:**
- Graphe ~10K classes = quelques Mo en mémoire (acceptable)
- Réponses API instantanées (pas d'I/O)
- Simplicité d'implémentation pour le MVP
- Rechargement manuel si le graphe change (ou watch file)

### API & Communication

#### ADR-016: REST classique avec format Cytoscape.js

**Decision:** API REST ressource-orientée, réponses au format Cytoscape.js natif.

**Rationale:**
- REST standard, bien supporté par Spring Boot
- Format Cytoscape.js évite transformation côté client
- Endpoints clairs et prévisibles

**Endpoints MVP:**
```
GET  /api/graph              # Graphe complet (format Cytoscape)
GET  /api/graph?usecase=X    # Graphe filtré par use case
GET  /api/usecases           # Liste des use cases
GET  /api/usecases/{id}      # Détail d'un use case
GET  /api/nodes/{id}         # Détail d'un node (source location, etc.)
GET  /api/coupling           # Indicateurs de couplage entre use cases
```

#### ADR-017: Gestion d'erreurs HTTP standard

**Decision:** Codes HTTP standards avec body JSON détaillé.

**Rationale:**
- Standard REST, comportement prévisible
- Facilite le debug et l'intégration
- Compatible avec les outils HTTP standard

**Format erreur:**
```json
{
  "status": 404,
  "error": "Not Found",
  "message": "UseCase 'OrderCreation' not found",
  "path": "/api/usecases/OrderCreation"
}
```

#### ADR-018: OpenAPI auto-généré

**Decision:** Documentation API générée automatiquement via springdoc-openapi.

**Rationale:**
- Quasi gratuit avec Spring Boot (une dépendance + annotations)
- Toujours synchronisé avec le code
- Swagger UI intégré pour explorer l'API

### Frontend Architecture

#### ADR-019: Composables Vue simples (pas de Pinia)

**Decision:** State management via composables Vue 3 (reactive + provide/inject).

**Rationale:**
- State simple pour le MVP : graphe chargé + filtres actifs
- Pinia serait over-engineering pour ce niveau de complexité
- Migration vers Pinia facile si besoin en Phase 2

**Composables prévus:**
- `useGraph()` : données du graphe, loading state
- `useFilters()` : filtres actifs (use case, package, etc.)
- `useSelection()` : node/edge sélectionné

#### ADR-020: Structure type-based

**Decision:** Organisation des fichiers par type (`/components/`, `/composables/`, `/types/`).

**Rationale:**
- Convention Vue classique et familière
- Adapté à la taille du projet MVP (~5-10 composants)
- Simple à naviguer pour un développeur solo

**Structure:**
```
src/
├── components/    # GraphView, UseCaseList, NodeDetails, FilterPanel
├── composables/   # useGraph, useFilters, useSelection
├── types/         # Graph, Node, Edge, UseCase interfaces
├── api/           # Client API (fetch wrapper)
└── App.vue
```

#### ADR-021: TypeScript strict

**Decision:** TypeScript en mode strict complet.

**Rationale:**
- Détection d'erreurs à la compilation
- Meilleure autocomplétion IDE
- Cohérent avec le niveau de rigueur du backend Java

#### ADR-022: Pas de router (single-view)

**Decision:** Application single-view sans Vue Router pour le MVP.

**Rationale:**
- Une seule vue principale : graphe + sidebar
- Pas de navigation entre pages
- Réduit la complexité initiale

### Infrastructure & Distribution

#### ADR-023: JAR exécutable (fat JAR)

**Decision:** Distribution via fat JAR Spring Boot pour le MVP.

**Rationale:**
- Simple à builder (`mvn package`)
- Portable sur tout JDK 21+
- Un seul fichier à distribuer

**Usage:**
```bash
java -jar services-graph-cli.jar analyze
java -jar services-graph-cli.jar serve
```

**Post-MVP:** Native image GraalVM pour démarrage instantané.

#### ADR-024: Frontend intégré au CLI

**Decision:** Le build Vue est inclus comme ressources statiques dans le JAR CLI.

**Rationale:**
- Un seul artifact à distribuer
- `sg serve` sert l'UI automatiquement sur `http://localhost:8080`
- Pas de configuration nginx/serveur séparé

**Build process:**
1. `npm run build` dans services-graph-web
2. Copie de `dist/` vers `services-graph-cli/src/main/resources/static/`
3. `mvn package` crée le fat JAR final

#### ADR-025: Configuration hiérarchique

**Decision:** Configuration projet > utilisateur > défauts.

**Rationale:**
- Projet : `.services-graph.yaml` à la racine (versionné avec le code)
- Utilisateur : `~/.config/services-graph/config.yaml` (préférences personnelles)
- Défauts : valeurs par défaut sensibles dans le code

**Merge:** Les valeurs projet écrasent utilisateur, qui écrasent défauts.

#### ADR-026: SLF4J + Logback

**Decision:** Logging via SLF4J avec Logback (inclus dans Spring Boot).

**Rationale:**
- Standard de facto Java
- Déjà inclus avec Spring Boot starter
- Configuration flexible via `logback.xml`

### Decision Impact Analysis

**Implementation Sequence:**
1. Structure Maven multi-module + annotations (ADR-006, base)
2. Modèle de graphe + persistance JSON (ADR-013, ADR-014, ADR-003)
3. Analyse bytecode ASM (ADR-008, FR1-FR5)
4. CLI Picocli + commandes (ADR-005, FR23-FR25)
5. API REST Spring Boot (ADR-016, ADR-017)
6. Frontend Vue + Cytoscape.js (ADR-010, ADR-011, ADR-019-022)
7. Intégration CLI serve + frontend (ADR-024)
8. Configuration + polish (ADR-025, ADR-026)

**Cross-Component Dependencies:**
- Le modèle de graphe (ADR-013) est partagé entre core, API et frontend
- Le format Cytoscape.js (ADR-016) couple l'API au frontend
- La configuration (ADR-025) est lue par core, CLI et plugins

## Implementation Patterns & Consistency Rules

### Pattern Categories Defined

**Critical Conflict Points Identified:**
9 areas where AI agents could make different choices, all now standardized.

### Naming Patterns

#### Java Backend Naming

| Element | Convention | Example |
|---------|------------|---------|
| Packages | lowercase, dot-separated | `com.servicesgraph.core.analysis` |
| Classes | PascalCase | `BytecodeAnalyzer`, `UseCaseService` |
| Interfaces | PascalCase, no prefix | `GraphStore` (not `IGraphStore`) |
| Methods | camelCase | `analyzeClass()`, `getUseCaseById()` |
| Constants | UPPER_SNAKE_CASE | `DEFAULT_TIMEOUT`, `MAX_DEPTH` |
| Variables | camelCase | `useCaseId`, `entryPoints` |

**Package Structure:**
```
com.servicesgraph.annotations   # @UseCase annotation
com.servicesgraph.core.model    # Graph, Node, Edge, UseCase
com.servicesgraph.core.analysis # BytecodeAnalyzer, CallGraphBuilder
com.servicesgraph.core.store    # GraphStore, JsonGraphStore
com.servicesgraph.cli           # AnalyzeCommand, ServeCommand
com.servicesgraph.api           # REST controllers
```

#### JSON/API Naming

| Element | Convention | Example |
|---------|------------|---------|
| JSON fields | camelCase | `{"useCaseId": "123", "entryPoints": [...]}` |
| REST endpoints | plural nouns | `/api/usecases`, `/api/nodes`, `/api/graph` |
| Query params | camelCase | `?useCase=OrderCreation&includeEdges=true` |
| Path params | camelCase | `/api/usecases/{useCaseId}` |

#### Vue Frontend Naming

| Element | Convention | Example |
|---------|------------|---------|
| Components | PascalCase.vue | `GraphView.vue`, `UseCaseList.vue` |
| Composables | camelCase.ts | `useGraph.ts`, `useFilters.ts` |
| Types | PascalCase.ts | `Graph.ts`, `Node.ts` |
| Utils | camelCase.ts | `apiClient.ts`, `formatters.ts` |
| CSS classes | kebab-case | `.graph-container`, `.node-selected` |

### Structure Patterns

#### Java Module Organization

```
services-graph-core/
├── src/main/java/com/servicesgraph/core/
│   ├── model/           # Domain objects (Graph, Node, Edge, UseCase)
│   ├── analysis/        # Bytecode analysis (ASM visitors)
│   ├── store/           # Persistence (GraphStore interface + JSON impl)
│   └── config/          # Configuration loading
├── src/test/java/com/servicesgraph/core/
│   ├── model/           # Model tests
│   ├── analysis/        # Analysis tests
│   └── store/           # Store tests
└── src/test/resources/  # Test fixtures (.class files, sample graphs)
```

#### Test Organization

| Rule | Convention |
|------|------------|
| Location | `src/test/java/` mirroring `src/main/java/` |
| Naming | `*Test.java` suffix |
| Test methods | `should_<expected>_when_<condition>()` |
| Test fixtures | `src/test/resources/fixtures/` |

**Example:**
```java
// src/test/java/com/servicesgraph/core/analysis/BytecodeAnalyzerTest.java
class BytecodeAnalyzerTest {
    @Test
    void should_detect_entry_point_when_rest_controller() { }

    @Test
    void should_build_call_graph_when_method_invocation() { }
}
```

#### Vue Frontend Organization

```
services-graph-web/src/
├── components/
│   ├── GraphView.vue       # Main Cytoscape container
│   ├── UseCaseList.vue     # Sidebar use case list
│   ├── NodeDetails.vue     # Selected node info panel
│   └── FilterPanel.vue     # Filter controls
├── composables/
│   ├── useGraph.ts         # Graph data + loading state
│   ├── useFilters.ts       # Active filters
│   └── useSelection.ts     # Selected node/edge
├── types/
│   ├── Graph.ts            # Graph, Node, Edge interfaces
│   └── UseCase.ts          # UseCase interface
├── api/
│   └── client.ts           # API client (fetch wrapper)
└── App.vue
```

### Format Patterns

#### API Response Format

**Success Response (direct data, no wrapper):**
```json
// GET /api/usecases
[
  {"id": "OrderCreation", "entryPoint": "com.example.OrderController.create", "nodeCount": 42},
  {"id": "OrderCancellation", "entryPoint": "com.example.OrderController.cancel", "nodeCount": 28}
]
```

**Graph Response (Cytoscape.js format):**
```json
// GET /api/graph?useCase=OrderCreation
{
  "elements": {
    "nodes": [
      {"data": {"id": "n1", "label": "OrderController.create", "type": "entryPoint"}}
    ],
    "edges": [
      {"data": {"id": "e1", "source": "n1", "target": "n2"}}
    ]
  },
  "metadata": {
    "useCaseId": "OrderCreation",
    "nodeCount": 42,
    "edgeCount": 67
  }
}
```

**Error Response (Spring Boot standard):**
```json
// 404 Not Found
{
  "timestamp": "2026-01-23T14:30:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "UseCase 'Unknown' not found",
  "path": "/api/usecases/Unknown"
}
```

#### Date/Time Format

| Context | Format | Example |
|---------|--------|---------|
| JSON | ISO 8601 | `"2026-01-23T14:30:00Z"` |
| Logs | ISO 8601 | `2026-01-23T14:30:00.123Z` |
| Display | Locale-aware | `23 Jan 2026, 14:30` |

### Process Patterns

#### Error Handling

**Backend (Java):**
```java
// Use specific exceptions that map to HTTP status
public class UseCaseNotFoundException extends RuntimeException {
    public UseCaseNotFoundException(String id) {
        super("UseCase '" + id + "' not found");
    }
}

// Global handler via @ControllerAdvice (Spring Boot default)
```

**Frontend (Vue):**
```typescript
// Composable handles errors, exposes error state
const { graph, loading, error } = useGraph()

// Components display error state
<div v-if="error" class="error-message">{{ error.message }}</div>
```

#### Logging Patterns

| Level | Usage | Example |
|-------|-------|---------|
| ERROR | Unexpected failures | `Failed to parse class file: {path}` |
| WARN | Recoverable issues | `Skipping malformed class: {path}` |
| INFO | Key operations | `Analysis complete: {nodeCount} nodes, {edgeCount} edges` |
| DEBUG | Detailed flow | `Visiting method: {className}.{methodName}` |

**Format:**
```
2026-01-23T14:30:00.123 INFO  [main] c.s.core.analysis.BytecodeAnalyzer - Analysis complete: 1234 nodes
```

#### Loading States

**Frontend pattern:**
```typescript
// Composable pattern
interface UseGraphReturn {
  graph: Ref<Graph | null>
  loading: Ref<boolean>
  error: Ref<Error | null>
  refresh: () => Promise<void>
}
```

### Enforcement Guidelines

**All AI Agents MUST:**
1. Follow naming conventions exactly as specified (no variations)
2. Place files in the correct directories per structure patterns
3. Use Cytoscape.js format for graph responses (no custom formats)
4. Use Spring Boot default error format (no custom wrappers)
5. Write tests with `*Test.java` suffix in `src/test/java/`
6. Use camelCase for all JSON fields
7. Use ISO 8601 for all date/time values

**Pattern Verification:**
- Code review checklist includes pattern compliance
- Consistent linting rules enforce naming (ESLint, Checkstyle)
- CI pipeline fails on pattern violations

### Pattern Examples

**Good Examples:**

```java
// ✅ Correct: Package lowercase, class PascalCase, method camelCase
package com.servicesgraph.core.analysis;

public class BytecodeAnalyzer {
    public Graph analyzeProject(Path projectPath) { }
}
```

```typescript
// ✅ Correct: Composable camelCase, returns typed object
// useGraph.ts
export function useGraph(): UseGraphReturn {
  const graph = ref<Graph | null>(null)
  const loading = ref(false)
  // ...
}
```

```json
// ✅ Correct: camelCase fields, Cytoscape format
{
  "elements": {
    "nodes": [{"data": {"id": "n1", "useCaseId": "OrderCreation"}}]
  }
}
```

**Anti-Patterns:**

```java
// ❌ Wrong: snake_case method, Hungarian notation
public Graph analyze_project(Path pPath) { }
```

```typescript
// ❌ Wrong: kebab-case composable file
// use-graph.ts  ← should be useGraph.ts
```

```json
// ❌ Wrong: snake_case JSON fields
{"use_case_id": "OrderCreation", "entry_points": [...]}
```

## Project Structure & Boundaries

### Complete Project Directory Structure

```
services-graph/
├── pom.xml                                    # Parent POM (Maven multi-module)
├── README.md
├── .gitignore
├── .editorconfig
├── .github/
│   └── workflows/
│       └── ci.yml                             # CI pipeline (build + test)
│
├── services-graph-annotations/                # Zero-dependency annotation JAR
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/servicesgraph/annotations/
│       │   ├── UseCase.java                   # @UseCase annotation (FR6-FR9)
│       │   └── package-info.java
│       └── test/java/com/servicesgraph/annotations/
│           └── UseCaseTest.java
│
├── services-graph-core/                       # Analysis engine + graph model
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/servicesgraph/core/
│       │   ├── model/                         # Domain model
│       │   │   ├── Graph.java                 # Graph container
│       │   │   ├── Node.java                  # Method/class node
│       │   │   ├── Edge.java                  # Call relationship
│       │   │   ├── UseCase.java               # Use case metadata
│       │   │   ├── EntryPoint.java            # Entry point marker (FR3)
│       │   │   ├── OutputPoint.java           # Output point marker (FR18)
│       │   │   └── SourceLocation.java        # File:line reference (FR4)
│       │   ├── analysis/                      # Bytecode analysis (FR1-FR5)
│       │   │   ├── BytecodeAnalyzer.java      # ASM-based class analyzer
│       │   │   ├── CallGraphBuilder.java      # Call graph construction (FR2)
│       │   │   ├── EntryPointDetector.java    # Entry point detection (FR3)
│       │   │   ├── OutputPointDetector.java   # Output point detection (FR18)
│       │   │   ├── SpringBeanResolver.java    # Spring DI resolution (FR5)
│       │   │   ├── AnnotationReader.java      # @UseCase reader (FR7-FR8)
│       │   │   └── SourceMapper.java          # Bytecode→source mapping (FR4)
│       │   ├── store/                         # Persistence (FR26)
│       │   │   ├── GraphStore.java            # Abstraction interface
│       │   │   └── JsonGraphStore.java        # JSON implementation
│       │   ├── query/                         # Graph queries (FR16-FR17)
│       │   │   ├── DependencyTraverser.java   # Dependency traversal
│       │   │   ├── CouplingAnalyzer.java      # Coupling detection (FR13, FR17)
│       │   │   └── UseCaseFilter.java         # Use case filtering (FR11)
│       │   └── config/                        # Configuration (FR27-FR28)
│       │       ├── AnalysisConfig.java        # Analysis settings
│       │       └── ConfigLoader.java          # YAML config loading
│       ├── main/resources/
│       │   └── default-config.yaml            # Default configuration
│       └── test/
│           ├── java/com/servicesgraph/core/
│           │   ├── model/
│           │   │   └── GraphTest.java
│           │   ├── analysis/
│           │   │   ├── BytecodeAnalyzerTest.java
│           │   │   ├── CallGraphBuilderTest.java
│           │   │   ├── EntryPointDetectorTest.java
│           │   │   └── SpringBeanResolverTest.java
│           │   ├── store/
│           │   │   └── JsonGraphStoreTest.java
│           │   └── query/
│           │       ├── DependencyTraverserTest.java
│           │       └── CouplingAnalyzerTest.java
│           └── resources/
│               └── fixtures/                  # Test bytecode samples
│                   ├── SimpleController.class
│                   ├── ServiceWithDeps.class
│                   └── sample-graph.json
│
├── services-graph-cli/                        # CLI + API server (FR23-FR25)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/servicesgraph/cli/
│       │   ├── ServiceGraphCli.java           # Main entry point (Picocli)
│       │   ├── commands/
│       │   │   ├── AnalyzeCommand.java        # sg analyze (FR24)
│       │   │   └── ServeCommand.java          # sg serve (FR25)
│       │   └── api/                           # REST API (FR10-FR15)
│       │       ├── GraphController.java       # /api/graph endpoints
│       │       ├── UseCaseController.java     # /api/usecases endpoints
│       │       ├── NodeController.java        # /api/nodes endpoints
│       │       ├── CouplingController.java    # /api/coupling endpoint
│       │       └── dto/                       # API DTOs
│       │           ├── GraphResponse.java     # Cytoscape.js format
│       │           ├── UseCaseDto.java
│       │           └── NodeDetailDto.java
│       ├── main/resources/
│       │   ├── application.yaml               # Spring Boot config
│       │   ├── logback.xml                    # Logging config
│       │   └── static/                        # Vue build output (copied at build)
│       └── test/java/com/servicesgraph/cli/
│           ├── commands/
│           │   ├── AnalyzeCommandTest.java
│           │   └── ServeCommandTest.java
│           └── api/
│               ├── GraphControllerTest.java
│               └── UseCaseControllerTest.java
│
├── services-graph-maven-plugin/               # Maven plugin (FR23)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/servicesgraph/maven/
│       │   └── AnalyzeMojo.java               # services-graph:analyze goal
│       └── test/java/com/servicesgraph/maven/
│           └── AnalyzeMojoTest.java
│
└── services-graph-web/                        # Vue 3 frontend (FR10-FR15)
    ├── package.json
    ├── vite.config.ts
    ├── tsconfig.json
    ├── index.html
    └── src/
        ├── main.ts                            # App entry point
        ├── App.vue                            # Root component
        ├── components/
        │   ├── GraphView.vue                  # Cytoscape container (FR10)
        │   ├── UseCaseList.vue                # Use case sidebar (FR12)
        │   ├── FilterPanel.vue                # Filter controls (FR11)
        │   ├── NodeDetails.vue                # Node info panel (FR14)
        │   ├── CouplingIndicator.vue          # Coupling badges (FR13)
        │   └── NonAnnotatedList.vue           # Todo list (FR15)
        ├── composables/
        │   ├── useGraph.ts                    # Graph data + loading
        │   ├── useFilters.ts                  # Active filters state
        │   ├── useSelection.ts                # Selected node/edge
        │   └── useUseCases.ts                 # Use cases list
        ├── types/
        │   ├── Graph.ts                       # Graph, Node, Edge interfaces
        │   ├── UseCase.ts                     # UseCase interface
        │   └── ApiTypes.ts                    # API response types
        ├── api/
        │   └── client.ts                      # Fetch wrapper
        └── styles/
            └── main.css                       # Global styles
```

### Architectural Boundaries

#### API Boundaries

| Boundary | Interface | Responsibility |
|----------|-----------|----------------|
| **CLI → Core** | `BytecodeAnalyzer`, `GraphStore` | CLI invokes core analysis, reads/writes graphs |
| **API → Core** | `GraphStore`, `DependencyTraverser`, `CouplingAnalyzer` | API queries in-memory graph |
| **Plugin → Core** | `BytecodeAnalyzer`, `GraphStore` | Maven plugin invokes same analysis as CLI |
| **Frontend → API** | REST `/api/*` | Frontend fetches data via HTTP |

#### Component Boundaries

**Backend (Java):**
```
annotations ← (no deps, standalone)
core ← annotations
cli ← core, spring-boot, picocli
maven-plugin ← core, maven-plugin-api
```

**Frontend (Vue):**
```
App.vue
├── GraphView.vue (consumes useGraph, useFilters, useSelection)
├── FilterPanel.vue (consumes useFilters, useUseCases)
├── UseCaseList.vue (consumes useUseCases, useFilters)
├── NodeDetails.vue (consumes useSelection)
└── CouplingIndicator.vue (consumes useGraph)
```

#### Data Boundaries

| Layer | Access Pattern |
|-------|----------------|
| **Bytecode** | Read-only via ASM ClassReader |
| **Graph Model** | In-memory Java objects |
| **JSON Store** | File I/O for persistence |
| **API** | Read-only exposure of graph |
| **Frontend** | Read-only via API |

### Requirements to Structure Mapping

#### FR → Module Mapping

| FR Category | Primary Module | Key Files |
|-------------|----------------|-----------|
| **FR1-FR5** (Analysis) | `core/analysis/` | `BytecodeAnalyzer`, `CallGraphBuilder`, `SourceMapper` |
| **FR6-FR9** (Annotations) | `annotations/` | `UseCase.java` |
| **FR10-FR15** (Visualization) | `web/` + `cli/api/` | Vue components + REST controllers |
| **FR16-FR17** (Impact) | `core/query/` | `DependencyTraverser`, `CouplingAnalyzer` |
| **FR18-FR22** (Output Points) | `core/analysis/` + `core/model/` | `OutputPointDetector`, `OutputPoint` |
| **FR23-FR25** (Build/CLI) | `cli/` + `maven-plugin/` | Commands + Mojo |
| **FR26-FR28** (Config/Storage) | `core/store/` + `core/config/` | `JsonGraphStore`, `ConfigLoader` |

#### Cross-Cutting Concerns Mapping

| Concern | Locations |
|---------|-----------|
| **Error Handling** | `cli/api/` (global handler), `web/composables/` (error state) |
| **Logging** | All modules via SLF4J, config in `cli/resources/logback.xml` |
| **Configuration** | `core/config/`, loaded by CLI and plugin |
| **Serialization** | `core/store/` (Jackson for JSON) |

### Integration Points

#### Internal Communication

```
┌─────────────────────────────────────────────────────────────┐
│                        services-graph                        │
│                                                              │
│  ┌──────────────┐      ┌──────────────┐                     │
│  │ Maven Plugin │──────│     Core     │                     │
│  └──────────────┘      │              │                     │
│                        │  - Analysis  │                     │
│  ┌──────────────┐      │  - Model     │      ┌───────────┐  │
│  │     CLI      │──────│  - Store     │      │    Web    │  │
│  │              │      │  - Query     │      │  (Vue 3)  │  │
│  │  - Commands  │      └──────────────┘      └─────┬─────┘  │
│  │  - API       │◄─────────HTTP──────────────────►│        │
│  └──────────────┘                                          │
└─────────────────────────────────────────────────────────────┘
```

#### Data Flow

```
1. ANALYZE FLOW:
   .class files → BytecodeAnalyzer → Graph (in-memory) → JsonGraphStore → .json file

2. SERVE FLOW:
   .json file → JsonGraphStore → Graph (in-memory) → REST API → Vue Frontend

3. FILTER FLOW:
   User filter → Vue composable → API call → UseCaseFilter → Filtered Graph → Response
```

### Development Workflow Integration

#### Build Process

```bash
# Full build (Java + Web)
cd services-graph/
mvn clean package              # Builds all Java modules
cd services-graph-web/
npm run build                   # Builds Vue app
cp -r dist/* ../services-graph-cli/src/main/resources/static/
cd ..
mvn package -pl services-graph-cli  # Repackage CLI with frontend

# Development mode
cd services-graph-web/
npm run dev                     # Vite dev server (HMR) on :5173
cd ../services-graph-cli/
mvn spring-boot:run             # API server on :8080
```

#### Test Structure

| Test Type | Location | Command |
|-----------|----------|---------|
| Unit (Java) | `*/src/test/java/` | `mvn test` |
| Integration (Java) | `cli/src/test/.../api/` | `mvn verify` |
| Unit (Vue) | `web/src/**/*.spec.ts` | `npm test` |

### File Organization Patterns

#### Configuration Files

| File | Location | Purpose |
|------|----------|---------|
| Parent POM | `pom.xml` | Dependency versions, module list |
| Module POMs | `*/pom.xml` | Module-specific config |
| Spring config | `cli/src/main/resources/application.yaml` | API server settings |
| Logging | `cli/src/main/resources/logback.xml` | Log format/levels |
| Vite config | `web/vite.config.ts` | Frontend build |
| TypeScript | `web/tsconfig.json` | TS compiler options |
| User config | `.services-graph.yaml` (in target project) | Analysis settings |

## Architecture Validation Results

### Coherence Validation ✅

**Decision Compatibility:**
All 26 ADRs work together without conflicts:
- Maven + JDK 21 + Spring Boot + Picocli: Standard integration
- ASM 9.x fully supports JDK 21 bytecode analysis
- Vue 3 + Vite + TypeScript + Cytoscape.js: Modern compatible stack
- JSON serialization via Jackson (included in Spring Boot)

**Pattern Consistency:**
- Naming conventions uniform across Java (camelCase methods), JSON (camelCase fields), TypeScript (camelCase)
- Test patterns consistent (`*Test.java` suffix, `src/test/` location)
- Error handling patterns coherent (Spring Boot exceptions → HTTP codes → Vue error state)

**Structure Alignment:**
- 4 Maven modules map directly to architectural responsibilities
- Module dependencies form a clean DAG: annotations ← core ← cli/plugin
- Data flow is unidirectional: bytecode → analysis → JSON → API → frontend

### Requirements Coverage Validation ✅

**Functional Requirements Coverage:**
| Category | FRs | Architectural Support |
|----------|-----|----------------------|
| Code Analysis | FR1-FR5 | `core/analysis/` + ASM (ADR-008) |
| Annotations | FR6-FR9 | `annotations/` module (zero-dep) |
| Visualization | FR10-FR15 | `web/` + `cli/api/` + Cytoscape.js (ADR-011) |
| Impact Analysis | FR16-FR17 | `core/query/` |
| Output Points | FR18-FR22 | `core/analysis/` + `core/model/` |
| Build Integration | FR23-FR25 | `cli/` + `maven-plugin/` + Picocli (ADR-005) |
| Configuration | FR26-FR28 | `core/store/` + `core/config/` (ADR-003, ADR-025) |

**Non-Functional Requirements Coverage:**
- **Performance**: ASM optimized for reading, in-memory graph (ADR-015)
- **Maintenability**: JUnit 5 + AssertJ, KISS principle, clear structure
- **Reliability**: Graceful degradation patterns, specific exceptions
- **Compatibility**: ASM reads all bytecode versions (Java 8+)

### Implementation Readiness Validation ✅

**Decision Completeness:**
- 26 ADRs with documented rationale
- Technology versions verified (JDK 21 LTS, ASM 9.x, Vue 3.x)
- Trade-offs documented for key decisions

**Structure Completeness:**
- Complete directory tree with ~50 identified files
- All modules, packages, and key classes named
- FR → file mapping explicit

**Pattern Completeness:**
- 9 potential conflict points standardized
- Good/bad examples provided
- Enforcement guidelines defined

### Gap Analysis Results

**Critical Gaps:** None identified

**Important Gaps (address in first sprint):**
- Exact dependency versions (define in parent POM)
- Default Cytoscape layout algorithm choice

**Nice-to-Have Gaps (post-MVP):**
- Detailed CI/CD pipeline configuration
- Semantic versioning strategy
- User documentation beyond README

### Architecture Completeness Checklist

**✅ Requirements Analysis**
- [x] Project context thoroughly analyzed (28 FRs, NFRs documented)
- [x] Scale and complexity assessed (Medium-High, ~10K classes target)
- [x] Technical constraints identified (zero-dep annotations, backend-heavy computation)
- [x] Cross-cutting concerns mapped (error handling, logging, config)

**✅ Architectural Decisions**
- [x] Critical decisions documented with versions (26 ADRs)
- [x] Technology stack fully specified (Java 21, Maven, Spring Boot, ASM, Vue 3, Vite, Cytoscape.js)
- [x] Integration patterns defined (REST API, JSON persistence)
- [x] Performance considerations addressed (in-memory graph, Cytoscape WebGL)

**✅ Implementation Patterns**
- [x] Naming conventions established (Java, JSON, TypeScript, CSS)
- [x] Structure patterns defined (module organization, test location)
- [x] Communication patterns specified (REST endpoints, composables)
- [x] Process patterns documented (error handling, logging, loading states)

**✅ Project Structure**
- [x] Complete directory structure defined
- [x] Component boundaries established (Core/CLI/Plugin/Web)
- [x] Integration points mapped (data flow diagrams)
- [x] Requirements to structure mapping complete

### Architecture Readiness Assessment

**Overall Status:** READY FOR IMPLEMENTATION

**Confidence Level:** High

**Key Strengths:**
- Clear separation of concerns across 4 modules
- Technology choices well-suited to the problem domain (ASM for bytecode, Cytoscape for graphs)
- Comprehensive patterns prevent AI agent conflicts
- MVP scope well-defined with clear Phase 2 deferrals

**Areas for Future Enhancement:**
- GraalVM native image for instant CLI startup (Phase 2)
- Gradle plugin support (Phase 2)
- Advanced caching strategies if performance issues emerge
- Sigma.js migration if graph size exceeds 10K nodes

### Implementation Handoff

**AI Agent Guidelines:**
1. Follow all 26 ADRs exactly as documented
2. Use naming conventions consistently (camelCase everywhere)
3. Place files in the correct directories per structure patterns
4. Use Cytoscape.js format for all graph responses
5. Write tests with `*Test.java` suffix in `src/test/java/`
6. Respect module boundaries (no circular dependencies)

**First Implementation Priority:**
1. Create Maven multi-module structure with parent POM
2. Implement `@UseCase` annotation in `services-graph-annotations`
3. Define `Graph`, `Node`, `Edge` model classes in `services-graph-core`
4. Initialize Vue project with Vite + TypeScript

## Architecture Completion Summary

### Workflow Completion

**Architecture Decision Workflow:** COMPLETED ✅
**Total Steps Completed:** 8
**Date Completed:** 2026-01-23
**Document Location:** `_bmad-output/planning-artifacts/architecture.md`

### Final Architecture Deliverables

**Complete Architecture Document**
- All architectural decisions documented with specific versions
- Implementation patterns ensuring AI agent consistency
- Complete project structure with all files and directories
- Requirements to architecture mapping
- Validation confirming coherence and completeness

**Implementation Ready Foundation**
- 26 architectural decisions made (ADR-001 to ADR-026)
- 9 implementation pattern categories defined
- 5 architectural components specified (annotations, core, cli, maven-plugin, web)
- 28 functional requirements fully supported

**AI Agent Implementation Guide**
- Technology stack with verified versions
- Consistency rules that prevent implementation conflicts
- Project structure with clear boundaries
- Integration patterns and communication standards

### Development Sequence

1. Initialize Maven multi-module project with parent POM
2. Set up development environment per architecture
3. Implement core domain model (`Graph`, `Node`, `Edge`)
4. Build bytecode analysis with ASM
5. Create CLI with Picocli + Spring Boot
6. Develop Vue frontend with Cytoscape.js
7. Integrate and test end-to-end

### Quality Assurance Checklist

**✅ Architecture Coherence**
- [x] All decisions work together without conflicts
- [x] Technology choices are compatible
- [x] Patterns support the architectural decisions
- [x] Structure aligns with all choices

**✅ Requirements Coverage**
- [x] All functional requirements are supported
- [x] All non-functional requirements are addressed
- [x] Cross-cutting concerns are handled
- [x] Integration points are defined

**✅ Implementation Readiness**
- [x] Decisions are specific and actionable
- [x] Patterns prevent agent conflicts
- [x] Structure is complete and unambiguous
- [x] Examples are provided for clarity

---

**Architecture Status:** READY FOR IMPLEMENTATION ✅

**Next Phase:** Begin implementation using the architectural decisions and patterns documented herein.

**Document Maintenance:** Update this architecture when major technical decisions are made during implementation.

