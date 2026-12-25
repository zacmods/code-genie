package com.zacmods.codegenie.fabric;

import java.nio.file.Path;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import com.zacmods.codegenie.CheatEngine;
import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.DkModePayload;
import com.zacmods.codegenie.GenieCommand;
import com.zacmods.codegenie.HelloPayload;
import com.zacmods.codegenie.Mc;
import com.zacmods.codegenie.Platform;

public final class CodeGenieFabric implements ModInitializer, Platform {
	/** Whether a permission mod (LuckPerms and others) brought fabric-permissions-api. */
	private static final boolean PERMISSIONS_API = FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0");

	@Override
	public void onInitialize() {
		Platform.set(this);
		CodeGenie.init();

		PayloadTypeRegistry.playS2C().register(DkModePayload.TYPE, DkModePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(HelloPayload.TYPE, HelloPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CheatEngine.onJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CheatEngine.onLeave(handler.player));
		ServerLifecycleEvents.SERVER_STOPPING.register(CheatEngine::onServerStopping);

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> GenieCommand.register(dispatcher));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(CheatEngine::allowDamage);
		ServerLivingEntityEvents.ALLOW_DEATH.register(CheatEngine::allowDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(CheatEngine::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(CheatEngine::afterDeath);
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> CheatEngine.copyFrom(oldPlayer, newPlayer));
		ServerTickEvents.END_SERVER_TICK.register(CheatEngine::tick);
	}

	// ------------------------------------------------------------------ Platform

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public boolean hasPermission(ServerPlayer player, Identifier node, PermissionLevel fallback) {
		boolean vanilla = Mc.hasLevel(player, fallback);
		return PERMISSIONS_API ? FabricPermissions.check(player, node, vanilla) : vanilla;
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}
}
