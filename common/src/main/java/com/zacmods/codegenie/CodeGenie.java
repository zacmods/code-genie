package com.zacmods.codegenie;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared start-up. Each loader's entry point sets the {@link Platform}, calls {@link #init()},
 * then wires its own events to {@link CheatEngine} and registers {@link GenieCommand}.
 */
public final class CodeGenie {
	public static final String MOD_ID = "codegenie";
	public static final Logger LOGGER = LoggerFactory.getLogger("Code Genie");

	private static GenieConfig config = new GenieConfig();

	private CodeGenie() {
	}

	public static GenieConfig config() {
		return config;
	}

	public static void init() {
		config = GenieConfig.load();
		LOGGER.info("Code Genie plugged in. Try /genie SXIOPO");
	}
}
