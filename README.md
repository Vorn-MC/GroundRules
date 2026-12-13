# Ground Rules

[![Build](https://github.com/Vorn-MC/GroundRules/actions/workflows/build.yml/badge.svg)](https://github.com/Vorn-MC/GroundRules/actions/workflows/build.yml)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.1%E2%80%9326.4-3C8527.svg?style=for-the-badge)](#)
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%2B%20Forge-orange.svg?style=for-the-badge)](#)
[![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)

Smarter structure placement for Minecraft: minimum spacing between structures, flat
ground for surface structures, and no carving into mountains.

## Documentation

- Wiki: https://vorn-mc.github.io/wikis/groundrules/
- Source and issues: https://github.com/Vorn-MC/GroundRules

Target: Minecraft Java 26.1 through 26.4. Fabric and Forge are supported for every
release in that range.

## Status

Phase 3 is implemented: the same placement rules, commands, config and default tags
are built for Fabric and Forge on 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4. The mod
applies real placement rules instead of only logging the worldgen hooks:

- minimum gap between structure sets, with priority-based conflict resolution;
- flat-ground validation for surface structures;
- deterministic relocation inside the structure's placement cell when the original
  candidate is not flat;
- terrain-adaptation control and per-structure exemptions;
- `/groundrules` (alias `/gr`) commands: `status`, `list`, `tags`, `reload`, `preset`,
  `why`, `debug`.

NeoForge is out of scope. Forge uses ForgeGradle 7; each Forge module pins its matching
Forge version from 62.0.9 (26.1) to 67.0.4 (26.4).

## Commands

```
/groundrules status
/groundrules list [dimension]
/groundrules tags
/groundrules reload
/groundrules preset <light|balanced|strict>
/groundrules why <x> <z>
/groundrules debug <on|off>
```

`why` explains the decision for the chunk containing the given block coordinates,
including the final relocated chunk, flatness metrics and whether the candidate is valid.

## Configuration

The config is written to `config/groundrules/config.json` on first launch. It contains:

- `defaults` for distance, flatness, relocation and terrain adaptation;
- per-dimension overrides;
- `structures` selectors: exact IDs, glob motifs (`minecraft:village_*`) or tags;
- `tagOrder` for tag precedence.

Default tags live in `data/groundrules/tags/worldgen/structure/`: `surface`, `aquatic`,
`underground`, `nether`, `end` and `exempt`. A structure with no Ground Rules tag gets a
heuristic classification from its terrain adaptation and generation step.

## Build

Requires Java 25.

Build and test one version:

```bash
./gradlew :26.1:test :forge-26.1:test
./gradlew :26.1:buildAndCollect :forge-26.1:buildAndCollect
```

Or build every Fabric and Forge module:

```bash
./gradlew :26.1:buildAndCollect :26.1.1:buildAndCollect :26.1.2:buildAndCollect \
  :26.2:buildAndCollect :26.3:buildAndCollect :26.4:buildAndCollect \
  :forge-26.1:buildAndCollect :forge-26.1.1:buildAndCollect :forge-26.1.2:buildAndCollect \
  :forge-26.2:buildAndCollect :forge-26.3:buildAndCollect :forge-26.4:buildAndCollect
```

Run a development server for a specific version and loader:

```bash
./gradlew :26.1:runServer
./gradlew :forge-26.1:runServer
```

The collected jars are written to `build/libs/<version>/`, one Fabric and one Forge
artifact per Minecraft version:

```text
groundrules-0.1.0+26.1.jar
groundrules-0.1.0+26.1-forge.jar
...
groundrules-0.1.0+26.4.jar
groundrules-0.1.0+26.4-forge.jar
```

The first server run needs `run/eula.txt` (Fabric) or `forge-<version>/run-forge/eula.txt`
(Forge) containing `eula=true`.

- [Design plan](PLAN.md)

## Licence

MIT. See [LICENSE](LICENSE).
