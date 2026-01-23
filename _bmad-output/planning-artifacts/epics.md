---
stepsCompleted: ['step-01-validate-prerequisites', 'step-02-design-epics', 'step-03-create-stories', 'step-04-final-validation']
status: complete
completedAt: '2026-01-23'
totalEpics: 6
totalStories: 29
frCoverage: '28/28 (100%)'
inputDocuments:
  - '_bmad-output/planning-artifacts/prd.md'
  - '_bmad-output/planning-artifacts/architecture.md'
  - '_bmad-output/planning-artifacts/ux-design-specification.md'
---

# services-graph - Epic Breakdown

## Overview

This document provides the complete epic and story breakdown for services-graph, decomposing the requirements from the PRD, UX Design, and Architecture into implementable stories.

## Requirements Inventory

### Functional Requirements

**Analyse de Code (FR1-FR5)**
- FR1: Le système peut analyser le bytecode Java 8+ d'un projet Maven
- FR2: Le système peut construire le call graph statique à partir du bytecode analysé
- FR3: Le système peut détecter automatiquement les entry points candidats (contrôleurs REST, endpoints SOAP, listeners...)
- FR4: Le système peut mapper chaque élément du bytecode vers sa ligne source correspondante
- FR5: Le système peut détecter les injections Spring (beans, autowired) pour enrichir le call graph

**Gestion des Annotations (FR6-FR9)**
- FR6: Le développeur peut annoter un entry point avec `@UseCase("nom")` directement dans le code source
- FR7: Le système peut lire les annotations `@UseCase` présentes dans le bytecode
- FR8: Le système peut associer chaque entry point annoté à son use case déclaré
- FR9: Les annotations ne créent aucune dépendance runtime dans le projet cible

**Navigation et Visualisation (FR10-FR15)**
- FR10: Le développeur peut visualiser le graphe de dépendances dans une interface web
- FR11: Le développeur peut filtrer le graphe par use case
- FR12: Le développeur peut voir la liste de tous les use cases annotés
- FR13: Le développeur peut voir les indicateurs de couplage entre use cases
- FR14: Le développeur peut naviguer du graphe vers le code source (lien fichier:ligne)
- FR15: Le développeur peut voir la liste des entry points non annotés (todo list)

**Analyse d'Impact (FR16-FR17)**
- FR16: Le développeur peut sélectionner un use case et voir toutes ses dépendances descendantes
- FR17: Le développeur peut identifier les classes/services partagés entre plusieurs use cases

**Gestion des Output Points (FR18-FR22)**
- FR18: Le système peut détecter les output points (appels vers des dépendances externes)
- FR19: Le développeur peut configurer quels packages sont éligibles comme output points
- FR20: Le développeur peut configurer quels packages sont exclus des output points
- FR21: Le développeur peut voir la liste de tous les output points pour un use case donné
- FR22: Le développeur peut voir quels use cases déclenchent un output point spécifique

**Intégration Build (FR23-FR25)**
- FR23: Le développeur peut lancer l'analyse via un plugin Maven (`mvn services-graph:analyze`)
- FR24: Le développeur peut lancer l'analyse via CLI (`sg analyze`)
- FR25: Le développeur peut démarrer le serveur UI via CLI (`sg serve`)

**Persistance et Configuration (FR26-FR28)**
- FR26: Le système peut persister le graphe analysé au format JSON
- FR27: Le développeur peut configurer les packages à analyser
- FR28: Le développeur peut configurer les patterns de détection des entry points

### NonFunctional Requirements

**Performance**
- NFR1: Analyse complète < 5 min pour ~10K classes / 1M LOC (Aspirationnel)
- NFR2: Analyse incrémentale < 30 sec (Aspirationnel)
- NFR3: Cycle annoter → regénérer → explorer < 2 min (Aspirationnel)

**Architecture UI**
- NFR4: Le backend effectue tous les calculs lourds (filtrage, agrégation, traversée de graphe)
- NFR5: Le frontend reçoit uniquement les données nécessaires à l'affichage immédiat
- NFR6: Pagination/lazy loading pour les grands graphes
- NFR7: Pas de calculs complexes côté client

