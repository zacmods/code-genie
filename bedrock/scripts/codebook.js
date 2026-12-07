// Code Genie's codebook and code matching, with no Minecraft code in them (a port of Cheat.java,
// GenieCode.java and CodeMatcher.java from the Java version).
//
// Two sections:
//  * cartridge: real, published NES cartridge codes (6 or 8 letters, up to three at once).
//  * classic: famous typed-in cheats from other games (Konami code, IDDQD, HESOYAM, ...). Spaces,
//    punctuation and case are ignored, and arrow characters count as U/D/L/R, so phone-number
//    cheats like 1-999-887-853 work too.
// Any cheat can also have aliases: the same cheat from another game or platform.

/** Builds one codebook entry; `d` is the finished cheat. */
class Spec {
  constructor(id, section, kind, title, game, originalEffect, minecraftEffect) {
    this.d = {
      id, section, kind, title, game, originalEffect, minecraftEffect,
      alternatives: [], // each: a list of cartridge codes entered together
      phrases: [], // { text, source }
      effects: [], // { id, seconds, amplifier }; seconds 0 = kept on while a toggle is on
      items: [], // { id, count }
      lives: 0, heal: false, feed: false, star: false, skyfall: false,
      spawnId: undefined, spawnCount: 0, banner: undefined, says: undefined,
    };
  }
  codes(...set) { this.d.alternatives.push(set); return this; }
  phrase(text) { this.d.phrases.push({ text, source: this.d.game }); return this; }
  alias(text, source) { this.d.phrases.push({ text, source }); return this; }
  effect(id, a, b2) {
    this.d.effects.push(b2 === undefined ? { id, seconds: 0, amplifier: a } : { id, seconds: a, amplifier: b2 });
    return this;
  }
  give(id, count) { this.d.items.push({ id, count }); return this; }
  lives(n) { this.d.lives = n; return this; }
  heal() { this.d.heal = true; return this; }
  feed() { this.d.feed = true; return this; }
  star() { this.d.star = true; return this; }
  skyfall() { this.d.skyfall = true; return this; }
  spawn(id, count) { this.d.spawnId = id; this.d.spawnCount = count; return this; }
  banner(text) { this.d.banner = text; return this; }
  says(text) { this.d.says = text; return this; }
}

function b(id, section, kind, title, game, originalEffect, minecraftEffect) {
  return new Spec(id, section, kind, title, game, originalEffect, minecraftEffect);
}

