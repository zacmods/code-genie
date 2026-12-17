package com.zacmods.codegenie.neoforge;

import net.minecraft.client.Minecraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.client.CodeGenieClient;

@Mod(value = CodeGenie.MOD_ID, dist = Dist.CLIENT)
public final class CodeGenieNeoForgeClient {
	public CodeGenieNeoForgeClient(IEventBus modBus) {
		CodeGenieClient.init();
		modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(CodeGenieClient.openGenieKey()));
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> CodeGenieClient.endTick(Minecraft.getInstance()));
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> CodeGenieClient.onDisconnect());
	}
}
