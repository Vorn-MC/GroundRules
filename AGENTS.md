# AGENTS.md — Vorn-MC/GroundRules

Structure placement rules for Minecraft 26.1 to 26.4, built for Fabric and Forge with Java 25 and Stonecutter.

## Organisation-wide instructions

Read [Vorn-MC/.github/AGENTS.md](https://github.com/Vorn-MC/.github/blob/main/AGENTS.md) first. The shared rules apply here, especially:

- English only in code, comments, commit messages and documentation.
- Small, focused commits.
- Push the working branch after every commit so CI runs early.
- Never push directly to `main`; open the pull request early so each push triggers CI.

This file only adds repository-specific details.

## Layout

| Path | Purpose |
| --- | --- |
| `src/` | Shared sources and resources |
| `forge-<version>/` | Forge modules, one per supported release |
| `buildSrc/`, `stonecutter.*` | Build logic and Stonecutter configuration |
| `gradle.properties` | Versions and build properties |

## Build and check

Requires Java 25.

```bash
./gradlew :26.1:test :forge-26.1:test
./gradlew :26.1:buildAndCollect :forge-26.1:buildAndCollect
```

Build every module before a release:

```bash
./gradlew :26.1:buildAndCollect :26.1.1:buildAndCollect :26.1.2:buildAndCollect \
  :26.2:buildAndCollect :26.3:buildAndCollect :26.4:buildAndCollect \
  :forge-26.1:buildAndCollect :forge-26.1.1:buildAndCollect :forge-26.1.2:buildAndCollect \
  :forge-26.2:buildAndCollect :forge-26.3:buildAndCollect :forge-26.4:buildAndCollect
```

CI builds every Fabric and Forge module and runs the metadata lint. Run the matching tests locally before pushing.

## Rules

- When adding a Minecraft release, add both the Fabric and Forge modules and update `settings.gradle.kts`, `stonecutter.gradle.kts` and `stonecutter.properties.toml`.
- Keep `gradle.properties` and the README version range in sync.
- NeoForge is out of scope.
- Do not commit `build/`, `versions/`, `.gradle/` or run directories.
