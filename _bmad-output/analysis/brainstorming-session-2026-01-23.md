---
stepsCompleted: [1, 2, 3]
inputDocuments: []
session_topic: 'Gestion de la complexité dans les systèmes legacy multi-services'
session_goals: 'Challenge de l''approche proposée, exploration de solutions existantes/nouvelles, affinage vision produit'
selected_approach: 'AI-Recommended Techniques'
techniques_used: ['Assumption Reversal', 'Reverse Brainstorming', 'Cross-Pollination']
ideas_generated: 14
context_file: ''
---

# Brainstorming Session Results

**Facilitator:** Cyril
**Date:** 2026-01-23

## Session Overview

**Topic:** Gestion de la complexité dans les systèmes legacy multi-services - outillage pour comprendre les dépendances, use cases et effets de bord

**Goals:**
- Challenge adversarial de l'hypothèse centrale (annotation domaines + call graphs + doc auto)
- Exploration de solutions existantes (outils, patterns, approches)
- Génération d'idées alternatives ou complémentaires
- Affinage de la vision stratégique produit

### Hypothèse Centrale Initiale

> En annotant les points d'entrée par domaine fonctionnel, on peut identifier pour chaque service :
> - Dans quels use cases il est utilisé
> - Quels effets de bord il est susceptible de créer
>
> Via documentation automatique des méthodes et exploration des call graphs.

---

## Phase 1 : Assumption Reversal — Déconstruction

### Insights générés

