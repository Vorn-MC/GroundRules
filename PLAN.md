# Ground Rules — plan de conception

> Statut : proposition, aucun code écrit.
> Date : 2026-12-13.
> Cible : Minecraft Java **26.x**, Fabric + NeoForge + Forge.
> Nom de travail : **Ground Rules** (ex-`BetterStructsPlacement`) — « les règles du
> terrain » pour le placement des structures.

## 1. Objectif

Mieux contrôler le placement des structures générées, sans remplacer le système de
worldgen de Minecraft :

1. **Distance minimale** entre structures, y compris entre structures de *sets* différents.
2. **Terrains plats** pour les structures de surface (pas de village à flanc de falaise).
3. **Pas de taille dans les montagnes** : refuser les sites trop pentus, ou désactiver
   l'adaptation de terrain (`beard`) qui creuse la montagne.
4. Le tout **configurable**, compatible avec les structures vanilla, les datapacks et les
   mods de worldgen, et **sans casser** les structures indispensables (strongholds, etc.).

Le mod est **serveur d'abord** : aucune fonctionnalité client n'est nécessaire pour le MVP.
Il s'installe sur un serveur dédié, ou dans le client pour le solo (le serveur intégré
exécute la même logique).

## 2. Périmètre des versions

J'interprète « depuis la version 26 » comme le nouveau versionnage annuel de Minecraft
Java. Au 2026-12-13, les versions *release* sont :

| Version | Date | Statut |
|---|---|---|
| 26.1 | 2026-03-24 | release |
| 26.1.1 | 2026-04-01 | release (patch) |
| 26.1.2 | 2026-04-09 | release (patch) |
| 26.2 | 2026-06-16 | release |
| 26.3 | 2026-09-15 | release |
| 26.4 | 2026-12-08 | release (dernière stable) |

`26.4.1-rc-1` existe mais n'est pas une release : hors périmètre pour l'instant.
Les versions antérieures à 26.1 (1.21.x et avant) sont explicitement hors périmètre :
elles demandent une autre couche de compatibilité (mappings, obfuscation, API de worldgen
différente) et seront traitées dans un second temps.

**Chargeurs supportés :**

| Chargeur | Version 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 | 26.4 |
|---|---|---|---|---|---|---|
| Fabric Loader | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 |
| Fabric API | 0.145.1+26.1 | 0.145.4+26.1.1 | 0.155.4+26.1.2 | 0.161.1+26.2 | 0.169.0+26.3 | 0.169.3+26.4 |
| NeoForge | 26.1.0.19-beta | 26.1.1.15-beta | 26.1.2.130 | 26.2.0.95 | 26.3.0.119 | 26.4.0.25-beta |
| Forge | 62.0.9 | 63.0.2 | 64.1.6 | 65.1.8 | 66.1.11 | 67.0.4 |
| Java | 25 | 25 | 25 | 25 | 25 | 25 |

Notes :
- **Java 25 obligatoire** : les jars 26.x sont compilés en class file 69 (Java 25).
- NeoForge 26.1, 26.1.1 et 26.4 ne sont disponibles qu'en **beta**. On peut livrer des
  builds « beta support » mais il faut le dire clairement dans les métadonnées.
- Forge 26.x existe bien (ForgeGradle 7 / ForgeDev), donc le support Forge n'est pas un
  problème de disponibilité, seulement d'outillage.

## 3. Pourquoi un mod et pas seulement un datapack

Un datapack peut déjà :
- changer `spacing` / `separation` d'un structure set ;
- ajouter un `exclusion_zone` avec un tag de structure sets pour espacer deux sets ;
- changer `terrain_adaptation` dans la définition d'une structure.

Mais un datapack **ne peut pas** :
- mesurer le terrain réel ou prédit autour d'un candidat ;
- refuser un candidat parce que la pente dépasse un seuil ;
- vérifier la distance par rapport aux structures réellement générées ;
- exposer des commandes de diagnostic ou une configuration par monde.

Le mod est donc nécessaire pour les points 2 et 3. Il **compose** avec les datapacks :
il n'enlève jamais une structure que le datapack a déjà refusée, il ne fait qu'ajouter des
refus.

## 4. Fonctionnalités

### 4.1 Distance minimale

Deux niveaux :

