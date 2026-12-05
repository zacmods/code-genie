package com.zacmods.codegenie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.server.permissions.PermissionLevel;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;

import com.zacmods.codegenie.core.Cheat;
import com.zacmods.codegenie.core.CodeMatcher;
import com.zacmods.codegenie.core.GenieCode;

/**
 * Everything the codes actually do.
 *
 * <p>Toggle cheats are stored as scoreboard tags on the player ({@code codegenie.<cheat>}),
 * so they survive relogs and server restarts, and are copied across respawns. Every second
 * the engine re-applies their effects, so milk or death only interrupts them briefly.
 */
public final class CheatEngine {
	private static final String LIVES_PREFIX = "codegenie.lives.";
	private static final int MAX_LIVES = 99;
	private static final int STAR_TICKS = 20 * 20;

	/** BAGUVIX: "bulletproof, fireproof, explosion-proof". */
	private static final Set<String> BAGUVIX_IMMUNE = Set.of(
			"minecraft:arrow", "minecraft:trident", "minecraft:mob_projectile", "minecraft:thrown", "minecraft:spit",
			"minecraft:wind_charge", "minecraft:fireball", "minecraft:unattributed_fireball", "minecraft:wither_skull",
			"minecraft:fireworks", "minecraft:in_fire", "minecraft:on_fire", "minecraft:campfire", "minecraft:lava",
			"minecraft:hot_floor", "minecraft:explosion", "minecraft:player_explosion");

	private static final DustParticleOptions BLOOD_DARK = new DustParticleOptions(0xFF7A0000, 1.6F);
	private static final DustParticleOptions BLOOD_BRIGHT = new DustParticleOptions(0xFFC40000, 1.0F);

	private static final Map<UUID, Integer> STAR_TIMERS = new HashMap<>();
	/** Players whose codes are on hold because others are online and they lack permission. */
	private static final Set<UUID> PAUSED = new java.util.HashSet<>();
	/** Set while One-Punch deals its knockout hit, so that hit doesn't trigger another. */
	private static boolean knockingOut = false;
	/** Where World 8 warped you from, kept on the player so it survives restarts. */
	private static final String WARP_PREFIX = "codegenie.warp.";
	/** Set when a P-Wing flyer logs out mid-flight, so they're still flying when they come back. */
	private static final String WAS_FLYING_TAG = "codegenie.pwing_flying";

	private record WarpOrigin(ResourceKey<Level> dimension, double x, double y, double z, float yRot, float xRot) {
	}

	private CheatEngine() {
	}

	// ------------------------------------------------------------------ state

	public static boolean isOn(ServerPlayer player, Cheat cheat) {
		return player.entityTags().contains(cheat.tag());
	}

	/** On, and not disabled in the server config. */
	private static boolean isActive(ServerPlayer player, Cheat cheat) {
		return isOn(player, cheat) && !CodeGenie.config().isDisabled(cheat)
				&& (cheat == Cheat.DK_MODE || !PAUSED.contains(player.getUUID()));
	}

	public static int lives(ServerPlayer player) {
		for (String tag : player.entityTags()) {
			if (tag.startsWith(LIVES_PREFIX)) {
				try {
					return Integer.parseInt(tag.substring(LIVES_PREFIX.length()));
				} catch (NumberFormatException ignored) {
					return 0;
				}
			}
		}

		return 0;
	}

	private static void setLives(ServerPlayer player, int lives) {
		for (String tag : new ArrayList<>(player.entityTags())) {
			if (tag.startsWith(LIVES_PREFIX)) {
				player.removeTag(tag);
			}
		}

		if (lives > 0) {
			player.addTag(LIVES_PREFIX + Math.min(lives, MAX_LIVES));
		}
	}

	public static int starTicks(ServerPlayer player) {
		return STAR_TIMERS.getOrDefault(player.getUUID(), 0);
	}

	public static List<Cheat> activeToggles(ServerPlayer player) {
		List<Cheat> list = new ArrayList<>();

		for (Cheat cheat : Cheat.values()) {
			if (cheat.kind == Cheat.Kind.TOGGLE && isOn(player, cheat)) {
				list.add(cheat);
			}
		}

		return list;
	}

	/** {@code /genie off}: pull the cartridge out. */
	public static int unplugAll(ServerPlayer player) {
		int count = 0;

		for (Cheat cheat : activeToggles(player)) {
			player.removeTag(cheat.tag());
			cleanUp(player, cheat);
			count++;
		}

		return count;
	}

