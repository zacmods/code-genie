package com.zacmods.codegenie;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import com.zacmods.codegenie.core.Cheat;

/** {@code config/codegenie.json}. Created with defaults on first launch. */
public final class GenieConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Who may use codes when other players are in the world. Alone in singleplayer, codes always work. */
	public enum Access { OFF, OPS, EVERYONE }

	/**
	 * Who may use codes when anyone else is in the world: "ops" (default, operators only),
	 * "everyone", or "off". Permission mods can grant or deny the node {@code codegenie:use}.
	 * Playing alone in singleplayer, codes always work, with or without Allow Cheats.
	 */
	public String access = "ops";

	/** Tell everyone else in chat when someone enters a code (only when other players are online). */
	public boolean announceCodes = true;

	/**
	 * Cheats never give an edge against other players: god mode, invincibility, Starman, BAGUVIX
	 * and extra lives don't protect you from player attacks, one-hit kills don't work on players,
	 * and Black Sheep Wall doesn't reveal players.
	 */
	public boolean protectOtherPlayers = true;

	/**
	 * Like a real cheat cartridge changing the whole game: a code entered by anyone applies to everyone.
	 * Toggles turn on or off for all players; rewards (items, effects, lives) go to everyone online.
	 * Location-based cheats (warps, spawns, Ice Beam, map reveal, Skyfall) still affect only the one who entered them.
	 */
	public boolean sharedCartridge = false;

	/**
	 * Tell players how to use Code Genie when they join: a toast for players with the mod,
	 * a chat line (first 3 joins, until they enter a code) for players without it.
	 */
	public boolean joinHint = true;

	/** Unknown-but-valid codes produce a harmless random "glitch", like poking random bytes on the real thing. */
	public boolean allowGlitchCodes = true;

	/** Allow the World 8 warp (teleports players to The End). */
	public boolean allowWarp = true;

	/** Cheats to switch off, by name, e.g. ["INVINCIBILITY", "P_WING"]. */
	public List<String> disabledCheats = new ArrayList<>();

	public Access accessMode() {
		try {
			return Access.valueOf(access == null ? "OPS" : access.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return Access.OPS;
		}
	}

	public boolean isDisabled(Cheat cheat) {
		if (cheat == Cheat.WARP_WORLD_8 && !allowWarp) {
			return true;
		}

		for (String name : disabledCheats) {
			if (name != null && name.trim().toUpperCase(Locale.ROOT).equals(cheat.name())) {
				return true;
			}
		}

		return false;
	}

	public static GenieConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("codegenie.json");
		GenieConfig config = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = GSON.fromJson(reader, GenieConfig.class);
			} catch (Exception e) {
				CodeGenie.LOGGER.warn("Could not read {}, using defaults", path, e);
			}
		}

		if (config == null) {
			config = new GenieConfig();
		}

		if (config.disabledCheats == null) {
			config.disabledCheats = new ArrayList<>();
		}

		try {
			Files.createDirectories(path.getParent());

			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			CodeGenie.LOGGER.warn("Could not write {}", path, e);
		}

		return config;
	}
}