- **Filtre précoce, en chunks** : avant qu'un structure set ne choisisse son chunk, on
  regarde si un autre set a un chunk *potentiel* dans un rayon donné. C'est le même
  mécanisme que `exclusion_zone` vanilla, mais appliqué globalement et avec une priorité
  déterministe pour éviter que deux structures se rejettent mutuellement.
- **Vérification tardive, en blocs** (optionnelle) : au moment où la structure va
  réellement poser ses blocs, on compare sa bounding box aux structures déjà placées et
  on annule si l'écart est inférieur au seuil. Ce contrôle est exact mais plus coûteux ;
  il sert de filet de sécurité.

### 4.2 Terrains plats

Pour les structures classées « surface » :

- échantillonnage d'une grille de hauteurs autour du chunk candidat (rayon et pas
  configurables) ;
- calcul de deux métriques : **relief** (`max - min`) et **pente maximale** entre
  échantillons adjacents ;
- refus si l'une des deux dépasse le seuil.

L'échantillonnage précoce utilise les hauteurs **prédites** par le bruit
(`ChunkGenerator#getFirstOccupiedHeight` avec `WORLD_SURFACE_WG`), ce qui est déterministe
et disponible avant la génération des blocs. La vérification tardive, optionnelle, utilise
le terrain **réel** (`WorldGenLevel#getHeight`).

### 4.3 Pas de taille dans les montagnes

Trois leviers, du plus simple au plus agressif :

1. **Refus des sites pentus** (par défaut) : si le relief ou la pente dépasse le seuil, la
   structure n'est pas placée. C'est le comportement recommandé : on ne touche pas à
   l'adaptation de terrain vanilla, on évite simplement les mauvais sites.
2. **Adaptation de terrain forcée à `NONE`** (option) : la structure ne creuse plus et ne
   remblaie plus. Elle peut alors flotter ou être enterrée ; à réserver aux structures
   dont on maîtrise le dessin.
3. **Refus des structures dont l'adaptation est `BEARD_THIN` / `BEARD_BOX` sur un site
   trop pentu** : c'est déjà couvert par le point 1, mais peut être rendu explicite par
   une règle `reject_beard_on_slope`.

### 4.4 Classification des structures

Le mod ne peut pas deviner parfaitement ce qu'est une structure moddée. Il fournit :

- des **tags de datapack** par défaut pour le vanilla :
  `#groundrules:surface`, `#groundrules:aquatic`, `#groundrules:underground`, `#groundrules:nether`, `#groundrules:end`,
  `#groundrules:exempt` ;
- une **heuristique de secours** pour les structures non taguées :
  - `BURY` / `ENCAPSULATE` → souterrain ;
  - `UNDERGROUND_DECORATION` → souterrain ;
  - `BEARD_THIN` / `BEARD_BOX` → surface ;
  - sinon → générique (distance seulement, pas de test de platitude) ;
- des **motifs** dans la config (`minecraft:abandoned_camp_*`, `*:village_*`) pour couvrir
  les variantes et les structures moddées sans écrire 50 entrées.

Les tags par défaut couvrent notamment les **abandoned camps** ajoutés en 26.3
(`minecraft:abandoned_camp_*`), les villages, les temples, les outposts, les ruines
océaniques, les structures du Nether, etc. (voir annexe B).

### 4.5 Commandes

Toutes côté serveur, permission niveau 2 (niveau 3 pour `reload`) :

| Commande | Rôle |
|---|---|
| `/groundrules status` | état, version, nombre de règles, compteurs de refus |
| `/groundrules reload` | recharge la config et les tags, sans redémarrer |
| `/groundrules list [filtre]` | liste les structures et leur règle effective |
| `/groundrules why <x> <z>` | explique la décision pour le chunk contenant la position |
| `/groundrules audit <rayon>` | scanne les chunks déjà générés et signale les violations |
| `/groundrules preset <light\|balanced\|strict>` | écrit un preset de config |
| `/groundrules debug <on\|off>` | journalisation détaillée, limitée en débit |
| `/groundrules tags` | affiche la classification effective |

Alias court : `/gr` (par exemple `/gr why`, `/gr audit`). `/groundrules why` est l'outil de
réglage principal : il doit afficher les candidats, les conflits de distance, la priorité,
les métriques de relief/pente et la raison du refus.

## 5. Architecture technique

### 5.1 Vue d'ensemble

