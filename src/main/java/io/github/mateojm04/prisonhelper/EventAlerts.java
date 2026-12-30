package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import io.github.mateojm04.prisonhelper.core.EventTracker;
import io.github.mateojm04.prisonhelper.core.EventType;

/** Shows the events in progress and alerts when one starts or is about to end. */
final class EventAlerts {
	private static final long REMINDER_MS = 60_000;
	/** The message that starts an event may come a little after its countdown ends. */
	private static final long LATE_START_MS = 10_000;
	/** The scoreboard can be missing for a moment without the player having left Prison. */
	private static final long AWAY_MS = 10_000;
	private static final EventTracker.Event EXAMPLE = new EventTracker.Event(EventType.ARCHAEOLOGY, "Archaeology", 10 * 60_000);

	private final Config config;
	private final AlertText text;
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
	/** Built again in every tick, which is less often than it is drawn, or null when there is nothing to show. */
	private @Nullable Panel panel;

	EventAlerts(Config config, AlertText text) {
		this.config = config;
		this.text = text;
	}

	void read(String message, long now) {
		EventTracker.Next before = tracker.next();
		List<EventTracker.Event> running = tracker.active();
		EventTracker.Event started = tracker.read(message, now);

		if (started != null && enabled(started)) {
			hidden = false;
			alert(AlertText.Message.started(started.name()));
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
				alert(AlertText.Message.ending(event, now));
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
				alert(AlertText.Message.ending(event, now));
			}
		}

		if (before.stream().anyMatch(event -> enabled(event) && event.left(now) == 0)) {
			remindFrom = now;
			hidden = false;
		} else if (waiting && tracker.next() == null) {
			remindFrom = now + LATE_START_MS;
		}

		announceNext(now);
		List<Panel.Line> lines = hidden || !config.eventVisible ? List.of() : lines(now);
		panel = lines.isEmpty() ? null : Panel.events(Minecraft.getInstance().font, config, lines);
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

		if (!hidden && type != null && enabled(type)) {
			alert(AlertText.Message.next(next, now));
		}
	}

	private boolean reminding(long now) {
		return tracker.active().isEmpty() && tracker.next() == null && inPrison && (now < remindUntil || now >= remindFrom);
	}

	private boolean enabled(EventTracker.Event event) {
		return enabled(event.type());
	}

	private boolean enabled(EventType type) {
		return !config.disabledEvents.contains(type);
	}

	private List<Panel.Line> lines(long now) {
		List<Panel.Line> lines = new ArrayList<>();
		EventTracker.Next next = tracker.next();

		for (EventTracker.Event event : tracker.active()) {
			if (enabled(event)) {
				lines.add(line(event, now));
			}
		}

		if (next != null) {
			lines.add(new Panel.Line(icon(EventType.of(next.name())), Component.translatable("prisonhelper.events.next", next.name()), Component.literal(next.clock(now)), false));
		} else if (reminding(now)) {
			lines.add(new Panel.Line(null, Component.translatable("prisonhelper.events.reminder"), Component.literal("/evt"), false));
		}

		return lines;
	}

	private static Panel.Line line(EventTracker.Event event, long now) {
		return new Panel.Line(icon(event.type()), Component.literal(event.name()), Component.literal(event.clock(now)), event.urgent(now));
	}

	private static @Nullable ItemStack icon(@Nullable EventType type) {
		return type == null ? null : new ItemStack(switch (type) {
			case MINES -> Items.DIAMOND_ORE;
			case DUNGEON -> Items.DIAMOND_SWORD;
			case FARM -> Items.CARROT;
			case FOREST -> Items.GOLDEN_AXE;
			case FISHING -> Items.FISHING_ROD;
			case ARCHAEOLOGY -> Items.DIAMOND_SHOVEL;
		});
	}

	/** The events go on after reconnecting to the same server, but not in another one. */
	void joined(@Nullable String address) {
		if (address == null || !address.equals(server)) {
			tracker.clear();
			remindUntil = PrisonHelperClient.now();
			remindFrom = Long.MAX_VALUE;
			inPrison = false;
			leftPrisonAt = PrisonHelperClient.now() - AWAY_MS;
			text.clear();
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
		alert(AlertText.Message.EXAMPLE);
	}

	private void alert(AlertText.Message message) {
		if (config.alertVisible) {
			text.show(message);
		} else {
			text.clear();
		}

		config.alertChoice().play(config.alertVolume);
	}

	void draw(GuiGraphicsExtractor graphics) {
		if (panel != null) {
			panel.draw(graphics);
		}
	}

	/** The real events when there are some, and a made-up one otherwise. */
	Panel previewPanel(Font font) {
		List<Panel.Line> lines = lines(PrisonHelperClient.now());
		return Panel.events(font, config, lines.isEmpty() ? List.of(line(EXAMPLE, 0)) : lines);
	}
}