**Maintenabilité**
- NFR8: Tests unitaires obligatoires pour le code métier
- NFR9: Classes et méthodes concises, bien nommées
- NFR10: Traitements fonctionnels purs au maximum
- NFR11: Effets de bord isolés et maîtrisés
- NFR12: Complexité graphe déléguée à des librairies spécialisées
- NFR13: KISS — simplicité avant optimisation
- NFR14: Code lisible par un développeur solo dans 6 mois
- NFR15: Documentation inline pour les algorithmes non triviaux

**Fiabilité**
- NFR16: Faux positifs tolérables (documentation vérifiable manuellement)
- NFR17: L'outil ne doit pas crasher sur des codebases malformées
- NFR18: Si un fichier échoue, continuer l'analyse des autres (graceful degradation)

**Compatibilité**
- NFR19: Bytecode cible Java 8+ (bytecode version 52+)
- NFR20: JDK exécution 21+ (décision Architecture ADR-007)
- NFR21: Build tools Maven 3.x (MVP), Gradle 7+ (post-MVP)
- NFR22: OS Cross-platform (JVM)
- NFR23: Navigateurs UI modernes (Chrome, Firefox, Edge)

### Additional Requirements

**From Architecture - Starter Template / Initialization**
- ARCH-001: Maven Multi-Module Build structure (parent POM + 5 modules: annotations, core, cli, maven-plugin, web) [ADR-006]
- ARCH-002: JDK 21 LTS as target runtime [ADR-007]
- ARCH-003: Vue 3 + Vite + TypeScript for frontend (`npm create vite@latest services-graph-web -- --template vue-ts`) [ADR-010]
- ARCH-004: Cytoscape.js for graph visualization [ADR-011]
- ARCH-005: Frontend bundled into CLI JAR as static resources [ADR-024]

**From Architecture - Technology Stack**
- ARCH-006: ASM library for bytecode analysis (not ByteBuddy) [ADR-008]
- ARCH-007: JUnit 5 + AssertJ for testing, Mockito minimal [ADR-009]
- ARCH-008: Fat JAR distribution via Spring Boot [ADR-023]
- ARCH-009: Hierarchical configuration (project > user > defaults) via YAML [ADR-025]
- ARCH-010: SLF4J + Logback for logging [ADR-026]

**From Architecture - API & Data Model**
- ARCH-011: Hybrid graph model (flat graph + hierarchical metadata) [ADR-013]
- ARCH-012: Method-level granularity for graph nodes [ADR-014]
- ARCH-013: Full graph loaded in memory at `sg serve` startup [ADR-015]
- ARCH-014: REST API with Cytoscape.js native format [ADR-016]
- ARCH-015: Standard HTTP error handling [ADR-017]
- ARCH-016: Auto-generated OpenAPI via springdoc-openapi [ADR-018]

**From Architecture - Frontend Architecture**
- ARCH-017: Vue composables for state (no Pinia) [ADR-019]
- ARCH-018: Type-based file structure (`/components/`, `/composables/`, `/types/`) [ADR-020]
- ARCH-019: TypeScript strict mode [ADR-021]
- ARCH-020: Single-view application (no Vue Router) [ADR-022]
- ARCH-021: CSS pure initially, Tailwind if complexity increases [ADR-012]

**From UX Design - Layout & Interaction**
- UX-001: 3-column layout (sidebar 240px | graph flexible | panel 320px)
- UX-002: Two-level focus system (visualized node + selected node)
- UX-003: IDE-style fuzzy search (Ctrl+K or Double Shift)
- UX-004: Tailwind CSS + Headless UI for design system
- UX-005: Dark mode default with light/dark toggle
- UX-006: GitHub Soft Dark color palette
- UX-007: JetBrains Mono typography for code

**From UX Design - Visual Encoding**
- UX-008: Node size encodes LOC (lines of code)
- UX-009: Node color encodes use case(s) - gradient for multi-UC
- UX-010: Bidirectional expand/collapse (upstream ↑ / downstream ↓)
- UX-011: Navigation breadcrumb
- UX-012: Context menu on right-click
- UX-013: Complete keyboard shortcuts (Ctrl+K, Escape, F, C, 1-9, etc.)

