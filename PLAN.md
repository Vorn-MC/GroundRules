# Ground Rules — plan de conception

> Statut : Phases 1 à 3 implémentées pour Fabric et Forge sur 26.1 → 26.4 (2026-12-13).
> Date : 2026-12-13.
> Cible : Minecraft Java **26.x**, **Fabric d'abord**, puis **Forge**. NeoForge est retiré
> du périmètre (décision du mainteneur).
> Nom de travail : **Ground Rules** (ex-`BetterStructsPlacement`) — « les règles du
> terrain » pour le placement des structures.

## 1. Objectif

Mieux contrôler le placement des structures générées, sans remplacer le système de
worldgen de Minecraft :

1. **Distance minimale** entre structures, y compris entre structures de *sets* différents.
2. **Terrains plats** pour les structures de surface (pas de village à flanc de falaise) :
   on **relocalise** le candidat vers un chunk plat de la même cellule de placement ; si
   aucun chunk plat n'existe, la structure n'est pas générée.
3. **Pas de taille dans les montagnes** : la relocalisation évite les sites trop pentus ;
   en dernier recours, refus, ou désactivation de l'adaptation de terrain (`beard`) qui
   creuse la montagne.
4. **Transparence de la relocalisation** : les autres mods et `/locate` ne voient que la
   position finale ; lorsqu'une relocalisation a lieu, la coordonnée vanilla d'origine
   n'est jamais exposée (dans les limites documentées en 5.5).
5. Le tout **configurable**, compatible avec les structures vanilla, les datapacks et les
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
| Forge | 62.0.9 | 63.0.2 | 64.1.6 | 65.1.8 | 66.1.11 | 67.0.4 |
| Java | 25 | 25 | 25 | 25 | 25 | 25 |

Notes :
- **Java 25 obligatoire** : les jars 26.x sont compilés en class file 69 (Java 25).
- **NeoForge retiré** : le mainteneur a décidé de ne garder que Fabric et Forge. Les
  builds NeoForge ne sont plus produits.
- Forge 26.x existe bien (ForgeGradle 7 / ForgeDev), donc le support Forge n'est pas un
  problème de disponibilité, seulement d'outillage. On le traite **après Fabric**.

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
refus ou des relocalisations.

## 4. Fonctionnalités

### 4.1 Distance minimale

Deux niveaux :

- **Filtre précoce, en chunks** : après relocalisation, avant qu'un structure set ne
  choisisse son chunk final, on regarde si un autre set a un chunk *potentiel* dans un
  rayon donné. C'est le même mécanisme que `exclusion_zone` vanilla, mais appliqué
  globalement et avec une priorité déterministe pour éviter que deux structures se
  rejettent mutuellement.
- **Vérification tardive, en blocs** (optionnelle) : au moment où la structure va
  réellement poser ses blocs, on compare sa bounding box aux structures déjà placées et
  on annule si l'écart est inférieur au seuil. Ce contrôle est exact mais plus coûteux ;
  il sert de filet de sécurité.

La relocalisation ne remplace pas ce filtre : elle choisit un site plat, puis la distance
est évaluée sur le chunk relocalisé. Un conflit de distance reste un refus (avec priorité).

Par défaut, le gap de 4 chunks s'applique aux structures **de surface et aquatiques** ;
les structures souterraines, du Nether et de l'End sont exemptées de distance (elles
restent configurables). C'est la lecture de la réponse « gap entre structures de surface ».

### 4.2 Terrains plats

Pour les structures classées « surface » :

- échantillonnage d'une grille de hauteurs autour du chunk candidat (rayon et pas
  configurables) ;
- calcul de deux métriques : **relief** (`max - min`) et **pente maximale** entre
  échantillons adjacents ;
- **relocalisation** vers un autre chunk de la même cellule de placement si l'une des deux
  dépasse le seuil ; si aucun candidat ne passe, la structure n'est pas générée.

La recherche de relocalisation est déterministe et bornée (voir 5.5) : elle ne dépend ni
de l'ordre de génération des chunks ni d'un aléa.

L'échantillonnage précoce utilise les hauteurs **prédites** par le bruit
(`ChunkGenerator#getFirstOccupiedHeight` avec `WORLD_SURFACE_WG`), ce qui est déterministe
et disponible avant la génération des blocs. La vérification tardive, optionnelle, utilise
le terrain **réel** (`WorldGenLevel#getHeight`).

### 4.3 Pas de taille dans les montagnes

Trois leviers, du plus simple au plus agressif :

1. **Relocalisation vers un site plat** (par défaut) : si le relief ou la pente dépasse
   le seuil, on cherche un autre chunk plat dans la même cellule de placement. Si aucun
   candidat ne passe, la structure n'est pas placée. On ne touche pas à l'adaptation de
   terrain vanilla : on évite simplement les mauvais sites.
2. **Adaptation de terrain forcée à `NONE`** (option) : la structure ne creuse plus et ne
   remblaie plus. Elle peut alors flotter ou être enterrée ; à réserver aux structures
   dont on maîtrise le dessin.
