# Ground Rules

Smarter structure placement for Minecraft: minimum spacing between structures, flat
ground for surface structures, and no carving into mountains.

Target: Minecraft Java 26.1–26.4. Fabric first, then Forge.

## Status

Phase 0 is complete: a Stonecutter Fabric 26.4 skeleton builds and launches a server,
and the five worldgen hooks log when they are called. The placement rules themselves
are not implemented yet.

## Build

Requires Java 25. The current Stonecutter target is Fabric 26.4.

```bash
./gradlew build
./gradlew :26.4:runServer
```

The first server run needs `run/eula.txt` containing `eula=true`.

- [Design plan](PLAN.md)
