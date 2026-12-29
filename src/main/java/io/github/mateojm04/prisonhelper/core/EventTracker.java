package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/** Follows the server events that the chat announces, such as "► Archaeology Event Started (ends in 10 minutes)". */
public final class EventTracker {
	/** An event is urgent when it has this long left. */
	public static final long URGENT_MS = 2 * 60_000;
	private static final long SAME_EVENT_MS = 5_000;
	private static final Pattern FORMATTING = Pattern.compile("§.");
	/** Only symbols may come before the name, so that a player who copies the message into the chat does not start a counter. */
	private static final Pattern STARTED = Pattern.compile(
			"^[^\\p{L}\\p{N}\\n]*(\\p{L}[\\p{L} '-]{0,40}?) +Event +Started +\\(ends in (\\d{1,3}) (minute|second)s?\\)",
			Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

	/** An event with the name that the chat gave it. The end is in the same clock as the times passed to the tracker. */
	public record Event(EventType type, String name, long endsAt) {
		public long left(long now) {
			return Math.max(0, endsAt - now);
		}

		public boolean urgent(long now) {
			return left(now) <= URGENT_MS;
		}

		/** Time left, such as 9:59. It reaches 0:00 only when the event ends. */
		public String clock(long now) {
			return Numbers.clock(left(now) + 999);
		}
	}

	private final Map<EventType, Event> active = new EnumMap<>(EventType.class);
	private final List<Event> toWarn = new ArrayList<>();

	/** Reads a chat message. Returns the event that it starts, or null when it starts none. */
	public @Nullable Event read(String message, long now) {
		Matcher matcher = STARTED.matcher(FORMATTING.matcher(message).replaceAll(""));

		if (!matcher.find()) {
			return null;
		}

		String name = matcher.group(1);
		EventType type = EventType.of(name);
		long duration = Integer.parseInt(matcher.group(2)) * (matcher.group(3).equalsIgnoreCase("minute") ? 60_000L : 1000L);

		if (type == null || duration == 0) {
			return null;
		}

		Event event = new Event(type, name, now + duration);
		Event known = active.get(type);

		if (known != null && known.left(now) > 0 && Math.abs(known.endsAt - event.endsAt) < SAME_EVENT_MS) {
			return null;
		}

		active.put(type, event);
		toWarn.removeIf(other -> other.type == type);

		if (!event.urgent(now)) {
			toWarn.add(event);
		}

		return event;
	}

	/** Forgets the events that have ended and returns those that have just become urgent. */
	public List<Event> update(long now) {
		active.values().removeIf(event -> event.left(now) == 0);
		toWarn.removeIf(event -> event.left(now) == 0);
		List<Event> urgent = toWarn.stream().filter(event -> event.urgent(now)).toList();
		toWarn.removeAll(urgent);
		return urgent;
	}

	/** The events in progress, the one that ends first at the top. */
	public List<Event> active() {
		return active.values().stream().sorted(Comparator.comparingLong(Event::endsAt)).toList();
	}

	public void clear() {
		active.clear();
		toWarn.clear();
	}
}