3. **Refus des structures dont l'adaptation est `BEARD_THIN` / `BEARD_BOX` sur un site
   trop pentu** : filet de sécurité après relocalisation, activable par la règle
   `reject_beard_on_slope`.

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
les métriques de relief/pente et la raison du refus. Il n'affiche **pas** la coordonnée
vanilla d'origine : seulement le candidat final et, si utile, la distance parcourue.

### 4.6 Relocalisation et transparence

- La recherche se fait **dans la même cellule de placement** (`spacing` / `separation`) :
  on ne vole pas la place d'un autre set et on conserve la distribution globale.
- Ordre **déterministe** : candidat vanilla d'abord, puis par distance croissante, puis
  `x`, puis `z`. Aucun aléa, aucune dépendance à l'ordre de génération.
- Un candidat n'est accepté que si le **biome** est valide pour au moins une structure du
  set et si la **platitude** passe les seuils.
- Si aucun candidat ne passe : la structure est ignorée. Pour ne jamais exposer la
  coordonnée vanilla, l'API retourne un candidat non-original déterministe qui sera
  rejeté à la génération ; `/locate` ne trouvera donc rien à cet endroit.
- **Cas impossibles** : si `spacing - separation <= 1` (aucun autre chunk dans la
  cellule), la relocalisation ne peut pas s'appliquer ; on retourne le candidat vanilla
  avec `valid=true` et on journalise un avertissement. Les placements exemptés
  (stronghold, placement custom) ne passent pas par le mixin et gardent le comportement
  vanilla.

**Ce qui est garanti** : `/locate`, `StructureManager#startsForStructure`,
`RandomSpreadStructurePlacement#getPotentialStructureChunk`, `isStructureChunk` et les
mods qui passent par l'API de placement ne voient que la position finale. Lorsqu'une
structure est effectivement relocalisée, le chunk vanilla d'origine ne reçoit aucun
`StructureStart`.

**Ce qui ne peut pas être garanti** : un mod qui réimplémente le calcul vanilla
(`seed`, `spacing`, `separation`, `salt`) peut retrouver la coordonnée d'origine. Ces
valeurs sont publiques dans le structure set ; les cacher exigerait de changer les
données du set et casserait la compatibilité. On ne les journalise jamais et on ne les
expose pas via les commandes.

## 5. Architecture technique

### 5.1 Vue d'ensemble

```
┌──────────────────────────────────────────────────────────────┐
│                       common (Java pur)                      │
│  règles, résolution de config, métriques, tags, commandes,   │
│  index des registries, cache de hauteurs, relocalisation     │
└──────────────────────────────┬───────────────────────────────┘
                               │
              ┌────────────────┴────────────────┐
              │                                 │
        fabric module                      forge module
        Loom + mixins                      FG7 + mixins
              │                                 │
              └────────────────┬────────────────┘
                               │
                    ┌──────────┴────────────┐
                    │  mixins (par version) │
                    │  getPotentialChunk    │
                    │  isStructureChunk     │
                    │  findValidGeneration  │
                    │  placeInChunk         │
                    │  terrainAdaptation    │
                    └───────────────────────┘
```

Le module `common` n'importe **aucune** classe de chargeur. Chaque module de chargeur
fournit :

- le point d'entrée (`ModInitializer`, `@Mod`) ;
- le chemin de config ;
- l'enregistrement des commandes ;
- le hook de cycle de vie serveur pour construire l'index des registries et le contexte de
  relocalisation ;
- la déclaration du fichier de mixins : `"mixins"` dans `fabric.mod.json`, attribut
  `MixinConfigs` du manifest pour Forge.

### 5.2 Points d'injection (mixins)

Les signatures utiles ont été vérifiées dans les jars serveur 26.1 → 26.4.

| Point d'injection | 26.1 / 26.2 | 26.3 / 26.4 |
|---|---|---|
| **Relocalisation** | `RandomSpreadStructurePlacement#getPotentialStructureChunk(JII)` | idem |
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
- `RandomSpreadStructurePlacement#getPotentialStructureChunk`,
  `Structure#findValidGenerationPoint` et `StructureStart#placeInChunk` sont stables sur
  toute la plage 26.x : ce sont les hooks centraux.
- `getPotentialStructureChunk` est le hook de **relocalisation**. `isPlacementChunk`
  compare le chunk courant à sa valeur de retour, et `/locate` l'appelle directement via
  `ChunkGenerator#getNearestGeneratedStructure`. Remplacer son retour suffit donc pour
  que le chunk relocalisé soit le seul candidat visible par l'API de placement.
- On cible `RandomSpreadStructurePlacement`, pas `StructurePlacement` ni
  `AbstractSpreadingStructurePlacement` : la méthode est définie au même endroit dans
  toutes les versions 26.x.
- `StructurePlacement#isStructureChunk` a le même nom et la même signature partout, mais
  son **propriétaire** change. On utilise deux classes de mixin sélectionnées par
  Stonecutter pour le filtre de distance :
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
    RelocationRule relocation,    // enabled, maxRadiusChunks, maxCandidates,
                                  // coarseStep, refineStep, requireBiome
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

