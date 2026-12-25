package com.zacmods.codegenie.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.zacmods.codegenie.DkModePayload;
import com.zacmods.codegenie.HelloPayload;
import com.zacmods.codegenie.NetHooks;
import com.zacmods.codegenie.client.CodeGenieClient;

public final class CodeGenieFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CodeGenieClient.init();
		KeyBindingHelper.registerKeyBinding(CodeGenieClient.openGenieKey());
		ClientTickEvents.END_CLIENT_TICK.register(CodeGenieClient::endTick);
		ClientPlayNetworking.registerGlobalReceiver(DkModePayload.TYPE, (payload, context) -> NetHooks.dkMode.accept(payload.on()));
		ClientPlayNetworking.registerGlobalReceiver(HelloPayload.TYPE, (payload, context) -> context.client().execute(NetHooks.hello));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CodeGenieClient.onDisconnect());
	}
}
