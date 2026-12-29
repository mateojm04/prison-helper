package io.github.mateojm04.prisonhelper.core;

import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/** The events that are followed. The names are matched loosely, because the chat has not been seen for all of them. */
public enum EventType {
	MINES("Mines", "\\bmin(e|es|ing)\\b"),
	DUNGEON("Dungeon Slaying", "dungeon|slay"),
	FARM("Farm", "\\bfarm"),
	FOREST("Forest", "\\bforest"),
	FISHING("Fishing", "\\bfish"),
	ARCHAEOLOGY("Archaeology", "archa?eolog");

	private final String title;
	private final Pattern pattern;

	EventType(String title, String regex) {
		this.title = title;
		pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
	}

	/** The name on the server, which is the same in every language. */
	public String title() {
		return title;
	}

	public static @Nullable EventType of(String name) {
		for (EventType type : values()) {
			if (type.pattern.matcher(name).find()) {
				return type;
			}
		}

		return null;
	}
}
