---
stepsCompleted: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14]
status: complete
completedAt: '2026-01-23'
inputDocuments:
  - '_bmad-output/planning-artifacts/prd.md'
  - '_bmad-output/planning-artifacts/architecture.md'
  - '_bmad-output/project-context.md'
workflowType: 'ux-design'
project_name: 'services-graph'
user_name: 'Cyril'
date: '2026-01-23'
---

# UX Design Specification services-graph

**Author:** Cyril
**Date:** 2026-01-23

---

## Executive Summary

### Project Vision

services-graph est un outil de navigation fonctionnelle pour développeurs Java travaillant sur des systèmes legacy. Contrairement aux analyseurs génériques (Structure101, Sonargraph), il adopte une approche de **curation fonctionnelle** : afficher ce qui compte pour un use case donné, pas tout.

L'objectif UX principal est de réduire le temps de compréhension d'un codebase de **plusieurs jours à quelques heures**.

### Target Users

**Persona principal : Marc (Dev Senior - Refactoring)**
- Workflow actuel : IDE seul + notes manuelles
- Moment d'usage : Avant d'écrire du code (phase de compréhension)
- Setup : Multi-écran avec IDE à côté
- Frustration : Se perdre dans la complexité des graphes d'appels

**Persona secondaire : Léa (Dev Confirmée - Onboarding)**
- Besoin : Comprendre rapidement un codebase de 1M LOC
- Attente : Carte mentale du système en moins d'une journée

**Caractéristiques communes :**
- Tech-savvy (développeurs Java seniors)
- Habitués aux outils CLI et interfaces techniques
- Valorisent l'efficacité sur l'esthétique

### Key Design Challenges

1. **Surcharge cognitive des graphes** (critique)
   - Problème : La multiplicité des appelants/appelés à chaque niveau crée une explosion combinatoire
   - Risque : Recréer le problème des outils existants avec une jolie UI
   - Direction : Reveal progressif, agrégation, focus mode

2. **Transition IDE ↔ Outil**
   - Contexte multi-écran = context switching constant
   - Besoin : Navigation fluide graphe → code source

3. **Time-to-first-value**
   - Objectif : Valeur visible en < 30 minutes
   - Contrainte : Zero-config pour le premier graphe utile

### Design Opportunities

1. **Reveal progressif** — Commencer minimal, révéler à la demande
2. **Carte mentale persistante** — Remplacer les notes manuelles par des annotations visuelles
3. **Mode focus use case** — Atténuer/masquer tout ce qui n'appartient pas au use case actif

## Core User Experience

### Defining Experience