/** The codebook, in the same order as the Java version. */
export const CHEATS = [
  b("INFINITE_LIVES", "cartridge", "toggle", "Infinite Lives", "Super Mario Bros.", "Infinite lives",
      "A fatal blow becomes a 1-UP: you pop back up at full health.")
      .codes("SXIOPO")
      .alias("BUDDHA", "Half-Life 2 (can't die)"),
  b("MEGA_JUMP", "cartridge", "toggle", "Mega Jump", "Super Mario Bros.", "Super jump",
      "Jump Boost IV and no fall damage.")
      .codes("APZLGG").codes("APZLGK")
      .effect("jump_boost", 3),
  b("SUPER_SPEED", "cartridge", "toggle", "Turbo Mode", "Super Mario Bros.", "Super speed game",
      "Speed III and Haste II.")
      .codes("YZXLNY")
      .effect("speed", 2).effect("haste", 1)
      .alias("CATCHME", "GTA V (fast running)").alias("1-999-2288-463", "GTA V phone"),
  b("STARMAN", "cartridge", "instant", "Starman", "Super Mario Bros.", "Invincibility, walk right through enemies",
      "20 seconds of invincibility. Hostile mobs you touch are knocked out.")
      .codes("UATIUE")
      .star().effect("speed", 20, 1).effect("glowing", 20, 0)
      .banner("\u2605 INVINCIBLE! \u2605"),
  b("WARP_WORLD_8", "cartridge", "instant", "Warp to World 8", "Super Mario Bros.", "Start on World 8 (enter all three codes)",
      "Warps you to The End. Enter it again in The End to warp back.")
      .codes("YSAOPE", "YEAOZA", "YEAPYA"),
  b("INFINITE_HEALTH", "cartridge", "toggle", "Infinite Health", "The Legend of Zelda", "Infinite health",
      "Regeneration III that never runs out.")
      .codes("SXVUZUSE")
      .effect("regeneration", 2),
  b("INFINITE_RUPEES", "cartridge", "instant", "Rupee Jackpot", "The Legend of Zelda", "Infinite rupees",
      "A stack of emeralds, every time you enter it.")
      .codes("SZVXASVK")
      .give("emerald", 64),
  b("INFINITE_ENERGY", "cartridge", "toggle", "Infinite Energy", "Mega Man 2", "Infinite energy",
      "Your hunger bar never drains.")
      .codes("SXXTPSSE")
      .alias("IAMNEVERHUNGRY", "GTA: San Andreas (never hungry)").alias("AEDUWNV", "GTA: San Andreas"),
  b("INVINCIBILITY", "cartridge", "toggle", "Invincibility", "Mega Man 2", "Invincibility",
      "You take no damage (except /kill and the void).")
      .codes("EIUGVTEY"),
  b("THIRTY_LIVES", "cartridge", "instant", "30 Lives", "Contra", "Players start with 30 lives",
      "Banks 30 extra lives. Each one saves you from a death.")
      .codes("IPVGZGZE")
      .lives(30),
  b("FREEZE_ENEMIES", "cartridge", "instant", "Ice Beam", "Metroid", "Enemies are frozen",
      "Hostile mobs within 16 blocks are frozen in place for 15 seconds.")
      .codes("XXUAAA"),
  b("INFINITE_HEARTS", "cartridge", "toggle", "Infinite Hearts", "Castlevania", "Infinite hearts",
      "Ten golden hearts that refill every 10 seconds.")
      .codes("KZUIUZKA")
      .effect("absorption", 4),
  b("ONE_PUNCH_KO", "cartridge", "toggle", "One-Punch KO", "Mike Tyson's Punch-Out!!", "Knock out opponent with 1 punch",
      "Anything you hit goes down in one hit (except other players).")
      .codes("AAVETLGA")
      .alias("STINGLIKEABEE", "GTA: San Andreas (one-hit punches)").alias("IAVENJQ", "GTA: San Andreas"),
  b("P_WING", "cartridge", "toggle", "P-Wing", "Super Mario Bros. 3", "Fly forever until hit",
      "You can fly in Survival, until something hits you.")
      .codes("NNOXXGEE"),
  b("KONAMI", "classic", "instant", "Konami Code", "Contra / Gradius", "30 lives",
      "Banks 30 extra lives (up to 99). Use your arrow keys, then B A.")
      .phrase("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA")
      .alias("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA START", "Contra")
      .alias("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA SELECT START", "Contra (2 players)")
      .alias("UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A", "spelled out")
      .alias("UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A START", "spelled out")
      .lives(30),
  b("SUPER_C", "classic", "instant", "10 Lives", "Super C", "10 lives (30 in Japan)",
      "Banks 10 extra lives.")
      .phrase("\u2192\u2190\u2193\u2191AB")
      .alias("\u2192\u2190\u2193\u2191AB START", "Super C")
      .alias("RIGHT LEFT DOWN UP A B", "spelled out")
      .lives(10),
  b("JUSTIN_BAILEY", "classic", "instant", "Justin Bailey", "Metroid", "Start mid-game, powered up, suit off",
      "10 minutes of extra hearts (energy tanks), speed and jump, plus a crossbow and rocket \"missiles\".")
      .phrase("JUSTIN BAILEY")
      .heal().effect("health_boost", 600, 3).effect("speed", 600, 0).effect("jump_boost", 600, 1)
      .give("crossbow", 1).give("firework_rocket", 32)
      .banner("SUIT OFF. POWERED UP."),
  b("NARPAS_SWORD", "classic", "instant", "NARPAS SWORD", "Metroid", "Invincibility and infinite missiles",
      "10 minutes of near-invulnerability, a crossbow and 64 rocket \"missiles\".")
      .phrase("NARPAS SWORD")
      .alias("NARPAS SWORD0 000000 000000", "Metroid (full password)")
      .effect("resistance", 600, 4).give("crossbow", 1).give("firework_rocket", 64),
  b("KID_ICARUS", "classic", "instant", "Bottles of Life", "Kid Icarus", "Start at stage 2-4, invincible, endless Bottles of Life",
      "8 golden apples and 10 minutes of Regeneration II.")
      .phrase("ICARUS FIGHTS MEDUSA ANGELS")
      .give("golden_apple", 8).effect("regeneration", 600, 1),
  b("SUPER_SONIC", "classic", "instant", "Super Sonic", "Sonic the Hedgehog 2", "All 7 Chaos Emeralds (sound test 4, 1, 2, 6)",
      "20 seconds of invincibility at top speed. Hostile mobs you touch are knocked out.")
      .phrase("4 1 2 6")
      .alias("04 01 02 06", "Sonic 2 sound test")
      .star().effect("speed", 20, 3).effect("glowing", 20, 0)
      .banner("SUPER SONIC!"),
  b("PUNCH_OUT", "classic", "instant", "Title Fight", "Mike Tyson's Punch-Out!!", "Skip straight to the final bout",
      "A Vindicator steps into the ring with you. Good luck.")
      .phrase("007 373 5963")
      .spawn("vindicator", 1)
      .banner("TITLE FIGHT!"),
  b("BLOOD_CODE", "classic", "toggle", "Blood Code", "Mortal Kombat (Genesis)", "Turns the blood back on",
      "Anything you hit bleeds, and your kills burst in red.")
      .phrase("ABACABB")
      .alias("2 1 2 \u2191 \u2193", "Mortal Kombat (Master System)")
      .alias("2 1 2 \u2193 \u2191", "Mortal Kombat (Game Gear)")
      .alias("VAMPIRE", "Mortal Kombat (Amiga)")
      .alias("NASTYLIMBSCHEAT", "GTA III (more gore)"),
  b("DK_MODE", "classic", "toggle", "DK Mode", "GoldenEye 007", "Big heads",
      "Every creature's head is huge. (What you see; needs the mod on your client.)")
      .phrase("DK MODE")
      .alias("BIG HEAD MODE", "nickname"),
  b("GOD_MODE", "classic", "toggle", "God Mode", "Doom", "Invulnerability",
      "You take no damage (except /kill and the void).")
      .phrase("IDDQD")
      .alias("POWER OVERWHELMING", "StarCraft")
      .alias("TERRIBLETERRIBLEDAMAGE", "StarCraft II")
      .alias("IT IS A GOOD DAY TO DIE", "Warcraft II")
      .alias("DNKROZ", "Duke Nukem 3D").alias("DNCORNHOLIO", "Duke Nukem 3D")
      .alias("QUICKEN", "Heretic").alias("SATAN", "Hexen")
      .alias("GOD", "Half-Life").alias("TGM", "Skyrim / Oblivion / Fallout")
      .alias("YOUCANTLEAVEMEALONE", "GTA: Vice City"),
  b("IDKFA", "classic", "instant", "Keys, Full Ammo", "Doom", "All weapons, full ammo, all keys, armor",
      "Full diamond armor, a diamond sword, bow, crossbow, shield and 128 arrows.")
      .phrase("IDKFA")
      .alias("IDFA", "Doom (no keys)").alias("DNSTUFF", "Duke Nukem 3D").alias("RAMBO", "Heretic")
      .alias("NRA", "Hexen").alias("IMPULSE 101", "Half-Life")
      .give("diamond_helmet", 1).give("diamond_chestplate", 1).give("diamond_leggings", 1).give("diamond_boots", 1)
      .give("diamond_sword", 1).give("bow", 1).give("crossbow", 1).give("shield", 1).give("arrow", 64).give("arrow", 64)
      .banner("VERY HAPPY AMMO ADDED"),
  b("IDBEHOLDV", "classic", "instant", "Invulnerability Sphere", "Doom", "Temporary invulnerability",
      "30 seconds of near-invulnerability.")
      .phrase("IDBEHOLDV")
      .effect("resistance", 30, 4),
  b("IDBEHOLDS", "classic", "instant", "Berserk", "Doom", "Berserk pack",
      "Full health and Strength III for a minute.")
      .phrase("IDBEHOLDS")
      .heal().effect("strength", 60, 2),
  b("IDBEHOLDI", "classic", "instant", "Partial Invisibility", "Doom", "Temporary invisibility",
      "A minute of invisibility.")
      .phrase("IDBEHOLDI")
      .effect("invisibility", 60, 0),
  b("IDBEHOLDR", "classic", "instant", "Radiation Suit", "Doom", "Radiation shielding suit",
      "A minute of Fire Resistance, for walking on lava like it's nukage.")
      .phrase("IDBEHOLDR")
      .effect("fire_resistance", 60, 0),
  b("IDBEHOLDL", "classic", "instant", "Light Amp Visor", "Doom", "Light amplification visor",
      "Two minutes of Night Vision.")
      .phrase("IDBEHOLDL")
      .effect("night_vision", 120, 0),
  b("IDCHOPPERS", "classic", "instant", "Chainsaw", "Doom", "Chainsaw",
      "A diamond axe, the closest thing Minecraft has.")
      .phrase("IDCHOPPERS")
      .give("diamond_axe", 1)
      .says("... doesn't suck - GM"),
  b("WHOS_YOUR_DADDY", "classic", "toggle", "Who's Your Daddy", "Warcraft III", "Invulnerable, one-hit kills",
      "No damage, and anything you hit dies in one hit (other players excepted).")
      .phrase("WHOSYOURDADDY"),
  b("HESOYAM", "classic", "instant", "Health, Armor, $250k", "GTA: San Andreas", "Health, armor and $250,000",
      "Full health and food, 8 golden hearts of \"armor\", and 25 emeralds.")
      .phrase("HESOYAM")
      .alias("INEEDSOMEHELP", "GTA: San Andreas (phrase)")
      .heal().feed().effect("absorption", 120, 3).give("emerald", 25)
      .banner("CHEAT ACTIVATED"),
  b("HEALTH_ARMOR", "classic", "instant", "Max Health and Armor", "GTA V", "Max health and armor",
      "Full health and 8 golden hearts of \"armor\".")
      .phrase("TURTLE")
      .alias("1-999-887-853", "GTA V phone")
      .heal().effect("absorption", 120, 3)
      .banner("CHEAT ACTIVATED"),
  b("FULL_HEALTH", "classic", "instant", "Full Health", "GTA III", "100% health",
      "Full health.")
      .phrase("GESUNDHEIT")
      .alias("ASPIRINE", "GTA: Vice City").alias("PONCE", "Heretic").alias("CLUBMED", "Hexen")
      .heal(),
  b("FULL_ARMOR", "classic", "instant", "Full Armor", "GTA III", "Full armor",
      "8 golden hearts of \"armor\" for 2 minutes.")
      .phrase("TORTOISE")
      .alias("TURTOISE", "GTA III (v1.0)").alias("PRECIOUSPROTECTION", "GTA: Vice City")
      .effect("absorption", 120, 3),
  b("PAINKILLER", "classic", "instant", "Painkiller", "GTA V", "Invincibility for 5 minutes",
      "5 minutes of near-invulnerability.")
      .phrase("PAINKILLER")
      .alias("1-999-7246-545-537", "GTA V phone")
      .effect("resistance", 300, 4),
  b("WEAPON_SET", "classic", "instant", "Weapon Set", "GTA: San Andreas", "A set of weapons",
      "An iron sword, bow, crossbow and 64 arrows.")
      .phrase("THUGSARMOURY")
      .alias("LXGIWYL", "GTA: San Andreas (set 1)")
      .alias("PROFESSIONALSKIT", "GTA: San Andreas (set 2)").alias("KJKSZPJ", "GTA: San Andreas (set 2)")
      .alias("NUTTERSTOYS", "GTA: San Andreas (set 3)").alias("UZUMYMW", "GTA: San Andreas (set 3)")
      .alias("THUGSTOOLS", "GTA: Vice City").alias("PROFESSIONALTOOLS", "GTA: Vice City").alias("NUTTERTOOLS", "GTA: Vice City")
      .alias("GUNSGUNSGUNS", "GTA III")
      .alias("TOOLUP", "GTA V").alias("1-999-866-587", "GTA V phone")
      .give("iron_sword", 1).give("bow", 1).give("crossbow", 1).give("arrow", 64)
      .banner("CHEAT ACTIVATED"),
  b("BAGUVIX", "classic", "toggle", "Semi-Infinite Health", "GTA: San Andreas", "Bulletproof, fireproof, explosion-proof",
      "Immune to arrows and projectiles, fire, lava and explosions. Falls and drowning still hurt.")
      .phrase("BAGUVIX")
      .alias("NOONECANHURTME", "GTA: San Andreas (phrase)"),
  b("AEZAKMI", "classic", "toggle", "Never Wanted", "GTA: San Andreas", "Never get a wanted level",
      "Permanent invisibility, so mobs mostly leave you alone.")
      .phrase("AEZAKMI")
      .alias("IDOASIPLEASE", "GTA: San Andreas (phrase)")
      .effect("invisibility", 0),
  b("LOSE_THE_HEAT", "classic", "instant", "Lose the Heat", "GTA: San Andreas", "Clear your wanted level",
      "30 seconds of invisibility to slip away.")
      .phrase("TURNDOWNTHEHEAT")
      .alias("ASNAEB", "GTA: San Andreas")
      .alias("LEAVEMEALONE", "GTA: Vice City").alias("NOPOLICEPLEASE", "GTA III")
      .alias("LAWYERUP", "GTA V").alias("1-999-5299-3787", "GTA V phone")
      .effect("invisibility", 30, 0)
      .banner("WANTED LEVEL CLEARED"),
  b("ROCKETMAN", "classic", "instant", "Jetpack", "GTA: San Andreas", "Spawn a jetpack",
      "An elytra and 32 firework rockets.")
      .phrase("ROCKETMAN")
      .alias("YECGAA", "GTA: San Andreas")
      .give("elytra", 1).give("firework_rocket", 32)
      .banner("CHEAT ACTIVATED"),
  b("KANGAROO", "classic", "toggle", "Kangaroo", "GTA: San Andreas", "Mega jump",
      "Jump Boost VII and no fall damage.")
      .phrase("KANGAROO")
      .alias("LFGMHAL", "GTA: San Andreas")
      .alias("HOPTOIT", "GTA V").alias("1-999-467-8648", "GTA V phone")
      .effect("jump_boost", 6),
  b("CVWKXAM", "classic", "toggle", "Infinite Oxygen", "GTA: San Andreas", "Infinite oxygen",
      "Permanent Water Breathing.")
      .phrase("CVWKXAM")
      .effect("water_breathing", 0),
  b("AIYPWZQP", "classic", "instant", "Parachute", "GTA: San Andreas", "Spawn a parachute",
      "60 seconds of Slow Falling.")
      .phrase("AIYPWZQP")
      .alias("LETSGOBASEJUMPING", "GTA: San Andreas (phrase)")
      .alias("SKYDIVE", "GTA V").alias("1-999-759-3483", "GTA V phone")
      .effect("slow_falling", 60, 0)
      .banner("CHEAT ACTIVATED"),
  b("SKYFALL", "classic", "instant", "Skyfall", "GTA V", "Drop from the sky",
      "Launches you 150 blocks straight up. Bring a parachute (AIYPWZQP).")
      .phrase("SKYFALL")
      .skyfall(),
  b("LIQUOR", "classic", "instant", "Drunk Mode", "GTA V", "Drunk mode",
      "A minute of Nausea.")
      .phrase("LIQUOR")
      .alias("1-999-547-861", "GTA V phone")
      .effect("nausea", 60, 0),
  b("GOTGILLS", "classic", "instant", "Fast Swimming", "GTA V", "Faster swimming",
      "5 minutes of Dolphin's Grace.")
      .phrase("GOTGILLS")
      .alias("1-999-4684-4557", "GTA V phone")
      .effect("dolphins_grace", 300, 0),
  b("SHOW_ME_THE_MONEY", "classic", "instant", "Show Me the Money", "StarCraft", "10,000 minerals and gas",
      "16 diamonds and 64 iron ingots.")
      .phrase("SHOW ME THE MONEY")
      .alias("WHATS MINE IS MINE", "StarCraft (minerals)")
      .alias("WHORUNBARTERTOWN", "StarCraft II")
      .give("diamond", 16).give("iron_ingot", 64),
  b("BLACK_SHEEP_WALL", "classic", "instant", "Black Sheep Wall", "StarCraft", "Reveal the map",
      "Night Vision for 2 minutes, and every creature within 96 blocks glows for 1 minute.")
      .phrase("BLACK SHEEP WALL")
      .alias("WAR AINT WHAT IT USED TO BE", "StarCraft (no fog of war)")
      .alias("TOOKTHEREDPILL", "StarCraft II")
      .alias("ON SCREEN", "Warcraft II").alias("ISEEDEADPEOPLE", "Warcraft III")
      .alias("MARCO", "Age of Empires II").alias("POLO", "Age of Empires II")
      .alias("IDBEHOLDA", "Doom (computer map)"),
  b("OPERATION_CWAL", "classic", "toggle", "Operation CWAL", "StarCraft", "Build faster",
      "Haste V.")
      .phrase("OPERATION CWAL")
      .alias("MAKE IT SO", "Warcraft II").alias("WARPTEN", "Warcraft III").alias("AEGIS", "Age of Empires II")
      .effect("haste", 4),
  b("NO_COW_LEVEL", "classic", "instant", "There Is No Cow Level", "StarCraft / Diablo", "Instant win",
      "There is now. Eight cows appear around you.")
      .phrase("THERE IS NO COW LEVEL")
      .spawn("cow", 8)
      .says("There is a cow level now."),
  b("GREED_IS_GOOD", "classic", "instant", "Greed Is Good", "Warcraft III", "Gold and lumber",
      "64 gold ingots and 64 oak logs.")
      .phrase("GREEDISGOOD")
      .alias("GLITTERING PRIZES", "Warcraft II")
      .give("gold_ingot", 64).give("oak_log", 64),
  b("ROBIN_HOOD", "classic", "instant", "Robin Hood", "Age of Empires II", "1,000 gold",
      "64 gold ingots.")
      .phrase("ROBIN HOOD")
      .alias("KEYSERSOZE", "Warcraft III (gold)")
      .give("gold_ingot", 64),
  b("LUMBERJACK", "classic", "instant", "Lumberjack", "Age of Empires II", "1,000 wood",
      "64 oak logs.")
      .phrase("LUMBERJACK")
      .alias("LEAFITTOME", "Warcraft III (lumber)")
      .give("oak_log", 64),
  b("CHEESE_STEAK", "classic", "instant", "Cheese Steak Jimmy's", "Age of Empires II", "1,000 food",
      "32 steaks.")
      .phrase("CHEESE STEAK JIMMY'S")
      .give("cooked_beef", 32),
  b("ROCK_ON", "classic", "instant", "Rock On", "Age of Empires II", "1,000 stone",
      "64 cobblestone.")
      .phrase("ROCK ON")
      .give("cobblestone", 64),
  b("COBRA_CAR", "classic", "instant", "Cobra Car", "Age of Empires II", "A machine-gun sports car",
      "A horse and a saddle. You'll have to tame it yourself.")
      .phrase("HOW DO YOU TURN THIS ON")
      .spawn("horse", 1).give("saddle", 1),
  b("ROSEBUD", "classic", "instant", "Rosebud", "The Sims", "+1,000 Simoleons",
      "10 emeralds. Add ;! after it to repeat, like rosebud;!;!;!")
      .phrase("ROSEBUD")
      .alias("KLAPAUCIUS", "The Sims (unpatched)").alias("KACHING", "The Sims 2 and later")
      .give("emerald", 10),
  b("MOTHERLODE", "classic", "instant", "Motherlode", "The Sims 2", "+50,000 Simoleons",
      "16 emerald blocks.")
      .phrase("MOTHERLODE")
      .alias("IFIWEREARICHMAN", "GTA III ($250,000)")
      .alias("WHYSOSERIOUS", "StarCraft II (5 million credits)")
      .give("emerald_block", 16),
].map((spec) => spec.d);