```
┌──────────────────────────────────────────────────────────────┐
│                       common (Java pur)                      │
│  règles, résolution de config, métriques, tags, commandes,   │
│  index des registries, cache de hauteurs, adaptateurs        │
└──────────────────────────────┬───────────────────────────────┘
                               │
        ┌──────────────────────┼──────────────────────┐
        │                      │                      │
   fabric module          neoforge module        forge module
   Loom + mixins          MDG + mixins           FG7 + mixins
        │                      │                      │
        └──────────────────────┴──────────────────────┘
                               │
                    ┌──────────┴───────────┐
                    │  mixins (par version)│
                    │  isStructureChunk    │
                    │  findValidGeneration │
                    │  placeInChunk        │
                    │  terrainAdaptation   │
                    └──────────────────────┘
```

Le module `common` n'importe **aucune** classe de chargeur. Chaque module de chargeur
fournit :

- le point d'entrée (`ModInitializer`, `@Mod`) ;
- le chemin de config ;
- l'enregistrement des commandes ;
- le hook de cycle de vie serveur pour construire l'index des registries ;
- la déclaration du fichier de mixins : `"mixins"` dans `fabric.mod.json`, attribut
  `MixinConfigs` du manifest pour Forge/NeoForge (à vérifier sur 26.4).

### 5.2 Points d'injection (mixins)

Les signatures utiles ont été vérifiées dans les jars serveur 26.1 → 26.4.

| Point d'injection | 26.1 / 26.2 | 26.3 / 26.4 |
|---|---|---|
| Placement | `StructurePlacement` est une **classe abstraite** ; `isStructureChunk(ChunkGeneratorStructureState,int,int)` | `StructurePlacement` est une **interface** ; l'implémentation est dans `AbstractSpreadingStructurePlacement#isStructureChunk` |
| Platitude | `Structure#findValidGenerationPoint(GenerationContext)` | idem |
| Adaptation | `Structure#terrainAdaptation()` | idem |
| Placement tardif | `StructureStart#placeInChunk(WorldGenLevel, StructureManager, ChunkGenerator, RandomSource, BoundingBox, ChunkPos)` | idem |
| Starts voisins | `StructureManager#startsForStructure(SectionPos, Structure)` et `(ChunkPos, Predicate)` | `StructureManager#startsForStructure(int, int, Structure)` et `(int, int, Predicate)` |
| Création de start | pas de hook public dédié | `StructureSet#tryGenerateStartInChunk(...)` (26.4 seulement) |

Conséquences :

- **Ne pas** cibler `StructureSet#tryGenerateStartInChunk` : il n'existe qu'en 26.4.
- **Ne pas** cibler `StructureManager#startsForStructure` avec une seule signature : elle
  change en 26.3. Passer par un adaptateur versionné.
- `Structure#findValidGenerationPoint` et `StructureStart#placeInChunk` sont stables sur
  toute la plage 26.x : ce sont les deux hooks centraux.
- `StructurePlacement#isStructureChunk` a le même nom et la même signature partout, mais
  son **propriétaire** change. On utilise deux classes de mixin sélectionnées par
  Stonecutter :
  - `//? if <26.3` → `@Mixin(StructurePlacement.class)`
  - `//? if >=26.3` → `@Mixin(AbstractSpreadingStructurePlacement.class)`

Pour la platitude, on injecte juste **avant l'appel à `findGenerationPoint`** dans
`findValidGenerationPoint`, après les vérifications de biome : on ne paie pas
l'échantillonnage sur un candidat déjà invalide. En 26.4, aucune structure vanilla ne
surcharge `findValidGenerationPoint`, donc le mixin couvre tout le vanilla ; une structure
moddée qui le surchargerait devrait être traitée par un hook dédié (documenté).

Détail important : dans les deux cas, `ConcentricRingsStructurePlacement` hérite de
`isStructureChunk` ; le mixin le couvre donc aussi. Les strongholds seront exemptés par
config pour ne pas casser l'accès à l'End. En 26.3+, `DimensionOriginStructurePlacement`
implémente `isStructureChunk` directement : il ne passe pas par le mixin
`AbstractSpreadingStructurePlacement`. Ces structures sont exemptées par défaut ; un
mixin dédié pourra être ajouté si un besoin apparaît.

### 5.3 Moteur de règles

Un `RuleSet` immuable, remplacé atomiquement à chaque reload. Résolution d'une règle pour
une structure :

