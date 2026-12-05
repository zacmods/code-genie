# Code Genie

**A retro cheat cartridge for Minecraft.** Press **G**, punch in a famous cheat code (a Game Genie code like `SXIOPO`, or a classic like `IDDQD`, `HESOYAM` or ↑↑↓↓←→←→BA), and get a Minecraft version of what it did in the original game.

Inspired by the classic NES Game Genie. Every code in the codebook is a real, published Game Genie code. The mod decodes it with the same bit layout as the original hardware, so it shows you the ROM address and byte it would have patched (`SXIOPO → $91D9:AD`).

## How it works

Press **G** (rebindable). The screen has two parts, and the game pauses while it's open in singleplayer:

- **Classic Cheat Codes** has the cursor as soon as the screen opens, so you can just type `iddqd` and hit Enter. The arrow keys type arrows, so the Konami code goes in the way it should: ↑↑↓↓←→←→BA.
- **Game Genie Codes** works like the original cartridge: two rows of eight letters and up to **3 codes at once**. Some cheats need all three. Press Tab (or click a letter) to switch to it.

A short pop-up reminds you which key opens it the first few times you join, until you've used it.

No client mod? Use chat: `/cheat power overwhelming` or `/genie SXIOPO`. These work with vanilla clients as long as the mod is on the server.

- **Toggle** codes (↺) stay plugged in through death, relogs and restarts. Enter the code again to turn it off, or `/genie off` to pull the cartridge.
- **Instant** codes (★) fire each time you enter them.
- **Unknown codes glitch.** Any valid code that isn't in the book pokes a "random byte": you'll get a harmless, weird effect. The same code always does the same thing, so go hunting.

## Game Genie codes (NES)