**From UX Design - Performance**
- UX-014: Search results in < 100ms
- UX-015: Filter transitions in 150ms

**From UX Design - Accessibility**
- UX-016: WCAG 2.1 AA compliance target
- UX-017: Keyboard navigation throughout
- UX-018: Focus visible on all interactive elements

### FR Coverage Map

| FR | Epic | Description |
|----|------|-------------|
| FR1 | Epic 1 | Analyse bytecode Java 8+ |
| FR2 | Epic 1 | Construction call graph statique |
| FR3 | Epic 4 | Détection auto entry points |
| FR4 | Epic 5 | Mapping bytecode → ligne source |
| FR5 | Epic 5 | Détection injections Spring |
| FR6 | Epic 1 | Annotation `@UseCase` dans le code |
| FR7 | Epic 1 | Lecture annotations dans bytecode |
| FR8 | Epic 1 | Association entry point → use case |
| FR9 | Epic 1 | Zero runtime dependency |
| FR10 | Epic 2 | Visualisation graphe web |
| FR11 | Epic 3 | Filtrage par use case |
| FR12 | Epic 2 | Liste des use cases |
| FR13 | Epic 3 | Indicateurs de couplage |
| FR14 | Epic 2 | Navigation graphe → code source |
| FR15 | Epic 3 | Liste entry points non annotés |
| FR16 | Epic 3 | Dépendances descendantes par UC |
| FR17 | Epic 3 | Classes partagées entre UCs |
| FR18 | Epic 4 | Détection output points |
| FR19 | Epic 4 | Configuration packages output eligible |
| FR20 | Epic 4 | Configuration packages output exclus |
| FR21 | Epic 4 | Liste output points par UC |
| FR22 | Epic 4 | Use cases par output point |
| FR23 | Epic 6 | Plugin Maven |
| FR24 | Epic 1 | CLI `sg analyze` |
| FR25 | Epic 2 | CLI `sg serve` |
| FR26 | Epic 1 | Persistance JSON |
| FR27 | Epic 4 | Configuration packages à analyser |
| FR28 | Epic 4 | Configuration patterns entry points |

**Coverage: 28/28 FRs (100%)**

## Epic List

### Epic 1: First Functional Analysis (Time-to-First-Value)
The developer can install the tool, annotate their code with `@UseCase`, run an analysis and obtain a dependency graph.
**FRs covered:** FR1, FR2, FR6, FR7, FR8, FR9, FR24, FR26
**User Value:** First functional analysis in ≤ 30 minutes — the MVP success criteria from the PRD.

### Epic 2: Web Visualization & Basic Exploration
The developer can visualize their graph in a web interface and explore annotated use cases.
**FRs covered:** FR10, FR12, FR14, FR25
**User Value:** See the graph visually, navigate to source code (file:line).

### Epic 3: Use Case Filtering & Coupling Analysis
The developer can filter the graph by use case and identify couplings between functional domains.
**FRs covered:** FR11, FR13, FR15, FR16, FR17
**User Value:** Focus on a specific use case, discover shared classes ("aha!" moment from PRD).

### Epic 4: Entry & Output Point Management
The developer can automatically detect entry points and see output points (side effects) for each use case.
**FRs covered:** FR3, FR18, FR19, FR20, FR21, FR22, FR27, FR28
**User Value:** Understand candidate entry points and external side effects.

### Epic 5: Enhanced Accuracy (Source Mapping & Spring DI)
The developer gets more accurate analysis with exact source code navigation and Spring injection resolution.
**FRs covered:** FR4, FR5
**User Value:** Exact file:line links, enriched call graph with Spring beans.

### Epic 6: Build Integration (Maven Plugin)
The developer can integrate the analysis into their Maven build for automation.
**FRs covered:** FR23
**User Value:** CI/CD automation, execution via `mvn services-graph:analyze`.

---

## Epic 1: First Functional Analysis (Time-to-First-Value)