```
global defaults
  → dimension (overworld / nether / end)
    → tags (dans l'ordre `tagOrder` de la config)
      → motif (wildcard, le plus spécifique gagne)
        → ID exact
```

Une règle contient :

```java
record StructureRule(
    boolean enabled,
    int priority,                 // plus petit = plus important
    DistanceRule distance,        // minGapChunks, minGapBlocks, checkVertical
    FlatnessRule flatness,        // enabled, heightmap, sampleStep, footprintRadius,
                                  // maxRelief, maxSlope, allowWater, allowLava
    AdaptationPolicy adaptation   // VANILLA, REJECT_STEEP, FORCE_NONE
) {}
```

La règle `enabled = false` court-circuite tout : la structure est totalement exemptée.

### 5.4 Métriques

Pour une grille de hauteurs `h(x, z)` :

- `relief = max(h) - min(h)` ;
- `maxSlope = max(|h(x1,z1) - h(x2,z2)| / distance)` sur les paires adjacentes ;
- éventuellement `roughness` (écart moyen) pour un preset « strict » ;
- contrôle d'eau/lave : échantillon du bloc de surface via `NoiseColumn` (précoce) ou
  `WorldGenLevel#getBlockState` (tardif), selon la config.

Valeurs par défaut proposées (`balanced`) :

| Paramètre | Valeur |
|---|---|
| `minGapChunks` | 4 chunks (64 blocs) |
| `minGapBlocks` (tardif) | 64 blocs |
| `footprintRadius` | 16 blocs (petites structures), 32 pour villages/mansions |
| `sampleStep` | 4 blocs |
| `maxRelief` | 3 blocs |
| `maxSlope` | 0,75 bloc/bloc |
| `heightmap` | `WORLD_SURFACE_WG` |
| `allowWater` | false pour surface, true pour aquatique |

Presets :

- `light` : `minGapChunks=3`, `maxRelief=5`, `maxSlope=1.0` ;
- `balanced` : valeurs ci-dessus ;
- `strict` : `minGapChunks=6`, `maxRelief=2`, `maxSlope=0.5`.

### 5.5 Priorité et déterminisme

Le filtre précoce compare deux sets A et B. Pour éviter que A rejette B **et** que B rejette
A, on applique une règle de priorité :

```
A yields to B si :
  priority(A) > priority(B)
  ou (priority(A) == priority(B) et id(A) > id(B))
```

Quand A `yields`, A se rejette et B reste. Quand A gagne, A ne se rejette pas ; c'est B
qui se rejettera quand son tour viendra. Résultat : au plus un des deux est rejeté, et le
résultat est indépendant de l'ordre de génération des chunks.

Priorités par défaut indicatives :

| Structure | Priorité |
|---|---|
| stronghold | 0 (exempt) |
| village | 10 |
| ancient city / trial chambers | 15 |
| ocean monument | 20 |
| pillager outpost | 30 |
| ruined portal / trail ruins | 40 |
| abandoned camp | 50 |

Les IDs de structures et de sets sont résolus via des `IdentityHashMap` construites au
démarrage du serveur (et reconstruites après un reload de datapacks). Aucun aléa n'est
introduit : la décision ne dépend que de la seed, des registries et de la config.

### 5.6 Configuration

Fichier : `<config>/groundrules/config.json`, plus des presets dans
`<config>/groundrules/presets/`.

Exemple :

```json
{
  "enabled": true,
  "preset": "balanced",
  "debug": false,
  "lateValidation": true,
  "defaults": {
    "distance": {
      "minGapChunks": 4,
      "minGapBlocks": 64,
      "checkVertical": false
    },
    "flatness": {
      "enabled": true,
      "heightmap": "WORLD_SURFACE_WG",
      "sampleStep": 4,
      "footprintRadius": 16,
      "maxRelief": 3,
      "maxSlope": 0.75,
      "allowWater": false,
      "allowLava": false
    },
    "adaptation": "REJECT_STEEP"
  },
  "dimensions": {
    "minecraft:the_nether": { "flatness": { "enabled": false } },
    "minecraft:the_end": { "flatness": { "enabled": false } }
  },
  "structures": {
    "#groundrules:surface": { "flatness": { "enabled": true } },
    "#groundrules:aquatic": {
      "flatness": {
        "enabled": true,
        "heightmap": "OCEAN_FLOOR_WG",
        "allowWater": true
      }
    },
    "#groundrules:underground": { "flatness": { "enabled": false } },
    "#groundrules:exempt": { "enabled": false },
    "minecraft:village_*": { "distance": { "minGapBlocks": 96 } },
    "minecraft:pillager_outpost": { "distance": { "minGapBlocks": 64 } },
    "minecraft:abandoned_camp_*": { "flatness": { "enabled": true } },
    "minecraft:swamp_hut": { "flatness": { "allowWater": true } },
    "minecraft:shipwreck_beached": { "flatness": { "allowWater": true } }
  }
}
```

