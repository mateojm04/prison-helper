package io.github.mateojm04.prisonhelper.core;

import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/** The events that are followed. The names are matched loosely, because only those of Archaeology and Fishing have been seen in the chat. */
public enum EventType {
	DUNGEON("dungeon|slay"),
	ARCHAEOLOGY("archa?eolog"),
	MINES("\\bmin(e|es|ing)\\b"),
	FARM("\\bfarm"),
	FOREST("\\bforest"),
	FISHING("\\bfish");

	private final Pattern pattern;

	EventType(String regex) {
		pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
	}

	static @Nullable EventType of(String name) {
		for (EventType type : values()) {
			if (type.pattern.matcher(name).find()) {
				return type;
			}
		}

		return null;
	}
}
