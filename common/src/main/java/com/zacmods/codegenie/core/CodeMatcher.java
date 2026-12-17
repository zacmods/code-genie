package com.zacmods.codegenie.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Turns what a player typed into matched cheats, unknown-but-valid cartridge codes
 * (which "glitch"), and invalid input.
 *
 * <p>A whole-input match against the classic cheat phrases is tried first, so
 * {@code /genie power overwhelming} and {@code /genie IDDQD} work as well as cartridge codes.
 *
 * <p>Pure Java (no Minecraft classes) so it can be unit-tested on its own.
 */
public final class CodeMatcher {
	public static final int MAX_CODES = 3;

	/**
	 * @param unknownCheat set when the input was entered as a classic cheat phrase and
	 *                     matched nothing; holds what was typed.
	 */
	public static final int MAX_REPEATS = 10;

	/**
	 * @param repeats      how many times to fire an instant classic cheat; The Sims style
	 *                     {@code rosebud;!;!;!} repeats it once per "!".
	 */
	public record Result(List<Cheat> cheats, List<GenieCode> unknown, List<GenieCode> decoded, List<String> invalid,
			boolean tooMany, String unknownCheat, int repeats) {
		public boolean isEmpty() {
			return cheats.isEmpty() && unknown.isEmpty() && invalid.isEmpty() && unknownCheat == null;
		}
	}

	private CodeMatcher() {
	}

	private static Result classicHit(Cheat cheat, String input) {
		int bangs = 0;

		for (int i = 0; i < input.length(); i++) {
			if (input.charAt(i) == '!') {
				bangs++;
			}
		}

		int repeats = cheat.kind == Cheat.Kind.INSTANT ? Math.min(MAX_REPEATS, 1 + bangs) : 1;
		return new Result(List.of(cheat), List.of(), List.of(), List.of(), false, null, repeats);
	}

	/** Input from the Classic Cheat Codes field ({@code /genie cheat <phrase>}). */
	public static Result matchClassic(String input) {
		Optional<Cheat> classic = Cheat.findClassic(input);

		if (classic.isPresent()) {
			return classicHit(classic.get(), input);
		}

		// Someone typing a cartridge code into the cheat field still gets it.
		Result genie = match(input);

		if (!genie.cheats().isEmpty() || !genie.unknown().isEmpty()) {
			return genie;
		}

		return new Result(List.of(), List.of(), List.of(), List.of(), false, input.trim(), 1);
	}

	/** Input from {@code /genie <codes>}: a classic phrase, or up to three cartridge codes. */
	public static Result match(String input) {
		Optional<Cheat> classic = Cheat.findClassic(input);

		if (classic.isPresent()) {
			return classicHit(classic.get(), input);
		}

		List<String> tokens = new ArrayList<>();

		for (String part : input.trim().split("[\\s,+]+")) {
			if (!part.isBlank()) {
				tokens.add(GenieCode.normalize(part));
			}
		}

		List<Cheat> cheats = new ArrayList<>();
		List<String> invalid = new ArrayList<>();
		Set<String> valid = new LinkedHashSet<>();
		List<GenieCode> decoded = new ArrayList<>();

		for (String token : tokens) {
			GenieCode.parse(token).ifPresentOrElse(code -> {
				if (valid.add(code.letters())) {
					decoded.add(code);
				}
			}, () -> invalid.add(token));
		}

		if (valid.size() > MAX_CODES) {
			return new Result(List.of(), List.of(), List.of(), invalid, true, null, 1);
		}

		// Match multi-code cheats first so YSAOPE + YEAOZA + YEAPYA wins over any single-code use.
		record Candidate(Cheat cheat, List<String> codes) { }
		List<Candidate> candidates = new ArrayList<>();

		for (Cheat cheat : Cheat.values()) {
			for (List<String> alt : cheat.alternatives) {
				candidates.add(new Candidate(cheat, alt));
			}
		}

		candidates.sort(Comparator.comparingInt((Candidate c) -> c.codes().size()).reversed());
		Set<String> remaining = new LinkedHashSet<>(valid);

		for (Candidate candidate : candidates) {
			if (!candidate.codes().isEmpty() && remaining.containsAll(candidate.codes()) && !cheats.contains(candidate.cheat())) {
				remaining.removeAll(candidate.codes());
				cheats.add(candidate.cheat());
			}
		}

		List<GenieCode> unknown = new ArrayList<>();

		for (GenieCode code : decoded) {
			if (remaining.contains(code.letters())) {
				unknown.add(code);
			}
		}

		return new Result(cheats, unknown, decoded, invalid, false, null, 1);
	}
}
