package com.zacmods.codegenie.forge;

import net.minecraft.client.Minecraft;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

import com.zacmods.codegenie.client.CodeGenieClient;

/** Client start-up. Only loaded on the client (see {@link CodeGenieForge}). */
final class CodeGenieForgeClient {
	private CodeGenieForgeClient() {
	}

	static void init() {
		CodeGenieClient.init();
		RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(CodeGenieClient.openGenieKey()));
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> CodeGenieClient.endTick(Minecraft.getInstance()));
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> CodeGenieClient.onDisconnect());
	}
}
