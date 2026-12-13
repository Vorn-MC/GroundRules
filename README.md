# Ground Rules

Smarter structure placement for Minecraft: minimum spacing between structures, flat
ground for surface structures, and no carving into mountains.

Target: Minecraft Java 26.1–26.4. Fabric first, then Forge.

## Status

Phase 1 MVP is implemented for Fabric 26.4. The mod now applies real placement rules
instead of only logging the worldgen hooks:

- minimum gap between structure sets, with priority-based conflict resolution;
- flat-ground validation for surface structures;
- deterministic relocation inside the structure's placement cell when the original
  candidate is not flat;
- terrain-adaptation control and per-structure exemptions;
- `/groundrules` (alias `/gr`) commands: `status`, `list`, `tags`, `reload`, `preset`,
  `why`, `debug`.

Forge is the next loader target. Minecraft 26.1–26.3 and NeoForge are not built yet.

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

Requires Java 25. The current Stonecutter target is Fabric 26.4.

```bash
./gradlew :26.4:test
./gradlew :26.4:buildAndCollect
./gradlew :26.4:runServer
```

The collected jar is written to `build/libs/<version>/`. The first server run needs
`run/eula.txt` containing `eula=true`.

- [Design plan](PLAN.md)
