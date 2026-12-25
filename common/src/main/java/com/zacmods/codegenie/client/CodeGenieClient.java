package com.zacmods.codegenie.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

import com.zacmods.codegenie.CodeGenie;
import com.zacmods.codegenie.NetHooks;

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
			openGenie = new KeyMapping("key.codegenie.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.CATEGORY_MISC);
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
				client.setScreen(new GenieScreen());
			}
		}
	}

	/** Logs whether the DK Mode hooks made it into the game (a mod loader can skip them without crashing) and work. */
	private static void checkHooks() {
		boolean parts = HeadPart.class.isAssignableFrom(ModelPart.class);
		boolean entities = hasHook(LivingEntityRenderer.class);
		boolean layers = hasHook(RenderLayer.class);
		String test = parts ? BigHeads.selfTest() : "skipped";

		if (parts && entities && test.equals("ok")) {
			CodeGenie.LOGGER.info("DK Mode hooks ready (entities: {}, clothing layers: {})", entities, layers);
		} else {
			CodeGenie.LOGGER.warn("DK Mode hooks missing (model parts: {}, entities: {}, clothing layers: {}, test: {})", parts, entities, layers, test);
		}
	}

	/** Whether our mixin was loaded into this class. (That it attached to the right spot is checked by the boot test.) */
	private static boolean hasHook(Class<?> type) {
		for (Method method : type.getDeclaredMethods()) {
			if (method.getName().contains("codegenie$bigHead")) {
				return true;
			}
		}

		return false;
	}

	public static void onDisconnect() {
		BigHeads.enabled = false;
	}
}