La config est validée au chargement : valeurs bornées, IDs inconnus signalés en log,
retour aux défauts si un fichier est illisible. Une config invalide ne doit **jamais**
faire planter la génération.

### 5.7 Cycle de vie et threading

- La config est un snapshot immuable (`AtomicReference<RuleSet>`).
- Les `IdentityHashMap` de registries sont construites au démarrage et remplacées après
  reload ; lecture seule ensuite.
- Les caches de hauteurs sont `ConcurrentHashMap` bornés (LRU ou taille maximale).
- Aucun état mutable partagé sans synchronisation ; les mixins peuvent être appelés sur
  plusieurs threads de worldgen (C2ME, etc.).
- Les compteurs de diagnostic sont des `LongAdder`.

### 5.8 Performance

Le coût principal est l'échantillonnage de hauteurs. Objectifs :

- ne tester la platitude que pour les structures `#groundrules:surface` ;
- grille 5×5 par défaut (rayon 16, pas 4) ;
- cache par `(dimension, x, z, heightmap)` pour réutiliser les colonnes entre structures
  et entre chunks voisins ;
- filtre précoce en chunks avant tout échantillonnage ;
- `lateValidation` désactivable ;
- benchmark : génération d'une région 512×512 avec/sans mod, surcharge cible < 5 %.
  Si dépassement, profiler avec Spark et réduire la grille ou activer le cache.

## 6. Multi-version et multi-chargeur

### 6.1 Stratégie recommandée : Stonecutter + MultiLoader + ForgeGradle 7

- **Stonecutter 0.10** : un seul arbre de sources, des commentaires de préprocesseur
  (`//? if <26.3 { ... }`) pour les ruptures d'API, et un sous-projet par
  `(version, loader)`.
- **Template Stonecutter multiloader** comme base : sources communes à la racine,
  sous-projets `versions/<mc>-<loader>`, scripts `build.fabric.gradle.kts` et
  `build.neoforge.gradle.kts`. Le **MultiLoader-Template** (Jaredlll08) sert de référence
  pour la structure `common`/`fabric`/`neoforge` et les scripts de build ; il a des
  branches pour 26.1 → 26.4, et sa version 26.4 utilise Java 25, Loom 1.19.7 et
  ModDevGradle 2.0.150.
- **ForgeGradle 7** (`net.minecraftforge.gradle` `[7.0.29,8.0)`) pour le module Forge.
  Forge 26.4 utilise MCPConfig avec un TSRG **identité** (les jars sont déjà en noms
  Mojang), donc `mappings channel: 'official', version: '26.4'` fonctionne.
- **Mixin** est bundlé par Fabric, NeoForge et Forge ; un seul fichier de mixins commun
  peut être réutilisé, avec des classes conditionnelles par version.
- Les jars 26.x sont livrés **non obfusqués** (noms Mojang) et Fabric n'expose plus
  d'intermediary/Yarn pour 26.4 (`intermediary:0.0.0`, pas de build Yarn). Les mixins
  peuvent donc utiliser les noms officiels sur les trois loaders, ce qui simplifie
  fortement le refmap et les adaptateurs.

Alternative étudiée : **Architectury + Stonecutter**. Le template Architectury a bien
Fabric/Forge/NeoForge, mais Architectury ajoute une dépendance et lag souvent sur les
nouvelles versions. Comme nos hooks sont des mixins sur des classes vanilla, l'abstraction
Architectury n'apporte rien ici. On garde une petite interface `Platform` maison.

Alternative de secours : **une branche par version**. Plus simple à court terme, mais
6 branches × 3 loaders à maintenir et à synchroniser. À n'utiliser que si
Stonecutter + ForgeGradle 7 s'avère incompatible.

### 6.2 Arborescence cible

