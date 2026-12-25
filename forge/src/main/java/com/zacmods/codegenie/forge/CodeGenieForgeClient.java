package com.zacmods.codegenie.forge;

import net.minecraft.client.Minecraft;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import com.zacmods.codegenie.client.CodeGenieClient;

/** Client start-up. Only loaded on the client (see {@link CodeGenieForge}). */
final class CodeGenieForgeClient {
	private CodeGenieForgeClient() {
	}

	static void init(IEventBus modBus) {
		CodeGenieClient.init();
		modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(CodeGenieClient.openGenieKey()));
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> CodeGenieClient.endTick(Minecraft.getInstance()));
		MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> CodeGenieClient.onDisconnect());
	}
}
