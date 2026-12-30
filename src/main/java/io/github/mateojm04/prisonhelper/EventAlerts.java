package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import io.github.mateojm04.prisonhelper.core.EventTracker;
import io.github.mateojm04.prisonhelper.core.EventType;
import io.github.mateojm04.prisonhelper.core.Numbers;

/** Shows the events in progress and alerts when one starts or is about to end. */
final class EventAlerts {
	private static final long TEXT_MS = 5_000;
	private static final long REMINDER_MS = 60_000;
	/** The message that starts an event may come a little after its countdown ends. */
	private static final long LATE_START_MS = 10_000;
	/** The scoreboard can be missing for a moment without the player having left Prison. */
	private static final long AWAY_MS = 10_000;
	private static final EventTracker.Event EXAMPLE = new EventTracker.Event(EventType.ARCHAEOLOGY, "Archaeology", 10 * 60_000);

	/** The text in front of the player: the name of the event and what happens to it. */
	record Text(Component name, Component status, boolean urgent) {
		static final Text EXAMPLE = started(EventAlerts.EXAMPLE);

		static Text started(EventTracker.Event event) {
			return new Text(name(event), Component.translatable("prisonhelper.alert.started"), false);
		}

		static Text ending(EventTracker.Event event, long now) {
			return new Text(name(event), Component.translatable("prisonhelper.alert.ending", event.clock(now)), event.urgent(now));
		}

		static Text next(EventTracker.Next next, long now) {
			return new Text(Component.translatable("prisonhelper.alert.name", next.name()),
					Component.translatable("prisonhelper.alert.next", next.clock(now)), false);
		}

		static Text rank(int target) {
			return new Text(Component.translatable("prisonhelper.alert.rank", Numbers.integer(target)),
					Component.translatable("prisonhelper.alert.rank_ready"), false);
		}

		private static Component name(EventTracker.Event event) {
			return Component.translatable("prisonhelper.alert.name", event.name());
		}
	}

	private final Config config;
	private final EventTracker tracker = new EventTracker();
	private @Nullable String server;
	private boolean hidden;
	/** On entering Prison, the reminder to use /evt is shown until this time. */
	private long remindUntil;
	/** After an event, the reminder is shown from this time on, for as long as no other event is known. */
	private long remindFrom = Long.MAX_VALUE;
	private boolean inPrison;
	/** The next event that needs no more alerts. */
	private EventTracker.@Nullable Next announced;
	private long leftPrisonAt = PrisonHelperClient.now() - AWAY_MS;
	private @Nullable Text text;
	private long textUntil;

	EventAlerts(Config config) {
		this.config = config;
	}

	void read(String message, long now) {
		EventTracker.Next before = tracker.next();
		List<EventTracker.Event> running = tracker.active();
		EventTracker.Event started = tracker.read(message, now);

		if (started != null && enabled(started)) {
			hidden = false;
			alert(Text.started(started));
		} else if (started == null && (tracker.next() != before || !tracker.active().equals(running))) {
			// The player has just used /evt, so they want to see the answer.
			hidden = false;

			// They also know already that it is about to start.
			if (soon(tracker.next(), now)) {
				announced = tracker.next();
			}
		}
	}

	/** Reads the boss bars, so that an event that began before the player joined is counted too. */
	void readBars(List<String> names, long now) {
		for (EventTracker.Event event : tracker.readBars(names, now)) {
			if (enabled(event)) {
				alert(Text.ending(event, now));
			}
		}
	}

	/** Called about once per second. Reminds the player to use /evt when they enter Prison and nothing is known yet. */
	void prison(boolean now, long time) {
		if (now && !inPrison && time - leftPrisonAt >= AWAY_MS) {
			remindUntil = time + REMINDER_MS;
			hidden = false;
		} else if (!now && inPrison) {
			leftPrisonAt = time;
		}

		inPrison = now;
	}

	void tick(long now) {
		List<EventTracker.Event> before = tracker.active();
		boolean waiting = tracker.next() != null;

		for (EventTracker.Event event : tracker.update(now)) {
			if (!hidden && enabled(event)) {
				alert(Text.ending(event, now));
			}
		}

		if (before.stream().anyMatch(event -> enabled(event) && event.left(now) == 0)) {
			remindFrom = now;
			hidden = false;
		} else if (waiting && tracker.next() == null) {
			remindFrom = now + LATE_START_MS;
		}

		announceNext(now);
	}