	/** Copies the codes (and banked lives) to the new player object after death or leaving The End. */
	public static void copyFrom(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
		for (String tag : oldPlayer.entityTags()) {
			if (tag.startsWith("codegenie.")) {
				newPlayer.addTag(tag);
			}
		}
	}

	// ------------------------------------------------------------------ multiplayer rules

	/**
	 * Alone in a singleplayer world, codes always work (no Allow Cheats needed). As soon as
	 * anyone else is in the world, or on a dedicated server, the {@code access} setting decides.
	 */
	public static boolean mayUseCodes(ServerPlayer player) {
		MinecraftServer server = Mc.level(player).getServer();

		if (!server.isDedicatedServer() && server.getPlayerList().getPlayers().size() <= 1) {
			return true;
		}

		PermissionContextOwner owner = (PermissionContextOwner) player;

		return switch (CodeGenie.config().accessMode()) {
			case OFF -> false;
			case EVERYONE -> owner.checkPermission(GenieCommand.USE_PERMISSION, PermissionLevel.ALL);
			case OPS -> owner.checkPermission(GenieCommand.USE_PERMISSION, PermissionLevel.GAMEMASTERS);
		};
	}

	private static boolean othersOnline(ServerPlayer player) {
		return Mc.level(player).getServer().getPlayerList().getPlayers().size() > 1;
	}

	/** Puts a player's codes on hold (or back on) when their permission changes, e.g. when a friend joins. */
	private static void updatePause(ServerPlayer player) {
		boolean allowed = CodeGenie.config().sharedCartridge || mayUseCodes(player);
		UUID id = player.getUUID();

		if (!allowed && PAUSED.add(id)) {
			boolean hadStar = STAR_TIMERS.remove(id) != null;
			boolean hadSomething = hadStar || lives(player) > 0;

			for (Cheat cheat : activeToggles(player)) {
				if (cheat != Cheat.DK_MODE) {
					cleanUp(player, cheat);
					hadSomething = true;
				}
			}

			if (hadSomething) {
				Mc.say(player, "Your codes are on hold while other players are here (you need permission to use them). "
						+ "They come back when you're alone again or are given permission.", ChatFormatting.GOLD);
			}
		} else if (allowed && PAUSED.remove(id)) {
			boolean hadSomething = lives(player) > 0;

			for (Cheat cheat : activeToggles(player)) {
				if (cheat != Cheat.DK_MODE) {
					maintain(player, cheat, true);
					hadSomething = true;
				}
			}

			if (hadSomething) {
				Mc.say(player, "Your codes are back on.", ChatFormatting.GREEN);
			}
		}
	}

	/** Warps, spawns and area effects stay with the person who entered them, even with a shared cartridge. */
	private static boolean placeBased(Cheat cheat) {
		return cheat == Cheat.WARP_WORLD_8 || cheat == Cheat.FREEZE_ENEMIES || cheat == Cheat.BLACK_SHEEP_WALL
				|| cheat.skyfall || cheat.spawnId != null;
	}

	private static void announce(ServerPlayer player, Component what, boolean forEveryone) {
		if (!othersOnline(player) || !(CodeGenie.config().announceCodes || forEveryone)) {
			return;
		}

		Component message = Mc.prefix().append(Component.literal(player.getName().getString()).withStyle(ChatFormatting.WHITE))
				.append(Component.literal(" entered ").withStyle(ChatFormatting.GRAY))
				.append(what);
		CodeGenie.LOGGER.info("{} entered a code: {}", player.getName().getString(), what.getString());

		for (ServerPlayer other : Mc.level(player).getServer().getPlayerList().getPlayers()) {
			if (other != player) {
				other.sendSystemMessage(message);
			}
		}
	}

	// ------------------------------------------------------------------ entering codes