**Goal:** The developer can install the tool, annotate their code with `@UseCase`, run an analysis and obtain a dependency graph in ≤ 30 minutes.

**FRs covered:** FR1, FR2, FR6, FR7, FR8, FR9, FR24, FR26

### Story 1.1: Initialize Maven Multi-Module Project Structure

As a developer,
I want to have a properly structured Maven multi-module project,
So that I can build and extend services-graph with clear module boundaries.

**Acceptance Criteria:**

**Given** I have cloned the repository
**When** I run `mvn clean install`
**Then** The build succeeds with 5 modules: parent, annotations, core, cli, maven-plugin
**And** Each module has proper dependencies declared
**And** JDK 21 is configured as the target

---

### Story 1.2: Create @UseCase Annotation (Zero-Dependency)

As a developer,
I want to annotate my entry points with `@UseCase("name")`,
So that I can mark which methods belong to which functional use case.

**Acceptance Criteria:**

**Given** I add the services-graph-annotations dependency to my project
**When** I annotate a method with `@UseCase("OrderCreation")`
**Then** The annotation is retained at runtime (RetentionPolicy.RUNTIME)
**And** The annotation has no transitive dependencies
**And** My project has zero additional runtime dependencies from this JAR

---

### Story 1.3: Implement Graph Domain Model

As a developer,
I want a well-defined graph data model,
So that the analysis results can be stored and queried consistently.

**Acceptance Criteria:**

**Given** The core module is initialized
**When** I create a Graph object
**Then** I can add Node objects representing methods
**And** I can add Edge objects representing call relationships
**And** I can associate UseCase metadata with nodes
**And** The model supports method-level granularity (class.method)

---

### Story 1.4: Implement Basic Bytecode Analysis with ASM

As a developer,
I want to analyze Java bytecode to extract method calls,
So that I can build a static call graph of my codebase.

**Acceptance Criteria:**

**Given** A compiled Java project (JAR or classes directory)
**When** I run the bytecode analyzer
**Then** All classes are parsed using ASM
**And** Method invocations (INVOKE* opcodes) are extracted
**And** A call graph is constructed with caller → callee edges
**And** Java 8+ bytecode (version 52+) is supported

---

### Story 1.5: Read @UseCase Annotations from Bytecode

As a developer,
I want the analyzer to detect my `@UseCase` annotations,
So that methods are automatically associated with their declared use cases.

**Acceptance Criteria:**

**Given** A class with methods annotated with `@UseCase("X")`
**When** The bytecode analyzer processes the class
**Then** The annotation value is extracted from bytecode
**And** The method node is tagged with the use case name
**And** Multiple use cases on the same method are supported

---

### Story 1.6: Implement JSON Graph Persistence

As a developer,
I want to save and load the analysis graph as JSON,
So that I can persist results between sessions and share them.

**Acceptance Criteria:**

**Given** A populated Graph object
**When** I call the JsonGraphStore.save() method
**Then** The graph is serialized to a JSON file
**And** The format follows the Cytoscape.js structure (nodes + edges)
**And** UseCase metadata is included
**When** I call JsonGraphStore.load() on the file
**Then** The original Graph object is reconstructed

---

### Story 1.7: Create CLI Analyze Command

As a developer,
I want to run `sg analyze` from the command line,
So that I can generate a dependency graph of my Maven project.

**Acceptance Criteria:**

**Given** I have a Maven project with compiled classes
**When** I run `sg analyze --project /path/to/project`
**Then** The bytecode is analyzed
**And** A `services-graph.json` file is created in the project root
**And** A summary is printed: "Analyzed X classes, Y methods, Z use cases"
**And** Errors on individual files don't stop the entire analysis (graceful degradation)

---

## Epic 2: Web Visualization & Basic Exploration

**Goal:** The developer can visualize their graph in a web interface and explore annotated use cases.

**FRs covered:** FR10, FR12, FR14, FR25

### Story 2.1: Initialize Vue 3 + Vite Frontend Project

As a developer,
I want a properly configured Vue 3 frontend project,
So that I can build the graph visualization interface.

