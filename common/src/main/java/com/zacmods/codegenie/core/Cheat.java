package com.zacmods.codegenie.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The codebook, in two sections:
 *
 * <ul>
 *   <li>{@link Section#CARTRIDGE}: real, published NES cartridge codes (6 or 8 letters,
 *   up to three at once).</li>
 *   <li>{@link Section#CLASSIC}: famous typed-in cheats from other games (Konami code,
 *   IDDQD, HESOYAM, ...), entered as a phrase. Spaces, punctuation and case are ignored,
 *   and arrow characters count as U/D/L/R, so phone-number cheats like 1-999-887-853 work too.</li>
 * </ul>
 *
 * <p>Any cheat can also have <b>aliases</b>: the same cheat from another game or platform
 * (e.g. GTA San Andreas phrase and code versions, GTA V phone numbers, the same "god mode"
 * from Doom, StarCraft and Duke Nukem 3D).
 *
 * <p>Simple cheats are pure data: effects to apply, items to give, lives to bank, mobs to
 * spawn. CheatEngine applies those generically, and only has custom code for the unusual ones.
 *
 * <p>Pure Java (no Minecraft classes) so it can be unit-tested on its own.
 */
public enum Cheat {
	// ============================================================== Cartridge codes (NES)
	INFINITE_LIVES(gg(Kind.TOGGLE, "Infinite Lives", "Super Mario Bros.", "Infinite lives",
			"A fatal blow becomes a 1-UP: you pop back up at full health.")
			.codes("SXIOPO")
			.alias("BUDDHA", "Half-Life 2 (can't die)")),
	MEGA_JUMP(gg(Kind.TOGGLE, "Mega Jump", "Super Mario Bros.", "Super jump",
			"Jump Boost IV and no fall damage.")
			.codes("APZLGG").codes("APZLGK")
			.effect("jump_boost", 3)),
	SUPER_SPEED(gg(Kind.TOGGLE, "Turbo Mode", "Super Mario Bros.", "Super speed game",
			"Speed III and Haste II.")
			.codes("YZXLNY")
			.effect("speed", 2).effect("haste", 1)
			.alias("CATCHME", "GTA V (fast running)").alias("1-999-2288-463", "GTA V phone")),
	STARMAN(gg(Kind.INSTANT, "Starman", "Super Mario Bros.", "Invincibility, walk right through enemies",
			"20 seconds of invincibility. Hostile mobs you touch are knocked out.")
			.codes("UATIUE")
			.star().effect("speed", 20, 1).effect("glowing", 20, 0)
			.banner("\u2605 INVINCIBLE! \u2605")),
	WARP_WORLD_8(gg(Kind.INSTANT, "Warp to World 8", "Super Mario Bros.", "Start on World 8 (enter all three codes)",
			"Warps you to The End. Enter it again in The End to warp back.")
			.codes("YSAOPE", "YEAOZA", "YEAPYA")),
	INFINITE_HEALTH(gg(Kind.TOGGLE, "Infinite Health", "The Legend of Zelda", "Infinite health",
			"Regeneration III that never runs out.")
			.codes("SXVUZUSE")
			.effect("regeneration", 2)),
	INFINITE_RUPEES(gg(Kind.INSTANT, "Rupee Jackpot", "The Legend of Zelda", "Infinite rupees",
			"A stack of emeralds, every time you enter it.")
			.codes("SZVXASVK")
			.give("emerald", 64)),
	INFINITE_ENERGY(gg(Kind.TOGGLE, "Infinite Energy", "Mega Man 2", "Infinite energy",
			"Your hunger bar never drains.")
			.codes("SXXTPSSE")
			.alias("IAMNEVERHUNGRY", "GTA: San Andreas (never hungry)").alias("AEDUWNV", "GTA: San Andreas")),
	INVINCIBILITY(gg(Kind.TOGGLE, "Invincibility", "Mega Man 2", "Invincibility",
			"You take no damage (except /kill and the void).")
			.codes("EIUGVTEY")),
	THIRTY_LIVES(gg(Kind.INSTANT, "30 Lives", "Contra", "Players start with 30 lives",
			"Banks 30 extra lives. Each one saves you from a death.")
			.codes("IPVGZGZE")
			.lives(30)),
	FREEZE_ENEMIES(gg(Kind.INSTANT, "Ice Beam", "Metroid", "Enemies are frozen",
			"Hostile mobs within 16 blocks are frozen in place for 15 seconds.")
			.codes("XXUAAA")),
	INFINITE_HEARTS(gg(Kind.TOGGLE, "Infinite Hearts", "Castlevania", "Infinite hearts",
			"Ten golden hearts that refill every 10 seconds.")
			.codes("KZUIUZKA")
			.effect("absorption", 4)),
	ONE_PUNCH_KO(gg(Kind.TOGGLE, "One-Punch KO", "Mike Tyson's Punch-Out!!", "Knock out opponent with 1 punch",
			"Anything you hit goes down in one hit (except other players).")
			.codes("AAVETLGA")
			.alias("STINGLIKEABEE", "GTA: San Andreas (one-hit punches)").alias("IAVENJQ", "GTA: San Andreas")),
	P_WING(gg(Kind.TOGGLE, "P-Wing", "Super Mario Bros. 3", "Fly forever until hit",
			"You can fly in Survival, until something hits you.")
			.codes("NNOXXGEE")),

