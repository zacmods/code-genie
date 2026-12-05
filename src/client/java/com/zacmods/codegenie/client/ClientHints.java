package com.zacmods.codegenie.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The "Press G to enter cheat codes" toast. Shown when joining a world or server that has
 * Code Genie, until the player has opened the screen once (or for {@link #MAX_TOASTS} joins).
 * Stored in {@code config/codegenie-client.json}; set {@code showJoinHint} to false to turn it off.
 */
public final class ClientHints {
	private static final int MAX_TOASTS = 5;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Data data;

	private static final class Data {
		boolean showJoinHint = true;
		int joinHintsShown = 0;
		boolean openedScreen = false;
	}

	private ClientHints() {
	}

	public static void onServerHello(Minecraft client) {
		Data d = data();

		if (!d.showJoinHint || d.openedScreen || d.joinHintsShown >= MAX_TOASTS) {
			return;
		}

		d.joinHintsShown++;
		save();

		Component title = Component.literal("Code Genie").withStyle(ChatFormatting.GOLD);
		Component body = Component.literal("Press ")
				.append(Component.keybind("key.codegenie.open").withStyle(ChatFormatting.YELLOW))
				.append(Component.literal(" to enter cheat codes"));
		client.gui.toastManager().addToast(new SystemToast(SystemToast.SystemToastId.NARRATOR_TOGGLE, title, body));
	}

	/** Called when the code screen opens: they've found it, so stop showing the toast. */
	public static void markOpened() {
		Data d = data();

		if (!d.openedScreen) {
			d.openedScreen = true;
			save();
		}
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("codegenie-client.json");
	}

	private static Data data() {
		if (data == null) {
			try (Reader reader = Files.newBufferedReader(path())) {
				data = GSON.fromJson(reader, Data.class);
			} catch (Exception e) {
				data = null;
			}

			if (data == null) {
				data = new Data();
			}
		}

		return data;
	}

	private static void save() {
		try {
			Files.createDirectories(path().getParent());

			try (Writer writer = Files.newBufferedWriter(path())) {
				GSON.toJson(data, writer);
			}
		} catch (Exception ignored) {
			// A missing hint counter is harmless.
		}
	}
}