**Acceptance Criteria:**

**Given** I run `npm create vite@latest` with vue-ts template
**When** I run `npm run dev`
**Then** The development server starts on localhost:5173
**And** TypeScript strict mode is enabled
**And** The project structure follows type-based organization (/components, /composables, /types)
**And** Cytoscape.js is installed as a dependency

---

### Story 2.2: Implement REST API for Graph Data

As a developer,
I want a REST API that serves the graph data,
So that the frontend can fetch and display the dependency graph.

**Acceptance Criteria:**

**Given** A `services-graph.json` file exists in the project
**When** I call `GET /api/graph`
**Then** The response contains the full graph in Cytoscape.js format
**And** The response includes nodes, edges, and metadata
**When** I call `GET /api/usecases`
**Then** The response contains a list of all annotated use cases
**And** Each use case includes id, entry point, and node count

---

### Story 2.3: Create CLI Serve Command

As a developer,
I want to run `sg serve` to start a local web server,
So that I can view my dependency graph in a browser.

**Acceptance Criteria:**

**Given** A `services-graph.json` file exists
**When** I run `sg serve`
**Then** A Spring Boot server starts on http://localhost:8080
**And** The REST API endpoints are available
**And** The Vue frontend is served from static resources
**And** The console displays "Server running at http://localhost:8080"

---

### Story 2.4: Display Graph with Cytoscape.js

As a developer,
I want to see my dependency graph rendered visually,
So that I can understand the structure of my codebase at a glance.

**Acceptance Criteria:**

**Given** The server is running and I open the UI
**When** The page loads
**Then** The graph is displayed using Cytoscape.js
**And** Nodes represent methods with labels showing class.method
**And** Edges represent call relationships
**And** The layout uses force-directed algorithm (fcose or cose-bilkent)
**And** I can pan and zoom the graph

---

### Story 2.5: Display Use Case List in Sidebar

As a developer,
I want to see a list of all annotated use cases,
So that I can understand which functional domains exist in my codebase.

**Acceptance Criteria:**

**Given** The graph contains methods annotated with @UseCase
**When** I view the sidebar
**Then** A list of all use cases is displayed
**And** Each use case shows its name and method count
**And** Use cases are sorted alphabetically
**And** Non-annotated methods are indicated as a separate count

---

### Story 2.6: Navigate from Graph to Source Code

As a developer,
I want to click on a node and see a link to its source code,
So that I can quickly jump to the relevant code in my IDE.

**Acceptance Criteria:**

**Given** I select a node in the graph
**When** I view the node details panel
**Then** The full method signature is displayed
**And** A source location link is shown (file path + line number placeholder)
**And** I can copy the path to clipboard with one click
**And** The link format is `path/to/File.java:lineNumber`

---

## Epic 3: Use Case Filtering & Coupling Analysis

**Goal:** The developer can filter the graph by use case and identify couplings between functional domains — this is the "aha!" moment epic.

**FRs covered:** FR11, FR13, FR15, FR16, FR17

### Story 3.1: Filter Graph by Use Case

As a developer,
I want to filter the graph to show only a specific use case,
So that I can focus on one functional domain without visual noise.

**Acceptance Criteria:**

**Given** I am viewing the full graph
**When** I click on a use case in the sidebar
**Then** Only nodes belonging to that use case are fully visible
**And** Other nodes are dimmed (opacity reduced) but still visible
**And** The filter state is indicated in the UI header
**And** I can clear the filter to see all nodes again

---

### Story 3.2: Display Coupling Indicators Between Use Cases

As a developer,
I want to see which use cases are coupled through shared code,
So that I can identify unintended dependencies between functional domains.

**Acceptance Criteria:**

**Given** Multiple use cases exist in the graph
**When** I view the use case list
**Then** Each use case shows a coupling indicator (number of shared nodes)
**And** Highly coupled use cases are visually highlighted
**When** I hover over a coupling indicator
**Then** I see which other use cases share code with this one

---

### Story 3.3: Show Non-Annotated Entry Points (Todo List)

As a developer,
I want to see a list of methods that could be entry points but aren't annotated,
So that I can progressively improve my use case coverage.

