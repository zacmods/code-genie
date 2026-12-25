package com.zacmods.codegenie;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;


import java.util.ArrayList;
import java.util.List;

import com.zacmods.codegenie.core.Cheat;
import com.zacmods.codegenie.core.CodeMatcher;

/**
 * {@code /genie <code> [code] [code]}, {@code /genie list}, {@code /genie active}, {@code /genie off}.
 * Also registered as {@code /codegenie}. Works with vanilla clients; the mod's client
 * screen just sends this command.
 */
public final class GenieCommand {
	public static final ResourceLocation USE_PERMISSION = ResourceLocation.fromNamespaceAndPath(CodeGenie.MOD_ID, "use");

	private GenieCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(build("genie"));
		dispatcher.register(build("codegenie"));
		dispatcher.register(Commands.literal("cheat")
				.executes(GenieCommand::help)
				.then(Commands.argument("phrase", StringArgumentType.greedyString()).executes(ctx -> enter(ctx, "phrase", true))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build(String name) {
		return Commands.literal(name)
				.executes(GenieCommand::help)
				.then(Commands.literal("list").executes(GenieCommand::listHelp)
						.then(Commands.literal("cartridge").executes(ctx -> list(ctx, Cheat.Section.CARTRIDGE, 1))
								.then(Commands.argument("page", IntegerArgumentType.integer(1))
										.executes(ctx -> list(ctx, Cheat.Section.CARTRIDGE, IntegerArgumentType.getInteger(ctx, "page")))))
						.then(Commands.literal("classic").executes(ctx -> list(ctx, Cheat.Section.CLASSIC, 1))
								.then(Commands.argument("page", IntegerArgumentType.integer(1))
										.executes(ctx -> list(ctx, Cheat.Section.CLASSIC, IntegerArgumentType.getInteger(ctx, "page"))))))
				.then(Commands.literal("active").executes(GenieCommand::active))
				.then(Commands.literal("off").executes(GenieCommand::off))
				.then(Commands.literal("cheat").then(Commands.argument("phrase", StringArgumentType.greedyString()).executes(ctx -> enter(ctx, "phrase", true))))
				.then(Commands.argument("codes", StringArgumentType.greedyString()).executes(ctx -> enter(ctx, "codes", false)));
	}


	private static int enter(CommandContext<CommandSourceStack> ctx, String argument, boolean classicField) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();

		if (!CheatEngine.mayUseCodes(player)) {
			Mc.say(player, CodeGenie.config().accessMode() == GenieConfig.Access.OFF
					? "The cartridge won't seat. (Code Genie is switched off when other players are here.)"
					: "The cartridge won't seat. (Only operators can enter codes while other players are here.)", ChatFormatting.RED);
			return 0;
		}

		String input = StringArgumentType.getString(ctx, argument);
		CodeMatcher.Result result = classicField ? CodeMatcher.matchClassic(input) : CodeMatcher.match(input);

		if (result.tooMany()) {
			Mc.say(player, "The cartridge only holds " + CodeMatcher.MAX_CODES + " codes at a time.", ChatFormatting.RED);
			return 0;
		}

		if (result.isEmpty()) {
			return help(ctx);
		}

		CheatEngine.markUsed(player);
		CheatEngine.enter(player, result);
		return 1;
	}

	private static int help(CommandContext<CommandSourceStack> ctx) {
		send(ctx, Mc.prefix().append(Component.literal("Code Genie").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
		send(ctx, Component.literal("  /genie <code> [code] [code]").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  enter up to 3 codes (enter a toggle again to switch it off)").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  /cheat <phrase>").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  classic cheat codes, e.g. /cheat iddqd or /cheat power overwhelming").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  /genie list").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  the codebook").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  /genie active").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  what's plugged in right now").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  /genie off").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  pull the cartridge (turn off all toggles)").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  Tip: with the mod on your client, press G for the code-entry screen.").withStyle(ChatFormatting.DARK_GRAY));
		return 1;
	}

	private static final int PAGE_SIZE = 8;

	private static int listHelp(CommandContext<CommandSourceStack> ctx) {
		int genie = count(Cheat.Section.CARTRIDGE);
		int classic = count(Cheat.Section.CLASSIC);
		send(ctx, Mc.prefix().append(Component.literal("Codebook").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
		send(ctx, Component.literal("  /genie list cartridge").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  " + genie + " cartridge codes (NES)").withStyle(ChatFormatting.GRAY)));
		send(ctx, Component.literal("  /genie list classic [page]").withStyle(ChatFormatting.WHITE)
				.append(Component.literal("  " + classic + " classic cheat codes, " + pages(classic) + " pages").withStyle(ChatFormatting.GRAY)));
		return 1;
	}

	private static int count(Cheat.Section section) {
		int n = 0;

		for (Cheat cheat : Cheat.values()) {
			if (cheat.section == section) {
				n++;
			}
		}

		return n;
	}

	private static int pages(int count) {
		return Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE);
	}

	private static int list(CommandContext<CommandSourceStack> ctx, Cheat.Section section, int page) {
		List<Cheat> cheats = new ArrayList<>();

		for (Cheat cheat : Cheat.values()) {
			if (cheat.section == section) {
				cheats.add(cheat);
			}
		}

		int pages = pages(cheats.size());
		int p = Math.min(page, pages);
		String name = section == Cheat.Section.CARTRIDGE ? "Cartridge Codes (NES)" : "Classic Cheat Codes";
		send(ctx, Mc.prefix().append(Component.literal(name).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
				.append(Component.literal("  page " + p + "/" + pages + "  (\u21ba = toggle, \u2605 = instant)").withStyle(ChatFormatting.DARK_GRAY)));

		for (Cheat cheat : cheats.subList((p - 1) * PAGE_SIZE, Math.min(cheats.size(), p * PAGE_SIZE))) {
			boolean disabled = CodeGenie.config().isDisabled(cheat);
			MutableComponent line = Component.literal(cheat.kind == Cheat.Kind.TOGGLE ? " \u21ba " : " \u2605 ").withStyle(ChatFormatting.GOLD)
					.append(Component.literal(cheat.displayCode()).withStyle(disabled ? ChatFormatting.DARK_GRAY : ChatFormatting.AQUA))
					.append(Component.literal("  " + cheat.title).withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(" \u2014 " + cheat.game + ": \"" + cheat.originalEffect + "\"").withStyle(ChatFormatting.GRAY));
			send(ctx, line);
			send(ctx, Component.literal("      " + cheat.minecraftEffect + (disabled ? " [disabled]" : "")).withStyle(ChatFormatting.WHITE));

			List<String> also = new ArrayList<>();

			for (Cheat.Alias alias : cheat.aliases()) {
				also.add(alias.text() + " (" + alias.source() + ")");
			}

			if (!also.isEmpty()) {
				send(ctx, Component.literal("      also: " + String.join(", ", also)).withStyle(ChatFormatting.DARK_AQUA));
			}
		}

		if (p < pages) {
			send(ctx, Component.literal("  More: /genie list " + (section == Cheat.Section.CARTRIDGE ? "cartridge " : "classic ") + (p + 1))
					.withStyle(ChatFormatting.DARK_GRAY));
		}

		return 1;
	}

	private static int active(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		var toggles = CheatEngine.activeToggles(player);
		int lives = CheatEngine.lives(player);
		int star = CheatEngine.starTicks(player);

		if (toggles.isEmpty() && lives == 0 && star == 0) {
			Mc.say(player, "No codes active.", ChatFormatting.GRAY);
			return 1;
		}

		for (Cheat cheat : toggles) {
			Mc.say(player, Component.literal(cheat.displayCode() + "  ").withStyle(ChatFormatting.AQUA)
					.append(Component.literal(cheat.title).withStyle(ChatFormatting.YELLOW)));
		}

		if (lives > 0) {
			Mc.say(player, "Banked lives: " + lives, ChatFormatting.GREEN);
		}

		if (star > 0) {
			Mc.say(player, "Starman: " + (star / 20) + "s left", ChatFormatting.GOLD);
		}

		return 1;
	}

	private static int off(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		int count = CheatEngine.unplugAll(player);
		Mc.sound(player, "block.note_block.chime", 1.0F, 0.5F);
		Mc.say(player, count == 0 ? "Nothing was plugged in." : "Cartridge pulled. " + count + " code" + (count == 1 ? "" : "s") + " switched off.", ChatFormatting.GRAY);
		return 1;
	}

	private static void send(CommandContext<CommandSourceStack> ctx, Component message) {
		ctx.getSource().sendSuccess(() -> message, false);
	}
}
