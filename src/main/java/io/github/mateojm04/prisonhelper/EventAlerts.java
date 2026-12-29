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

/** Shows the events in progress and alerts when one starts or is about to end. */
final class EventAlerts {
	private static final long TEXT_MS = 5_000;
	private static final long REMINDER_MS = 60_000;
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

		private static Component name(EventTracker.Event event) {
			return Component.translatable("prisonhelper.alert.name", event.name());
		}
	}

	private final Config config;
	private final EventTracker tracker = new EventTracker();
	private @Nullable String server;
	private boolean hidden;
	/** The reminder to use /evt is shown until this time. */
	private long remindUntil;
	private boolean inPrison;
	private long leftPrisonAt = now() - AWAY_MS;
	private @Nullable Text text;
	private long textUntil;

	EventAlerts(Config config) {
		this.config = config;
	}

	static long now() {
		return System.nanoTime() / 1_000_000;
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
		for (EventTracker.Event event : tracker.update(now)) {
			if (!hidden && enabled(event)) {
				alert(Text.ending(event, now));
			}
		}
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
		} else if (tracker.active().isEmpty() && now < remindUntil) {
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
			remindUntil = now();
			inPrison = false;
			leftPrisonAt = now() - AWAY_MS;
			text = null;
		}

		server = address;
	}

	/** Hides the event panel until another event starts, or shows it again. */
	void toggleHidden() {
		hidden = showing();
	}

	boolean showing() {
		return !hidden && !lines(now()).isEmpty();
	}

	void test() {
		alert(Text.EXAMPLE);
	}

	private void alert(Text shown) {
		text = shown;
		textUntil = now() + TEXT_MS;
		config.alertSound.play(config.alertVolume);
	}

	void draw(GuiGraphicsExtractor graphics) {
		Font font = Minecraft.getInstance().font;
		List<Panel.EventLine> lines = hidden || !config.eventVisible ? List.of() : lines(now());

		if (!lines.isEmpty()) {
			Panel.events(font, config, lines).draw(graphics);
		}

		drawText(graphics);
	}

	boolean showingText() {
		return text != null && now() < textUntil;
	}

	void drawText(GuiGraphicsExtractor graphics) {
		if (config.alertVisible && showingText()) {
			Panel.alert(Minecraft.getInstance().font, config, text).draw(graphics);
		}
	}

	/** The real events when there are some, and a made-up one otherwise. */
	Panel previewPanel(Font font) {
		List<Panel.EventLine> lines = lines(now());
		return Panel.events(font, config, lines.isEmpty() ? List.of(line(EXAMPLE, 0)) : lines);
	}
}