	// ============================================================== Classic: Nintendo / Sega / Konami
	KONAMI(classic(Kind.INSTANT, "Konami Code", "Contra / Gradius", "30 lives",
			"Banks 30 extra lives (up to 99). Use your arrow keys, then B A.")
			.phrase("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA")
			.alias("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA START", "Contra")
			.alias("\u2191\u2191\u2193\u2193\u2190\u2192\u2190\u2192BA SELECT START", "Contra (2 players)")
			.alias("UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A", "spelled out")
			.alias("UP UP DOWN DOWN LEFT RIGHT LEFT RIGHT B A START", "spelled out")
			.lives(30)),
	SUPER_C(classic(Kind.INSTANT, "10 Lives", "Super C", "10 lives (30 in Japan)",
			"Banks 10 extra lives.")
			.phrase("\u2192\u2190\u2193\u2191AB")
			.alias("\u2192\u2190\u2193\u2191AB START", "Super C")
			.alias("RIGHT LEFT DOWN UP A B", "spelled out")
			.lives(10)),
	JUSTIN_BAILEY(classic(Kind.INSTANT, "Justin Bailey", "Metroid", "Start mid-game, powered up, suit off",
			"10 minutes of extra hearts (energy tanks), speed and jump, plus a crossbow and rocket \"missiles\".")
			.phrase("JUSTIN BAILEY")
			.heal().effect("health_boost", 600, 3).effect("speed", 600, 0).effect("jump_boost", 600, 1)
			.give("crossbow", 1).give("firework_rocket", 32)
			.banner("SUIT OFF. POWERED UP.")),
	NARPAS_SWORD(classic(Kind.INSTANT, "NARPAS SWORD", "Metroid", "Invincibility and infinite missiles",
			"10 minutes of near-invulnerability, a crossbow and 64 rocket \"missiles\".")
			.phrase("NARPAS SWORD")
			.alias("NARPAS SWORD0 000000 000000", "Metroid (full password)")
			.effect("resistance", 600, 4).give("crossbow", 1).give("firework_rocket", 64)),
	KID_ICARUS(classic(Kind.INSTANT, "Bottles of Life", "Kid Icarus", "Start at stage 2-4, invincible, endless Bottles of Life",
			"8 golden apples and 10 minutes of Regeneration II.")
			.phrase("ICARUS FIGHTS MEDUSA ANGELS")
			.give("golden_apple", 8).effect("regeneration", 600, 1)),
	SUPER_SONIC(classic(Kind.INSTANT, "Super Sonic", "Sonic the Hedgehog 2", "All 7 Chaos Emeralds (sound test 4, 1, 2, 6)",
			"20 seconds of invincibility at top speed. Hostile mobs you touch are knocked out.")
			.phrase("4 1 2 6")
			.alias("04 01 02 06", "Sonic 2 sound test")
			.star().effect("speed", 20, 3).effect("glowing", 20, 0)
			.banner("SUPER SONIC!")),
	PUNCH_OUT(classic(Kind.INSTANT, "Title Fight", "Mike Tyson's Punch-Out!!", "Skip straight to the final bout",
			"A Vindicator steps into the ring with you. Good luck.")
			.phrase("007 373 5963")
			.spawn("vindicator", 1)
			.banner("TITLE FIGHT!")),
	BLOOD_CODE(classic(Kind.TOGGLE, "Blood Code", "Mortal Kombat (Genesis)", "Turns the blood back on",
			"Anything you hit bleeds, and your kills burst in red.")
			.phrase("ABACABB")
			.alias("2 1 2 \u2191 \u2193", "Mortal Kombat (Master System)")
			.alias("2 1 2 \u2193 \u2191", "Mortal Kombat (Game Gear)")
			.alias("VAMPIRE", "Mortal Kombat (Amiga)")
			.alias("NASTYLIMBSCHEAT", "GTA III (more gore)")),
	DK_MODE(classic(Kind.TOGGLE, "DK Mode", "GoldenEye 007", "Big heads",
			"Every creature's head is huge. (What you see; needs the mod on your client.)")
			.phrase("DK MODE")
			.alias("BIG HEAD MODE", "nickname")),