```
GroundRules/
├── settings.gradle.kts          # Stonecutter, sous-projets versions/<mc>-<loader>
├── stonecutter.gradle.kts
├── stonecutter.properties.toml  # versions, deps, compat ranges
├── build.fabric.gradle.kts
├── build.neoforge.gradle.kts
├── build.forge.gradle.kts
├── src/main/java/...            # common
├── src/main/resources/
│   ├── fabric.mod.json
│   ├── META-INF/neoforge.mods.toml
│   ├── META-INF/mods.toml
│   ├── groundrules.mixins.json
│   └── data/groundrules/tags/worldgen/structure/*.json
└── versions/
    ├── 26.1-fabric/
    ├── 26.1-neoforge/
    ├── 26.1-forge/
    ├── ...
    └── 26.4-forge/
```

Les sources versionnées restent dans `src/main/java` ; Stonecutter génère les variantes
par version. Les modules de chargeur ne contiennent que le code spécifique au chargeur.

### 6.3 Adaptateurs de version

Le code commun ne doit pas contenir de `if (version)`. On isole les ruptures dans
`compat/` :

| Sujet | 26.1 / 26.2 | 26.3 | 26.4 |
|---|---|---|---|
| Mixin placement | `StructurePlacement` (classe) | `AbstractSpreadingStructurePlacement` | `AbstractSpreadingStructurePlacement` |
| Starts voisins | `SectionPos` / `ChunkPos` | `int x, int z` | `int x, int z` |
| `GenerationContext.registryAccess()` | `RegistryAccess` | `RegistryAccess` | `HolderGetter.Provider` |
| `Structure#generate` | sans `Climate.Sampler` | avec `Climate.Sampler` | avec `Climate.Sampler` + `HolderGetter.Provider` |
| `StructureStart#isValid()` | présent | présent | absent (utiliser `getPieces().isEmpty()`) |
| `DimensionOriginStructurePlacement` | absent | présent | présent |
| `StructureSet#tryGenerateStartInChunk` | absent | absent | présent |

Stonecutter sélectionne la classe d'adaptateur et la classe de mixin. Le reste du code
appelle l'interface commune.

### 6.4 CI/CD

GitHub Actions, matrice :

```yaml
strategy:
  fail-fast: false
  matrix:
    mc: [26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4]
    loader: [fabric, neoforge, forge]
```

- Java 25 (Temurin), Gradle 9.6, cache Gradle/NeoForm/Forge.
- `./gradlew :versions:${{ matrix.mc }}-${{ matrix.loader }}:build`.
- Tests unitaires sur le module common (une seule version suffit).
- Test d'intégration sur 26.4 NeoForge : serveur headless, seed fixe, `/groundrules audit`,
  parsing des logs.
- Publication sur GitHub Releases + Modrinth/CurseForge sur tag.
- 18 artefacts nommés `groundrules-<modver>+<mc>-<loader>.jar`.

La première exécution CI sera longue (décompilation NeoForm/Forge par version). Prévoir
un cache agressif et éventuellement ne construire Forge que sur les versions où il est
stable.

## 7. Phases de réalisation

### Phase 0 — Spike (2–3 jours)

But : prouver que la pile technique tient.

- squelette Stonecutter 26.4 avec Fabric + NeoForge + Forge ;
- quatre mixins de log : `isStructureChunk`, `findValidGenerationPoint`,
  `placeInChunk`, `terrainAdaptation` ;
- un monde de test, vérifier que les trois chargeurs démarrent et que les hooks sont
  appelés ;
- vérifier ForgeGradle 7 + Stonecutter + Java 25.

Livrable : dépôt qui compile et lance un serveur sur les 3 loaders en 26.4.

### Phase 1 — MVP 26.4 (1–2 semaines)

- moteur de règles + config JSON + presets ;
- tags par défaut + heuristique ;
- distance précoce en chunks + priorité ;
- platitude précoce par hauteurs prédites ;
- commandes `/groundrules status|reload|why|list|preset|debug` ;
- tests unitaires ;
- 3 jars 26.4.

Livrable : mod utilisable sur 26.4, avec documentation de config.

### Phase 2 — Multi-version 26.1 → 26.4 (1–2 semaines)

- ajout des versions 26.1, 26.1.1, 26.1.2, 26.2, 26.3 ;
- adaptateurs de version + conditions Stonecutter ;
- CI matrice 6 × 3 ;
- tests de fumée par version ;
- 18 jars.

Livrable : support complet de la plage 26.x.

### Phase 3 — Durcissement (1 semaine)

