package com.zacmods.codegenie;

import java.nio.file.Path;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The few things Code Genie needs from the mod loader (Fabric, NeoForge or Forge).
 * Each loader's entry point calls {@link #set} before anything else runs.
 */
public interface Platform {
	/** The game's {@code config} folder. */
	Path configDir();

	/**
	 * Whether {@code player} has the permission {@code node}. Permission mods can grant or deny it;
	 * without one, the player needs operator level {@code fallback} (see {@link Mc#hasLevel}).
	 */
	boolean hasPermission(ServerPlayer player, ResourceLocation node, int fallback);

	/** Whether the player's client has Code Genie and can receive this message. */
	boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

	void send(ServerPlayer player, CustomPacketPayload payload);

	static Platform get() {
		return Holder.instance;
	}

	static void set(Platform platform) {
		Holder.instance = platform;
	}

	final class Holder {
		private static Platform instance;

		private Holder() {
		}
	}
}