	private boolean soon(EventTracker.@Nullable Next next, long now) {
		return next != null && next.left(now) <= config.nextAlertMinutes * 60_000L;
	}

	/** Alerts before the next event, which is known only after /evt. */
	private void announceNext(long now) {
		EventTracker.Next next = tracker.next();

		if (next == announced || !soon(next, now)) {
			return;
		}

		announced = next;
		EventType type = EventType.of(next.name());

		if (!hidden && type != null && !config.disabledEvents.contains(type)) {
			alert(Text.next(next, now));
		}
	}

	private boolean reminding(long now) {
		return tracker.active().isEmpty() && tracker.next() == null && inPrison && (now < remindUntil || now >= remindFrom);
	}

	private boolean enabled(EventTracker.Event event) {
		return !config.disabledEvents.contains(event.type());
	}

	private List<Panel.EventLine> lines(long now) {
		List<Panel.EventLine> lines = new ArrayList<>();
		EventTracker.Next next = tracker.next();

		for (EventTracker.Event event : tracker.active()) {
			if (enabled(event)) {
				lines.add(line(event, now));
			}
		}

		if (next != null) {
			lines.add(new Panel.EventLine(icon(EventType.of(next.name())), Component.translatable("prisonhelper.events.next", next.name()), Component.literal(next.clock(now)), false));
		} else if (reminding(now)) {
			lines.add(new Panel.EventLine(null, Component.translatable("prisonhelper.events.reminder"), Component.literal("/evt"), false));
		}

		return lines;
	}

	private static Panel.EventLine line(EventTracker.Event event, long now) {
		return new Panel.EventLine(icon(event.type()), Component.literal(event.name()), Component.literal(event.clock(now)), event.urgent(now));
	}

	private static @Nullable Item icon(@Nullable EventType type) {
		return switch (type) {
			case null -> null;
			case MINES -> Items.DIAMOND_ORE;
			case DUNGEON -> Items.DIAMOND_SWORD;
			case FARM -> Items.CARROT;
			case FOREST -> Items.GOLDEN_AXE;
			case FISHING -> Items.FISHING_ROD;
			case ARCHAEOLOGY -> Items.DIAMOND_SHOVEL;
		};
	}

	/** The events go on after reconnecting to the same server, but not in another one. */
	void joined(@Nullable String address) {
		if (address == null || !address.equals(server)) {
			tracker.clear();
			remindUntil = PrisonHelperClient.now();
			remindFrom = Long.MAX_VALUE;
			inPrison = false;
			leftPrisonAt = PrisonHelperClient.now() - AWAY_MS;
			text = null;
		}

		server = address;
	}

	/** Hides the event panel until another event starts, or shows it again. */
	void toggleHidden() {
		hidden = showing();
	}

	boolean showing() {
		return !hidden && !lines(PrisonHelperClient.now()).isEmpty();
	}

	void test() {
		alert(Text.EXAMPLE);
	}

	private void alert(Text shown) {
		alert(shown, config.alertVisible, config.alertSound, config.alertVolume);
	}

	/** Tells the player that they have the money for the target rank. */
	void rankReady(int target) {
		alert(Text.rank(target), true, config.rankSound, config.rankVolume);
	}

	private void alert(Text shown, boolean visible, AlertSound sound, int volume) {
		text = visible ? shown : null;
		textUntil = PrisonHelperClient.now() + TEXT_MS;
		sound.play(volume);
	}

	void draw(GuiGraphicsExtractor graphics) {
		Font font = Minecraft.getInstance().font;
		List<Panel.EventLine> lines = hidden || !config.eventVisible ? List.of() : lines(PrisonHelperClient.now());

		if (!lines.isEmpty()) {
			Panel.events(font, config, lines).draw(graphics);
		}

		drawText(graphics);
	}

	boolean showingText() {
		return text != null && PrisonHelperClient.now() < textUntil;
	}

	void drawText(GuiGraphicsExtractor graphics) {
		if (showingText()) {
			Panel.alert(Minecraft.getInstance().font, config, text).draw(graphics);
		}
	}

	/** The real events when there are some, and a made-up one otherwise. */
	Panel previewPanel(Font font) {
		List<Panel.EventLine> lines = lines(PrisonHelperClient.now());
		return Panel.events(font, config, lines.isEmpty() ? List.of(line(EXAMPLE, 0)) : lines);
	}
}