**Acceptance Criteria:**

**Given** The graph contains potential entry points (controllers, listeners, etc.)
**When** I view the "Non-Annotated" section
**Then** A list of unannotated candidate entry points is displayed
**And** Each item shows the method signature
**And** The count of non-annotated items is visible in the sidebar
**And** Non-annotated nodes appear gray in the graph

---

### Story 3.4: View Descendant Dependencies for a Use Case

As a developer,
I want to select a use case and see all its downstream dependencies,
So that I can understand the full scope of code involved.

**Acceptance Criteria:**

**Given** I have selected a use case filter
**When** I view the filtered graph
**Then** All methods called directly or transitively from the entry point are shown
**And** The dependency tree is traversable (expand/collapse)
**And** The depth of each node from the entry point is indicated
**And** I can limit the depth of traversal if needed

---

### Story 3.5: Identify Shared Classes Between Use Cases

As a developer,
I want to see which classes/methods are shared between multiple use cases,
So that I can identify coupling points and potential refactoring targets.

**Acceptance Criteria:**

**Given** Some nodes belong to multiple use cases
**When** I view the graph
**Then** Multi-use-case nodes are visually distinct (gradient or badge)
**And** Selecting such a node shows all its associated use cases in the panel
**When** I click "Show shared only"
**Then** Only nodes belonging to 2+ use cases are highlighted
**And** A list of shared nodes is available in the sidebar

---

## Epic 4: Entry & Output Point Management

**Goal:** The developer can automatically detect entry points (methods with no callers) and output points (methods with no implementation in the project) for each use case.

**FRs covered:** FR3, FR18, FR19, FR20, FR21, FR22, FR27, FR28

### Story 4.1: Auto-Detect Entry Point Candidates

As a developer,
I want the analyzer to automatically detect entry points based on call graph analysis,
So that I can see which methods are "roots" with no callers in my codebase.

**Acceptance Criteria:**

**Given** A codebase with compiled classes
**When** I run the analysis
**Then** Methods with no incoming calls (no callers in the project) are detected as entry point candidates
**And** Detected entry points are marked with an "entry point" flag in the graph
**And** Entry points are visually distinguished in the graph (🚪 badge)
**And** The count of entry points is shown in the analysis summary

---

### Story 4.2: Configure Entry Point Detection

As a developer,
I want to configure entry point detection rules,
So that I can exclude false positives or include specific patterns.

**Acceptance Criteria:**

**Given** A `.services-graph.yaml` configuration file
**When** I specify `entryPoints.exclude` patterns (e.g., `*Test`, `*Config`)
**Then** Matching methods are not marked as entry points even if they have no callers
**When** I specify `entryPoints.forceInclude` patterns
**Then** Matching methods are always marked as entry points regardless of callers
**And** Configuration supports class/method name patterns

---

### Story 4.3: Detect Output Points (External Calls)

As a developer,
I want to identify methods that call external code (no implementation in the project),
So that I can understand the side effects and external dependencies of each use case.

**Acceptance Criteria:**

**Given** A codebase that calls external libraries (JDBC, HTTP clients, etc.)
**When** I run the analysis
**Then** Method calls where the target has no implementation in the project are detected as output points
**And** Output points are marked in the graph model
**And** Output points are visually distinguished (📤 badge)
**And** The count of output points is shown in the analysis summary

---

### Story 4.4: Configure Output Point Detection

As a developer,
I want to configure output point detection rules,
So that I can exclude noise (e.g., java.util.*) or focus on specific external dependencies.

**Acceptance Criteria:**

**Given** A `.services-graph.yaml` configuration file
**When** I specify `outputPoints.include` patterns
**Then** Only calls matching these patterns are marked as output points
**When** I specify `outputPoints.exclude` patterns (e.g., `java.lang.*`, `java.util.*`)
**Then** Calls to those packages are not marked as output points
**And** Sensible defaults exclude standard library noise

---

### Story 4.5: Display Output Points per Use Case

As a developer,
I want to see all output points triggered by a specific use case,
So that I can understand its external dependencies and side effects.