	// ============================================================== Classic: shooters
	GOD_MODE(classic(Kind.TOGGLE, "God Mode", "Doom", "Invulnerability",
			"You take no damage (except /kill and the void).")
			.phrase("IDDQD")
			.alias("POWER OVERWHELMING", "StarCraft")
			.alias("TERRIBLETERRIBLEDAMAGE", "StarCraft II")
			.alias("IT IS A GOOD DAY TO DIE", "Warcraft II")
			.alias("DNKROZ", "Duke Nukem 3D").alias("DNCORNHOLIO", "Duke Nukem 3D")
			.alias("QUICKEN", "Heretic").alias("SATAN", "Hexen")
			.alias("GOD", "Half-Life").alias("TGM", "Skyrim / Oblivion / Fallout")
			.alias("YOUCANTLEAVEMEALONE", "GTA: Vice City")),
	IDKFA(classic(Kind.INSTANT, "Keys, Full Ammo", "Doom", "All weapons, full ammo, all keys, armor",
			"Full diamond armor, a diamond sword, bow, crossbow, shield and 128 arrows.")
			.phrase("IDKFA")
			.alias("IDFA", "Doom (no keys)").alias("DNSTUFF", "Duke Nukem 3D").alias("RAMBO", "Heretic")
			.alias("NRA", "Hexen").alias("IMPULSE 101", "Half-Life")
			.give("diamond_helmet", 1).give("diamond_chestplate", 1).give("diamond_leggings", 1).give("diamond_boots", 1)
			.give("diamond_sword", 1).give("bow", 1).give("crossbow", 1).give("shield", 1).give("arrow", 64).give("arrow", 64)
			.banner("VERY HAPPY AMMO ADDED")),
	IDBEHOLDV(classic(Kind.INSTANT, "Invulnerability Sphere", "Doom", "Temporary invulnerability",
			"30 seconds of near-invulnerability.")
			.phrase("IDBEHOLDV")
			.effect("resistance", 30, 4)),
	IDBEHOLDS(classic(Kind.INSTANT, "Berserk", "Doom", "Berserk pack",
			"Full health and Strength III for a minute.")
			.phrase("IDBEHOLDS")
			.heal().effect("strength", 60, 2)),
	IDBEHOLDI(classic(Kind.INSTANT, "Partial Invisibility", "Doom", "Temporary invisibility",
			"A minute of invisibility.")
			.phrase("IDBEHOLDI")
			.effect("invisibility", 60, 0)),
	IDBEHOLDR(classic(Kind.INSTANT, "Radiation Suit", "Doom", "Radiation shielding suit",
			"A minute of Fire Resistance, for walking on lava like it's nukage.")
			.phrase("IDBEHOLDR")
			.effect("fire_resistance", 60, 0)),
	IDBEHOLDL(classic(Kind.INSTANT, "Light Amp Visor", "Doom", "Light amplification visor",
			"Two minutes of Night Vision.")
			.phrase("IDBEHOLDL")
			.effect("night_vision", 120, 0)),
	IDCHOPPERS(classic(Kind.INSTANT, "Chainsaw", "Doom", "Chainsaw",
			"A diamond axe, the closest thing Minecraft has.")
			.phrase("IDCHOPPERS")
			.give("diamond_axe", 1)
			.says("... doesn't suck - GM")),
	WHOS_YOUR_DADDY(classic(Kind.TOGGLE, "Who's Your Daddy", "Warcraft III", "Invulnerable, one-hit kills",
			"No damage, and anything you hit dies in one hit (other players excepted).")
			.phrase("WHOSYOURDADDY")),