	public static void enter(ServerPlayer player, CodeMatcher.Result result) {
		GenieConfig config = CodeGenie.config();

		for (String bad : result.invalid()) {
			Mc.say(player, Component.literal(bad).withStyle(ChatFormatting.RED)
					.append(Component.literal(" isn't a valid code. Codes are 6 or 8 letters from: " + GenieCode.ALPHABET).withStyle(ChatFormatting.GRAY)));
		}

		if (result.unknownCheat() != null) {
			Mc.sound(player, "entity.villager.no", 0.8F, 1.0F);
			Mc.say(player, Component.literal("\"" + result.unknownCheat() + "\"").withStyle(ChatFormatting.WHITE)
					.append(Component.literal(" doesn't work in this game... yet. /genie list shows the codes that do.").withStyle(ChatFormatting.GRAY)));
		}

		for (Cheat cheat : result.cheats()) {
			String patch = patchFor(cheat, result);

			if (config.isDisabled(cheat)) {
				Mc.say(player, line(cheat, patch).append(Component.literal(" (disabled on this server)").withStyle(ChatFormatting.RED)));
				continue;
			}

			boolean shared = config.sharedCartridge && !placeBased(cheat);
			List<ServerPlayer> targets = shared ? Mc.level(player).getServer().getPlayerList().getPlayers() : List.of(player);
			String forWhom = shared && othersOnline(player) ? " for everyone" : "";

			if (cheat.kind == Cheat.Kind.TOGGLE) {
				boolean on = !isOn(player, cheat);

				for (ServerPlayer target : targets) {
					setToggle(target, cheat, on);
				}

				Mc.sound(player, "block.note_block.chime", 1.0F, on ? 1.5F : 0.7F);
				announce(player, Component.literal(cheat.displayCode()).withStyle(ChatFormatting.AQUA)
						.append(Component.literal(" (" + cheat.title + ") " + (on ? "ON" : "OFF") + forWhom).withStyle(ChatFormatting.GRAY)), shared);

				Mc.say(player, line(cheat, patch).append(on
						? Component.literal(" ON").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
						: Component.literal(" OFF").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
			} else {
				int repeats = Math.max(1, result.repeats());
				Mc.say(player, line(cheat, patch).append(repeats > 1
						? Component.literal(" x" + repeats).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
						: Component.empty()));

				for (ServerPlayer target : targets) {
					for (int i = 0; i < repeats; i++) {
						fire(target, cheat);
					}
				}

				announce(player, Component.literal(cheat.displayCode()).withStyle(ChatFormatting.AQUA)
						.append(Component.literal(" (" + cheat.title + ")" + (repeats > 1 ? " x" + repeats : "") + forWhom).withStyle(ChatFormatting.GRAY)), shared);
			}
		}

		for (GenieCode code : result.unknown()) {
			Glitches.apply(player, code, config.allowGlitchCodes);
			announce(player, Component.literal(code.letters()).withStyle(ChatFormatting.AQUA)
					.append(Component.literal(" (unknown code, a glitch)").withStyle(ChatFormatting.GRAY)), false);
		}
	}

	private static void setToggle(ServerPlayer player, Cheat cheat, boolean on) {
		if (on == isOn(player, cheat)) {
			return;
		}

		if (on) {
			player.addTag(cheat.tag());
			maintain(player, cheat, true);
			switchedOn(player, cheat);
		} else {
			player.removeTag(cheat.tag());
			cleanUp(player, cheat);
		}
	}

	private static String patchFor(Cheat cheat, CodeMatcher.Result result) {
		List<String> parts = new ArrayList<>();

		for (GenieCode code : result.decoded()) {
			for (List<String> alt : cheat.alternatives) {
				if (alt.contains(code.letters())) {
					parts.add(code.letters() + " " + code.patchString());
					break;
				}
			}
		}

		return String.join("  ", parts);
	}

	private static net.minecraft.network.chat.MutableComponent line(Cheat cheat, String patch) {
		return Component.literal(patch.isEmpty() ? "" : patch + "  ").withStyle(ChatFormatting.DARK_AQUA)
				.append(Component.literal(cheat.title).withStyle(ChatFormatting.YELLOW))
				.append(Component.literal(" (" + cheat.game + ")").withStyle(ChatFormatting.GRAY));
	}

	// ------------------------------------------------------------------ instant cheats

	/** Instant cheats: the data in {@link Cheat} first, then the few with custom behaviour. */
	private static void fire(ServerPlayer player, Cheat cheat) {
		if (cheat.heal) {
			player.setHealth(player.getMaxHealth());
		}

		if (cheat.feed) {
			player.getFoodData().setFoodLevel(20);
		}

		for (Cheat.EffectSpec effect : cheat.effects) {
			if (effect.id().equals("absorption")) {
				// Re-adding absorption is what refills the golden hearts.
				Mc.remove(player, "absorption");
			}

			Mc.give(player, effect.id(), effect.seconds() * 20, effect.amplifier());
		}

		for (Cheat.ItemSpec item : cheat.items) {
			Mc.giveItem(player, item.id(), item.count());
		}

		if (cheat.lives > 0) {
			int lives = Math.min(MAX_LIVES, lives(player) + cheat.lives);
			setLives(player, lives);
			Mc.sound(player, "entity.player.levelup", 1.0F, 1.0F);
			Mc.banner(player, "LIVES x" + lives, ChatFormatting.GREEN);
			Mc.say(player, "You now have " + lives + " extra lives.", ChatFormatting.GREEN);
		}

		if (cheat.star) {
			STAR_TIMERS.put(player.getUUID(), STAR_TICKS);
		}

		if (cheat.spawnId != null) {
			spawnAround(player, cheat.spawnId, cheat.spawnCount);
		}

		if (cheat.skyfall) {
			player.teleportTo(Mc.level(player), player.getX(), player.getY() + 150.0, player.getZ(), Set.of(), player.getYRot(), 30.0F, true);
			Mc.sound(player, "entity.firework_rocket.launch", 1.0F, 0.6F);
		}

		switch (cheat) {
			case WARP_WORLD_8 -> warp(player);
			case FREEZE_ENEMIES -> freezeEnemies(player);
			case BLACK_SHEEP_WALL -> revealMap(player);
			default -> {
			}
		}

		if (cheat.banner != null) {
			Mc.banner(player, cheat.banner, ChatFormatting.GOLD);
		}

		if (cheat.says != null) {
			Mc.say(player, Component.literal(cheat.says).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		}

		if (!cheat.items.isEmpty()) {
			Mc.sound(player, "entity.experience_orb.pickup", 1.0F, 1.0F);
		} else if (cheat.lives == 0 && !cheat.effects.isEmpty()) {
			Mc.sound(player, "block.beacon.power_select", 0.8F, 1.4F);
		}
	}

	private static void revealMap(ServerPlayer player) {
		Mc.give(player, "night_vision", 20 * 120, 0);
		ServerLevel level = Mc.level(player);
		boolean protect = CodeGenie.config().protectOtherPlayers;
		List<Entity> found = level.getEntities(player, player.getBoundingBox().inflate(96.0, 48.0, 96.0),
				e -> e instanceof LivingEntity && !(protect && e instanceof Player));

		for (Entity entity : found) {
			Mc.give((LivingEntity) entity, "glowing", 20 * 60, 0, false, false);
		}

		Mc.sound(player, "block.beacon.activate", 1.0F, 1.2F);
		Mc.say(player, "Fog of war lifted. " + found.size() + " creatures revealed.", ChatFormatting.AQUA);
	}

	/** Spawns mobs in a ring about 3 blocks around the player (cows for the cow level, a horse for the Cobra Car...). */
	private static void spawnAround(ServerPlayer player, String entityId, int count) {
		ServerLevel level = Mc.level(player);
		EntityType<?> type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(entityId));

		for (int i = 0; i < count; i++) {
			double angle = i * 2.0 * Math.PI / Math.max(1, count) + player.getYRot() * Math.PI / 180.0;
			BlockPos pos = new BlockPos((int) Math.floor(player.getX() - Math.sin(angle) * 3.0), (int) Math.floor(player.getY()),
					(int) Math.floor(player.getZ() + Math.cos(angle) * 3.0));
			type.spawn(level, pos, EntitySpawnReason.TRIGGERED);
		}
	}

	private static void freezeEnemies(ServerPlayer player) {
		ServerLevel level = Mc.level(player);
		List<Entity> targets = level.getEntities(player, player.getBoundingBox().inflate(16.0, 8.0, 16.0),
				e -> e instanceof Enemy && e instanceof LivingEntity);

		for (Entity entity : targets) {
			LivingEntity mob = (LivingEntity) entity;
			Mc.give(mob, "slowness", 300, 6, false, true);
			Mc.give(mob, "weakness", 300, 4, false, true);
			Mc.give(mob, "glowing", 300, 0, false, false);
			level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1.0, mob.getZ(), 10, 0.3, 0.6, 0.3, 0.01);
		}

		Mc.sound(player, "block.amethyst_block.chime", 1.0F, 0.6F);
		Mc.say(player, targets.isEmpty() ? "No enemies in range. Brr." : "Froze " + targets.size() + " enemies for 15 seconds.", ChatFormatting.AQUA);
	}

	/** World 8: build a little obsidian landing pad in The End and warp there. Enter again in The End to warp back. */
	private static void warp(ServerPlayer player) {
		MinecraftServer server = Mc.level(player).getServer();

		if (player.level().dimension() == Level.END) {
			WarpOrigin origin = takeWarpOrigin(player);
			ServerLevel target = origin == null ? null : server.getLevel(origin.dimension());

			if (origin != null && target != null) {
				player.teleportTo(target, origin.x(), origin.y(), origin.z(), Set.of(), origin.yRot(), origin.xRot(), true);
			} else {
				warpToSurface(server, player);
			}

			Mc.sound(player, "entity.enderman.teleport", 1.0F, 1.0F);
			Mc.banner(player, "WORLD 1-1", ChatFormatting.WHITE);
			return;
		}

		ServerLevel end = server.getLevel(Level.END);

		if (end == null) {
			Mc.say(player, "World 8 doesn't exist on this server (The End is disabled).", ChatFormatting.RED);
			return;
		}

		saveWarpOrigin(player);
		buildLandingPad(end);
		player.teleportTo(end, 100.5, 49.0, 0.5, Set.of(), 90.0F, 0.0F, true);
		Mc.give(player, "slow_falling", 100, 0);
		Mc.sound(player, "entity.enderman.teleport", 1.0F, 0.8F);
		Mc.banner(player, "WORLD 8-1", ChatFormatting.LIGHT_PURPLE);
		Mc.say(player, "Welcome to World 8. Your princess is in another castle. Enter the code again to warp back.", ChatFormatting.LIGHT_PURPLE);
	}

	private static void saveWarpOrigin(ServerPlayer player) {
		takeWarpOrigin(player);
		player.addTag(WARP_PREFIX + String.format(Locale.ROOT, "%s|%.3f|%.3f|%.3f|%.1f|%.1f",
				player.level().dimension().identifier(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
	}

	/** Removes and returns the saved warp origin, or null if there isn't a readable one. */
	private static WarpOrigin takeWarpOrigin(ServerPlayer player) {
		WarpOrigin found = null;

		for (String tag : new ArrayList<>(player.entityTags())) {
			if (!tag.startsWith(WARP_PREFIX)) {
				continue;
			}

			player.removeTag(tag);

			try {
				String[] p = tag.substring(WARP_PREFIX.length()).split("\\|");
				ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(p[0]));
				found = new WarpOrigin(dimension, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
						Float.parseFloat(p[4]), Float.parseFloat(p[5]));
			} catch (RuntimeException e) {
				found = null;
			}
		}

		return found;
	}

	/** Same 5x5 platform vanilla builds for End portal arrivals. */
	private static void buildLandingPad(ServerLevel end) {
		for (int x = 98; x <= 102; x++) {
			for (int z = -2; z <= 2; z++) {
				end.setBlockAndUpdate(new BlockPos(x, 48, z), Blocks.OBSIDIAN.defaultBlockState());

				for (int y = 49; y <= 51; y++) {
					end.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
				}
			}
		}
	}

	private static void warpToSurface(MinecraftServer server, ServerPlayer player) {
		ServerLevel overworld = server.overworld();
		BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO);
		player.teleportTo(overworld, top.getX() + 0.5, top.getY() + 1.0, top.getZ() + 0.5, Set.of(), player.getYRot(), 0.0F, true);
	}

	// ------------------------------------------------------------------ toggle upkeep

	/** Called every second for every online player, and once immediately when a toggle is switched on. */
	public static void maintain(ServerPlayer player, Cheat cheat, boolean refresh) {
		for (Cheat.EffectSpec effect : cheat.effects) {
			if (effect.id().equals("absorption")) {
				// Re-adding absorption is what refills the golden hearts.
				if (refresh || !Mc.has(player, "absorption")) {
					Mc.remove(player, "absorption");
					Mc.give(player, "absorption", 20 * 60 * 5, effect.amplifier());
				}
			} else {
				keep(player, effect.id(), effect.amplifier(), refresh);
			}
		}

		switch (cheat) {
			case INFINITE_ENERGY -> player.getFoodData().setFoodLevel(20);
			case P_WING -> {
				if (!player.isCreative() && !player.isSpectator() && !player.getAbilities().mayfly) {
					player.getAbilities().mayfly = true;
					player.onUpdateAbilities();
				}
			}
			default -> {
			}
		}
	}

	private static void keep(ServerPlayer player, String effect, int amplifier, boolean refresh) {
		if (refresh || !Mc.has(player, effect)) {
			Mc.give(player, effect, 20 * 15, amplifier);
		}
	}

	private static void cleanUp(ServerPlayer player, Cheat cheat) {
		for (Cheat.EffectSpec effect : cheat.effects) {
			Mc.remove(player, effect.id());
		}

		switch (cheat) {
			case P_WING -> clipWings(player);
			case DK_MODE -> sendDkMode(player, false);
			default -> {
			}
		}
	}

	/** One-time hooks when a toggle is switched on (upkeep is in {@link #maintain}). */
	private static void switchedOn(ServerPlayer player, Cheat cheat) {
		if (cheat == Cheat.DK_MODE && !sendDkMode(player, true)) {
			Mc.say(player, "DK Mode is on, but you'll only see big heads with Code Genie installed on your client.", ChatFormatting.GRAY);
		}
	}

	private static boolean sendDkMode(ServerPlayer player, boolean on) {
		if (ServerPlayNetworking.canSend(player, DkModePayload.TYPE)) {
			ServerPlayNetworking.send(player, new DkModePayload(on));
			return true;
		}

		return false;
	}

	private static final String HINT_PREFIX = "codegenie.hints.";
	private static final int MAX_CHAT_HINTS = 3;

	/** {@code ServerPlayConnectionEvents.JOIN}: restore DK Mode after a relog, and show the how-to hint. */
	public static void onJoin(ServerPlayer player) {
		MinecraftServer server = Mc.level(player).getServer();

		if (CodeGenie.config().sharedCartridge) {
			// Plug the newcomer into the same cartridge everyone else is using.
			for (ServerPlayer other : server.getPlayerList().getPlayers()) {
				if (other != player) {
					for (Cheat cheat : Cheat.values()) {
						if (cheat.kind == Cheat.Kind.TOGGLE) {
							setToggle(player, cheat, isOn(other, cheat));
						}
					}

					break;
				}
			}
		}

		for (ServerPlayer online : server.getPlayerList().getPlayers()) {
			updatePause(online);
		}

		if (isActive(player, Cheat.DK_MODE)) {
			sendDkMode(player, true);
		}

		// P-Wing flight is taken away at logout (see onLeave); give it back straight away.
		boolean wasFlying = player.entityTags().contains(WAS_FLYING_TAG);
		player.removeTag(WAS_FLYING_TAG);

		if (isActive(player, Cheat.P_WING)) {
			maintain(player, Cheat.P_WING, false);

			if (wasFlying && player.getAbilities().mayfly) {
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			}
		}

		if (!CodeGenie.config().joinHint) {
			return;
		}

		if (ServerPlayNetworking.canSend(player, HelloPayload.TYPE)) {
			// The client has the mod: it shows a "Press G" toast itself.
			ServerPlayNetworking.send(player, HelloPayload.INSTANCE);
			return;
		}

		int shown = chatHints(player);

		if (shown < MAX_CHAT_HINTS) {
			setChatHints(player, shown + 1);
			Mc.say(player, Component.literal("This server has Code Genie, a retro cheat cartridge. Try ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal("/cheat iddqd").withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(" or ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal("/genie SXIOPO").withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(", and ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal("/genie list").withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(" for the codebook.").withStyle(ChatFormatting.GRAY)));
		}
	}

	/** Once someone has entered a code, they don't need the chat hint any more. */
	public static void markUsed(ServerPlayer player) {
		if (chatHints(player) < MAX_CHAT_HINTS) {
			setChatHints(player, MAX_CHAT_HINTS);
		}
	}

	private static int chatHints(ServerPlayer player) {
		for (String tag : player.entityTags()) {
			if (tag.startsWith(HINT_PREFIX)) {
				try {
					return Integer.parseInt(tag.substring(HINT_PREFIX.length()));
				} catch (NumberFormatException ignored) {
					return MAX_CHAT_HINTS;
				}
			}
		}

		return 0;
	}

	private static void setChatHints(ServerPlayer player, int count) {
		for (String tag : new ArrayList<>(player.entityTags())) {
			if (tag.startsWith(HINT_PREFIX)) {
				player.removeTag(tag);
			}
		}

		player.addTag(HINT_PREFIX + count);
	}

	/**
	 * Logout and server stop: take P-Wing flight away before the player is saved, so a player
	 * never keeps survival flight if the mod is removed or the code is disabled while they're away.
	 * Their P-Wing comes back when they join again.
	 */
	public static void onLeave(ServerPlayer player) {
		if (isOn(player, Cheat.P_WING) && !player.isCreative() && !player.isSpectator()) {
			if (player.getAbilities().flying) {
				player.addTag(WAS_FLYING_TAG);
			}

			clipWings(player);
		}
	}

	public static void onServerStopping(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			onLeave(player);
		}
	}

	private static void clipWings(ServerPlayer player) {
		if (!player.isCreative() && !player.isSpectator()) {
			player.getAbilities().mayfly = false;
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		}
	}

	// ------------------------------------------------------------------ events

	public static void tick(MinecraftServer server) {
		int tick = server.getTickCount();

		if (tick % 20 == 0) {
			// Effects last 15 s; refresh every 10 s so the icon never blinks out.
			boolean refresh = tick % 200 == 0;

			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				updatePause(player);

				if (PAUSED.contains(player.getUUID())) {
					continue;
				}

				for (Cheat cheat : activeToggles(player)) {
					if (!CodeGenie.config().isDisabled(cheat)) {
						maintain(player, cheat, refresh);
					}
				}

				// P-Wing switched off in the config while someone has it: take the flight away.
				if (isOn(player, Cheat.P_WING) && CodeGenie.config().isDisabled(Cheat.P_WING)
						&& player.getAbilities().mayfly && !player.isCreative() && !player.isSpectator()) {
					clipWings(player);
				}
			}
		}

		Iterator<Map.Entry<UUID, Integer>> it = STAR_TIMERS.entrySet().iterator();

		while (it.hasNext()) {
			Map.Entry<UUID, Integer> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			int left = entry.getValue() - 1;

			if (player == null || left <= 0) {
				it.remove();

				if (player != null) {
					Mc.say(player, "Starman wore off.", ChatFormatting.GRAY);
				}

				continue;
			}

			entry.setValue(left);
			starTick(player, left);
		}
	}

	private static void starTick(ServerPlayer player, int left) {
		ServerLevel level = Mc.level(player);

		for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(0.6, 0.3, 0.6),
				e -> e instanceof Enemy && e instanceof LivingEntity)) {
			LivingEntity mob = (LivingEntity) entity;

			// Bosses (Ender Dragon, Wither, Warden) shrug it off, like Bowser.
			if (mob.isAlive() && mob.getMaxHealth() <= 100.0F) {
				mob.hurtServer(level, level.damageSources().magic(), 100.0F);
			}
		}

		if (left % 2 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.4, 0.7, 0.4, 0.02);
		}

		if (left % 5 == 0) {
			// A little bouncy arpeggio while the star lasts.
			float[] pitches = {1.0F, 1.26F, 1.5F, 1.26F};
			Mc.sound(player, "block.note_block.bell", 0.4F, pitches[(left / 5) % pitches.length]);
		}
	}