| Code | Original game and effect | In Minecraft | Also works |
|---|---|---|---|
| ↺ `SXIOPO` | Super Mario Bros.: Infinite lives | A fatal blow becomes a 1-UP: you pop back up at full health. | `BUDDHA` (Half-Life 2 (can't die)) |
| ↺ `APZLGG` | Super Mario Bros.: Super jump | Jump Boost IV and no fall damage. | `APZLGK` (Super Mario Bros.) |
| ↺ `YZXLNY` | Super Mario Bros.: Super speed game | Speed III and Haste II. | `CATCHME` (GTA V (fast running)), `1-999-2288-463` (GTA V phone) |
| ★ `UATIUE` | Super Mario Bros.: Invincibility, walk right through enemies | 20 seconds of invincibility. Hostile mobs you touch are knocked out. |  |
| ★ `YSAOPE` + `YEAOZA` + `YEAPYA` | Super Mario Bros.: Start on World 8 (enter all three codes) | Warps you to The End. Enter it again in The End to warp back. |  |
| ↺ `SXVUZUSE` | The Legend of Zelda: Infinite health | Regeneration III that never runs out. |  |
| ★ `SZVXASVK` | The Legend of Zelda: Infinite rupees | A stack of emeralds, every time you enter it. |  |
| ↺ `SXXTPSSE` | Mega Man 2: Infinite energy | Your hunger bar never drains. | `IAMNEVERHUNGRY` (GTA: San Andreas (never hungry)), `AEDUWNV` (GTA: San Andreas) |
| ↺ `EIUGVTEY` | Mega Man 2: Invincibility | You take no damage (except /kill and the void). |  |
| ★ `IPVGZGZE` | Contra: Players start with 30 lives | Banks 30 extra lives. Each one saves you from a death. |  |
| ★ `XXUAAA` | Metroid: Enemies are frozen | Hostile mobs within 16 blocks are frozen in place for 15 seconds. |  |
| ↺ `KZUIUZKA` | Castlevania: Infinite hearts | Ten golden hearts that refill every 10 seconds. |  |
| ↺ `AAVETLGA` | Mike Tyson's Punch-Out!!: Knock out opponent with 1 punch | Anything you hit goes down in one hit (except other players). | `STINGLIKEABEE` (GTA: San Andreas (one-hit punches)), `IAVENJQ` (GTA: San Andreas) |
| ↺ `NNOXXGEE` | Super Mario Bros. 3: Fly forever until hit | You can fly in Survival, until something hits you. |  |

## Classic cheat codes

The same cheat often has several spellings: the PC phrase and code from GTA, GTA V's phone numbers, or the same "god mode" from Doom, StarCraft and Duke Nukem 3D. They're all listed under **Also works**. Spaces, capitals and punctuation don't matter, and the arrow keys type arrows, so `Power Overwhelming`, `poweroverwhelming` and `1-999-887-853` all just work. Like in The Sims, adding `;!` repeats a code: `rosebud;!;!;!` pays out four times (up to 10).

| Code | Original game and effect | In Minecraft | Also works |
|---|---|---|---|
| ★ ↑↑↓↓←→←→BA | Contra / Gradius: 30 lives | Banks 30 extra lives (up to 99). Use your arrow keys, then B A. | ↑↑↓↓←→←→BA START (Contra), ↑↑↓↓←→←→BA SELECT START (Contra (2 players)), `UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A` (spelled out), `UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A START` (spelled out) |
| ★ →←↓↑AB | Super C: 10 lives (30 in Japan) | Banks 10 extra lives. | →←↓↑AB START (Super C), `RIGHT LEFT DOWN UP A B` (spelled out) |
| ★ `JUSTIN BAILEY` | Metroid: Start mid-game, powered up, suit off | 10 minutes of extra hearts (energy tanks), speed and jump, plus a crossbow and rocket "missiles". |  |
| ★ `NARPAS SWORD` | Metroid: Invincibility and infinite missiles | 10 minutes of near-invulnerability, a crossbow and 64 rocket "missiles". | `NARPAS SWORD0 000000 000000` (Metroid (full password)) |
| ★ `ICARUS FIGHTS MEDUSA ANGELS` | Kid Icarus: Start at stage 2-4, invincible, endless Bottles of Life | 8 golden apples and 10 minutes of Regeneration II. |  |
| ★ `4 1 2 6` | Sonic the Hedgehog 2: All 7 Chaos Emeralds (sound test 4, 1, 2, 6) | 20 seconds of invincibility at top speed. Hostile mobs you touch are knocked out. | `04 01 02 06` (Sonic 2 sound test) |
| ★ `007 373 5963` | Mike Tyson's Punch-Out!!: Skip straight to the final bout | A Vindicator steps into the ring with you. Good luck. |  |
| ↺ `ABACABB` | Mortal Kombat (Genesis): Turns the blood back on | Anything you hit bleeds, and your kills burst in red. | 2 1 2 ↑ ↓ (Mortal Kombat (Master System)), 2 1 2 ↓ ↑ (Mortal Kombat (Game Gear)), `VAMPIRE` (Mortal Kombat (Amiga)), `NASTYLIMBSCHEAT` (GTA III (more gore)) |
| ↺ `DK MODE` | GoldenEye 007: Big heads | Every creature's head is huge. (What you see; needs the mod on your client.) | `BIG HEAD MODE` (nickname) |
| ↺ `IDDQD` | Doom: Invulnerability | You take no damage (except /kill and the void). | `POWER OVERWHELMING` (StarCraft), `TERRIBLETERRIBLEDAMAGE` (StarCraft II), `IT IS A GOOD DAY TO DIE` (Warcraft II), `DNKROZ` (Duke Nukem 3D), `DNCORNHOLIO` (Duke Nukem 3D), `QUICKEN` (Heretic), `SATAN` (Hexen), `GOD` (Half-Life), `TGM` (Skyrim / Oblivion / Fallout), `YOUCANTLEAVEMEALONE` (GTA: Vice City) |
| ★ `IDKFA` | Doom: All weapons, full ammo, all keys, armor | Full diamond armor, a diamond sword, bow, crossbow, shield and 128 arrows. | `IDFA` (Doom (no keys)), `DNSTUFF` (Duke Nukem 3D), `RAMBO` (Heretic), `NRA` (Hexen), `IMPULSE 101` (Half-Life) |
| ★ `IDBEHOLDV` | Doom: Temporary invulnerability | 30 seconds of near-invulnerability. |  |
| ★ `IDBEHOLDS` | Doom: Berserk pack | Full health and Strength III for a minute. |  |
| ★ `IDBEHOLDI` | Doom: Temporary invisibility | A minute of invisibility. |  |
| ★ `IDBEHOLDR` | Doom: Radiation shielding suit | A minute of Fire Resistance, for walking on lava like it's nukage. |  |
| ★ `IDBEHOLDL` | Doom: Light amplification visor | Two minutes of Night Vision. |  |
| ★ `IDCHOPPERS` | Doom: Chainsaw | A diamond axe, the closest thing Minecraft has. |  |
| ↺ `WHOSYOURDADDY` | Warcraft III: Invulnerable, one-hit kills | No damage, and anything you hit dies in one hit (other players excepted). |  |
| ★ `HESOYAM` | GTA: San Andreas: Health, armor and $250,000 | Full health and food, 8 golden hearts of "armor", and 25 emeralds. | `INEEDSOMEHELP` (GTA: San Andreas (phrase)) |
| ★ `TURTLE` | GTA V: Max health and armor | Full health and 8 golden hearts of "armor". | `1-999-887-853` (GTA V phone) |
| ★ `GESUNDHEIT` | GTA III: 100% health | Full health. | `ASPIRINE` (GTA: Vice City), `PONCE` (Heretic), `CLUBMED` (Hexen) |
| ★ `TORTOISE` | GTA III: Full armor | 8 golden hearts of "armor" for 2 minutes. | `TURTOISE` (GTA III (v1.0)), `PRECIOUSPROTECTION` (GTA: Vice City) |
| ★ `PAINKILLER` | GTA V: Invincibility for 5 minutes | 5 minutes of near-invulnerability. | `1-999-7246-545-537` (GTA V phone) |
| ★ `THUGSARMOURY` | GTA: San Andreas: A set of weapons | An iron sword, bow, crossbow and 64 arrows. | `LXGIWYL` (GTA: San Andreas (set 1)), `PROFESSIONALSKIT` (GTA: San Andreas (set 2)), `KJKSZPJ` (GTA: San Andreas (set 2)), `NUTTERSTOYS` (GTA: San Andreas (set 3)), `UZUMYMW` (GTA: San Andreas (set 3)), `THUGSTOOLS` (GTA: Vice City), `PROFESSIONALTOOLS` (GTA: Vice City), `NUTTERTOOLS` (GTA: Vice City), `GUNSGUNSGUNS` (GTA III), `TOOLUP` (GTA V), `1-999-866-587` (GTA V phone) |
| ↺ `BAGUVIX` | GTA: San Andreas: Bulletproof, fireproof, explosion-proof | Immune to arrows and projectiles, fire, lava and explosions. Falls and drowning still hurt. | `NOONECANHURTME` (GTA: San Andreas (phrase)) |
| ↺ `AEZAKMI` | GTA: San Andreas: Never get a wanted level | Permanent invisibility, so mobs mostly leave you alone. | `IDOASIPLEASE` (GTA: San Andreas (phrase)) |
| ★ `TURNDOWNTHEHEAT` | GTA: San Andreas: Clear your wanted level | 30 seconds of invisibility to slip away. | `ASNAEB` (GTA: San Andreas), `LEAVEMEALONE` (GTA: Vice City), `NOPOLICEPLEASE` (GTA III), `LAWYERUP` (GTA V), `1-999-5299-3787` (GTA V phone) |
| ★ `ROCKETMAN` | GTA: San Andreas: Spawn a jetpack | An elytra and 32 firework rockets. | `YECGAA` (GTA: San Andreas) |
| ↺ `KANGAROO` | GTA: San Andreas: Mega jump | Jump Boost VII and no fall damage. | `LFGMHAL` (GTA: San Andreas), `HOPTOIT` (GTA V), `1-999-467-8648` (GTA V phone) |
| ↺ `CVWKXAM` | GTA: San Andreas: Infinite oxygen | Permanent Water Breathing. |  |
| ★ `AIYPWZQP` | GTA: San Andreas: Spawn a parachute | 60 seconds of Slow Falling. | `LETSGOBASEJUMPING` (GTA: San Andreas (phrase)), `SKYDIVE` (GTA V), `1-999-759-3483` (GTA V phone) |
| ★ `SKYFALL` | GTA V: Drop from the sky | Launches you 150 blocks straight up. Bring a parachute (AIYPWZQP). |  |
| ★ `LIQUOR` | GTA V: Drunk mode | A minute of Nausea. | `1-999-547-861` (GTA V phone) |
| ★ `GOTGILLS` | GTA V: Faster swimming | 5 minutes of Dolphin's Grace. | `1-999-4684-4557` (GTA V phone) |
| ★ `SHOW ME THE MONEY` | StarCraft: 10,000 minerals and gas | 16 diamonds and 64 iron ingots. | `WHATS MINE IS MINE` (StarCraft (minerals)), `WHORUNBARTERTOWN` (StarCraft II) |
| ★ `BLACK SHEEP WALL` | StarCraft: Reveal the map | Night Vision for 2 minutes, and every creature within 96 blocks glows for 1 minute. | `WAR AINT WHAT IT USED TO BE` (StarCraft (no fog of war)), `TOOKTHEREDPILL` (StarCraft II), `ON SCREEN` (Warcraft II), `ISEEDEADPEOPLE` (Warcraft III), `MARCO` (Age of Empires II), `POLO` (Age of Empires II), `IDBEHOLDA` (Doom (computer map)) |
| ↺ `OPERATION CWAL` | StarCraft: Build faster | Haste V. | `MAKE IT SO` (Warcraft II), `WARPTEN` (Warcraft III), `AEGIS` (Age of Empires II) |
| ★ `THERE IS NO COW LEVEL` | StarCraft / Diablo: Instant win | There is now. Eight cows appear around you. |  |
| ★ `GREEDISGOOD` | Warcraft III: Gold and lumber | 64 gold ingots and 64 oak logs. | `GLITTERING PRIZES` (Warcraft II) |
| ★ `ROBIN HOOD` | Age of Empires II: 1,000 gold | 64 gold ingots. | `KEYSERSOZE` (Warcraft III (gold)) |
| ★ `LUMBERJACK` | Age of Empires II: 1,000 wood | 64 oak logs. | `LEAFITTOME` (Warcraft III (lumber)) |
| ★ `CHEESE STEAK JIMMY'S` | Age of Empires II: 1,000 food | 32 steaks. |  |
| ★ `ROCK ON` | Age of Empires II: 1,000 stone | 64 cobblestone. |  |
| ★ `HOW DO YOU TURN THIS ON` | Age of Empires II: A machine-gun sports car | A horse and a saddle. You'll have to tame it yourself. |  |
| ★ `ROSEBUD` | The Sims: +1,000 Simoleons | 10 emeralds. Add ;! after it to repeat, like rosebud;!;!;! | `KLAPAUCIUS` (The Sims (unpatched)), `KACHING` (The Sims 2 and later) |
| ★ `MOTHERLODE` | The Sims 2: +50,000 Simoleons | 16 emerald blocks. | `IFIWEREARICHMAN` (GTA III ($250,000)), `WHYSOSERIOUS` (StarCraft II (5 million credits)) |

A typed cheat that isn't in the book just gets a "doesn't work in this game" message.

## Commands

- `/cheat <phrase>`: enter a classic cheat code (`/genie cheat <phrase>` works too)
- `/genie <code> [code] [code]`: enter Game Genie codes
- `/genie list genie` and `/genie list classic [page]`: the codebook in chat, with every alternate spelling
- `/genie active`: what's plugged in, banked lives, Starman time left
- `/genie off`: switch off all toggles

`/codegenie` works as an alias.

## Singleplayer, LAN and servers

- **Playing alone in singleplayer:** every code works, with or without Allow Cheats.
- **Anyone else in the world** (a LAN friend or a server): the server's rules apply. By default only operators can enter codes. If you're not allowed, your active codes pause, and they resume when you're alone again or get permission.
- **Fair play, on by default:**
  - Everyone else sees in chat when someone enters a code.
  - Cheats never give an edge against other players. God mode, invincibility, Starman, BAGUVIX and extra lives don't protect you from player attacks, and they don't save you from a player kill.
  - One-hit kills don't work on players, and Black Sheep Wall doesn't reveal them.
- **DK Mode** only changes what you see, so it always works.

## Server owners

Config: `config/codegenie.json`

```json
{
  "access": "ops",
  "announceCodes": true,
  "protectOtherPlayers": true,
  "sharedCartridge": false,
  "joinHint": true,
  "allowGlitchCodes": true,
  "allowWarp": true,
  "disabledCheats": []
}
```

- `access` decides who may use codes when more than one person is in the world:
  - `"ops"` (default) lets operators use them.
  - `"everyone"` lets anyone use them.
  - `"off"` switches codes off.
  - With a permissions mod (e.g. LuckPerms), you can grant or deny the node `codegenie:use` per player or group.
- `announceCodes` posts "[GENIE] Steve entered IDDQD (God Mode) ON" for everyone else.
- `protectOtherPlayers` keeps cheats from giving an edge in PvP (see above).
- `sharedCartridge` works like a real Game Genie changing the whole game, which is great for co-op. A code entered by anyone applies to everyone:
  - **Toggles** switch on or off for all players. Newcomers get the same cartridge when they join.
  - **Rewards** (items, effects, lives) go to everyone online.
  - **Location-based cheats** (warps, spawns, Ice Beam, map reveal, Skyfall) only affect the one who entered them.
- `joinHint` tells players how to use the mod when they join. Players with the mod get a short "Press G" pop-up until they've opened the screen once. Players without it get a chat tip for their first 3 joins, or until they enter a code.
- `disabledCheats` takes names like `"INVINCIBILITY"`, `"P_WING"`, `"WARP_WORLD_8"`, `"GOD_MODE"`, `"BLOOD_CODE"`. The full list of names is in `Cheat.java`.

**Install:** required on the server. Optional on the client, where it adds the G-key screen and lets you see DK Mode. Needs Fabric API.

---

*Not affiliated with or endorsed by Mojang or any of the game makers mentioned here. Game titles are used only to say where each code came from.*
