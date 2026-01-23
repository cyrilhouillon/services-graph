---
stepsCompleted: ['step-01-init', 'step-02-discovery', 'step-03-success', 'step-04-journeys', 'step-05-domain', 'step-06-innovation', 'step-07-project-type', 'step-08-scoping', 'step-09-functional', 'step-10-nonfunctional', 'step-11-polish']
inputDocuments: ['_bmad-output/analysis/brainstorming-session-2026-01-23.md']
workflowType: 'prd'
documentCounts:
  briefs: 0
  research: 0
  brainstorming: 1
  projectDocs: 0
classification:
  projectType: 'Developer Tool (CLI-first, multi-composant)'
  domain: 'Outillage développeur / Analyse statique bytecode'
  complexity: 'Moyenne-Haute'
  projectContext: 'greenfield'
  principles:
    - 'Zero-config first value'
    - 'Bytecode + mapping source'
    - 'CLI-first (Picocli + API programmatique)'
    - 'Build-agnostic (Maven + Gradle)'
    - 'Spring intégré, extensible par design'
    - 'JSON + abstraction GraphStore'
    - '2 modules Java + 1 projet web séparé'
  adrs:
    - id: 'ADR-001'
      decision: 'Bytecode + mapping source obligatoire'
    - id: 'ADR-002'
      decision: 'services-graph-core (analyse+CLI) + services-graph-plugins (Maven/Gradle) + Web séparé'
    - id: 'ADR-003'
      decision: 'JSON + abstraction GraphStore'
    - id: 'ADR-004'
      decision: 'Spring intégré, extensible par design (pas de plugin system)'
    - id: 'ADR-005'
      decision: 'Picocli + API programmatique'
---

# Product Requirements Document - services-graph

**Author:** Cyril
**Date:** 2026-01-23
**Status:** Draft

## Executive Summary

**services-graph** est un outil de navigation fonctionnelle pour développeurs Java travaillant sur des systèmes legacy en architecture en couches.

**Problème :** Les développeurs perdent du temps à comprendre les impacts de leurs changements dans des codebases complexes. Les outils existants (Structure101, Sonargraph) sont trop génériques et produisent une surcharge informationnelle inaccessible.

**Solution :** Une "carte" plutôt qu'un "GPS" — un outil qui permet de :
- Visualiser les dépendances entre use cases métier
- Annoter le code avec des contextes fonctionnels (`@UseCase`)
- Identifier les couplages non désirés entre domaines
- Découvrir les effets de bord (output points) de chaque use case

**Différenciant clé :** Curation fonctionnelle — afficher ce qui compte pour un use case donné, pas tout. Pont entre réalité technique et modèles mentaux fonctionnels.

**Cible :** Développeurs Java seniors, usage quotidien avant chaque refactoring ou nouvelle feature.

**Contraintes :** Développeur solo, 1-2h/jour. MVP ultra-focalisé avec décommissionnement facile si l'approche ne fonctionne pas.

## Success Criteria

### User Success

**Moment "aha!" définitif :**
> Le développeur visualise la ou les classes créant un couplage non désiré entre deux contextes qu'il pensait séparés.

**Métriques utilisateur :**

| Critère | Cible |
|---------|-------|
| Time-to-first-value | ≤ 30 minutes (génération → annotation → exploration) |
| Fréquence d'usage | Avant chaque refactoring ou nouvelle feature |
| Workflow supporté | Cycle itératif : générer → annoter → regénérer → explorer |

**Scénarios de succès utilisateur :**
1. Comprendre où intervenir pour implémenter une feature
2. Identifier les impacts d'un refactoring avant de commencer
3. Documenter un domaine fonctionnel via annotations progressives
4. Valider la séparation effective de contextes métier

### Business Success

| Horizon | Critère de succès |
|---------|-------------------|
| **3 mois** | Adoption par l'équipe pilote, feedback positif |
| **6 mois** | Adoption par plusieurs équipes de la société |
| **12 mois** | Décision open-source ou produit basée sur retours internes |

**Indicateurs clés :**
- Nombre d'équipes utilisatrices actives
- Fréquence d'utilisation par développeur
- Réduction perçue du temps de compréhension du code

### Technical Success

| Critère | Cible |
|---------|-------|
| **Codebase supportée** | ~10K classes, 1M LOC |
| **Performance** | Analyse complète < 5 min, incrémentale < 30 sec |
| **Fiabilité** | Faux positifs tolérables (documentation vérifiable manuellement) |
| **Intégration** | Standalone MVP, intégrations tierces post-MVP |