	/** {@code ServerLivingEntityEvents.ALLOW_DAMAGE}. Return false to cancel the hit. */
	public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer player)) {
			return true;
		}

		String type = Mc.damageType(source);
		boolean unstoppable = type.equals("minecraft:generic_kill") || type.equals("minecraft:out_of_world");
		boolean fall = type.equals("minecraft:fall");
		boolean fromOtherPlayer = CodeGenie.config().protectOtherPlayers
				&& source.getEntity() instanceof ServerPlayer && source.getEntity() != player;

		if (!unstoppable && !fromOtherPlayer && (STAR_TIMERS.containsKey(player.getUUID()) || isActive(player, Cheat.INVINCIBILITY)
				|| isActive(player, Cheat.GOD_MODE) || isActive(player, Cheat.WHOS_YOUR_DADDY))) {
			return false;
		}

		if (fall && (isActive(player, Cheat.MEGA_JUMP) || isActive(player, Cheat.KANGAROO) || isActive(player, Cheat.P_WING))) {
			return false;
		}

		if (!fromOtherPlayer && BAGUVIX_IMMUNE.contains(type) && isActive(player, Cheat.BAGUVIX)) {
			return false;
		}

		if (amount > 0.0F && isOn(player, Cheat.P_WING) && !player.isCreative() && !player.isSpectator()) {
			player.removeTag(Cheat.P_WING.tag());
			clipWings(player);
			Mc.sound(player, "entity.player.hurt", 1.0F, 0.6F);
			Mc.banner(player, "OUCH! P-Wing lost", ChatFormatting.RED);
			Mc.say(player, "You got hit and lost your P-Wing. Re-enter NNOXXGEE to fly again.", ChatFormatting.RED);
		}

		return true;
	}

	/** {@code ServerLivingEntityEvents.ALLOW_DEATH}. Return false to cancel the death. */
	public static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer player)) {
			return true;
		}

		String type = Mc.damageType(source);

		if (type.equals("minecraft:generic_kill")) {
			return true; // /kill always works
		}

		if (CodeGenie.config().protectOtherPlayers && source.getEntity() instanceof ServerPlayer && source.getEntity() != player) {
			return true; // extra lives don't cheat another player out of a kill
		}

		if (PAUSED.contains(player.getUUID())) {
			return true;
		}

		boolean infinite = isActive(player, Cheat.INFINITE_LIVES);
		int banked = lives(player);

		if (!infinite && banked <= 0) {
			return true;
		}

		if (!infinite) {
			setLives(player, banked - 1);
		}

		player.setHealth(player.getMaxHealth());
		Mc.give(player, "resistance", 60, 4);
		Mc.give(player, "fire_resistance", 200, 0);
		Mc.give(player, "regeneration", 100, 1);

		if (type.equals("minecraft:out_of_world")) {
			if (player.level().dimension() == Level.END) {
				ServerLevel end = Mc.level(player);
				buildLandingPad(end);
				player.teleportTo(end, 100.5, 49.0, 0.5, Set.of(), player.getYRot(), 0.0F, true);
			} else {
				warpToSurface(Mc.level(player).getServer(), player);
			}
		}

		Mc.level(player).sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.5, 0.8, 0.5, 0.1);
		Mc.sound(player, "item.totem.use", 0.8F, 1.3F);
		Mc.banner(player, infinite ? "1-UP!" : "1-UP!  Lives left: " + (banked - 1), ChatFormatting.GREEN);
		return false;
	}

	// ------------------------------------------------------------------ ABACABB

	private static boolean bloodFor(LivingEntity victim, DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer attacker && isActive(attacker, Cheat.BLOOD_CODE)) {
			return true;
		}

		return victim instanceof ServerPlayer player && isActive(player, Cheat.BLOOD_CODE);
	}

	/** {@code ServerLivingEntityEvents.AFTER_DAMAGE}: a spray of red on every hit. */
	public static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (blocked || damageTaken <= 0.0F || !(entity.level() instanceof ServerLevel level)) {
			return;
		}

		// One-Punch KO / Who's Your Daddy: whatever you hit goes down. Other players are exempt by default.
		if (!knockingOut && entity.isAlive() && source.getEntity() instanceof ServerPlayer attacker && attacker != entity
				&& (isActive(attacker, Cheat.ONE_PUNCH_KO) || isActive(attacker, Cheat.WHOS_YOUR_DADDY))
				&& !(entity instanceof Player && CodeGenie.config().protectOtherPlayers)) {
			knockingOut = true;

			try {
				entity.hurtServer(level, source, 10000.0F);
			} finally {
				knockingOut = false;
			}
		}

		if (!bloodFor(entity, source)) {
			return;
		}

		int amount = Math.min(40, 6 + (int) (damageTaken * 3.0F));
		double y = (entity.getY() + entity.getEyeY()) / 2.0;
		level.sendParticles(BLOOD_DARK, entity.getX(), y, entity.getZ(), amount, 0.25, 0.3, 0.25, 0.05);
		level.sendParticles(BLOOD_BRIGHT, entity.getX(), y, entity.getZ(), amount / 2, 0.35, 0.35, 0.35, 0.1);
	}

	/** {@code ServerLivingEntityEvents.AFTER_DEATH}: a big red burst. */
	public static void afterDeath(LivingEntity entity, DamageSource source) {
		if (!(entity.level() instanceof ServerLevel level) || !bloodFor(entity, source)) {
			return;
		}

		double y = (entity.getY() + entity.getEyeY()) / 2.0;
		level.sendParticles(BLOOD_DARK, entity.getX(), y, entity.getZ(), 80, 0.5, 0.5, 0.5, 0.15);
		level.sendParticles(BLOOD_BRIGHT, entity.getX(), y, entity.getZ(), 50, 0.7, 0.6, 0.7, 0.2);
		level.sendParticles(BLOOD_DARK, entity.getX(), entity.getY() + 0.1, entity.getZ(), 40, 0.8, 0.05, 0.8, 0.0);
	}
}
