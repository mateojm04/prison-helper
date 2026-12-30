package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/** Follows the server events through the chat, the answer to /evt and the boss bar of the server. */
public final class EventTracker {
	/** An event is urgent when it has this long left. */
	public static final long URGENT_MS = 2 * 60_000;
	private static final long SAME_EVENT_MS = 5_000;
	private static final Pattern FORMATTING = Pattern.compile("§.");
	/** Only symbols may come before the text, so that a player who copies a message into the chat does not start a counter. */
	private static final String START = "^[^\\p{L}\\p{N}\\n]*";
	private static final String NAME = "(\\p{L}[\\p{L} '-]{0,40}?)";
	private static final String TIME = "((?:\\d+ *(?:days?|hours?|minutes?|seconds?|[dhms])\\b(?:, *| +and +| *))+)";
	/** "► Mines Event Started (ends in 10 minutes)", or "Active" in the answer to /evt. */
	private static final Pattern EVENT = compile(START + NAME + " +Event +(Started|Active)\\b(?: *\\(ends in " + TIME + "\\))?");
	/** "[!] No event is running right now. Next: Mines in 13 minutes and 32 seconds at /mine." */
	private static final Pattern NEXT = compile(START + "No event is running\\b[^\\n]*?\\bNext: *" + NAME + " in " + TIME);
	/** "Fishing Event in /fish: 9m 57s left (0 participants)" */
	private static final Pattern BAR = compile(START + NAME + " +Event\\b[^:\\n]*: *" + TIME + "left\\b");
	private static final Pattern TIME_PART = Pattern.compile("(\\d+) *([dhms])", Pattern.CASE_INSENSITIVE);

	/** An event with the name that the server gave it. The end is in the same clock as the times passed to the tracker. */
	public record Event(EventType type, String name, long endsAt) {
		public long left(long now) {
			return Math.max(0, endsAt - now);
		}

		public boolean urgent(long now) {
			return left(now) <= URGENT_MS;
		}

		/** Time left, such as 9:59. It reaches 0:00 only when the event ends. */
		public String clock(long now) {
			return EventTracker.clock(left(now));
		}
	}

	/** The event that /evt announces as the next one. It may be of a kind that is not followed. */
	public record Next(String name, long startsAt) {
		public long left(long now) {
			return Math.max(0, startsAt - now);
		}

		public String clock(long now) {
			return EventTracker.clock(left(now));
		}
	}

	private final Map<EventType, Event> active = new EnumMap<>(EventType.class);
	private final List<Event> toWarn = new ArrayList<>();
	private Set<EventType> onBar = EnumSet.noneOf(EventType.class);
	private @Nullable Next next;

	private static Pattern compile(String regex) {
		return Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
	}

	private static String clock(long left) {
		long seconds = (left + 999) / 1000;
		return seconds < 3600 ? Numbers.clock(seconds * 1000)
				: String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
	}

	private static long millis(String time) {
		Matcher matcher = TIME_PART.matcher(time);
		long total = 0;

		while (matcher.find()) {
			// Longer numbers are not times.
			long amount = matcher.group(1).length() > 4 ? 0 : Long.parseLong(matcher.group(1));
			total += amount * switch (Character.toLowerCase(matcher.group(2).charAt(0))) {
				case 'd' -> 86_400_000L;
				case 'h' -> 3_600_000L;
				case 'm' -> 60_000L;
				default -> 1000L;
			};
		}

		return total;
	}

	/** Reads a chat message. Returns the event that starts with it, or null when none does. */
	public @Nullable Event read(String message, long now) {
		String text = FORMATTING.matcher(message).replaceAll("");
		Matcher upcoming = NEXT.matcher(text);

		if (upcoming.find()) {
			// The server says that nothing is running, so whatever was being counted is over.
			active.clear();
			toWarn.clear();
			next = new Next(upcoming.group(1), now + millis(upcoming.group(2)));
			return null;
		}

		Matcher matcher = EVENT.matcher(text);

		if (!matcher.find()) {
			return null;
		}

		String name = matcher.group(1);
		EventType type = EventType.of(name);
		boolean started = matcher.group(2).equalsIgnoreCase("started");

		long left = matcher.group(3) == null ? 0 : millis(matcher.group(3));

		if (type == null || left == 0) {
			return null;
		}

		Event event = new Event(type, name, now + left);
		boolean known = follow(event, now);
		return started && !known ? event : null;
	}

	/**
	 * Reads the names of the boss bars, about once per second. Returns the events that were already running, such as those that
	 * began before the player joined.
	 */
	public List<Event> readBars(List<String> names, long now) {
		Set<EventType> seen = EnumSet.noneOf(EventType.class);
		List<Event> found = new ArrayList<>();

		for (String bar : names) {
			Matcher matcher = BAR.matcher(FORMATTING.matcher(bar).replaceAll(""));

			if (!matcher.find()) {
				continue;
			}

			EventType type = EventType.of(matcher.group(1));
			long left = millis(matcher.group(2));

			if (type == null || left < SAME_EVENT_MS) {
				continue;
			}

			seen.add(type);

			// The bar may show up just before the message that starts the event, so an unknown event has to stay for two readings.
			if (active.containsKey(type) || onBar.contains(type)) {
				Event event = new Event(type, matcher.group(1), now + left);

				if (!follow(event, now)) {
					found.add(event);
				}
			}
		}

		onBar = seen;
		return found;
	}

	/** Takes note of a running event. Returns whether it was known already, in which case only a wrong time is corrected. */
	private boolean follow(Event event, long now) {
		next = null;
		Event known = active.get(event.type);

		if (known != null && known.left(now) > 0 && Math.abs(known.endsAt - event.endsAt) < SAME_EVENT_MS) {
			return true;
		}

		active.put(event.type, event);
		toWarn.removeIf(other -> other.type == event.type);

		if (!event.urgent(now)) {
			toWarn.add(event);
		}

		return false;
	}

	/** Forgets the events that have ended and returns those that have just become urgent. */
	public List<Event> update(long now) {
		active.values().removeIf(event -> event.left(now) == 0);
		toWarn.removeIf(event -> event.left(now) == 0);

		if (next != null && next.startsAt <= now) {
			next = null;
		}

		List<Event> urgent = toWarn.stream().filter(event -> event.urgent(now)).toList();
		toWarn.removeAll(urgent);
		return urgent;
	}

	/** The events in progress, the one that ends first at the top. */
	public List<Event> active() {
		return active.values().stream().sorted(Comparator.comparingLong(Event::endsAt)).toList();
	}

	/** The next event, known only after /evt and until an event starts. */
	public @Nullable Next next() {
		return next;
	}

	public void clear() {
		active.clear();
		toWarn.clear();
		onBar.clear();
		next = null;
	}
}