// Bedrock has no Glowing, Dolphin's Grace or Luck effects, and add-ons can't resize every creature's
// head or give Survival players flight. These cheats do the nearest thing, and say so in the codebook.
const BEDROCK = {
  DK_MODE: "Not available on Bedrock: add-ons can't resize every creature's head.",
  P_WING: "Hold jump in the air to fly up, and glide gently down, until something hits you.",
  BLACK_SHEEP_WALL: "Night Vision for 2 minutes, and every creature within 96 blocks is marked with sparkles for 1 minute.",
  GOTGILLS: "5 minutes of Speed II and Conduit Power.",
};
for (const cheat of CHEATS) {
  if (BEDROCK[cheat.id]) cheat.minecraftEffect = BEDROCK[cheat.id];
  if (cheat.id === "GOTGILLS") cheat.effects = [{ id: "speed", seconds: 300, amplifier: 1 }, { id: "conduit_power", seconds: 300, amplifier: 0 }];
  // Glowing doesn't exist on Bedrock: it's left out (Starman and Super Sonic still sparkle).
  cheat.effects = cheat.effects.filter((e) => e.id !== "glowing");
}

export const CHEAT_BY_ID = Object.fromEntries(CHEATS.map((c) => [c.id, c]));

/** How a cheat is shown in the codebook: its first code set, or its main phrase. */
export function displayCode(cheat) {
  if (cheat.section === "classic") return cheat.phrases.length ? cheat.phrases[0].text : "";
  return cheat.alternatives.length ? cheat.alternatives[0].join(" + ") : "";
}