### Measurable Outcomes

- [ ] Un développeur obtient sa première carte utile en ≤ 30 min
- [ ] Le cycle annoter → regénérer → explorer prend < 2 min
- [ ] 80% des couplages détectés sont confirmés pertinents par les devs
- [ ] Adoption par ≥ 3 équipes internes à 6 mois

## Product Scope

### MVP (Phase 1)

**Parcours supportés :**
- ✅ Marc — refactoring (visualiser couplage, annoter, comprendre)
- ✅ Léa — onboarding (explorer use cases)
- ⚠️ Léa — impact analysis (version simplifiée)

| Composant | MVP strict |
|-----------|------------|
| **Core** | Analyse bytecode Java 8+, détection entry/output points, `@UseCase` annotation |
| **CLI** | `sg analyze`, `sg serve` |
| **Plugin** | Maven uniquement |
| **UI** | Vue graphe basique, filtre par use case, liste non-annotés |

**Délibérément exclu du MVP :**
- Plugin Gradle
- `@Context` (annotations de branches)
- Analyse d'impact inversée complète
- Calques superposables
- Export multi-formats

### Phase 2 (Growth)

- Plugin Gradle
- `@Context` annotations de branches
- UI enrichie : calques, filtres avancés
- Analyse d'impact inversée complète
- Export DOT/GraphML/PNG
- Analyse incrémentale (performance)

### Phase 3 (Vision)

- Intégration IDE (IntelliJ)
- Propagation descendante contextes
- Détection auto read/write
- Catégorisation sémantique
- Intégrations tierces (Sonar, Confluence, Slack)
- Patterns asynchrones (events, queues)

## User Journeys

### Parcours 1 — Marc et le refactoring risqué

> **Marc**, développeur senior, doit implémenter une nouvelle feature dans un codebase legacy.

| Phase | Narration |
|-------|-----------|
| **Scène d'ouverture** | Marc se perd dans du code spaghetti. Il ne sait pas comment modifier un comportement sans créer de régressions dans d'autres use cases. L'angoisse du "qu'est-ce que je vais casser ?" |
| **Action montante** | Il lance services-graph et visualise le code. Il découvre que plusieurs use cases se recoupent au niveau d'un même service — une série de `if` qui appellent chacun d'autres services selon le contexte. |
| **Climax** | Il enrichit ces conditions avec des annotations de contexte (`@Context`). La visualisation révèle les dépendances fonctionnelles réelles — il voit enfin clairement ce qui appartient à quoi. |
| **Résolution** | Fort de cette compréhension, il découpe sa méthode et la splitte en plusieurs classes. Les use cases redeviennent indépendants. Il implémente sa feature sans risque de régression. |

### Parcours 2 — Léa et l'onboarding accéléré

> **Léa**, développeuse confirmée, rejoint l'équipe. Premier jour sur un codebase de 1M de lignes.

| Phase | Narration |
|-------|-----------|
| **Scène d'ouverture** | Léa arrive face à un monolithe legacy. Sans contexte, elle est perdue — où commencer ? Quelles sont les frontières fonctionnelles ? |
| **Action montante** | Elle ouvre services-graph et explore les use cases annotés. Elle navigue visuellement entre les domaines fonctionnels. |
| **Climax** | En quelques clics, elle identifie quels use cases sont fortement couplés, lesquels sont indépendants, et quels effets de bord chaque use case déclenche. |
| **Résolution** | En moins d'une journée, Léa a une carte mentale du système. Elle peut contribuer sans demander "c'est quoi ce service ?" toutes les 5 minutes. |

### Parcours 3 — Léa et l'annotation manquante

> **Léa** doit modifier une classe et veut connaître l'impact avant de toucher au code.

| Phase | Narration |
|-------|-----------|
| **Scène d'ouverture** | Léa doit modifier une classe. Question critique : "Quels use cases vais-je impacter ?" |
| **Action montante** | Elle lance services-graph en mode "impact analysis" sur sa classe cible. L'outil remonte les appelants jusqu'aux entry points. |
| **Climax** | Elle découvre deux impacts : le use case `CommandeFrance` (annoté, attendu) et une méthode dans `CommandeMonacoApi` — non annotée, donc invisible jusqu'ici. Un use case oublié ! |
| **Résolution** | Léa crée une nouvelle annotation `@UseCase("CommandeMonaco")` et la positionne sur cette classe. Elle regénère — la documentation est à jour, le use case Monaco est maintenant visible pour toute l'équipe. |