Paramètres de relocalisation (`balanced`) :

| Paramètre | Valeur |
|---|---|
| `enabled` | true pour `#groundrules:surface` et `#groundrules:aquatic` |
| `maxRadiusChunks` | 4 chunks autour du candidat vanilla |
| `maxCandidates` | 32 candidats par cellule |
| `coarseStep` | 8 blocs (premier passage) |
| `refineStep` | 4 blocs (second passage) |
| `requireBiome` | true |

### 5.5 Relocalisation

Hook principal : `RandomSpreadStructurePlacement#getPotentialStructureChunk(long, int, int)`.
On injecte au `RETURN` et on remplace le `ChunkPos` retourné. Comme `isPlacementChunk`
compare le chunk courant à cette valeur, le chunk relocalisé devient le **seul** chunk
potentiel ; `/locate` (via `ChunkGenerator#getNearestGeneratedStructure`) et les autres
mods qui appellent l'API voient la position finale.

Contexte : à chaque `ServerLevel`, on construit un `PlacementContext` immuable :

- `ChunkGenerator`, `RandomState`, `LevelHeightAccessor`, `Climate.Sampler` ;
- les `StructureSet` dont le placement est concerné (pour vérifier les biomes) ;
- un cache borné `cell -> RelocationResult(ChunkPos, valid)`, par placement. `valid`
  indique si le candidat a passé les contrôles ; un candidat de repli est `valid=false`.

Le contexte est construit au démarrage du serveur et reconstruit après un reload de
datapacks. Les caches sont vidés à chaque reload de config ou de datapacks. Le
`Climate.Sampler` est récupéré depuis le `StructureCheck` du niveau (accesseur mixin) ou
créé via `RandomState#createClimateSampler` ; il sert uniquement à l'échantillonnage des
biomes.

Algorithme :

1. Calculer le candidat vanilla `original` (valeur de retour de `super`).
2. Si la règle de relocalisation est désactivée, retourner `original`.
3. Calculer la cellule `(cellX, cellZ)` et les bornes
   `[cellX*spacing, cellX*spacing + spacing - separation)`.
4. Si le cache contient un résultat pour la cellule, le retourner.
5. Parcourir les candidats dans un ordre déterministe : `original` d'abord, puis par
   distance au carré croissante, puis `x`, puis `z`, dans la limite de
   `maxRadiusChunks` (défaut 4) et `maxCandidates` (défaut 32).
6. Pour chaque candidat :
   - vérifier la fréquence (`applyAdditionalChunkRestrictions`) ;
   - vérifier le biome (au moins une structure du set est valide) en échantillonnant au
     centre du chunk à la hauteur de surface, et ±16 blocs pour couvrir les points de
     génération en hauteur ;
   - échantillonner les hauteurs prédites (`getFirstOccupiedHeight`, `WORLD_SURFACE_WG`
     ou `OCEAN_FLOOR_WG`), d'abord en grille grossière (`coarseStep`), puis fine
     (`refineStep`) si le premier passage est bon ;
   - calculer relief/pente et appliquer les seuils de la règle.
7. Premier candidat qui passe : le mettre en cache avec `valid=true` et le retourner.
8. Aucun candidat :
   - si la cellule contient au moins un autre chunk, retourner un candidat non-original
     déterministe (le « moins mauvais ») avec `valid=false` ; la vérification de génération
     le rejettera, donc aucune structure ne sera générée, mais la coordonnée vanilla n'est
     jamais exposée ;
   - si `spacing - separation <= 1` (aucune alternative), retourner `original` avec
     `valid=true` (seul candidat possible) et journaliser un avertissement : la
     relocalisation est impossible pour ce placement.

Pour un set qui contient plusieurs structures (villages par biome, par exemple), on
applique la règle de platitude **la plus stricte** du set ; la structure finale est
choisie par le biome au moment de la génération. La règle de distance et la priorité
utilisent la structure la plus prioritaire du set.

Limites :

- On ne relocalise que les `RandomSpreadStructurePlacement` (vanilla et la majorité des
  mods). Les `ConcentricRingsStructurePlacement` (strongholds),
  `DimensionOriginStructurePlacement` et les placements custom sont exemptés.
- Le mixin `isStructureChunk` retourne `false` pour un `RelocationResult` invalide : un
  candidat de repli ne compte pas comme structure potentielle pour la distance, et ne
  réserve pas la place d'une structure qui ne sera pas générée.
- La relocalisation ne remplace pas le filtre de distance : un candidat relocalisé peut
  encore être refusé par la priorité (voir 5.6).
- Le candidat vanilla est une fonction déterministe de la seed, du `spacing`, du
  `separation` et du `salt`, qui sont publics. Un mod qui réimplémente le calcul vanilla
  peut donc retrouver la coordonnée d'origine ; on ne peut pas l'en empêcher sans changer
  les données du structure set. En revanche, tous les appels à l'API de placement,
  `/locate` et `StructureManager` ne voient que la position relocalisée.