/** Other ways to enter a cheat. */
export function aliases(cheat) {
  const list = cheat.alternatives.slice(1).map((alt) => ({ text: alt.join(" + "), source: cheat.game }));
  list.push(...(cheat.section === "classic" && cheat.phrases.length ? cheat.phrases.slice(1) : cheat.phrases));
  return list;
}

// ------------------------------------------------------------------ classic phrases

export function normalizePhrase(raw) {
  let out = "";
  for (const c of raw) {
    if (c === "\u2191") out += "U";
    else if (c === "\u2193") out += "D";
    else if (c === "\u2190") out += "L";
    else if (c === "\u2192") out += "R";
    else if (/[a-zA-Z0-9]/.test(c)) out += c.toUpperCase();
  }
  return out;
}

export function findClassic(raw) {
  const key = normalizePhrase(raw);
  if (!key) return undefined;
  return CHEATS.find((cheat) => cheat.phrases.some((p) => normalizePhrase(p.text) === key));
}

// ------------------------------------------------------------------ cartridge codes (the real NES decoder)

export const ALPHABET = "APZLGITYEOXUKSVN";

export function normalizeCode(raw) {
  return raw.replace(/[ \-_]/g, "").toUpperCase();
}

/** Decodes a 6 or 8 letter code into its ROM patch, or undefined if it isn't one. */
export function parseCode(raw) {
  const code = normalizeCode(raw);
  if (code.length !== 6 && code.length !== 8) return undefined;
  const n = [];
  for (const c of code) {
    const v = ALPHABET.indexOf(c);
    if (v < 0) return undefined;
    n.push(v);
  }
  const address = 0x8000 | ((n[3] & 7) << 12) | ((n[5] & 7) << 8) | ((n[4] & 8) << 8) | ((n[2] & 7) << 4)
    | ((n[1] & 8) << 4) | (n[4] & 7) | (n[3] & 8);
  let value;
  let compare = -1;
  if (code.length === 6) {
    value = ((n[1] & 7) << 4) | ((n[0] & 8) << 4) | (n[0] & 7) | (n[5] & 8);
  } else {
    value = ((n[1] & 7) << 4) | ((n[0] & 8) << 4) | (n[0] & 7) | (n[7] & 8);
    compare = ((n[7] & 7) << 4) | ((n[6] & 8) << 4) | (n[6] & 7) | (n[5] & 8);
  }
  return { letters: code, address, value, compare };
}