	// ============================================================== Classic: Grand Theft Auto
	HESOYAM(classic(Kind.INSTANT, "Health, Armor, $250k", "GTA: San Andreas", "Health, armor and $250,000",
			"Full health and food, 8 golden hearts of \"armor\", and 25 emeralds.")
			.phrase("HESOYAM")
			.alias("INEEDSOMEHELP", "GTA: San Andreas (phrase)")
			.heal().feed().effect("absorption", 120, 3).give("emerald", 25)
			.banner("CHEAT ACTIVATED")),
	HEALTH_ARMOR(classic(Kind.INSTANT, "Max Health and Armor", "GTA V", "Max health and armor",
			"Full health and 8 golden hearts of \"armor\".")
			.phrase("TURTLE")
			.alias("1-999-887-853", "GTA V phone")
			.heal().effect("absorption", 120, 3)
			.banner("CHEAT ACTIVATED")),
	FULL_HEALTH(classic(Kind.INSTANT, "Full Health", "GTA III", "100% health",
			"Full health.")
			.phrase("GESUNDHEIT")
			.alias("ASPIRINE", "GTA: Vice City").alias("PONCE", "Heretic").alias("CLUBMED", "Hexen")
			.heal()),
	FULL_ARMOR(classic(Kind.INSTANT, "Full Armor", "GTA III", "Full armor",
			"8 golden hearts of \"armor\" for 2 minutes.")
			.phrase("TORTOISE")
			.alias("TURTOISE", "GTA III (v1.0)").alias("PRECIOUSPROTECTION", "GTA: Vice City")
			.effect("absorption", 120, 3)),
	PAINKILLER(classic(Kind.INSTANT, "Painkiller", "GTA V", "Invincibility for 5 minutes",
			"5 minutes of near-invulnerability.")
			.phrase("PAINKILLER")
			.alias("1-999-7246-545-537", "GTA V phone")
			.effect("resistance", 300, 4)),
	WEAPON_SET(classic(Kind.INSTANT, "Weapon Set", "GTA: San Andreas", "A set of weapons",
			"An iron sword, bow, crossbow and 64 arrows.")
			.phrase("THUGSARMOURY")
			.alias("LXGIWYL", "GTA: San Andreas (set 1)")
			.alias("PROFESSIONALSKIT", "GTA: San Andreas (set 2)").alias("KJKSZPJ", "GTA: San Andreas (set 2)")
			.alias("NUTTERSTOYS", "GTA: San Andreas (set 3)").alias("UZUMYMW", "GTA: San Andreas (set 3)")
			.alias("THUGSTOOLS", "GTA: Vice City").alias("PROFESSIONALTOOLS", "GTA: Vice City").alias("NUTTERTOOLS", "GTA: Vice City")
			.alias("GUNSGUNSGUNS", "GTA III")
			.alias("TOOLUP", "GTA V").alias("1-999-866-587", "GTA V phone")
			.give("iron_sword", 1).give("bow", 1).give("crossbow", 1).give("arrow", 64)
			.banner("CHEAT ACTIVATED")),
	BAGUVIX(classic(Kind.TOGGLE, "Semi-Infinite Health", "GTA: San Andreas", "Bulletproof, fireproof, explosion-proof",
			"Immune to arrows and projectiles, fire, lava and explosions. Falls and drowning still hurt.")
			.phrase("BAGUVIX")
			.alias("NOONECANHURTME", "GTA: San Andreas (phrase)")),
	AEZAKMI(classic(Kind.TOGGLE, "Never Wanted", "GTA: San Andreas", "Never get a wanted level",
			"Permanent invisibility, so mobs mostly leave you alone.")
			.phrase("AEZAKMI")
			.alias("IDOASIPLEASE", "GTA: San Andreas (phrase)")
			.effect("invisibility", 0)),
	LOSE_THE_HEAT(classic(Kind.INSTANT, "Lose the Heat", "GTA: San Andreas", "Clear your wanted level",
			"30 seconds of invisibility to slip away.")
			.phrase("TURNDOWNTHEHEAT")
			.alias("ASNAEB", "GTA: San Andreas")
			.alias("LEAVEMEALONE", "GTA: Vice City").alias("NOPOLICEPLEASE", "GTA III")
			.alias("LAWYERUP", "GTA V").alias("1-999-5299-3787", "GTA V phone")
			.effect("invisibility", 30, 0)
			.banner("WANTED LEVEL CLEARED")),
	ROCKETMAN(classic(Kind.INSTANT, "Jetpack", "GTA: San Andreas", "Spawn a jetpack",
			"An elytra and 32 firework rockets.")
			.phrase("ROCKETMAN")
			.alias("YECGAA", "GTA: San Andreas")
			.give("elytra", 1).give("firework_rocket", 32)
			.banner("CHEAT ACTIVATED")),
	KANGAROO(classic(Kind.TOGGLE, "Kangaroo", "GTA: San Andreas", "Mega jump",
			"Jump Boost VII and no fall damage.")
			.phrase("KANGAROO")
			.alias("LFGMHAL", "GTA: San Andreas")
			.alias("HOPTOIT", "GTA V").alias("1-999-467-8648", "GTA V phone")
			.effect("jump_boost", 6)),
	CVWKXAM(classic(Kind.TOGGLE, "Infinite Oxygen", "GTA: San Andreas", "Infinite oxygen",
			"Permanent Water Breathing.")
			.phrase("CVWKXAM")
			.effect("water_breathing", 0)),
	AIYPWZQP(classic(Kind.INSTANT, "Parachute", "GTA: San Andreas", "Spawn a parachute",
			"60 seconds of Slow Falling.")
			.phrase("AIYPWZQP")
			.alias("LETSGOBASEJUMPING", "GTA: San Andreas (phrase)")
			.alias("SKYDIVE", "GTA V").alias("1-999-759-3483", "GTA V phone")
			.effect("slow_falling", 60, 0)
			.banner("CHEAT ACTIVATED")),
	SKYFALL(classic(Kind.INSTANT, "Skyfall", "GTA V", "Drop from the sky",
			"Launches you 150 blocks straight up. Bring a parachute (AIYPWZQP).")
			.phrase("SKYFALL")
			.skyfall()),
	LIQUOR(classic(Kind.INSTANT, "Drunk Mode", "GTA V", "Drunk mode",
			"A minute of Nausea.")
			.phrase("LIQUOR")
			.alias("1-999-547-861", "GTA V phone")
			.effect("nausea", 60, 0)),
	GOTGILLS(classic(Kind.INSTANT, "Fast Swimming", "GTA V", "Faster swimming",
			"5 minutes of Dolphin's Grace.")
			.phrase("GOTGILLS")
			.alias("1-999-4684-4557", "GTA V phone")
			.effect("dolphins_grace", 300, 0)),

