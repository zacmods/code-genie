# Code Genie (Fabric, Minecraft 26.3)

A retro cheat cartridge for Minecraft. Press **G** (or use `/genie` and `/cheat`), punch in a famous old cheat code, and get a Minecraft version of what it did in the original game. `/genie list` shows the full codebook in game.

## Build the jar

You need **JDK 25** (Minecraft 26.x requires Java 25).

```sh
./gradlew build
```

The mod jar is `build/libs/codegenie-1.0.0+26.3.jar`. Upload that one, not the `-sources` jar.

**No local Java?** Push this folder to a GitHub repository. The included workflow (`.github/workflows/build.yml`) builds on every push. Download the jar from the run's **codegenie-jar** artifact.

**Test it in game:** `./gradlew runClient` starts a dev client with the mod loaded.

## Download

Code Genie is published on CurseForge by **ZacMods**. It needs [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) and is required on the server, optional on the client. The project logo is `logo-512.png`.

## License

MIT. See `LICENSE`.

*Not affiliated with or endorsed by Mojang or any of the game or accessory makers whose codes are referenced. Game titles are used only to say where each code came from.*

## Bedrock Edition

The `bedrock/` folder makes the Bedrock add-on (`Code-Genie.mcaddon`, Bedrock 26.60+, no experiments). GitHub builds it on every push: download **code-genie-mcaddon** from the run's *Artifacts*. To build it yourself: `python3 bedrock/build_packs.py . build/bedrock`. Store text: `bedrock/CURSEFORGE.md`.

| Path | What it is |
|---|---|
| `bedrock/scripts/codebook.js` | The codebook and matching, converted from `Cheat.java`, `GenieCode.java` and `CodeMatcher.java` (gives identical results) |
| `bedrock/scripts/main.js` | What each cheat does, toggles, lives, damage rules, warp, screens, settings, commands |
| `bedrock/textures/cartridge.png` | The cartridge item: the mod's logo at 32x32, pixel for pixel |
| `bedrock/tests/` | 20 checks, the codebook plus cheats played against a mock of the game: `node bedrock/tests/test.mjs` |

Differences from Java, because Bedrock add-ons work differently:
- Instead of the G key, every player gets a **Code Genie cartridge** item on their first join (use: code screen, sneak + use: codebook; craftable: `GPG`/`GRG` with gold, a glass pane and redstone). Commands are namespaced (`/codegenie:genie`, `/codegenie:cheat`, `/codegenie:list`, `/codegenie:cartridge`...).
- Settings live in the world and are changed by operators with `/codegenie:settings`.
- Bedrock has no Glowing, Dolphin's Grace or Luck effects: Black Sheep Wall marks creatures with sparkles, GOTGILLS gives Speed II and Conduit Power, and glitches use the nearest effect.
- **DK Mode** isn't available (add-ons can't resize every creature's head). **P-Wing** is flight by holding jump in the air, since add-ons can't give Survival players real flight.
- When adding a code to `Cheat.java`, add the same entry to `bedrock/scripts/codebook.js` (same builder methods).

## Layout

```
src/main/java/com/zacmods/codegenie/
  core/GenieCode.java     NES cartridge-code alphabet + real decoder (pure Java)
  core/Cheat.java         the codebook (Cartridge + Classic sections)
  core/CodeMatcher.java   turns typed input into cheats / glitches / errors
  CheatEngine.java        what every code does (effects, events, warp, lives)
  Glitches.java           harmless random effects for unknown codes
  GenieCommand.java       /genie and /codegenie
  GenieConfig.java        config/codegenie.json
  Mc.java                 small helpers over vanilla APIs
  DkModePayload.java      server-to-client packet that switches DK Mode
src/client/java/com/zacmods/codegenie/client/
  CodeGenieClient.java    G keybind
  GenieScreen.java        code-entry screen (sends /genie ... or /genie cheat ...)
  BigHeads.java           DK Mode head scaling
  mixin/                  hooks into model posing for DK Mode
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

Bump `minecraft_version`, `loader_version`, `loom_version` and `fabric_api_version` in `gradle.properties` (current values are on https://fabricmc.net/develop). Effects, sounds and items are looked up by registry id strings (e.g. `"jump_boost"`), so most of `CheatEngine` stays the same between versions. The client screen uses the 26.x GUI API (`GuiGraphicsExtractor`, `extractRenderState`), so it would need small changes for 1.21.x.