**Acceptance Criteria:**

**Given** I have selected a use case
**When** I view the use case details panel
**Then** A list of all output points reachable from that use case is displayed
**And** Each output point shows the external method signature
**And** I can click an output point to highlight the call path in the graph

---

### Story 4.6: Show Use Cases per Output Point

As a developer,
I want to see which use cases reach a specific output point,
So that I can understand which functional domains depend on an external service.

**Acceptance Criteria:**

**Given** I select an output point node in the graph
**When** I view the node details panel
**Then** A list of all use cases that can reach this output point is displayed
**And** I can filter the graph to show only paths to this output point

---

### Story 4.7: Configure Analysis Scope (Packages to Analyze)

As a developer,
I want to configure which packages are included in the analysis,
So that I can focus on relevant code and exclude libraries.

**Acceptance Criteria:**

**Given** A `.services-graph.yaml` configuration file
**When** I specify `analysis.include` packages
**Then** Only classes in those packages are analyzed
**When** I specify `analysis.exclude` packages
**Then** Those packages are skipped even if they match include patterns
**And** Default excludes common library packages (java.*, javax.*, etc.)
**And** The CLI shows "Analyzing X packages, skipping Y" summary

---

## Epic 5: Enhanced Accuracy (Source Mapping & Spring DI)

**Goal:** The developer gets more accurate analysis with exact source code navigation and Spring injection resolution.

**FRs covered:** FR4, FR5

### Story 5.1: Map Bytecode to Source Line Numbers

As a developer,
I want each method in the graph to have an exact source file and line number,
So that I can navigate directly to the right location in my IDE.

**Acceptance Criteria:**

**Given** A compiled class with debug information (compiled with -g flag)
**When** I run the analysis
**Then** Each method node includes its source file name
**And** Each method node includes its starting line number
**And** The source location is extracted from the bytecode LineNumberTable attribute
**When** Debug info is not available
**Then** The method still appears in the graph with "line unknown" indicator
**And** A warning is logged about missing debug information

---

### Story 5.2: Resolve Spring Dependency Injection

As a developer,
I want the analyzer to understand Spring @Autowired and constructor injection,
So that the call graph includes calls made through injected dependencies.

**Acceptance Criteria:**

**Given** A Spring project with @Autowired fields or constructor injection
**When** I run the analysis
**Then** Fields annotated with @Autowired, @Inject, or @Resource are detected
**And** Constructor parameters in @Component classes are detected as injected
**And** Method calls on injected fields are resolved to their implementation type
**And** The call graph includes edges through injected dependencies
**When** Multiple implementations exist for an interface
**Then** All possible implementations are included (polymorphic edges)
**And** A note indicates the edge is "polymorphic"

---

## Epic 6: Build Integration (Maven Plugin)

**Goal:** The developer can integrate the analysis into their Maven build for automation.

**FRs covered:** FR23

### Story 6.1: Create Maven Plugin for Analysis

As a developer,
I want to run the analysis as part of my Maven build,
So that I can automate graph generation in my CI/CD pipeline.

**Acceptance Criteria:**

**Given** I have added the services-graph-maven-plugin to my pom.xml
**When** I run `mvn services-graph:analyze`
**Then** The bytecode analysis is executed on the project
**And** A `services-graph.json` file is generated in the target directory
**And** The plugin uses the same analysis engine as the CLI
**And** Configuration can be provided via plugin configuration in pom.xml

---

### Story 6.2: Configure Maven Plugin Options

As a developer,
I want to configure the Maven plugin behavior,
So that I can customize the analysis for my project's needs.

**Acceptance Criteria:**

**Given** The services-graph-maven-plugin in my pom.xml
**When** I configure `<outputDirectory>`, `<outputFileName>`, `<configFile>` parameters
**Then** The plugin respects these configuration options
**And** Default values are sensible (target/services-graph.json)
**When** I bind the plugin to a lifecycle phase (e.g., `package`)
**Then** The analysis runs automatically during that phase
**And** The plugin can be skipped with `-Dservices-graph.skip=true`

---