- validation tardive exacte (terrain réel + bounding box) ;
- `/groundrules audit` et compteurs ;
- compatibilité mods de worldgen (Terralith, Tectonic, YUNG's, Repurposed Structures,
  Structory, Incendium, Nullscape, Better End/Nether) ;
- compatibilité mods de perf (C2ME, Lithium, Krypton) ;
- localisation en_us / fr_fr ;
- publication Modrinth/CurseForge.

### Phase 4 — Optionnel (plus tard)

- **relocalisation** d'un candidat non plat vers un autre chunk de la même cellule de
  placement (recherche de site), pour compenser la perte de densité ;
- mode **fondation** : remplacer le `beard` par des blocs de soutien sous la structure ;
- aperçu client (overlay des refus) ;
- support des versions < 26.1 (1.21.x), avec une couche de compatibilité dédiée.

## 8. Tests et critères d'acceptation

### Tests unitaires

- parsing/merge de config, wildcards, tags, précédence ;
- métriques de hauteur (relief, pente, eau) ;
- logique de priorité : jamais de rejet mutuel, résultat indépendant de l'ordre ;
- conversion distance chunks ↔ blocs, gap de bounding boxes ;
- heuristique de classification.

### Tests d'intégration

- serveur headless 26.4 NeoForge, seed fixe, génération de 16×16 chunks ;
- `/groundrules audit` : 0 violation de distance et de platitude sur les structures acceptées ;
- les villages de plaine génèrent toujours ; les strongholds génèrent toujours ;
- `/locate village` renvoie une position qui existe réellement ;
- les chunks déjà générés ne sont pas modifiés (pas de rétrogénération).

### Tests de performance

- région 512×512, avec/sans mod, surcharge < 5 % ;
- si dépassement : profiler, réduire la grille, activer le cache, ou désactiver
  `lateValidation`.

### Tests de compatibilité

- packs de structures : Terralith, Tectonic, YUNG's Better Structures, Repurposed
  Structures, Structory, Incendium, Nullscape, Better End/Nether ;
- mods de perf : C2ME, Lithium, Krypton, FerriteCore ;
- datapacks qui redéfinissent des structure sets.

### Critères d'acceptation

1. 18 artefacts compilent (6 versions × 3 loaders).
2. Chaque serveur démarre, `/groundrules status` répond.
3. Sur une seed fixe, aucune paire de structures de surface n'est plus proche que le gap
   configuré dans le rayon audité.
4. Toutes les structures de surface acceptées ont un relief et une pente réels sous les
   seuils (tolérance documentée).
5. Les strongholds génèrent et l'End reste accessible.
6. `/locate` ne renvoie pas de structures fantômes.
7. Surcharge de génération < 5 %.
8. Un reload de config change la génération des nouveaux chunks sans redémarrage.
9. Aucun crash avec les mods de compatibilité testés.
10. Les mondes existants ne sont pas modifiés.

## 9. Risques et mitigations

| Risque | Probabilité | Impact | Mitigation |
|---|---|---|---|
| Ruptures d'API à 26.3 et 26.4 | certaine | moyen | Stonecutter + adaptateurs + CI par version |
| Stonecutter + ForgeGradle 7 incompatible | moyenne | élevé | spike Phase 0 ; fallback build Forge séparé ou branche par version |
| NeoForge beta sur 26.1/26.1.1/26.4 | certaine | faible | builds marqués beta, tests sur la dernière beta |
| Perte de densité des structures | moyenne | moyen | presets, priorités, audit, relocalisation en Phase 4 |
| Structures fantômes si validation tardive | moyenne | faible | validation précoce par défaut ; `/groundrules audit` ; retrait du start si possible |
| Surcharge de génération | moyenne | moyen | filtre précoce, cache, grille 5×5, benchmark |
| Conflit avec d'autres mods de worldgen | moyenne | moyen | `@Inject` uniquement, pas d'`@Overwrite` ; tests de compat |
| Structures moddées mal classées | élevée | faible | tags datapack + wildcards + heuristique + `/groundrules why` |
| Strongholds/End cassés | faible | élevé | exemption par défaut + test dédié |
| Déterminisme | faible | élevé | aucun aléa, grille fixe, snapshot immuable |
| Mappings/refmap Mixin | faible | moyen | 26.x en noms Mojang ; tester Loom/FG7/MDG |
| Mondes existants | certaine | faible | documenter : seuls les nouveaux chunks sont affectés |