**[Insight #1] : Auto-diagnostic qualité des annotations**
- Le système détecte les points d'entrée orphelins, contextes qui se recoupent anormalement, contextes fragmentés
- Transforme le problème d'adoption en feature de valeur — la "todo list" générée devient un livrable utile

**[Insight #2] : Valeur de l'effort d'annotation**
- L'annotation manuelle force le développeur à explorer et expérimenter la codebase
- La friction est une feature, pas un bug — le processus EST le produit

**[Insight #3] : Détection automatique read/write**
- Inférer automatiquement si un point d'entrée est lecture seule, écriture, ou mixte
- Métadonnée technique gratuite qui enrichit le graphe sans effort utilisateur

**[Insight #4] : Ontologie d'annotations hiérarchique**
- Plusieurs niveaux d'annotation possibles : use case, bounded context, domaine
- Vision ontologique avec héritage plutôt que système plat

**[Insight #5] : Détection structurelle du décalage**
- Détection des dérives annotation/réalité par analyse structurelle (pas temporelle)
- La structure EST la source de vérité

**[Insight #6] : Scope MVP = analyse statique**
- Focus initial sur le call graph statique
- Patterns asynchrones, états partagés = extensions futures

**[Insight #7] : Carte, pas GPS**
- L'outil est une carte (visibilité, orientation) pas un GPS (instructions)
- Positionnement : outil d'empowerment, pas d'automatisation

**[Insight #8] : Quatre jobs-to-be-done identifiés**
1. Documenter techniquement
2. Confronter réalité technique vs modèles mentaux fonctionnels (différenciant)
3. Refactorer en connaissance de cause
4. Décisions d'architecture éclairées

---

## Phase 2 : Reverse Brainstorming — Modes d'échec

### Échecs identifiés et inversions

| # | Mode d'échec | Inversion (condition de succès) |
|---|--------------|--------------------------------|
| 1 | Friction technique (lib externe pour annotations) | Annotations légères, zero dépendance |
| 2 | Pas de point de départ (impossible de lister les entry points) | Détection auto des entry points candidats |
| 3 | Noyade informationnelle (tout afficher d'un coup) | Visualisation progressive, filtres, zoom sémantique |
| 4 | Obsolescence (pas d'intégration CI) | Plugin Maven/Gradle dès le MVP, CI-first |
| 5 | Performance prohibitive (analyse trop lente) | Analyse incrémentale, budget temps garanti |
| 6 | One-size-fits-none (config unique) | Scopes configurables par module/équipe/domaine |

---

## Phase 3 : Cross-Pollination — Transferts externes

### Domaine : Observabilité (APM, OpenTelemetry)

**[Insight #9] : Annotation des arêtes, pas seulement des nœuds**
- Annoter les appels conditionnels avec leur contexte métier
- Exemple : `CommandeFranceService.acheter#TvaNonApplicable -> TaxeService.exhonererTva`
- Le POURQUOI de l'appel devient explicite

**[Insight #10] : Propagation descendante du contexte**
- Les annotations de contexte se propagent automatiquement vers le bas du call graph
- Un service "feuille" hérite du contexte de ses appelants
- Répond à : "dans quels contextes métier ce service technique est-il sollicité ?"

**[Insight #11] : Requêtabilité par contexte**
- Filtrer/afficher le graphe par contexte annoté
- "Montre-moi tout ce qui touche à #TvaNonApplicable"
- Post-MVP mais priorité haute

### Domaine : Supply Chain / Traçabilité

**[Insight #12] : Catégorisation sémantique des appels**
- Différencier : appel service / construction objet / getter / setter
- Réduit massivement le bruit du call graph
- La sémantique de l'appel compte autant que l'appel lui-même

**[Insight #13] : Convention over configuration (style ArchUnit)**
- Détection paramétrable (properties ou DSL) avec defaults sensés
- Defaults : `get*/set*` = accesseurs, `new` = init, `*Service/*Repository/*Impl` = services
- Fonctionne out-of-the-box, s'adapte aux conventions spécifiques

### Domaine : Cartographie / SIG

**[Insight #14] : Visualisation par calques (layers)**
- Chaque dimension d'annotation = layer superposable
- Layers : Use Cases, Read/Write, Contextes, Bruit (getters/setters)
- L'utilisateur compose sa vue selon sa question du moment

---

## Synthèse : Vision Produit Affinée

### Positionnement clarifié

**"Une carte pour naviguer dans la complexité legacy — pas un GPS qui dicte quoi faire."**

L'outil donne de la visibilité pour :
- Documenter techniquement
- Confronter la réalité technique aux modèles mentaux fonctionnels
- Refactorer en connaissance de cause
- Prendre des décisions d'architecture éclairées

### Architecture conceptuelle enrichie

```
┌─────────────────────────────────────────────────────────────┐
│                    ANNOTATIONS                              │
├─────────────────────────────────────────────────────────────┤
│  @UseCase("Commande")           → Points d'entrée           │
│  #TvaNonApplicable              → Contexte d'appel (arêtes) │
│  Auto-détection read/write      → Métadonnées gratuites     │
│  Catégorisation sémantique      → Service/Getter/Init       │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│                    ANALYSE                                  │
├─────────────────────────────────────────────────────────────┤
│  Call graph statique (MVP)                                  │
│  Propagation descendante des contextes                      │
│  Détection structurelle des incohérences                    │
│  Analyse incrémentale (performance)                         │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│                    VISUALISATION                            │
├─────────────────────────────────────────────────────────────┤
│  Calques superposables (use cases, read/write, contextes)   │
│  Zoom sémantique (domaine → service → méthode)              │
│  Filtres par contexte, requêtabilité                        │
│  Todo list des points d'entrée non annotés                  │
└─────────────────────────────────────────────────────────────┘
```

### Conditions de succès (inversions des échecs)

| Principe | Implémentation |
|----------|----------------|
| Zero friction | Annotations légères, pas de dépendance externe |
| Onboarding immédiat | Détection auto des entry points candidats |
| Signal vs bruit | Catégorisation sémantique, filtres, calques |
| Toujours frais | Plugin CI (Maven/Gradle), analyse incrémentale |
| Flexible | Scopes configurables, convention over config |

### Roadmap suggérée

**MVP**
- Analyse statique du call graph
- Annotations légères des points d'entrée (@UseCase)
- Détection auto des entry points candidats
- Visualisation basique avec filtres
- Plugin Maven/Gradle pour CI
- Convention over config (defaults sensés)

**V1.1**
- Annotation des arêtes (contextes d'appel)
- Propagation descendante des contextes
- Catégorisation sémantique (service/getter/init)
- Détection incohérences d'annotation

**V1.2**
- Visualisation par calques
- Requêtabilité par contexte
- Détection auto read/write
- DSL de configuration avancé

**Futur**
- Patterns asynchrones (events, queues)
- États partagés (tables, caches)
- Dépendances runtime

---

## Métriques de session

- **Techniques utilisées :** 3 (Assumption Reversal, Reverse Brainstorming, Cross-Pollination)
- **Insights générés :** 14
- **Modes d'échec identifiés :** 6
- **Domaines externes explorés :** 3 (Observabilité, Supply Chain, Cartographie)

