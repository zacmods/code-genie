package com.zacmods.codegenie.fabric;

import me.lucko.fabric.api.permissions.v0.Permissions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Asks permission mods through fabric-permissions-api. Only loaded when that's installed (see {@link CodeGenieFabric}). */
final class FabricPermissions {
	private FabricPermissions() {
	}

	/** Permission mods write {@code codegenie:use} as {@code codegenie.use}. */
	static boolean check(ServerPlayer player, ResourceLocation node, boolean fallback) {
		return Permissions.check(player, node.getNamespace() + "." + node.getPath(), fallback);
	}
}