	// ============================================================== Classic: strategy and sims
	SHOW_ME_THE_MONEY(classic(Kind.INSTANT, "Show Me the Money", "StarCraft", "10,000 minerals and gas",
			"16 diamonds and 64 iron ingots.")
			.phrase("SHOW ME THE MONEY")
			.alias("WHATS MINE IS MINE", "StarCraft (minerals)")
			.alias("WHORUNBARTERTOWN", "StarCraft II")
			.give("diamond", 16).give("iron_ingot", 64)),
	BLACK_SHEEP_WALL(classic(Kind.INSTANT, "Black Sheep Wall", "StarCraft", "Reveal the map",
			"Night Vision for 2 minutes, and every creature within 96 blocks glows for 1 minute.")
			.phrase("BLACK SHEEP WALL")
			.alias("WAR AINT WHAT IT USED TO BE", "StarCraft (no fog of war)")
			.alias("TOOKTHEREDPILL", "StarCraft II")
			.alias("ON SCREEN", "Warcraft II").alias("ISEEDEADPEOPLE", "Warcraft III")
			.alias("MARCO", "Age of Empires II").alias("POLO", "Age of Empires II")
			.alias("IDBEHOLDA", "Doom (computer map)")),
	OPERATION_CWAL(classic(Kind.TOGGLE, "Operation CWAL", "StarCraft", "Build faster",
			"Haste V.")
			.phrase("OPERATION CWAL")
			.alias("MAKE IT SO", "Warcraft II").alias("WARPTEN", "Warcraft III").alias("AEGIS", "Age of Empires II")
			.effect("haste", 4)),
	NO_COW_LEVEL(classic(Kind.INSTANT, "There Is No Cow Level", "StarCraft / Diablo", "Instant win",
			"There is now. Eight cows appear around you.")
			.phrase("THERE IS NO COW LEVEL")
			.spawn("cow", 8)
			.says("There is a cow level now.")),
	GREED_IS_GOOD(classic(Kind.INSTANT, "Greed Is Good", "Warcraft III", "Gold and lumber",
			"64 gold ingots and 64 oak logs.")
			.phrase("GREEDISGOOD")
			.alias("GLITTERING PRIZES", "Warcraft II")
			.give("gold_ingot", 64).give("oak_log", 64)),
	ROBIN_HOOD(classic(Kind.INSTANT, "Robin Hood", "Age of Empires II", "1,000 gold",
			"64 gold ingots.")
			.phrase("ROBIN HOOD")
			.alias("KEYSERSOZE", "Warcraft III (gold)")
			.give("gold_ingot", 64)),
	LUMBERJACK(classic(Kind.INSTANT, "Lumberjack", "Age of Empires II", "1,000 wood",
			"64 oak logs.")
			.phrase("LUMBERJACK")
			.alias("LEAFITTOME", "Warcraft III (lumber)")
			.give("oak_log", 64)),
	CHEESE_STEAK(classic(Kind.INSTANT, "Cheese Steak Jimmy's", "Age of Empires II", "1,000 food",
			"32 steaks.")
			.phrase("CHEESE STEAK JIMMY'S")
			.give("cooked_beef", 32)),
	ROCK_ON(classic(Kind.INSTANT, "Rock On", "Age of Empires II", "1,000 stone",
			"64 cobblestone.")
			.phrase("ROCK ON")
			.give("cobblestone", 64)),
	COBRA_CAR(classic(Kind.INSTANT, "Cobra Car", "Age of Empires II", "A machine-gun sports car",
			"A horse and a saddle. You'll have to tame it yourself.")
			.phrase("HOW DO YOU TURN THIS ON")
			.spawn("horse", 1).give("saddle", 1)),
	ROSEBUD(classic(Kind.INSTANT, "Rosebud", "The Sims", "+1,000 Simoleons",
			"10 emeralds. Add ;! after it to repeat, like rosebud;!;!;!")
			.phrase("ROSEBUD")
			.alias("KLAPAUCIUS", "The Sims (unpatched)").alias("KACHING", "The Sims 2 and later")
			.give("emerald", 10)),
	MOTHERLODE(classic(Kind.INSTANT, "Motherlode", "The Sims 2", "+50,000 Simoleons",
			"16 emerald blocks.")
			.phrase("MOTHERLODE")
			.alias("IFIWEREARICHMAN", "GTA III ($250,000)")
			.alias("WHYSOSERIOUS", "StarCraft II (5 million credits)")
			.give("emerald_block", 16));