- Performance : le calcul n'a lieu qu'une fois par cellule et par placement ; le cache
  évite de refaire l'échantillonnage à chaque chunk. Un cache borné (LRU) limite la
  mémoire.
- Threading : `PlacementContext` immuable, cache concurrent, calcul déterministe ; deux
  threads peuvent calculer la même cellule, le résultat est identique.
- Si le candidat vanilla est **déjà plat et biome-valide**, il est conservé : il n'y a
  pas de déplacement, donc la position exposée est la position finale (identique à la
  vanilla). La garantie « jamais l'origine » porte sur les structures effectivement
  déplacées.

### 5.6 Priorité et déterminisme

Après relocalisation, le filtre précoce compare deux sets A et B. Pour éviter que A rejette
B **et** que B rejette A, on applique une règle de priorité :

```
A yields to B si :
  priority(A) > priority(B)
  ou (priority(A) == priority(B) et id(A) > id(B))
```

Quand A `yields`, A se rejette et B reste. Quand A gagne, A ne se rejette pas ; c'est B
qui se rejettera quand son tour viendra. Résultat : au plus un des deux est rejeté, et le
résultat est indépendant de l'ordre de génération des chunks.

Le filtre ne consulte que les sets de **priorité supérieure** (ou d'ID inférieur à
priorité égale). La relation est donc acyclique : `hasStructureChunkInRange` appelle
`isStructureChunk` sur ces sets, qui à leur tour ne consultent que des sets encore plus
prioritaires. La récursion termine et aucun set ne rejette celui qui a priorité sur lui.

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

