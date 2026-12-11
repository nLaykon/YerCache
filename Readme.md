# YerCache

YerCache is a Paper plugin for making naturally generated loot chests personal to each player. Rather than sharing one generated chest inventory, each player gets their own loot for the same chest, and their inventory is saved so they can return to it later.

The project is built upon my [Jade template](https://github.com/nLaykon/Jade), which provides the foundation for Paper plugin development and annotation-based registration.

## Current features

- Separate loot inventories for each player opening the same naturally generated chest.
- Persistent inventory storage in a local SQLite database at `plugins/YerCache/cached-chests.db`. Paper automatically loads the SQLite driver; no database setup is required.
- Migration of existing `cached-chests.yml` data to SQLite on startup. The old file is kept as `cached-chests.yml.migrated`.
- Protection against vanilla loot generation and hopper extraction from natural loot chests.
- Protection against breaking a chest with cached loot for multiple players: only operators can break it, and they must confirm by breaking it again within 10 seconds. Explosions cannot destroy chests with cached loot.
- Protection against merging a chest containing cached loot with another chest.
- Developer commands to serialize a held item into a reversible string and reconstruct an item from that string.

## Planned: custom items in loot tables

Item serialization and reconstruction are currently available as developer utilities; they are not yet connected to loot generation. The longer-term goal is to use this mechanism to inject custom items into loot tables with configurable chances. For example, a Netherite Smithing Template could have a chance to appear in a Nether bridge loot table, rather than being found only in bastion loot.

## Build and run

The current project targets Paper 26.3 and requires Java 25.

```powershell
.\gradlew.bat build
```

The plugin JAR is written to `build/libs/`. To start a local Paper test server:

```powershell
.\gradlew.bat runServer
```

Review and accept Mojang's EULA before running a server. Gradle stores the local server files in the project's `run/` directory.