## 10. Décisions à confirmer

1. **Périmètre** : 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 (releases uniquement,
   snapshots/RC exclus). OK ?
2. **Refus vs relocalisation** : MVP = refus des sites non plats ; relocalisation en
   Phase 4. OK ?
3. **Preset par défaut** : `balanced` (gap 4 chunks / 64 blocs, relief 3, pente 0,75).
   OK ?
4. **Exemptions** : stronghold, mineshaft, buried treasure exemptés par défaut. OK ?
5. **Beta** : accepter des builds NeoForge beta pour 26.1, 26.1.1 et 26.4, clairement
   étiquetés. OK ?
6. **Identité du mod** : nom `Ground Rules`, ID `groundrules`, commande `/groundrules`
   (alias `/gr`), package `dev.yoann.groundrules`, licence MIT. OK ?
7. **Client** : pas d'aperçu client dans le MVP ; tout côté serveur. OK ?

## 11. Annexes

### A. Structures vanilla 26.4 (extrait)

- Surface : `village_*`, `desert_pyramid`, `jungle_temple`, `swamp_hut`, `igloo`,
  `pillager_outpost`, `woodland_mansion`, `ruined_portal_*`, `trail_ruins`,
  `abandoned_camp_*`, `shipwreck_beached`.
- Aquatique : `ocean_monument`, `ocean_ruin_cold`, `ocean_ruin_warm`, `shipwreck`.
- Souterrain : `ancient_city`, `trial_chambers`, `mineshaft`, `mineshaft_mesa`,
  `stronghold`, `buried_treasure`.
- Nether : `fortress`, `bastion_remnant`, `nether_fossil`, `ruined_portal_nether`.
- End : `end_city`.

Les **abandoned camps** (18 variantes de biome) apparaissent en 26.3 ; ils sont couverts
par le motif `minecraft:abandoned_camp_*`.

### B. Tags par défaut

```
#groundrules:surface      -> villages, temples, huttes, igloo, outpost, manoir, portails,
                     trail ruins, abandoned camps, shipwreck_beached
#groundrules:aquatic      -> ocean monument, ocean ruins, shipwreck
#groundrules:underground  -> ancient city, trial chambers, mineshafts, stronghold,
                     buried treasure
#groundrules:nether       -> fortress, bastion, nether fossil, portail du Nether
#groundrules:end          -> end city
#groundrules:exempt       -> stronghold, mineshaft, mineshaft_mesa, buried_treasure
```

Une structure peut être dans plusieurs tags ; l'ordre de résolution est documenté dans la
config (`tagOrder`).

### C. Signatures vérifiées (26.1 → 26.4)

```
StructurePlacement (interface)
  boolean isStructureChunk(ChunkGeneratorStructureState, int, int)

AbstractSpreadingStructurePlacement
  boolean isStructureChunk(ChunkGeneratorStructureState, int, int)
  boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState, int, int)

Structure
  TerrainAdjustment terrainAdaptation()
  Optional<GenerationStub> findValidGenerationPoint(GenerationContext)

StructureStart
  void placeInChunk(WorldGenLevel, StructureManager, ChunkGenerator,
                    RandomSource, BoundingBox, ChunkPos)

StructureManager
  List<StructureStart> startsForStructure(int, int, Structure)          // 26.3+
  List<StructureStart> startsForStructure(SectionPos, Structure)        // 26.1/26.2

ChunkGeneratorStructureState
  boolean hasStructureChunkInRange(Holder<Structure>, int, int, int)
  List<StructureSet> possibleStructureSets()

ChunkGenerator
  int getFirstOccupiedHeight(int, int, Heightmap.Types,
                             LevelHeightAccessor, RandomState)
```

### D. Références techniques

- Stonecutter : https://stonecutter.kikugie.dev/
- MultiLoader-Template : https://github.com/Jaredlll08/MultiLoader-Template
- NeoForge ModDevGradle : https://github.com/neoforged/ModDevGradle
- ForgeGradle 7 / MDKExamples : https://github.com/MinecraftForge/MDKExamples
- Fabric Loom : https://fabricmc.net/develop/
- Structure sets vanilla : `data/minecraft/worldgen/structure_set/*.json`
- `exclusion_zone` vanilla : `AbstractSpreadingStructurePlacement.ExclusionZone`
