package com.zacmods.codegenie.neoforge;

import java.nio.file.Path;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import com.zacmods.codegenie.CheatEngine;
import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.DkModePayload;
import com.zacmods.codegenie.GenieCommand;
import com.zacmods.codegenie.HelloPayload;
import com.zacmods.codegenie.Mc;
import com.zacmods.codegenie.NetHooks;
import com.zacmods.codegenie.Platform;

@Mod(CodeGenie.MOD_ID)
public final class CodeGenieNeoForge implements Platform {
	/**
	 * {@code codegenie:use}. Permission mods can grant or deny it; without one, the {@code access}
	 * setting decides (everyone, or operators only).
	 */
	private static final PermissionNode<Boolean> USE = new PermissionNode<>(GenieCommand.USE_PERMISSION, PermissionTypes.BOOLEAN,
			(player, uuid, context) -> player != null && Mc.hasLevel(player, CheatEngine.usePermissionFallback()));

	public CodeGenieNeoForge(IEventBus modBus) {
		Platform.set(this);
		CodeGenie.init();

		modBus.addListener(CodeGenieNeoForge::registerPayloads);

		IEventBus bus = NeoForge.EVENT_BUS;
		bus.addListener((PermissionGatherEvent.Nodes event) -> event.addNodes(USE));
		bus.addListener((RegisterCommandsEvent event) -> GenieCommand.register(event.getDispatcher()));
		bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> CheatEngine.onJoin((ServerPlayer) event.getEntity()));
		bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> CheatEngine.onLeave((ServerPlayer) event.getEntity()));
		bus.addListener((PlayerEvent.Clone event) -> CheatEngine.copyFrom((ServerPlayer) event.getOriginal(), (ServerPlayer) event.getEntity()));
		bus.addListener((ServerStoppingEvent event) -> CheatEngine.onServerStopping(event.getServer()));
		bus.addListener((ServerTickEvent.Post event) -> CheatEngine.tick(event.getServer()));

		bus.addListener((LivingIncomingDamageEvent event) -> {
			if (!event.getEntity().level().isClientSide()
					&& !CheatEngine.allowDamage(event.getEntity(), event.getSource(), event.getAmount())) {
				event.setCanceled(true);
			}
		});
		bus.addListener((LivingDamageEvent.Post event) -> {
			if (!event.getEntity().level().isClientSide()) {
				CheatEngine.afterDamage(event.getEntity(), event.getSource(), event.getOriginalDamage(), event.getInflictedDamage(), false);
			}
		});
		bus.addListener(EventPriority.HIGH, (LivingDeathEvent event) -> {
			if (!event.getEntity().level().isClientSide() && !CheatEngine.allowDeath(event.getEntity(), event.getSource(), 0.0F)) {
				event.setCanceled(true);
			}
		});
		// Runs last, and only if nothing (an extra life, another mod) stopped the death.
		bus.addListener(EventPriority.LOWEST, false, (LivingDeathEvent event) -> {
			if (!event.getEntity().level().isClientSide()) {
				CheatEngine.afterDeath(event.getEntity(), event.getSource());
			}
		});
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		// Optional, so players without Code Genie (even unmodded clients) can still join.
		event.registrar("1").optional()
				.playToClient(DkModePayload.TYPE, DkModePayload.CODEC, (payload, context) -> NetHooks.dkMode.accept(payload.on()))
				.playToClient(HelloPayload.TYPE, HelloPayload.CODEC, (payload, context) -> NetHooks.hello.run());
	}

	// ------------------------------------------------------------------ Platform

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean hasPermission(ServerPlayer player, Identifier node, PermissionLevel fallback) {
		return PermissionAPI.getPermission(player, USE);
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return player.connection.hasChannel(type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}
}