	public enum Section { CARTRIDGE, CLASSIC }

	public enum Kind { TOGGLE, INSTANT }

	/** A typed phrase and where it comes from. */
	public record Alias(String text, String source) {
	}

	/** An effect by registry id. For toggles {@code seconds} is ignored (kept topped up while on). */
	public record EffectSpec(String id, int seconds, int amplifier) {
	}

	public record ItemSpec(String id, int count) {
	}

	public final Section section;
	public final Kind kind;
	public final String title;
	public final String game;
	public final String originalEffect;
	public final String minecraftEffect;
	/** Cartridge codes only: each alternative is a set of codes that must all be entered together. */
	public final List<List<String>> alternatives;
	/** Typed phrases: the primary phrase (classic cheats) first, then aliases from other games/platforms. */
	public final List<Alias> phrases;

	public final List<EffectSpec> effects;
	public final List<ItemSpec> items;
	public final int lives;
	public final boolean heal;
	public final boolean feed;
	public final boolean star;
	public final boolean skyfall;
	public final String spawnId;
	public final int spawnCount;
	public final String banner;
	public final String says;

	Cheat(Spec s) {
		this.section = s.section;
		this.kind = s.kind;
		this.title = s.title;
		this.game = s.game;
		this.originalEffect = s.originalEffect;
		this.minecraftEffect = s.minecraftEffect;
		this.alternatives = List.copyOf(s.codes);
		this.phrases = List.copyOf(s.phrases);
		this.effects = List.copyOf(s.effects);
		this.items = List.copyOf(s.items);
		this.lives = s.lives;
		this.heal = s.heal;
		this.feed = s.feed;
		this.star = s.star;
		this.skyfall = s.skyfall;
		this.spawnId = s.spawnId;
		this.spawnCount = s.spawnCount;
		this.banner = s.banner;
		this.says = s.says;
	}

