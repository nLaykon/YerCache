# YerCache

YerCache is a PaperMC plugin project and a small framework for building Paper plugins. The intended project version is Minecraft **26.2**. The other version branches are migrated from that 26.2 baseline and adjusted for their Paper API; if you find a bug on any version, please [open an issue](https://github.com/nLaykon/YerCache/issues).

## Version branches

Check out the branch matching your server version:

| Branch | Minecraft / Paper target |
| --- | --- |
| `1.21` | 1.21.11 |
| `1.21.1` | 1.21.1 |
| `1.21.3`–`1.21.11` | Matching 1.21.x release |
| `26.1` | 26.1 API line (runs Paper 26.1.2) |
| `26.1.2` | 26.1.2 |
| `26.2` | 26.2 (intended project version) |
| `26.3` | 26.3 |

Each branch sets its Paper API dependency, `plugin.yml` API version, and Gradle `runServer` version for its target. Paper does not publish an API artifact for Minecraft 1.21.2, and stable Paper API artifacts for 26.4 or 26.4.1 are not available, so those branches are not included.

## Requirements

- Java 25 for Minecraft 26.x branches
- Java 21 for Minecraft 1.21.x branches

## Build

Switch to the desired version branch, then build with the Gradle wrapper:

```powershell
git switch 26.2
.\gradlew.bat build
```

The plugin JAR is written to `build/libs/`. To launch a local Paper test server for the selected branch:

```powershell
.\gradlew.bat runServer
```

Review and accept Mojang's EULA before running a server. The Gradle run task stores server files in the project's `run/` directory.

## Included features

- Naturally generated loot chests provide separate, persistent loot inventories for each player. Chests with loot saved for multiple players require operator access and a second break attempt within 10 seconds; explosions cannot destroy chests with saved loot.
- Cached chest inventories are stored in the local `plugins/YerCache/cached-chests.db` SQLite database. Paper loads the SQLite driver automatically; existing `cached-chests.yml` data is migrated on startup.
- Runtime annotation-based registration for commands, events, tab completion, scheduled tasks, and recipe definitions.
- A sample `/ping` command with the `/pong` alias, a player join welcome message, and a repeating example task.
- Toast items and furnace/smoker recipes.
- Helpers for finding connected block veins and mining them with drops.
- MiniMessage-based messaging and cached namespaced keys.

The sample classes demonstrate the framework and can be adapted or removed for your plugin.