const hex = (v, width) => v.toString(16).toUpperCase().padStart(width, "0");

export function patchString(code) {
  if (code.letters.length === 8) return `$${hex(code.address, 4)}?${hex(code.compare, 2)}:${hex(code.value, 2)}`;
  return `$${hex(code.address, 4)}:${hex(code.value, 2)}`;
}

/** Same number as the Java version's fingerprint (32-bit integer maths), so a code glitches the same way. */
export function fingerprint(code) {
  let h = (Math.imul(code.address, 31) + code.value) | 0;
  h = (Math.imul(h, 31) + code.compare) | 0;
  h ^= h >>> 16;
  h = Math.imul(h, 0x45d9f3b);
  h ^= h >>> 16;
  return h & 0x7fffffff;
}

// ------------------------------------------------------------------ matching typed input

export const MAX_CODES = 3;
export const MAX_REPEATS = 10;

function result(fields) {
  return { cheats: [], unknown: [], decoded: [], invalid: [], tooMany: false, unknownCheat: undefined, repeats: 1, ...fields };
}

function classicHit(cheat, input) {
  const bangs = [...input].filter((c) => c === "!").length;
  return result({ cheats: [cheat], repeats: cheat.kind === "instant" ? Math.min(MAX_REPEATS, 1 + bangs) : 1 });
}