### Journey Requirements Summary

| Capability | Parcours source |
|------------|-----------------|
| Visualisation call graph par service | 1, 2 |
| Détection recoupements use cases | 1, 2 |
| Annotations de contexte (branches conditionnelles) | 1, 3 |
| Filtrage/navigation par contexte | 1, 2 |
| Vue macro use cases + indicateurs de couplage | 2 |
| Traçabilité use case → effets de bord | 2 |
| Analyse d'impact inversée (classe → entry points) | 3 |
| Détection entry points non annotés | 3 |
| Workflow enrichissement progressif des annotations | 3 |

## Innovation & Competitive Landscape

### Innovation principale : Curation fonctionnelle

Les outils existants (jQAssistant, Structure101, Sonargraph) adoptent une approche générique qui produit une surcharge informationnelle inaccessible au développeur lambda.

**services-graph** innove par :
- **Scope ciblé** : architectures en couches uniquement (pas de prétention à l'universalité)
- **Pont technique ↔ fonctionnel** : les annotations couplent le code aux concepts métier
- **Curation** : afficher ce qui compte pour un use case donné, pas tout
- **Accessibilité** : conçu pour le dev senior, pas pour l'architecte outillé

### Competitive Landscape

| Catégorie | Exemples | Limite |
|-----------|----------|--------|
| Analyseurs génériques | Structure101, Sonargraph, Lattix | Trop technique, overwhelming |
| Outils qualité | SonarQube, jQAssistant | Focus qualité, pas navigation fonctionnelle |
| IDE features | IntelliJ dependency analysis | Scope limité, pas de vue macro |

**Positionnement :** Outil de navigation fonctionnelle pour développeurs, pas outil d'architecture pour architectes.

### Validation & Risk Mitigation

| Approche | Description |
|----------|-------------|
| **Dogfooding immédiat** | Test sur codebase réelle quotidienne |
| **Feedback loop** | Itération rapide basée sur l'usage personnel |
| **Décommissionnement facile** | Architecture simple, pas de dette, pas de lock-in |

| Risque | Mitigation |
|--------|------------|
| Performance analyse | MVP sur codebase réelle dès le début — pivoter si trop lent |
| Clarté UI | UI minimale, itérer sur feedback personnel |
| Annotations trop lourdes | Zero-config first value + enrichissement progressif |
| Temps limité (1-2h/jour) | Scope MVP ultra-réduit, "good enough" first |

## Technical Architecture

### Composants

| Module | Responsabilité | Technologie |
|--------|----------------|-------------|
| `services-graph-core` | Analyse bytecode, modèle de graphe, API programmatique | Java, ASM/ByteBuddy |
| `services-graph-plugins` | Intégration build tools | Maven Plugin API (MVP), Gradle (post-MVP) |
| `services-graph-cli` | Interface ligne de commande | Picocli |
| `services-graph-web` | UI de visualisation | À définir (critère : performance graphes) |

### Platform Matrix

| Critère | Valeur |
|---------|--------|
| **Langage cible analyse** | Java (bytecode JVM, Java 8+ / bytecode 52+) |
| **JDK exécution** | JDK 17+ recommandé |
| **Build tools** | Maven 3.x (MVP), Gradle 7+ (post-MVP) |
| **OS** | Cross-platform (JVM) |

### Installation Methods

| Méthode | Description |
|---------|-------------|
| **Maven** | Plugin déclaré dans `pom.xml` |
| **CLI standalone** | JAR exécutable ou distribution zip |
| **UI** | Serveur local lancé via CLI (`sg serve`) |

### API Surface

| API | Usage | Public |
|-----|-------|--------|
| **Core Analysis API** | Utilisée par CLI et plugins | Interne (MVP) |
| **Graph Model API** | Lecture/écriture du modèle de graphe | Interne (MVP) |
| **CLI Commands** | `sg analyze`, `sg serve` | Public |
| **Plugin Goals** | `services-graph:analyze` | Public |

### Visual Design Requirements

| Critère | Exigence |
|---------|----------|
| **Style** | Minimaliste, sobre |
| **UX** | Fluide à la manipulation |
| **Architecture** | Backend calculs lourds, frontend affichage uniquement |
| **Framework/Lib graphes** | À définir par architectes |

### Documentation Strategy

| Type | Contenu | MVP |
|------|---------|-----|
| **README** | Quick start, installation, usage basique | ✓ |
| **Manuel CLI** | Référence complète des commandes | ✓ |
| **JavaDoc** | API programmatique | Post-MVP |

## Functional Requirements

### Analyse de Code

- **FR1:** Le système peut analyser le bytecode Java 8+ d'un projet Maven
- **FR2:** Le système peut construire le call graph statique à partir du bytecode analysé
- **FR3:** Le système peut détecter automatiquement les entry points candidats (contrôleurs REST, endpoints SOAP, listeners...)
- **FR4:** Le système peut mapper chaque élément du bytecode vers sa ligne source correspondante
- **FR5:** Le système peut détecter les injections Spring (beans, autowired) pour enrichir le call graph

### Gestion des Annotations

- **FR6:** Le développeur peut annoter un entry point avec `@UseCase("nom")` directement dans le code source
- **FR7:** Le système peut lire les annotations `@UseCase` présentes dans le bytecode
- **FR8:** Le système peut associer chaque entry point annoté à son use case déclaré
- **FR9:** Les annotations ne créent aucune dépendance runtime dans le projet cible

### Navigation et Visualisation

- **FR10:** Le développeur peut visualiser le graphe de dépendances dans une interface web
- **FR11:** Le développeur peut filtrer le graphe par use case
- **FR12:** Le développeur peut voir la liste de tous les use cases annotés
- **FR13:** Le développeur peut voir les indicateurs de couplage entre use cases
- **FR14:** Le développeur peut naviguer du graphe vers le code source (lien fichier:ligne)
- **FR15:** Le développeur peut voir la liste des entry points non annotés (todo list)

### Analyse d'Impact

- **FR16:** Le développeur peut sélectionner un use case et voir toutes ses dépendances descendantes
- **FR17:** Le développeur peut identifier les classes/services partagés entre plusieurs use cases

### Gestion des Output Points

- **FR18:** Le système peut détecter les output points (appels vers des dépendances externes)
- **FR19:** Le développeur peut configurer quels packages sont éligibles comme output points
- **FR20:** Le développeur peut configurer quels packages sont exclus des output points
- **FR21:** Le développeur peut voir la liste de tous les output points pour un use case donné
- **FR22:** Le développeur peut voir quels use cases déclenchent un output point spécifique

### Intégration Build

- **FR23:** Le développeur peut lancer l'analyse via un plugin Maven (`mvn services-graph:analyze`)
- **FR24:** Le développeur peut lancer l'analyse via CLI (`sg analyze`)
- **FR25:** Le développeur peut démarrer le serveur UI via CLI (`sg serve`)

### Persistance et Configuration

- **FR26:** Le système peut persister le graphe analysé au format JSON
- **FR27:** Le développeur peut configurer les packages à analyser
- **FR28:** Le développeur peut configurer les patterns de détection des entry points

## Non-Functional Requirements

### Performance

| Critère | Cible | Type |
|---------|-------|------|
| **Analyse complète** | < 5 min pour ~10K classes / 1M LOC | Aspirationnel |
| **Analyse incrémentale** | < 30 sec | Aspirationnel |
| **Cycle annoter → regénérer → explorer** | < 2 min | Aspirationnel |

**Architecture UI :**
- Le backend effectue tous les calculs lourds (filtrage, agrégation, traversée de graphe)
- Le frontend reçoit uniquement les données nécessaires à l'affichage immédiat
- Pagination/lazy loading pour les grands graphes
- Pas de calculs complexes côté client

### Maintenabilité

**Qualité de code :**
- Tests unitaires obligatoires pour le code métier
- Classes et méthodes concises, bien nommées
- Traitements fonctionnels purs au maximum
- Effets de bord isolés et maîtrisés
- Complexité graphe déléguée à des librairies spécialisées

**Principes :**
- KISS — simplicité avant optimisation
- Code lisible par un développeur solo dans 6 mois
- Documentation inline pour les algorithmes non triviaux

### Fiabilité

| Critère | Cible |
|---------|-------|
| **Tolérance aux erreurs** | Faux positifs tolérables (documentation vérifiable manuellement) |
| **Stabilité** | L'outil ne doit pas crasher sur des codebases malformées |
| **Graceful degradation** | Si un fichier échoue, continuer l'analyse des autres |

### Compatibilité

| Critère | Cible |
|---------|-------|
| **Bytecode cible** | Java 8+ (bytecode version 52+) |
| **JDK exécution** | JDK 17+ recommandé |
| **Build tools** | Maven 3.x (MVP), Gradle 7+ (post-MVP) |
| **OS** | Cross-platform (JVM) |
| **Navigateurs UI** | Navigateurs modernes (Chrome, Firefox, Edge) |
