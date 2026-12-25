# Code Genie (Fabric, NeoForge and Forge, Minecraft 1.21.1)

A retro cheat cartridge for Minecraft. Press **G** (or use `/genie` and `/cheat`), punch in a famous old cheat code, and get a Minecraft version of what it did in the original game. `/genie list` shows the full codebook in game.

## Build the jar

You need **JDK 25** to run the build tools. The mod itself is built for Java 21, which Minecraft 1.21.1 uses; Gradle downloads JDK 21 if you don't have it.

```sh
./gradlew build            # Fabric and NeoForge
./gradlew -p forge build   # Forge (it has its own build in the forge folder)
```

The mod jars are:

| Loader | Jar |
|---|---|
| Fabric | `fabric/build/libs/codegenie-fabric-1.0.0+1.21.1.jar` |
| NeoForge | `neoforge/build/libs/codegenie-neoforge-1.0.0+1.21.1.jar` |
| Forge | `forge/build/libs/codegenie-forge-1.0.0+1.21.1.jar` |

Upload those, not the `-sources` jars.

**No local Java?** Push this folder to a GitHub repository. The included workflow (`.github/workflows/build.yml`) builds on every push. Download all three jars from the run's **codegenie-jars** artifact.

**Test it in game:** `./gradlew :fabric:runClient`, `./gradlew :neoforge:runClient` or `./gradlew -p forge runClient` starts a dev client with the mod loaded.

## Download

Code Genie is published on CurseForge by **ZacMods**, for Fabric, NeoForge and Forge. The Fabric version needs [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api); the NeoForge and Forge versions need nothing else. It's required on the server and optional on the client. The project logo is `logo-512.png`.

## License

MIT. See `LICENSE`.

*Not affiliated with or endorsed by Mojang or any of the game or accessory makers whose codes are referenced. Game titles are used only to say where each code came from.*

## Layout

Almost everything is shared. Each loader folder only connects the shared code to that loader's events, networking and key bindings.

```
common/src/main/java/com/zacmods/codegenie/      shared by all three loaders
  core/GenieCode.java     NES cartridge-code alphabet + real decoder (pure Java)
  core/Cheat.java         the codebook (Cartridge + Classic sections)
  core/CodeMatcher.java   turns typed input into cheats / glitches / errors
  CheatEngine.java        what every code does (effects, events, warp, lives)
  Glitches.java           harmless random effects for unknown codes
  GenieCommand.java       /genie and /codegenie
  GenieConfig.java        config/codegenie.json
  Mc.java                 small helpers over vanilla APIs
  Platform.java           the few things each loader provides (config folder, permissions, networking)
  DkModePayload.java      server-to-client packet that switches DK Mode
  client/CodeGenieClient.java   G keybind
  client/GenieScreen.java       code-entry screen (sends /genie ... or /genie cheat ...)
  client/BigHeads.java          DK Mode head scaling
  client/HeadPart.java          marks which model parts are heads
  client/mixin/                 hooks into model building and drawing for DK Mode
fabric/     Fabric entry points and fabric.mod.json
neoforge/   NeoForge entry points and neoforge.mods.toml
forge/      Forge entry points, mods.toml and its own Gradle build
```

### Adding a code

Everything lives in `Cheat.java`, and most cheats are pure data:

```java
LIQUOR(classic(Kind.INSTANT, "Drunk Mode", "GTA V", "Drunk mode", "A minute of Nausea.")
        .phrase("LIQUOR")
        .alias("1-999-547-861", "GTA V phone")
        .effect("nausea", 60, 0)),
```

- **Matching:** `.codes(...)` adds a cartridge code set (6 or 8 letters from `APZLGITYEOXUKSVN`), `.phrase(...)` adds a classic cheat's main spelling, and `.alias(text, source)` adds another way to enter it.
- **Effects:** `.effect(id, amplifier)` is kept on while a toggle is on. `.effect(id, seconds, amplifier)` applies once for an instant cheat.
- **One-off rewards:** `.give(item, count)`, `.lives(n)`, `.heal()`, `.feed()`, `.spawn(entity, count)`, `.star()` (Starman-style invincibility), `.banner(text)` and `.says(text)`.

Everything uses vanilla registry ids. Anything more unusual gets a `case` in `CheatEngine.fire(...)` (instant) or `CheatEngine.maintain(...)` (toggle). `/genie list` builds the in-game codebook from the enum.

### Porting to another Minecraft version

Bump the versions in the top-level `gradle.properties`: `minecraft_version`, `minecraft_version_range`, `neo_form_version`, `fabric_version`, `fabric_loader_version`, `neoforge_version` and `forge_version`, plus the oldest loader versions players may have (`fabric_loader_min`, `fabric_api_min`, `neoforge_min` and `forge_min`) (current values are on https://fabricmc.net/develop, https://projects.neoforged.net/neoforged/neoforge and https://files.minecraftforge.net). The Forge build reads the same file. Also set the resource pack format in `forge/src/main/resources/pack.mcmeta` to the new version's (Forge's MDK for that version has it). Effects, sounds and items are looked up by registry id strings (e.g. `"jump_boost"`), so most of `CheatEngine` stays the same between versions. The code screen, permissions, key bindings and Fabric's build plugin all changed between 1.21.11 and 26.1, and entity models, damage, teleporting and keyboard input changed between 1.21.1 and 1.21.11, so start from the branch closest to the version you want.

## Minecraft versions

Each jar works with one Minecraft version (and that version's hotfixes). The jar name ends in the version it's for.

| Minecraft | Fabric only | Fabric, NeoForge and Forge | Jar name ends in |
|---|---|---|---|
| 26.4 | `main` | `multiloader` | `+26.4.jar` |
| 26.3 | `26.3` | `multiloader-26.3` | `+26.3.jar` |
| 26.2 | `26.2` | `multiloader-26.2` | `+26.2.jar` |
| 26.1 | `26.1` | `multiloader-26.1` | `+26.1.jar` |
| 1.21.11 | | `multiloader-1.21.11` | `+1.21.11.jar` |
| 1.21.1 | | `multiloader-1.21.1` | `+1.21.1.jar` |

To build an older version, run the build on its branch (Actions tab → pick the branch), or check it out and run the build commands above.

The 1.21.1 jars work on Minecraft 1.21.1 only.

On Fabric, Code Genie asks permission mods through [fabric-permissions-api](https://github.com/lucko/fabric-permissions-api), which mods such as LuckPerms include. Without one, the `access` setting and operator status decide. The permission is `codegenie.use`.

When the next Minecraft version comes out, first copy `main` to a branch named after the current version (for example `26.4`), then update `main` to the new version. Players on older versions can keep using the older files on CurseForge.