### 5.7 Configuration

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
    "relocation": {
      "enabled": true,
      "maxRadiusChunks": 4,
      "maxCandidates": 32,
      "coarseStep": 8,
      "refineStep": 4,
      "requireBiome": true
    },
    "adaptation": "REJECT_STEEP"
  },
  "dimensions": {
    "minecraft:the_nether": {
      "distance": { "minGapChunks": 0 },
      "flatness": { "enabled": false },
      "relocation": { "enabled": false }
    },
    "minecraft:the_end": {
      "distance": { "minGapChunks": 0 },
      "flatness": { "enabled": false },
      "relocation": { "enabled": false }
    }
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
    "#groundrules:underground": {
      "distance": { "minGapChunks": 0 },
      "flatness": { "enabled": false },
      "relocation": { "enabled": false }
    },
    "#groundrules:exempt": { "enabled": false },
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

### 5.8 Cycle de vie et threading

- La config est un snapshot immuable (`AtomicReference<RuleSet>`).
- Les `IdentityHashMap` de registries sont construites au démarrage et remplacées après
  reload ; lecture seule ensuite.
- Les `PlacementContext` (générateur, `RandomState`, biomes, cache de relocalisation) sont
  construits par `ServerLevel` au démarrage, reconstruits après un reload de datapacks, et
  détruits au déchargement du monde.
- Les caches de hauteurs et de relocalisation sont `ConcurrentHashMap` bornés (LRU ou
  taille maximale). Un reload de config vide les caches de relocalisation.
- Aucun état mutable partagé sans synchronisation ; les mixins peuvent être appelés sur
  plusieurs threads de worldgen (C2ME, etc.).
- Les compteurs de diagnostic sont des `LongAdder`.

### 5.9 Performance

Le coût principal est l'échantillonnage de hauteurs. Objectifs :

- ne tester la platitude et la relocalisation que pour les structures concernées ;
- grille grossière 5×5 (pas 8) puis grille fine 9×9 (pas 4) pour la relocalisation ;
- cache par `(dimension, x, z, heightmap)` pour réutiliser les colonnes entre structures
  et entre chunks voisins ;
- cache de relocalisation par `(placement, cellule)` : un calcul par cellule, pas par
  chunk ;
- filtre précoce en chunks avant tout échantillonnage ;
- `lateValidation` désactivable ;
- benchmark : génération d'une région 512×512 avec/sans mod, surcharge cible < 5 %, et
  mesure séparée de `/locate` (le chemin le plus sollicité par la relocalisation).
  Si dépassement, profiler avec Spark et réduire `maxCandidates` ou la grille.

## 6. Multi-version et multi-chargeur

### 6.1 Stratégie recommandée : Stonecutter + MultiLoader + ForgeGradle 7

- **Stonecutter 0.10** : un seul arbre de sources, des commentaires de préprocesseur
  (`//? if <26.3 { ... }`) pour les ruptures d'API, et un sous-projet par
  `(version, loader)`.
- **Template Stonecutter Fabric** comme base pour la Phase 0 : sources communes à la
  racine, un nœud `versions/26.4` et un `build.gradle.kts` central. En Phase 2, un
  sous-projet `forge-26.4` séparé applique ForgeGradle 7 et compile les sources communes
  avec l'overlay `src/forge`. Le **MultiLoader-Template** (Jaredlll08) sert de référence
  pour la structure `common`/`fabric` et les scripts de build ; sa branche 26.4 utilise
  Java 25 et Loom 1.19.7. On n'utilise pas sa partie NeoForge.
- **ForgeGradle 7** (`net.minecraftforge.gradle` `7.0.42`) pour le sous-projet Forge.
  Forge 26.4 utilise MCPConfig avec un TSRG **identité** (les jars sont déjà en noms
  Mojang) ; le mavenizer choisit automatiquement `official-26.4`, sans configuration
  `mappings` explicite.
- **Mixin** est bundlé par Fabric et Forge ; un seul fichier de mixins commun peut être
  réutilisé, avec des classes conditionnelles par version.
- Les jars 26.x sont livrés **non obfusqués** (noms Mojang) et Fabric n'expose plus
  d'intermediary/Yarn pour 26.4 (`intermediary:0.0.0`, pas de build Yarn). Les mixins
  peuvent donc utiliser les noms officiels sur les deux loaders, ce qui simplifie
  fortement le refmap et les adaptateurs.

Alternative étudiée : **Architectury + Stonecutter**. Le template Architectury a bien
Fabric/Forge, mais Architectury ajoute une dépendance et lag souvent sur les nouvelles
versions. Comme nos hooks sont des mixins sur des classes vanilla, l'abstraction
Architectury n'apporte rien ici. On garde des entrées de chargeur minces qui appellent le noyau commun.

Alternative de secours : **une branche par version**. Plus simple à court terme, mais
6 branches × 2 loaders à maintenir et à synchroniser. À n'utiliser que si
Stonecutter + ForgeGradle 7 s'avère incompatible.

### 6.2 Arborescence cible

```
GroundRules/
├── settings.gradle.kts          # Stonecutter: versions("26.1", ..., "26.4")
├── stonecutter.gradle.kts
├── stonecutter.properties.toml  # versions, deps, compat ranges
├── build.gradle.kts             # central Fabric script
├── forge-26.1/build.gradle.kts  # sous-projets Forge
├── ...
├── forge-26.4/build.gradle.kts
├── src/main/java/...            # common
├── src/main/resources/
│   ├── groundrules.mixins.json
│   ├── pack.mcmeta
│   └── data/groundrules/tags/worldgen/structure/*.json
├── src/compat/legacy/...        # adaptateurs 26.1 / 26.2
├── src/compat/26.1/...          # adaptateurs et mixins 26.1
├── src/compat/26.3/...          # adaptateurs et mixins 26.3
├── src/compat/26.4/...          # adaptateurs et mixins 26.4
├── src/fabric/java/...          # entrée Fabric
├── src/fabric/resources/fabric.mod.json
├── src/forge/java/...           # entrée Forge
└── versions/                    # nœuds Stonecutter Fabric
    ├── 26.1/
    ├── ...
    └── 26.4/
```

Les sources versionnées restent dans `src/main/java` ; Stonecutter génère les variantes
par version. Les modules de chargeur ne contiennent que le code spécifique au chargeur.

### 6.3 Adaptateurs de version

Le code commun ne doit pas contenir de `if (version)`. On isole les ruptures dans
`compat/` :

| Sujet | 26.1 / 26.2 | 26.3 | 26.4 |
|---|---|---|---|
| Relocalisation | `RandomSpreadStructurePlacement#getPotentialStructureChunk` | idem | idem |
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
    loader: [fabric, forge]
```

- Java 25 (Temurin), Gradle 9.6, cache Gradle/NeoForm/Forge.
- `./gradlew :versions:${{ matrix.mc }}-${{ matrix.loader }}:build`.
- Tests unitaires sur le module common (une seule version suffit).
- Test d'intégration sur 26.4 Fabric : serveur headless, seed fixe, `/groundrules audit`,
  parsing des logs.
- Publication sur GitHub Releases + Modrinth/CurseForge sur tag.
- 12 artefacts nommés `groundrules-<modver>+<mc>-<loader>.jar`.

La première exécution CI sera longue (décompilation NeoForm/Forge par version). Prévoir
un cache agressif. On construit **Fabric d'abord** ; la matrice Forge n'est activée
qu'après validation du module Forge 26.4.

## 7. Phases de réalisation

### Phase 0 — Spike Fabric 26.4 (2–3 jours) — ✅ terminée le 2026-12-13

But : prouver que la pile Fabric tient et que les hooks sont appelés.

Résultat : `gradle build` OK (`groundrules-0.1.0+26.4.jar`), `:26.4:runServer` OK.
Les cinq hooks sont appelés au démarrage : `terrainAdaptation` (JigsawStructure),
`getPotentialStructureChunk`, `isStructureChunk`, `findValidGenerationPoint`
(MineshaftStructure), `placeInChunk`. Loom 1.19.7 + Stonecutter 0.10 + Java 25.

- squelette Stonecutter 26.4 avec Fabric uniquement ;
- cinq mixins de log : `getPotentialStructureChunk` (relocalisation),
  `isStructureChunk` (distance), `findValidGenerationPoint` (platitude),
  `placeInChunk` (validation tardive), `terrainAdaptation` ;
- un monde de test, vérifier que les hooks sont appelés et que la relocalisation
  retourne bien un chunk différent sans casser `/locate` ;
- vérifier Loom 1.19.7 + Stonecutter + Java 25.

Livrable : dépôt qui compile et lance un serveur Fabric 26.4.

### Phase 1 — MVP Fabric 26.4 — ✅ MVP implémenté le 2026-12-13

- moteur de règles + config JSON + presets ;
- tags par défaut + heuristique ;
- distance précoce en chunks + priorité ;
- relocalisation déterministe (platitude + biome) avec cache par cellule ;
- platitude précoce par hauteurs prédites ;
- commandes `/groundrules status|list|tags|reload|why|preset|debug` ;
- tests unitaires ;
- 1 jar Fabric 26.4.

Résultat : `:26.4:test` et `:26.4:buildAndCollect` passent ; un serveur de dev 26.4
démarre avec 52 structures, 17 règles et 3 contextes de placement. `/locate`, `why` et
`status` ont été vérifiés en jeu.

Limites connues du MVP :
- la relocalisation utilise un échantillonnage court (3 hauteurs) pour choisir un
  candidat, puis la validation complète rejette le candidat s'il n'est pas réellement
  plat ; certains candidats sont donc encore refusés au lieu d'être déplacés ;
- `/locate` sur une très grande distance peut prendre plusieurs secondes car chaque
  cellule candidate est évaluée ;
- Forge n'est pas encore branché.

Livrable : mod utilisable sur Fabric 26.4, avec documentation de config.

### Phase 2 — Forge 26.4 — ✅ implémenté le 2026-12-13

- sous-projet `forge-26.4` + `forge-26.4/build.gradle.kts` (ForgeGradle 7) ;
- mêmes mixins, mêmes règles, mêmes commandes ;
- valider ForgeGradle 7 + Stonecutter + Java 25 ;
- test serveur headless Forge 26.4 ;
- 1 jar Forge 26.4.

Résultat : sous-projet `forge-26.4` (ForgeGradle 7.0.42, Forge 67.0.4, Gradle 9.9.4,
Java 25), entrée `@Mod` et événements Forge, `META-INF/mods.toml`, manifeste
`MixinConfigs`, `pack.mcmeta`, ressources communes et overlay `src/forge`. Le serveur
Forge 26.4 réel démarre avec le jar, charge 52 structures / 17 règles / 3 contextes et
`/locate` ainsi que `/groundrules status` fonctionnent. Les tests JUnit communs passent
aussi via `:forge-26.4:test`.

Note : `compatibilityLevel` des mixins est `JAVA_21`, car le Mixin 0.8.7 embarqué par
Forge 26.4 ne reconnaît pas encore `JAVA_25`.

Livrable : parité Fabric/Forge sur 26.4.

### Phase 3 — Multi-version 26.1 → 26.4 (1–2 semaines) — ✅ terminée le 2026-12-13

- versions 26.1, 26.1.1, 26.1.2, 26.2, 26.3 ajoutées via Stonecutter ;
- adaptateurs de version isolés dans `src/compat/` (biomes, colonnes de bruit, sel de
  placement, permission des commandes) ;
- six modules Forge, de `forge-26.1` (Forge 62.0.9) à `forge-26.4` (Forge 67.0.4) ;
- builds Fabric et Forge validés pour les six versions ;
- tests de fumée serveur réussis sur les six versions Fabric et les six versions Forge :
  `Ground Rules ready` est émis après le démarrage du monde ;
- 12 jars collectés dans `build/libs/0.1.0/`.

Livrable : support complet de la plage 26.x sur Fabric et Forge.

### Phase 4 — Durcissement (1 semaine)

- validation tardive exacte (terrain réel + bounding box) ;
- `/groundrules audit` et compteurs ;
- compatibilité mods de worldgen (Terralith, Tectonic, YUNG's, Repurposed Structures,
  Structory, Incendium, Nullscape, Better End/Nether) ;
- compatibilité mods de perf (C2ME, Lithium, Krypton) ;
- localisation en_us / fr_fr ;
- publication Modrinth/CurseForge.

### Phase 5 — Optionnel (plus tard)

- mode **fondation** : remplacer le `beard` par des blocs de soutien sous la structure ;
- aperçu client (overlay des positions relocalisées) ;
- support des versions < 26.1 (1.21.x), avec une couche de compatibilité dédiée.

## 8. Tests et critères d'acceptation

### Tests unitaires

- parsing/merge de config, wildcards, tags, précédence ;
- métriques de hauteur (relief, pente, eau) ;
- logique de priorité : jamais de rejet mutuel, résultat indépendant de l'ordre ;
- conversion distance chunks ↔ blocs, gap de bounding boxes ;
- heuristique de classification ;
- **relocalisation** : ordre des candidats déterministe, résultat indépendant de l'ordre
  des requêtes, cache par cellule, fallback non-original, cas `spacing - separation <= 1` ;
- vérification de biome pour un set multi-biomes ;
- absence de la coordonnée vanilla dans les logs et les sorties de commandes.

### Tests d'intégration

- serveur headless 26.4 **Fabric**, seed fixe, génération de 16×16 chunks ;
- `/groundrules audit` : 0 violation de distance et de platitude sur les structures acceptées ;
- les villages de plaine génèrent toujours ; les strongholds génèrent toujours ;
- `/locate village` renvoie une position qui existe réellement, et cette position est
  celle retournée par `getPotentialStructureChunk` ;
- seed choisie avec un candidat de village sur une pente : vérifier que la structure est
  relocalisée vers un chunk plat, que `/locate` renvoie la nouvelle position et que le
  chunk d'origine n'a **aucun** `StructureStart` ;
- les chunks déjà générés ne sont pas modifiés (pas de rétrogénération).

### Tests de performance

- région 512×512, avec/sans mod, surcharge < 5 % ;
- latence de `/locate` avec/sans cache de relocalisation ;
- taux de hit du cache et nombre de candidats évalués par cellule ;
- si dépassement : profiler, réduire `maxCandidates` ou la grille, activer le cache, ou
  désactiver `lateValidation`.

### Tests de compatibilité

- packs de structures : Terralith, Tectonic, YUNG's Better Structures, Repurposed
  Structures, Structory, Incendium, Nullscape, Better End/Nether ;
- mods de perf : C2ME, Lithium, Krypton, FerriteCore ;
- datapacks qui redéfinissent des structure sets ;
- placements custom : vérifier qu'ils sont exemptés proprement (pas de crash, pas de
  relocalisation).

### Critères d'acceptation

1. 12 artefacts compilent (6 versions × 2 loaders).
2. Chaque serveur démarre, `/groundrules status` répond.
3. Sur une seed fixe, aucune paire de structures de surface n'est plus proche que le gap
   configuré dans le rayon audité.
4. Toutes les structures de surface acceptées ont un relief et une pente réels sous les
   seuils (tolérance documentée).
5. Les strongholds génèrent et l'End reste accessible.
6. `/locate` ne renvoie pas de structures fantômes et renvoie les positions relocalisées.
7. Pour les placements relocalisables, lorsqu'un déplacement a lieu,
   `getPotentialStructureChunk` et `/locate` ne retournent jamais la coordonnée vanilla ;
   le chunk d'origine n'a aucun `StructureStart`.
8. Surcharge de génération < 5 % et latence `/locate` acceptable.
9. Un reload de config change la génération des nouveaux chunks sans redémarrage.
10. Aucun crash avec les mods de compatibilité testés.
11. Les mondes existants ne sont pas modifiés.

## 9. Risques et mitigations

| Risque | Probabilité | Impact | Mitigation |
|---|---|---|---|
| Ruptures d'API à 26.3 et 26.4 | certaine | moyen | Stonecutter + adaptateurs + CI par version |
| Stonecutter + ForgeGradle 7 incompatible | moyenne | élevé | Phase 2 dédiée ; fallback build Forge séparé ou branche par version |
| Relocalisation coûteuse | moyenne | moyen | cache par cellule, recherche bornée, coarse-to-fine, benchmark `/locate` |
| Biome invalide après relocalisation | moyenne | moyen | vérification du biome avant acceptation ; skip si aucun candidat |
| Mods qui réimplémentent le calcul vanilla | élevée | faible | limite documentée ; impossible à empêcher sans changer les structure sets |
| Cellule sans alternative (`spacing - separation <= 1`) | faible | moyen | avertissement + exemption ; documenter |
| `/locate` ne trouve plus une structure | moyenne | faible | comportement voulu si aucun site plat ; tests dédiés ; audit |
| Perte de densité des structures | moyenne | moyen | relocalisation, presets, priorités, audit |
| Structures fantômes si validation tardive | moyenne | faible | validation précoce par défaut ; `/groundrules audit` ; `/locate` vérifie la présence réelle du start |
| Surcharge de génération | moyenne | moyen | filtre précoce, cache de relocalisation, grille coarse-to-fine, benchmark |
| Conflit avec d'autres mods de worldgen | moyenne | moyen | `@Inject` uniquement, pas d'`@Overwrite` ; tests de compat |
| Structures moddées mal classées | élevée | faible | tags datapack + wildcards + heuristique + `/groundrules why` |
| Strongholds/End cassés | faible | élevé | exemption par défaut + test dédié |
| Déterminisme | faible | élevé | ordre de candidats fixe, aucun aléa, cache déterministe |
| Mappings/refmap Mixin | faible | moyen | 26.x en noms Mojang ; tester Loom/FG7 |
| Mondes existants | certaine | faible | documenter : seuls les nouveaux chunks sont affectés |

## 10. Décisions verrouillées

1. **Périmètre** : 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 (releases uniquement,
   snapshots/RC exclus). Les versions < 26.1 sont hors périmètre pour l'instant.
2. **Relocalisation** : dans le MVP, dans la même cellule de placement. L'API de
   placement, `/locate` et `StructureManager` ne voient que la position finale. Limite
   documentée : un mod qui réimplémente le calcul vanilla peut retrouver l'origine.
3. **Platitudes** : preset `balanced` (relief 3, pente 0,75, footprint 16/32, pas 4).
4. **Distance** : 4 chunks / 64 blocs pour les structures de surface et aquatiques ;
   structures souterraines, Nether et End exemptées par défaut ; exemptions stronghold,
   mineshaft, mineshaft_mesa, buried treasure ; outpost à 64 blocs minimum d'un village
   (couvert par le gap global).
5. **Chargeurs** : **Fabric d'abord** (Phases 0–1), **Forge ensuite** (Phase 2), puis
   multi-version (Phase 3). **NeoForge retiré**.
6. **Identité** : nom `Ground Rules`, ID `groundrules`, commande `/groundrules`
   (alias `/gr`), package `dev.vornmc.groundrules`, licence MIT.
7. **Client** : pas d'aperçu client dans le MVP ; tout côté serveur.

### 10.1 Réponses validées (mainteneur, 2026-12-13)

1. Aucun chunk plat dans la cellule : structure ignorée, candidat non-original rejeté à
   la génération. **Oui.**
2. Relocalisation sur **platitude + biome** ; les conflits de distance restent des refus
   avec priorité. **Oui.**
3. Rayon de recherche par défaut : 4 chunks / 32 candidats. **Oui.**
4. Limite « un mod qui réimplémente le calcul vanilla peut retrouver l'origine »
   acceptée. **Oui.**
5. Ordre de sortie : Fabric 26.4, puis Forge 26.4, puis les cinq autres versions. **Oui.**
6. Candidat vanilla déjà plat et valide conservé (aucun déplacement). **Oui.** C'est le
   seul cas où la position finale coïncide avec la vanilla ; ce n'est pas une fuite.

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
RandomSpreadStructurePlacement
  ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ)
  boolean isPlacementChunk(ChunkGeneratorStructureState, int, int)

StructurePlacement (classe abstraite en 26.1/26.2, interface en 26.3/26.4)
  boolean isStructureChunk(ChunkGeneratorStructureState, int, int)

AbstractSpreadingStructurePlacement
  boolean isStructureChunk(ChunkGeneratorStructureState, int, int)
  boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState, int, int)

Structure
  HolderSet<Biome> biomes()
  TerrainAdjustment terrainAdaptation()
  Optional<GenerationStub> findValidGenerationPoint(GenerationContext)

StructureStart
  void placeInChunk(WorldGenLevel, StructureManager, ChunkGenerator,
                    RandomSource, BoundingBox, ChunkPos)

StructureSet
  StructurePlacement placement()
  List<StructureSelectionEntry> structures()
  StructureStart tryGenerateStartInChunk(ChunkGenerator, HolderGetter.Provider,
      ChunkGeneratorStructureState, ChunkPos, LevelHeightAccessor,
      StructureTemplateManager, ResourceKey, Climate.Sampler)          // 26.4

StructureManager
  StructureCheckResult checkStructurePresence(ChunkPos, Structure,
      StructurePlacement, boolean)
  List<StructureStart> startsForStructure(int, int, Structure)          // 26.3+
  List<StructureStart> startsForStructure(SectionPos, Structure)        // 26.1/26.2

StructureCheck
  StructureCheckResult checkStart(ChunkPos, Structure, StructurePlacement, boolean)

ChunkGeneratorStructureState
  boolean hasStructureChunkInRange(Holder<Structure>, int, int, int)
  List<StructureSet> possibleStructureSets()
  RandomState randomState()
  long getLevelSeed()

ChunkGenerator
  int getFirstOccupiedHeight(int, int, Heightmap.Types,
                             LevelHeightAccessor, RandomState)
  Pair<BlockPos, Holder<Structure>> getNearestGeneratedStructure(
      Set<Holder<Structure>>, LevelReader, StructureManager, int, int, int,
      boolean, long, RandomSpreadStructurePlacement)
```

Chaîne d'appel utile (26.4) :

```
/locate
  -> ChunkGenerator#getNearestGeneratedStructure
     -> RandomSpreadStructurePlacement#getPotentialStructureChunk   (relocalisé)
     -> StructureManager#checkStructurePresence
        -> StructureCheck#checkStart
           -> Structure#findValidGenerationPoint                    (platitude)
```

`StructureCheck#checkStart` applique `applyAdditionalChunkRestrictions` puis
`findValidGenerationPoint` sur le chunk reçu ; il ne recalcule pas le chunk potentiel.
C'est `getPotentialStructureChunk` qui fait foi pour `/locate` et pour `isPlacementChunk`.

### D. Références techniques

- Stonecutter : https://stonecutter.kikugie.dev/
- MultiLoader-Template : https://github.com/Jaredlll08/MultiLoader-Template
- ForgeGradle 7 / MDKExamples : https://github.com/MinecraftForge/MDKExamples
- Fabric Loom : https://fabricmc.net/develop/
- Structure sets vanilla : `data/minecraft/worldgen/structure_set/*.json`
- `exclusion_zone` vanilla : `AbstractSpreadingStructurePlacement.ExclusionZone`
- `RandomSpreadStructurePlacement#getPotentialStructureChunk` : point d'entrée de la
  relocalisation ; `isPlacementChunk` et `/locate` l'utilisent.
