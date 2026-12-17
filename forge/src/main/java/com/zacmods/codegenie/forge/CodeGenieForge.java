package com.zacmods.codegenie.forge;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.server.permission.PermissionAPI;
import net.minecraftforge.server.permission.events.PermissionGatherEvent;
import net.minecraftforge.server.permission.nodes.PermissionNode;
import net.minecraftforge.server.permission.nodes.PermissionTypes;

import com.zacmods.codegenie.CheatEngine;
import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.DkModePayload;
import com.zacmods.codegenie.GenieCommand;
import com.zacmods.codegenie.HelloPayload;
import com.zacmods.codegenie.Mc;
import com.zacmods.codegenie.NetHooks;
import com.zacmods.codegenie.Platform;

@Mod(CodeGenie.MOD_ID)
public final class CodeGenieForge implements Platform {
	/**
	 * {@code codegenie:use}. Permission mods can grant or deny it; without one, the {@code access}
	 * setting decides (everyone, or operators only).
	 */
	private static final PermissionNode<Boolean> USE = new PermissionNode<>(GenieCommand.USE_PERMISSION, PermissionTypes.BOOLEAN,
			(player, uuid, context) -> player != null && Mc.hasLevel(player, CheatEngine.usePermissionFallback()));

	private static Channel<CustomPacketPayload> channel;

	/**
	 * Hits to look at after the damage has gone through. Forge has no "after damage" event, so
	 * One-Punch KO and blood run at the end of the tick instead of inside the hit.
	 */
	private static final List<Hit> HITS = new ArrayList<>();

	private record Hit(LivingEntity entity, DamageSource source, float amount) {
	}

	public CodeGenieForge(FMLJavaModLoadingContext context) {
		Platform.set(this);
		CodeGenie.init();

		// Optional, so players without Code Genie (even unmodded clients) can still join.
		channel = ChannelBuilder.named(Identifier.fromNamespaceAndPath(CodeGenie.MOD_ID, "main"))
				.networkProtocolVersion(1)
				.optional()
				.payloadChannel()
				.play()
				.clientbound()
				.addMain(DkModePayload.TYPE, cast(DkModePayload.CODEC), (payload, ctx) -> NetHooks.dkMode.accept(payload.on()))
				.addMain(HelloPayload.TYPE, cast(HelloPayload.CODEC), (payload, ctx) -> NetHooks.hello.run())
				.build();

		PermissionGatherEvent.Nodes.BUS.addListener(event -> event.addNodes(USE));
		RegisterCommandsEvent.BUS.addListener(event -> GenieCommand.register(event.getDispatcher()));
		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				CheatEngine.onJoin(player);
			}
		});
		PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				CheatEngine.onLeave(player);
			}
		});
		PlayerEvent.Clone.BUS.addListener(event -> {
			if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer) {
				CheatEngine.copyFrom(oldPlayer, newPlayer);
			}
		});
		ServerStoppingEvent.BUS.addListener(event -> CheatEngine.onServerStopping(event.getServer()));
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> {
			afterHits();
			CheatEngine.tick(event.server());
		});

		// Returning true cancels the event.
		LivingAttackEvent.BUS.addListener(event ->
				!event.getEntity().level().isClientSide() && !CheatEngine.allowDamage(event.getEntity(), event.getSource(), event.getAmount()));
		LivingDeathEvent.BUS.addListener(Priority.HIGH, event ->
				!event.getEntity().level().isClientSide() && !CheatEngine.allowDeath(event.getEntity(), event.getSource(), 0.0F));
		// Monitors: they only watch, and run after every other listener has had its say.
		LivingDamageEvent.BUS.addListener((event, cancelled) -> {
			if (!cancelled && !event.getEntity().level().isClientSide() && event.getAmount() > 0.0F) {
				HITS.add(new Hit(event.getEntity(), event.getSource(), event.getAmount()));
			}
		});
		LivingDeathEvent.BUS.addListener((event, cancelled) -> {
			if (!cancelled && !event.getEntity().level().isClientSide()) {
				CheatEngine.afterDeath(event.getEntity(), event.getSource());
			}
		});

		if (FMLEnvironment.dist.isClient()) {
			CodeGenieForgeClient.init();
		}
	}

	private static void afterHits() {
		if (HITS.isEmpty()) {
			return;
		}

		List<Hit> hits = new ArrayList<>(HITS);
		HITS.clear();

		for (Hit hit : hits) {
			CheatEngine.afterDamage(hit.entity(), hit.source(), hit.amount(), hit.amount(), false);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> StreamCodec<RegistryFriendlyByteBuf, T> cast(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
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
		return channel.isRemotePresent(player.connection.getConnection());
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		channel.send(payload, player.connection.getConnection());
	}
}