**Primary User Action:** Rechercher une classe ou méthode spécifique, puis visualiser son contexte fonctionnel (qui l'appelle, à quels use cases elle appartient, quels output points elle déclenche).

C'est une approche **bottom-up** : l'utilisateur part d'un élément de code concret et remonte vers la compréhension fonctionnelle, plutôt que de partir d'un use case abstrait et descendre.

**Core Loop:**
1. Rechercher une classe/méthode
2. Visualiser ses appelants (call graph inversé)
3. Voir les use cases associés
4. Filtrer pour isoler un use case spécifique
5. Naviguer vers le code source si besoin

### Platform Strategy

| Critère | Décision |
|---------|----------|
| **Plateforme** | Web (navigateur moderne) |
| **Device** | Desktop, multi-écran avec IDE |
| **Input** | Mouse + keyboard (pas touch) |
| **Connectivité** | Local (serveur `sg serve` sur localhost) |
| **Layout** | Companion app côte-à-côte avec IDE |

### Effortless Interactions

| Interaction | Comportement |
|-------------|--------------|
| **Recherche classe/méthode** | Autocomplete instantané, fuzzy search tolérant aux typos |
| **Sélection nœud** | Panel latéral affiche immédiatement : use cases + output points |
| **Filtrage use case** | Un clic → tout le reste s'atténue visuellement |
| **Copier chemin source** | Raccourci clavier ou clic droit → `fichier:ligne` dans clipboard |
| **Navigation vers IDE** | Clic sur lien source → ouvre le fichier à la bonne ligne |

### Critical Success Moments

| Moment | Critère de succès |
|--------|-------------------|
| **"Aha!" moment** | L'utilisateur sélectionne une classe → découvre qu'elle appartient à plusieurs use cases → comprend un couplage caché |
| **First value** | Premier graphe filtré utile en < 30 minutes après installation |
| **Confiance** | Clic "voir dans IDE" → atterrissage exact sur la ligne de code |
| **Échec fatal** | Graphe trop dense, utilisateur submergé → ferme l'onglet |

### Experience Principles

1. **"Bottom-up first"**
   L'entrée principale est la recherche de classe/méthode, pas la navigation par use case. L'utilisateur part du concret vers l'abstrait.

2. **"Context on selection"**
   Sélectionner un nœud révèle immédiatement son contexte fonctionnel complet : use cases associés, output points déclenchés, appelants directs.

3. **"Filter to focus"**
   Le filtrage par use case est l'arme principale contre la complexité. Il doit être omniprésent et instantané.

4. **"One click to code"**
   Du graphe au code source en un seul clic. Zéro friction entre visualisation et édition.

## Desired Emotional Response

### Primary Emotional Goals

**Émotion principale : En contrôle**
> "Je comprends ce que je vais toucher"

L'utilisateur doit terminer chaque session avec une compréhension claire de l'impact de ses modifications futures. Le sentiment de contrôle vient de la visibilité — voir les dépendances, comprendre les couplages, identifier les risques.

**Hiérarchie émotionnelle :**
1. **Clarté mentale** — La complexité devient compréhensible
2. **Sentiment de maîtrise** — L'utilisateur sait naviguer et filtrer
3. **Confiance** — Les informations affichées sont fiables

### Emotional Journey Mapping

| Phase | Émotion cible | Déclencheur UX |
|-------|---------------|----------------|
| Recherche | Efficacité | Autocomplete rapide, fuzzy search |
| Exploration | Clarté | Graphe épuré, révélation progressive |
| Sélection | Compréhension | Contexte immédiat (use cases, output points) |
| Découverte | Révélation | "Cette classe appartient à 2 use cases — voilà le couplage !" |
| Filtrage | Maîtrise | Complexité disparaît en un clic |
| Navigation | Confiance | Lien vers code source exact |

**Moment clé de révélation :**
L'utilisateur comprend POURQUOI une classe est couplée à une autre — parce que ce couplage provient d'un use case différent. C'est le "aha!" moment qui valide la valeur du produit.

### Micro-Emotions

**États émotionnels critiques (par priorité) :**

| Priorité | État positif | État négatif à éviter |
|----------|--------------|----------------------|
| 1 | Clarté mentale | Confusion |
| 2 | Sentiment de maîtrise | Sentiment d'être dépassé |
| 3 | Confiance technique | Doute sur la fiabilité |

**Émotions à éviter absolument :**
- **Frustré** — Ne trouve pas ce qu'il cherche
- **Perdu** — Ne sait plus où il en est dans l'exploration

### Design Implications

| Émotion cible | Décision UX |
|---------------|-------------|
| Clarté mentale | Graphe minimaliste par défaut, expand on demand, pas de surcharge visuelle |
| Sentiment de maîtrise | Filtres toujours visibles, indicateur clair de l'état actuel (quel use case affiché) |
| Éviter "perdu" | Breadcrumb de navigation, bouton "reset view" proéminent, historique de navigation |
| Éviter "frustré" | Recherche tolérante aux typos, suggestions alternatives si 0 résultat |
| Révélation couplage | Mise en évidence visuelle des nœuds appartenant à plusieurs use cases |

### Emotional Design Principles

1. **"Clarity over completeness"**
   Mieux vaut montrer moins mais clairement que tout montrer de façon confuse.

2. **"Always know where you are"**
   L'utilisateur ne doit jamais se demander "qu'est-ce que je regarde ?". État visible en permanence.

3. **"One click to sanity"**
   Un bouton reset/clear toujours accessible pour revenir à un état connu.

4. **"Reveal the why"**
   Ne pas juste montrer les connexions, mais expliquer leur origine (quel use case crée ce lien).

## UX Pattern Analysis & Inspiration

### Inspiring Products Analysis

**Prefuse (Graph Visualization Library)**
- Force-directed layout avec simulation physique
- Élasticité perçue des liens — feedback visuel naturel
- Le graphe "respire" et s'organise organiquement
- **Leçon clé :** L'aspect physique des connexions crée un sentiment de réalité et de compréhension

**IntelliJ IDEA (IDE)**
- Recherche rapide omniprésente (Ctrl+Shift+A, Double Shift)
- Navigation clavier fluide
- Feedback instantané sur chaque action
- **Leçon clé :** L'efficacité vient de l'accessibilité clavier et la réactivité
- **Contre-exemple :** Son plugin dependency graph est trop rigide, layout hiérarchique artificiel

**Principe 2D libre vs alignement linéaire**
- La représentation 2D permet de voir les clusters naturels
- La proximité spatiale encode le couplage
- **Leçon clé :** La position dans l'espace doit avoir un sens sémantique

### Transferable UX Patterns

| Pattern | Source | Application |
|---------|--------|-------------|
| **Force-directed layout** | Prefuse | Cytoscape.js avec layout `fcose` — les nœuds trouvent leur place naturellement |
| **Élasticité visuelle** | Prefuse | Micro-animations fluides lors du drag et expand |
| **Clustering spatial** | 2D libre | Les use cases forment des groupes visuels, la proximité = couplage |
| **Recherche rapide clavier** | IntelliJ | Raccourci global (Ctrl+K) ouvre fuzzy search |
| **Navigation clavier** | IntelliJ | Flèches pour naviguer entre nœuds, Enter pour expand/collapse |

### Anti-Patterns to Avoid

| Anti-pattern | Pourquoi l'éviter | Alternative |
|--------------|-------------------|-------------|
| **Layout hiérarchique rigide** | Ne reflète pas les couplages réels, impose une structure artificielle | Force-directed avec clustering naturel |
| **Graphe statique figé** | Perd l'aspect "vivant", moins engageant | Simulation physique légère continue |
| **Zoom global uniquement** | Perd le contexte local lors du zoom out | Zoom sémantique (expand/collapse par nœud) |
| **Tout afficher d'emblée** | Surcharge cognitive immédiate | Reveal progressif, expand on demand |
| **Alignement sur axe unique** | Perd l'information de clustering | Layout 2D libre avec positionnement significatif |

### Design Inspiration Strategy

**Adopter directement :**
- Layout force-directed via Cytoscape.js (`fcose` ou `cose-bilkent`)
- Micro-animations sur les interactions (élasticité subtile)
- Recherche style IDE avec raccourci clavier global
- Navigation clavier dans le graphe

**Adapter au contexte :**
- Clustering visuel par use case (couleurs + proximité spatiale)
- Expand/collapse avec animation physique (nœuds qui "poussent" leurs voisins)
- Double-clic pour focus sur un nœud (zoom + centrage animé)

**Éviter absolument :**
- Layout en arbre hiérarchique strict
- Graphe 100% statique sans feedback
- Alignement linéaire sur un seul axe
- Affichage exhaustif sans filtrage

## Design System Foundation

### Design System Choice

**Choix : Tailwind CSS + Headless UI**

Stack UI minimaliste optimisé pour un outil développeur :
- **Tailwind CSS** — Utility-first CSS pour un style sobre et rapide
- **Headless UI** — Composants accessibles sans style imposé (dropdowns, modals, transitions)
- **Cytoscape.js** — Gestion complète du graphe (déjà décidé dans ADR-011)

### Rationale for Selection

| Critère | Justification |
|---------|---------------|
| **Minimalisme** | Tailwind permet un style épuré sans framework lourd |
| **Productivité** | Classes utilitaires = prototypage rapide pour dev solo |
| **Flexibilité** | Aucun style imposé, contrôle total sur l'apparence |
| **Accessibilité** | Headless UI gère les comportements ARIA automatiquement |
| **Légèreté** | Pas de bundle JS massif, purge CSS automatique |
| **Focus graphe** | L'UI wrapper reste simple, toute l'attention sur Cytoscape |

### Implementation Approach

**Installation :**
```bash
npm install -D tailwindcss postcss autoprefixer
npm install @headlessui/vue
npx tailwindcss init -p
```

**Structure CSS :**
```
src/
├── styles/
│   ├── main.css          # Tailwind directives + variables custom
│   └── graph.css         # Styles spécifiques Cytoscape
```

**Composants Headless UI utilisés :**
- `Listbox` — Dropdown de sélection use case
- `Combobox` — Recherche avec autocomplete
- `Dialog` — Modal détails nœud (si nécessaire)
- `Transition` — Animations d'entrée/sortie

### Customization Strategy

**Palette de couleurs sobre (dev tool) :**
```javascript
// tailwind.config.js
colors: {
  // Fond sombre pour graphe
  canvas: '#1a1a2e',
  // Surfaces UI
  surface: { DEFAULT: '#16213e', light: '#1f2b47' },
  // Texte
  text: { DEFAULT: '#e2e8f0', muted: '#94a3b8' },
  // Accents par use case (générés dynamiquement)
  accent: { 1: '#4ade80', 2: '#60a5fa', 3: '#f472b6', 4: '#facc15' }
}
```

**Principes de customisation :**
1. **Dark mode par défaut** — Cohérent avec les IDEs, moins fatiguant
2. **Couleurs use case** — Palette d'accents pour distinguer visuellement les use cases
3. **Typographie monospace** — Pour les noms de classes/méthodes
4. **Espacement serré** — UI dense, pas de gaspillage d'espace

**Composants custom à créer :**
- `SearchInput.vue` — Fuzzy search avec raccourci clavier
- `NodePanel.vue` — Panel latéral détails nœud
- `FilterBar.vue` — Barre de filtres use case
- `Breadcrumb.vue` — Navigation dans le graphe

## Defining User Experience

### The Signature Interaction

**"Click to reveal context"**

> Sélectionne une classe → vois instantanément à quels use cases elle appartient

C'est l'équivalent de "git blame" pour les use cases fonctionnels. En un clic, l'utilisateur passe de "qu'est-ce que c'est ?" à "pourquoi c'est là et qui l'utilise ?".

### User Mental Model

**Modèle mental actuel (sans l'outil) :**
- Le développeur navigue dans l'IDE, suit les appels manuellement
- Il prend des notes sur papier pour ne pas se perdre
- Il construit mentalement une carte des dépendances
- Processus lent (jours) et fragile (oublis)

**Modèle mental cible (avec l'outil) :**
- Le code a une "carte" toujours disponible
- Chaque classe "sait" à quels use cases elle appartient
- Les couplages sont visibles, pas cachés
- La complexité devient navigable

### Success Criteria

| Critère | Indicateur de succès |
|---------|---------------------|
| **Instantanéité** | Résultats de recherche en < 100ms |
| **Clarté** | Use cases visibles en 1 clic, pas 3 |
| **Révélation** | "Aha!" quand un couplage inattendu apparaît |
| **Confiance** | Les infos correspondent au code réel |
| **Fluidité** | Navigation sans "cul-de-sac" ni confusion |

### Visual Encoding System

**Taille des nœuds = Nombre de lignes (LOC)**
- Petits nœuds : méthodes concises (< 20 LOC)
- Nœuds moyens : méthodes standard (20-50 LOC)
- Gros nœuds : méthodes volumineuses (> 50 LOC) — signal d'alerte visuel

**Couleur des nœuds = Use case(s)**
- Couleur unique : appartient à un seul use case
- Dégradé/multi-couleur : appartient à plusieurs use cases (point de couplage)
- Gris : non annoté (todo list)

**Badges visuels :**
- 🔗 Multi-use case (couplage)
- 📤 Output point (effet de bord externe)
- 🚪 Entry point (point d'entrée)

### Experience Mechanics

| Étape | Action | Réponse système |
|-------|--------|-----------------|
| **Initiation** | `Ctrl+K` ou clic search | Barre de recherche focus |
| **Recherche** | Tape nom classe/méthode | Autocomplete fuzzy instantané |
| **Sélection** | `Enter` ou clic résultat | Nœud centré + surligné |
| **Révélation** | (automatique) | Panel latéral : use cases, output points, LOC |
| **Filtrage** | Clic sur use case | Graphe filtre, reste atténué |
| **Exploration** | Double-clic nœud | Expand dépendances avec animation |
| **Navigation** | Breadcrumb | Retour aux états précédents |

### Novel UX Patterns

**Pattern innovant : "Semantic node sizing"**
- La taille encode la complexité (LOC)
- Permet de repérer visuellement les "god methods"
- Les gros nœuds multi-couleurs = points chauds prioritaires

**Pattern établi adapté : "Contextual reveal"**
- Inspiré de git blame / IDE tooltips
- Sélection → contexte complet immédiat
- Pas besoin de chercher l'info, elle vient à l'utilisateur

## Visual Design Foundation

### Color System

**Approche : GitHub Soft Dark avec toggle Light/Dark**

Le thème sombre est le défaut (cohérent avec les IDEs), avec option light pour les préférences utilisateur.

#### Dark Theme (Default)

| Token | Usage | Hex |
|-------|-------|-----|
| `--color-canvas` | Fond graphe | `#0d1117` |
| `--color-surface` | Panneaux, sidebar | `#161b22` |
| `--color-surface-elevated` | Cartes, hover | `#1f2428` |
| `--color-border` | Séparateurs | `#30363d` |
| `--color-text` | Texte principal | `#c9d1d9` |
| `--color-text-muted` | Texte secondaire | `#8b949e` |

#### Light Theme

| Token | Usage | Hex |
|-------|-------|-----|
| `--color-canvas` | Fond graphe | `#ffffff` |
| `--color-surface` | Panneaux, sidebar | `#f6f8fa` |
| `--color-surface-elevated` | Cartes, hover | `#ffffff` |
| `--color-border` | Séparateurs | `#d0d7de` |
| `--color-text` | Texte principal | `#24292f` |
| `--color-text-muted` | Texte secondaire | `#57606a` |

#### Use Case Accent Colors

Palette distinctive pour identifier visuellement les use cases :

| Token | Nom | Hex | Usage |
|-------|-----|-----|-------|
| `--color-uc-1` | Green | `#3fb950` | Use case 1 |
| `--color-uc-2` | Blue | `#58a6ff` | Use case 2 |
| `--color-uc-3` | Purple | `#a371f7` | Use case 3 |
| `--color-uc-4` | Orange | `#d29922` | Use case 4 |
| `--color-uc-5` | Pink | `#f778ba` | Use case 5 |
| `--color-uc-6` | Cyan | `#39c5cf` | Use case 6 |
| `--color-uc-none` | Gray | `#6e7681` | Non annoté |

#### Semantic Colors

| Token | Usage | Dark | Light |
|-------|-------|------|-------|
| `--color-success` | Confirmation | `#3fb950` | `#1a7f37` |
| `--color-warning` | Attention | `#d29922` | `#9a6700` |
| `--color-error` | Erreur | `#f85149` | `#cf222e` |
| `--color-info` | Information | `#58a6ff` | `#0969da` |

### Typography System

**Police principale : JetBrains Mono**

| Élément | Font | Weight | Size | Line Height |
|---------|------|--------|------|-------------|
| **Node labels** | JetBrains Mono | Regular | 12px | 1.4 |
| **Code text** | JetBrains Mono | Regular | 13px | 1.5 |
| **UI body** | Inter / system-ui | Regular | 14px | 1.5 |
| **UI labels** | Inter / system-ui | Medium | 12px | 1.4 |
| **Panel titles** | Inter / system-ui | SemiBold | 16px | 1.3 |
| **Section headers** | Inter / system-ui | SemiBold | 14px | 1.3 |

**Tailwind config :**
```javascript
fontFamily: {
  mono: ['JetBrains Mono', 'Fira Code', 'monospace'],
  sans: ['Inter', 'system-ui', 'sans-serif'],
}
```

### Spacing & Layout Foundation

**Base unit : 4px**

| Token | Value | Usage |
|-------|-------|-------|
| `space-1` | 4px | Micro gaps |
| `space-2` | 8px | Inline spacing |
| `space-3` | 12px | Component padding |
| `space-4` | 16px | Section padding |
| `space-6` | 24px | Panel margins |
| `space-8` | 32px | Major sections |

**Layout principles :**
- **Densité compacte** — Outil pro, pas de gaspillage d'espace
- **Panels fixes** — Sidebar et panel détails avec largeur fixe
- **Graphe flexible** — Zone graphe prend l'espace restant
- **Border radius** — 6px (subtil, moderne)

**Layout structure :**
```
┌─────────────────────────────────────────────────────┐
│ Header (search bar, filters)            48px height │
├────────────┬────────────────────────┬───────────────┤
│            │                        │               │
│  Sidebar   │      Graph Canvas      │  Node Panel   │
│  240px     │      (flexible)        │  320px        │
│            │                        │               │
│ - UC list  │                        │ - Details     │
│ - Filters  │                        │ - Use cases   │
│            │                        │ - Actions     │
└────────────┴────────────────────────┴───────────────┘
```

### Accessibility Considerations

**Contraste WCAG AA :**
- Texte principal sur fond : ratio ≥ 4.5:1 ✓
- Texte secondaire : ratio ≥ 3:1 ✓
- Accents use case : vérifiés pour lisibilité sur dark et light

**Autres considérations :**
- Focus visible sur tous les éléments interactifs
- Pas de dépendance uniquement à la couleur (badges + couleurs)
- Tailles de police minimum 12px
- Toggle theme accessible (respects `prefers-color-scheme`)

## Design Direction Decision

### Design Directions Explored

Trois directions principales ont été évaluées :

| Direction | Description | Verdict |
|-----------|-------------|---------|
| **A: IDE-like** | 3 colonnes (sidebar UC, graphe, panel détails) | ✓ Choisi |
| **B: Focused Canvas** | Panels flottants, canvas maximisé | Trop immersif, risque de perdre le contexte |
| **C: Dashboard** | 2 colonnes, panel segmenté | Moins intuitif pour la navigation |

### Chosen Direction

**Direction A: IDE-like avec double niveau de focus**

Layout 3 colonnes classique enrichi d'un système de navigation à deux niveaux :

1. **Nœud visualisé** — Le point d'ancrage de l'exploration (persistant)
2. **Nœud sélectionné** — L'élément inspecté temporairement (change au clic)

### Two-Level Focus System

**Définitions :**

| Concept | Rôle | Visuel | Persistance |
|---------|------|--------|-------------|
| **Nœud visualisé** | Contexte principal, "où je suis" | `●` surligné + indicateur header | Persiste jusqu'à action explicite |
| **Nœud sélectionné** | "Ce que je regarde" temporairement | `◉` outline de sélection | Change à chaque clic |

**Interactions :**

| Action | Visualisé | Sélectionné |
|--------|-----------|-------------|
| Recherche + Enter | ✓ Change | ✓ Change |
| Clic simple sur nœud | — | ✓ Change |
| Double-clic sur nœud | ✓ Change | ✓ Change |
| Bouton "Focus here" | ✓ Sélectionné→Visualisé | — |
| Clic indicateur 📍 | — | ✓ Visualisé→Sélectionné |

**Rationale :**
Ce système permet d'explorer les dépendances d'un nœud sans jamais perdre le contexte de départ. L'utilisateur peut cliquer librement pour inspecter, puis revenir instantanément à son point d'ancrage.

### Layout Specification

```
┌──────────────────────────────────────────────────────┐
│ Header: Search + Filters + Theme toggle    48px     │
├─────────┬────────────────────────────┬───────────────┤
│         │  📍 Visualizing: {node}    │               │
│ Sidebar │                            │  Node Panel   │
│  240px  │      Graph Canvas          │    320px      │
│         │      (flexible)            │               │
│ - UC    │                            │ - Name        │
│   list  │   ● visualized             │ - LOC         │
│ - Stats │   ◉ selected               │ - Use cases   │
│         │                            │ - Actions     │
├─────────┴────────────────────────────┴───────────────┤
│ Breadcrumb: {visualized} > ... > {selected}         │
└──────────────────────────────────────────────────────┘
```

### Design Rationale

| Décision | Justification |
|----------|---------------|
| **3 colonnes fixes** | Pattern IDE familier, prévisible |
| **Sidebar gauche = UC list** | Équivalent au file explorer, navigation macro |
| **Panel droit = détails** | Standard pour les outils d'inspection |
| **Double niveau de focus** | Évite de se perdre, exploration sans perte de contexte |
| **Breadcrumb bas** | Montre le chemin entre visualisé et sélectionné |
| **Indicateur 📍** | Rappel constant du contexte principal |

### Implementation Approach

**Composants Vue à implémenter :**

| Composant | Responsabilité |
|-----------|---------------|
| `AppLayout.vue` | Structure 3 colonnes |
| `HeaderBar.vue` | Search + filters + theme |
| `UseCaseSidebar.vue` | Liste UC + filtres |
| `GraphCanvas.vue` | Cytoscape + gestion focus |
| `NodePanel.vue` | Détails nœud sélectionné |
| `Breadcrumb.vue` | Chemin visualisé → sélectionné |
| `FocusIndicator.vue` | Badge 📍 nœud visualisé |

**State management (composables) :**
```typescript
// useNavigation.ts
const visualizedNode = ref<Node | null>(null)
const selectedNode = ref<Node | null>(null)

function selectNode(node: Node) { selectedNode.value = node }
function visualizeNode(node: Node) {
  visualizedNode.value = node
  selectedNode.value = node
}
function promoteSelectedToVisualized() {
  if (selectedNode.value) visualizedNode.value = selectedNode.value
}
```

## User Journey Flows

### Journey 1: Marc — Refactoring risqué

**Objectif :** Comprendre les couplages avant de modifier une méthode

**Contexte :** Marc doit modifier `OrderService.validateOrder()` et veut connaître l'impact.

```mermaid
flowchart TD
    A[Marc ouvre services-graph] --> B["Ctrl+K : Recherche méthode"]
    B --> C["Autocomplete : OrderService.validateOrder()"]
    C --> D["Enter : Visualise validateOrder()"]
    D --> E["Graphe centré sur validateOrder()"]
    E --> F{"Panel droit :<br/>UC1, UC3<br/>2 output points"}
    F --> G["Clic sur méthode PaymentGateway.charge()"]
    G --> H["Panel : appartient à UC1 + UC3"]
    H --> I["💡 Aha! Couplage découvert"]
    I --> J["Clic filtre UC1 uniquement"]
    J --> K["Graphe simplifié"]
    K --> L["Comprend la portée"]
    L --> M["Clic lien source → IDE"]
```

**Étapes clés :**

| # | Action | Système | Émotion |
|---|--------|---------|---------|
| 1 | `Ctrl+K` + tape "validateOrder" | Autocomplete fuzzy | Efficacité |
| 2 | `Enter` | Méthode devient visualisée + sélectionnée | Focus |
| 3 | Lit panel droit | Voit 2 use cases, 2 output points | Clarté |
| 4 | Clic sur méthode appelée | Devient sélectionnée, panel met à jour | Exploration |
| 5 | Découvre UC3 inattendu | Panel montre appartenance multiple | Révélation |
| 6 | Filtre sur UC1 | Graphe s'épure | Maîtrise |
| 7 | Clic lien source | Ouvre IDE à la bonne ligne | Confiance |

---

### Journey 2: Léa — Onboarding accéléré

**Objectif :** Comprendre rapidement un codebase de 1M LOC

**Contexte :** Léa arrive sur le projet, premier jour.

```mermaid
flowchart TD
    A[Léa ouvre services-graph] --> B["Sidebar : liste Use Cases"]
    B --> C["Clic UC1: OrderCreation"]
    C --> D["Graphe filtré UC1"]
    D --> E["Vue : entry points → services → outputs"]
    E --> F["Repère gros nœud (validateOrder, 89 LOC)"]
    F --> G["Clic : sélectionne la méthode"]
    G --> H["Panel : LOC, appelants, output points"]
    H --> I["Clic output point: EmailService.send()"]
    I --> J["Comprend : UC1 envoie des emails"]
    J --> K["Clic UC2 dans sidebar"]
    K --> L["Compare visuellement UC1 vs UC2"]
    L --> M["Identifie méthodes partagées"]
    M --> N["📍 Carte mentale construite"]
```

**Étapes clés :**

| # | Action | Système | Émotion |
|---|--------|---------|---------|
| 1 | Parcourt sidebar UC | Liste tous les use cases annotés | Orientation |
| 2 | Clic sur UC1 | Graphe filtre, entry point visualisé | Focus |
| 3 | Observe la structure | Voit le flow entry → services → outputs | Compréhension |
| 4 | Repère gros nœuds | Taille = LOC, attire l'attention | Curiosité |
| 5 | Sélectionne méthode | Panel montre contexte complet | Clarté |
| 6 | Switch UC2 | Compare les deux graphes | Analyse |
| 7 | Identifie patterns | Méthodes partagées visibles | Maîtrise |

---

### Journey 3: Léa — Impact Analysis

**Objectif :** Découvrir tous les use cases impactés avant de modifier une méthode

**Contexte :** Léa doit modifier `PaymentGateway.charge()`.

```mermaid
flowchart TD
    A["Léa doit modifier charge()"] --> B["Ctrl+K : PaymentGateway.charge"]
    B --> C["Visualise charge()"]
    C --> D{"Panel : UC1, UC3"}
    D --> E{"UC3 inconnu?"}
    E --> F["Clic UC3 dans panel"]
    F --> G["Graphe filtre UC3"]
    G --> H["Découvre : CommandeMonaco"]
    H --> I["Entry point gris = non annoté"]
    I --> J["💡 Use case oublié!"]
    J --> K["Note : ajouter @UseCase"]
    K --> L["Clic 📍 retour méthode visualisée"]
    L --> M["Continue analyse d'impact"]
```

**Étapes clés :**

| # | Action | Système | Émotion |
|---|--------|---------|---------|
| 1 | Recherche méthode à modifier | Autocomplete | Efficacité |
| 2 | Visualise la méthode | Graphe centré | Focus |
| 3 | Lit les use cases | Découvre UC3 inattendu | Surprise |
| 4 | Explore UC3 | Filtre révèle le contexte | Curiosité |
| 5 | Voit entry point gris | Non annoté = todo | Révélation |
| 6 | Identifie action corrective | Ajouter annotation | Proactivité |
| 7 | Retour au contexte initial | Clic 📍 | Maîtrise |

---

### Journey Patterns

**Patterns de navigation récurrents :**

| Pattern | Description | Usage |
|---------|-------------|-------|
| **Search-first** | `Ctrl+K` → méthode → visualise | Marc, Léa impact |
| **Browse-first** | Sidebar UC → filtre → explore | Léa onboarding |
| **Drill-down** | Visualisé → clic → sélectionné → détails | Tous |
| **Context-switch** | Filtre UC → compare → retour | Comparaison |
| **Anchor-return** | 📍 retour au nœud visualisé | Exploration profonde |

**Patterns de feedback :**

| Pattern | Élément UI | Trigger |
|---------|------------|---------|
| **Instant reveal** | Panel droit | Sélection nœud |
| **Visual filter** | Graphe s'épure | Clic filtre UC |
| **Size encoding** | Taille nœud | LOC de la méthode |
| **Color encoding** | Couleur nœud | Use case(s) |
| **Gray = todo** | Nœud gris | Non annoté |

### Flow Optimization Principles

1. **"Search to value" < 3 clics**
   Recherche → Visualisation → Insight

2. **"Context always visible"**
   Panel droit + indicateur 📍 + breadcrumb

3. **"Filter to simplify"**
   Un clic sur UC = graphe épuré instantanément

4. **"Return is safe"**
   📍 permet toujours de revenir au point de départ

5. **"Gray = action needed"**
   Les nœuds non annotés sont une todo list visuelle

## Component Strategy

### Design System Components

**Headless UI (comportements accessibles) :**

| Composant | Usage |
|-----------|-------|
| `Combobox` | SearchInput — autocomplete fuzzy |
| `Listbox` | Filtres UC dropdown |
| `Transition` | Animations panels et filtres |
| `Menu` | Actions contextuelles (clic droit nœud) |

**Tailwind CSS (styles) :**
- Tokens de couleurs (dark/light themes)
- Système de spacing (4px base)
- Utilitaires responsive
- Dark mode via `class` strategy

### Custom Components

#### Layout Components

| Composant | Responsabilité | Props clés |
|-----------|---------------|------------|
| `AppLayout.vue` | Structure 3 colonnes | — |
| `HeaderBar.vue` | Search + filters + theme | — |
| `UseCaseSidebar.vue` | Liste UC, stats, filtres | `useCases`, `activeFilters` |
| `NodePanel.vue` | Détails méthode sélectionnée | `node`, `onFocusHere` |
| `Breadcrumb.vue` | Chemin visualisé → sélectionné | `visualized`, `selected`, `path` |

#### Core Components

| Composant | Responsabilité | Props clés |
|-----------|---------------|------------|
| `SearchInput.vue` | Ctrl+K, fuzzy search | `onSelect`, `placeholder` |
| `GraphCanvas.vue` | Container Cytoscape | `graph`, `filters`, `onNodeSelect` |
| `FocusIndicator.vue` | Badge 📍 nœud visualisé | `node`, `onClick` |
| `ThemeToggle.vue` | Switch light/dark | `theme`, `onToggle` |

#### Graph Elements (Cytoscape Styles)

| Élément | Style | Encoding |
|---------|-------|----------|
| **Node** | Cercle, taille variable | `width/height = f(LOC)` |
| **Node color** | Couleur UC | `background-color = ucColor` |
| **Node selected** | Outline cyan | `border-width: 3px` |
| **Node visualized** | Glow effect | `box-shadow` ou overlay |
| **Node gray** | Non annoté | `background-color: gray` |
| **Edge** | Courbe bézier | `curve-style: bezier` |
| **Edge color** | UC source | `line-color = ucColor` |

### Component Implementation Strategy

**Principes :**
1. **Composition over inheritance** — Composables Vue pour la logique partagée
2. **Headless first** — Comportements via Headless UI, styles via Tailwind
3. **Props down, events up** — Communication parent-enfant standard
4. **Typed props** — TypeScript strict pour toutes les interfaces

**Composables partagés :**

| Composable | Responsabilité |
|------------|---------------|
| `useGraph()` | Données graphe, loading, error |
| `useNavigation()` | visualizedNode, selectedNode, actions |
| `useFilters()` | Filtres UC actifs |
| `useSearch()` | Fuzzy search, résultats |
| `useTheme()` | Dark/light toggle |

### Implementation Roadmap

**Phase 1 — Core (MVP bloquant)**

| Composant | Dépendance |
|-----------|------------|
| `AppLayout` | — |
| `GraphCanvas` | Cytoscape.js |
| `SearchInput` | Headless Combobox |
| `NodePanel` | — |
| `UseCaseSidebar` | Headless Listbox |

**Phase 2 — Navigation**

| Composant | Dépendance |
|-----------|------------|
| `Breadcrumb` | useNavigation |
| `FocusIndicator` | useNavigation |
| `HeaderBar` | SearchInput, ThemeToggle |

**Phase 3 — Polish**

| Composant | Dépendance |
|-----------|------------|
| `ThemeToggle` | useTheme |
| Animations/transitions | Headless Transition |
| Keyboard shortcuts | Global listeners |

## UX Consistency Patterns

### Feedback & Loading Patterns

| Situation | Pattern | Durée |
|-----------|---------|-------|
| **Chargement graphe initial** | Skeleton canvas + spinner centré | Jusqu'à chargement |
| **Recherche en cours** | Spinner dans SearchInput | < 100ms idéalement |
| **Filtrage UC** | Transition fade 150ms | Instantané perçu |
| **Erreur API** | Toast rouge bas-droite | Auto-dismiss 5s |
| **Succès action** | Toast vert bas-droite | Auto-dismiss 2s |
| **Action en cours** | Bouton disabled + spinner | Durée action |

**Toast design :**
- Position : bottom-right, stack vertical
- Icône + message court
- Bouton dismiss (×)
- Auto-dismiss configurable

### Selection & Interaction Patterns

**Actions sur nœuds :**

| Action | Effet |
|--------|-------|
| **Hover** | Révèle boutons expand `[↑]` `[↓]`, tooltip nom complet |
| **Clic simple** | Sélectionne → panel droit affiche détails |
| **Double-clic** | Visualise → devient l'ancrage 📍 |
| **Clic `[↑]`** | Toggle expand appelants (upstream) |
| **Clic `[↓]`** | Toggle expand appelés (downstream) |
| **Clic droit** | Menu contextuel |

**Expand/Collapse bidirectionnel :**

Chaque nœud peut révéler ses connexions dans les deux sens :

| Direction | Icône | Données |
|-----------|-------|---------|
| **Upstream (appelants)** | `[↑]` | Qui appelle cette méthode ? |
| **Downstream (appelés)** | `[↓]` | Quelles méthodes sont appelées ? |

Comportement :
- Boutons visibles au hover du nœud
- Toggle : clic = expand, re-clic = collapse
- Animation force-directed lors de l'expansion
- Badge indique le nombre de connexions cachées

**États visuels des nœuds :**

| État | Style Cytoscape |
|------|-----------------|
| **Default** | Couleur UC, taille = f(LOC) |
| **Hover** | `opacity: 1`, border légère, cursor pointer |
| **Sélectionné** | `border: 3px solid cyan`, outline glow |
| **Visualisé** | `box-shadow: 0 0 20px ucColor`, badge 📍 |
| **Multi-UC** | Dégradé ou segments multi-couleurs |
| **Non annoté** | `background: gray`, `opacity: 0.6` |
| **Filtré out** | `opacity: 0.15` (reste visible mais atténué) |

### Navigation Patterns

**Breadcrumb :**
```
📍 OrderService.validate() > PaymentGateway.charge() > EmailService.send()
    [visualisé]              [intermédiaire]           [sélectionné]
```
- Chaque élément cliquable → devient sélectionné
- Clic sur 📍 → sélectionne le visualisé
- Truncate au milieu si > 4 éléments

**Zoom & Pan :**

| Action | Input |
|--------|-------|
| Zoom in/out | Molette souris |
| Zoom buttons | `+` / `-` dans toolbar |
| Pan | Drag sur canvas vide |
| Fit to screen | Bouton "Fit" ou `F` |
| Center on visualized | Bouton "Center" ou `C` |

**Reset :**
- Bouton "Reset View" : recentre sur visualisé, zoom fit
- `Escape` : désélectionne, garde visualisé

### Keyboard Shortcuts

| Raccourci | Action | Contexte |
|-----------|--------|----------|
| `Shift` + `Shift` | Ouvre recherche | Global (IntelliJ style) |
| `Ctrl+K` / `Cmd+K` | Ouvre recherche | Global (alternatif) |
| `Escape` | Ferme recherche / désélectionne | Global |
| `Enter` | Confirme sélection | Dans recherche |
| `↑` / `↓` | Navigate résultats | Dans recherche |
| `Backspace` | Retour au nœud visualisé | Graphe focus |
| `F` | Fit to screen | Graphe focus |
| `C` | Center on visualized | Graphe focus |
| `1` - `9` | Toggle filtre UC 1-9 | Global |
| `0` | Clear tous les filtres | Global |
| `D` | Toggle dark/light | Global |
| `?` | Aide raccourcis | Global |

**Découvrabilité :**
- Tooltip sur hover des boutons montre le raccourci
- `?` ouvre modal aide avec liste complète

### Empty & Error States

| Situation | Titre | Message | Action |
|-----------|-------|---------|--------|
| **Pas de graphe** | "No graph loaded" | "Run `sg analyze` to generate the dependency graph" | Lien vers docs CLI |
| **0 use cases** | "No use cases found" | "Add @UseCase annotations to your entry points" | Lien vers docs annotations |
| **Recherche vide** | "No results" | "No methods matching '{query}'" | — |
| **Filtre = 0** | "Empty view" | "No methods belong to this use case" | Bouton "Clear filters" |
| **Erreur chargement** | "Failed to load" | "Could not connect to server" | Bouton "Retry" |

**Design empty states :**
- Centré dans la zone concernée
- Icône illustrative (optionnel)
- Texte explicatif concis
- CTA clair si action possible

### Context Menu (Clic droit)

| Option | Action |
|--------|--------|
| "Focus here" | Nœud devient visualisé |
| "Copy path" | Copie `package.Class.method()` |
| "Open in IDE" | Lien source fichier:ligne |
| "Filter to this UC" | Filtre sur les UC de ce nœud |
| "Expand upstream" | Expand tous les appelants |
| "Expand downstream" | Expand tous les appelés |

## Responsive Design & Accessibility

### Responsive Strategy

**Approche : Desktop-first, Desktop-only MVP**

services-graph est un outil compagnon de l'IDE, utilisé sur desktop multi-écran. Le responsive mobile n'est pas prioritaire pour le MVP.

| Device | Stratégie MVP |
|--------|---------------|
| **Desktop (> 1440px)** | ✅ Layout complet 3 colonnes |
| **Desktop compact (1024-1440px)** | ✅ Sidebar collapsible |
| **Tablet (768-1024px)** | ⚠️ Avertissement "Desktop recommended" |
| **Mobile (< 768px)** | ⚠️ Avertissement + layout minimal |

**Post-MVP :**
- Tablette : consultation read-only possible
- Mobile : hors scope (usage avec IDE impossible)

### Breakpoint Strategy

**Desktop-first breakpoints :**

```css
/* Layout complet */
@media (min-width: 1440px) {
  /* 3 colonnes : sidebar 240px | graph flex | panel 320px */
}

/* Layout compact */
@media (min-width: 1024px) and (max-width: 1439px) {
  /* Sidebar collapsible, panel overlay */
}

/* Non supporté (MVP) */
@media (max-width: 1023px) {
  /* Message "Desktop recommended" */
}
```

**Comportement < 1024px :**
- Banner fixe : "services-graph is optimized for desktop. Please use a larger screen."
- App fonctionnelle mais dégradée (graphe scrollable, panels empilés)

### Accessibility Strategy

**Niveau cible : WCAG 2.1 AA**

| Critère | Status | Implémentation |
|---------|--------|----------------|
| **Contraste** | ✅ | Palette vérifiée (4.5:1 min) |
| **Navigation clavier** | ✅ Critique | Tous les éléments focusables |
| **Focus visible** | ✅ | Outline cyan sur focus |
| **Labels ARIA** | ✅ | Via Headless UI |
| **Screen reader** | ⚠️ Limité | Graphe complexe, focus sur alternatives |

**Stratégie pour le graphe :**

Le graphe Cytoscape est visuellement complexe. Approche :
1. **Navigation clavier dans le graphe** : Tab entre nœuds, Enter pour sélectionner
2. **Panel textuel** : Toutes les infos disponibles en texte (panel droit)
3. **Liste alternative** : Vue liste des méthodes en plus du graphe (post-MVP)

**Focus management :**
- `Tab` : navigue entre zones (search → sidebar → graph → panel)
- Dans le graphe : flèches pour naviguer entre nœuds connectés
- `Escape` : retour au dernier élément focusé

### Testing Strategy

**Tests MVP :**

| Type | Outil | Fréquence |
|------|-------|-----------|
| **Contraste** | axe DevTools | À chaque changement couleur |
| **Clavier** | Manuel | Chaque composant |
| **Screen reader** | VoiceOver (Mac) | Smoke test |
| **Breakpoints** | Chrome DevTools | Layout changes |

**Checklist pré-release :**
- [ ] Tous les éléments interactifs focusables au clavier
- [ ] Focus visible sur chaque élément
- [ ] Pas de piège clavier (focus trap involontaire)
- [ ] Contraste AA sur tous les textes
- [ ] ARIA labels sur icônes sans texte
- [ ] Skip link vers contenu principal

### Implementation Guidelines

**HTML sémantique :**
```html
<main> <!-- Zone graphe -->
<aside> <!-- Sidebar UC -->
<aside> <!-- Panel détails -->
<nav> <!-- Breadcrumb -->
```

**Focus order :**
1. Skip link (hidden until focus)
2. Search input
3. Sidebar (UC list)
4. Graph canvas
5. Node panel
6. Footer controls

**ARIA pour le graphe :**
```html
<div role="application" aria-label="Dependency graph">
  <!-- Cytoscape canvas -->
</div>
```

**Keyboard dans Cytoscape :**
- Configurer `cy.on('keydown')` pour navigation
- Maintenir un "focused node" distinct du "selected node"
- Annoncer changements via `aria-live` region
