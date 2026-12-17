package com.zacmods.codegenie;

import java.util.function.Consumer;

/**
 * Where server-to-client messages are handed over to the client code. The client side
 * fills these in when it starts; on a dedicated server they stay as harmless no-ops, so
 * the loaders' network code never has to touch client-only classes.
 */
public final class NetHooks {
	/** DK Mode switched on or off for this player's view. */
	public static volatile Consumer<Boolean> dkMode = on -> {
	};

	/** "This server has Code Genie": show the how-to toast. Called on the client's main thread. */
	public static volatile Runnable hello = () -> {
	};

	private NetHooks() {
	}
}
