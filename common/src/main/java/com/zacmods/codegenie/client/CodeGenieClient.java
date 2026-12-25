package com.zacmods.codegenie.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLScancode;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;

import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.NetHooks;
import com.zacmods.codegenie.client.mixin.ModelPartAccessor;

/**
 * Client start-up shared by every loader. The loader calls {@link #init()} once, registers
 * {@link #openGenieKey()} as a key binding (when its loader says key bindings are registered), and calls {@link #endTick} at the end of every client tick and
 * {@link #onDisconnect()} when leaving a world or server.
 */
public final class CodeGenieClient {
	private static KeyMapping openGenie;
	private static boolean checkedHooks = false;

	private CodeGenieClient() {
	}

	public static void init() {
		NetHooks.dkMode = on -> BigHeads.enabled = on;
		NetHooks.hello = () -> ClientHints.onServerHello(Minecraft.getInstance());
	}

	/** The G key. Made the first time it's asked for, so loaders can register it when they're ready. */
	public static synchronized KeyMapping openGenieKey() {
		if (openGenie == null) {
			openGenie = new KeyMapping("key.codegenie.open", InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_G, KeyMapping.Category.MISC);
		}

		return openGenie;
	}

	public static void endTick(Minecraft client) {
		if (!checkedHooks) {
			checkedHooks = true;
			checkHooks();
		}

		while (openGenieKey().consumeClick()) {
			if (client.player != null && client.getConnection() != null) {
				client.gui.setScreen(new GenieScreen());
			}
		}
	}

	/** Tries DK Mode on two bare models and logs whether it works (a mod loader can skip our hooks without crashing). */
	private static void checkHooks() {
		boolean parts = ModelPartAccessor.class.isAssignableFrom(ModelPart.class);
		boolean humanoids = parts && BigHeads.worksOnHumanoids();
		boolean creatures = parts && BigHeads.worksOnCreatures();

		if (humanoids && creatures) {
			CodeGenie.LOGGER.info("DK Mode hooks ready (humanoids and other creatures)");
		} else {
			CodeGenie.LOGGER.warn("DK Mode hooks missing (model parts: {}, humanoids: {}, other creatures: {})", parts, humanoids, creatures);
		}
	}

	public static void onDisconnect() {
		BigHeads.enabled = false;
	}
}