	/** Primary code(s) for display: "YSAOPE + YEAOZA + YEAPYA" or "POWER OVERWHELMING". */
	public String displayCode() {
		if (section == Section.CLASSIC) {
			return phrases.isEmpty() ? "" : phrases.get(0).text();
		}

		return alternatives.isEmpty() ? "" : String.join(" + ", alternatives.get(0));
	}

	/** Every alternative way to enter this cheat, besides {@link #displayCode()}. */
	public List<Alias> aliases() {
		List<Alias> list = new ArrayList<>();

		for (int i = 1; i < alternatives.size(); i++) {
			list.add(new Alias(String.join(" + ", alternatives.get(i)), game));
		}

		list.addAll(section == Section.CLASSIC && !phrases.isEmpty() ? phrases.subList(1, phrases.size()) : phrases);
		return list;
	}

	/** Scoreboard-tag-safe id, e.g. {@code codegenie.infinite_lives}. */
	public String tag() {
		return "codegenie." + name().toLowerCase(Locale.ROOT);
	}

	/**
	 * Normalizes a typed cheat phrase: arrows become U/D/L/R, then everything except
	 * letters and digits is dropped and the rest upper-cased.
	 * {@code "power overwhelming"} and {@code "Power-Overwhelming!"} both become {@code POWEROVERWHELMING}.
	 */
	public static String normalizePhrase(String raw) {
		StringBuilder sb = new StringBuilder(raw.length());

		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);