/** Input from the cheat field: a classic phrase, or cartridge codes typed there by mistake. */
export function matchClassic(input) {
  const classic = findClassic(input);
  if (classic) return classicHit(classic, input);
  const genie = match(input);
  if (genie.cheats.length || genie.unknown.length) return genie;
  return result({ unknownCheat: input.trim() });
}

/** Input from the code lines: up to three cartridge codes (or a classic phrase). */
export function match(input) {
  const classic = findClassic(input);
  if (classic) return classicHit(classic, input);
  const tokens = input.trim().split(/[\s,+]+/).filter((t) => t.trim()).map(normalizeCode);
  const invalid = [];
  const valid = [];
  const decoded = [];
  for (const token of tokens) {
    const code = parseCode(token);
    if (!code) invalid.push(token);
    else if (!valid.includes(code.letters)) {
      valid.push(code.letters);
      decoded.push(code);
    }
  }
  if (valid.length > MAX_CODES) return result({ invalid, tooMany: true });
  // Multi-code cheats first, so YSAOPE + YEAOZA + YEAPYA wins over any single-code use.
  const candidates = [];
  for (const cheat of CHEATS) for (const alt of cheat.alternatives) candidates.push({ cheat, codes: alt });
  candidates.sort((a, b2) => b2.codes.length - a.codes.length);
  const remaining = new Set(valid);
  const cheats = [];
  for (const c of candidates) {
    if (c.codes.length && c.codes.every((x) => remaining.has(x)) && !cheats.includes(c.cheat)) {
      c.codes.forEach((x) => remaining.delete(x));
      cheats.push(c.cheat);
    }
  }
  const unknown = decoded.filter((code) => remaining.has(code.letters));
  return result({ cheats, unknown, decoded, invalid });
}