			switch (c) {
				case '\u2191' -> sb.append('U');
				case '\u2193' -> sb.append('D');
				case '\u2190' -> sb.append('L');
				case '\u2192' -> sb.append('R');
				default -> {
					if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
						sb.append(Character.toUpperCase(c));
					}
				}
			}
		}

		return sb.toString();
	}

	/** Matches any phrase or alias of any cheat (cartridge-code cheats can have typed aliases too). */
	public static Optional<Cheat> findClassic(String raw) {
		String key = normalizePhrase(raw);

		if (key.isEmpty()) {
			return Optional.empty();
		}

		for (Cheat cheat : values()) {
			for (Alias phrase : cheat.phrases) {
				if (normalizePhrase(phrase.text()).equals(key)) {
					return Optional.of(cheat);
				}
			}
		}

		return Optional.empty();
	}

	// ------------------------------------------------------------------ builder

	private static Spec gg(Kind kind, String title, String game, String originalEffect, String minecraftEffect) {
		return new Spec(Section.CARTRIDGE, kind, title, game, originalEffect, minecraftEffect);
	}

	private static Spec classic(Kind kind, String title, String game, String originalEffect, String minecraftEffect) {
		return new Spec(Section.CLASSIC, kind, title, game, originalEffect, minecraftEffect);
	}

	private static final class Spec {
		final Section section;
		final Kind kind;
		final String title;
		final String game;
		final String originalEffect;
		final String minecraftEffect;
		final List<List<String>> codes = new ArrayList<>();
		final List<Alias> phrases = new ArrayList<>();
		final List<EffectSpec> effects = new ArrayList<>();
		final List<ItemSpec> items = new ArrayList<>();
		int lives;
		boolean heal;
		boolean feed;
		boolean star;
		boolean skyfall;
		String spawnId;
		int spawnCount;
		String banner;
		String says;

		Spec(Section section, Kind kind, String title, String game, String originalEffect, String minecraftEffect) {
			this.section = section;
			this.kind = kind;
			this.title = title;
			this.game = game;
			this.originalEffect = originalEffect;
			this.minecraftEffect = minecraftEffect;
		}

		/** One cartridge-code alternative: all of these codes entered together. */
		Spec codes(String... set) {
			this.codes.add(List.of(set));
			return this;
		}

		/** The primary phrase of a classic cheat, from this cheat's own game. */
		Spec phrase(String text) {
			this.phrases.add(new Alias(text, this.game));
			return this;
		}

		Spec alias(String text, String source) {
			this.phrases.add(new Alias(text, source));
			return this;
		}

		/** A toggle's effect, kept topped up while the cheat is on. */
		Spec effect(String id, int amplifier) {
			this.effects.add(new EffectSpec(id, 0, amplifier));
			return this;
		}

		/** An instant cheat's effect, applied for {@code seconds}. */
		Spec effect(String id, int seconds, int amplifier) {
			this.effects.add(new EffectSpec(id, seconds, amplifier));
			return this;
		}

		Spec give(String id, int count) {
			this.items.add(new ItemSpec(id, count));
			return this;
		}

		Spec lives(int lives) {
			this.lives = lives;
			return this;
		}

		Spec heal() {
			this.heal = true;
			return this;
		}

		Spec feed() {
			this.feed = true;
			return this;
		}

		Spec star() {
			this.star = true;
			return this;
		}

		Spec skyfall() {
			this.skyfall = true;
			return this;
		}

		Spec spawn(String id, int count) {
			this.spawnId = id;
			this.spawnCount = count;
			return this;
		}

		Spec banner(String text) {
			this.banner = text;
			return this;
		}

		Spec says(String text) {
			this.says = text;
			return this;
		}
	}
}
