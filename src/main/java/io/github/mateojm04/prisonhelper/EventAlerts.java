package io.github.mateojm04.prisonhelper;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.EventTracker;
import io.github.mateojm04.prisonhelper.core.EventType;

/** Shows the events in progress and alerts when one starts or is about to end. */
final class EventAlerts {
	private static final long TEXT_MS = 5_000;
	private static final EventTracker.Event EXAMPLE = new EventTracker.Event(EventType.ARCHAEOLOGY, "Archaeology", 10 * 60_000);

	/** The text in front of the player: the name of the event and what happens to it. */
	record Text(Component name, Component status, boolean urgent) {
		static final Text EXAMPLE = started(EventAlerts.EXAMPLE);

		static Text started(EventTracker.Event event) {
			return new Text(name(event), Component.translatable("prisonhelper.alert.started"), false);
		}

		static Text ending(EventTracker.Event event, long now) {
			return new Text(name(event), Component.translatable("prisonhelper.alert.ending", event.clock(now)), true);
		}

		private static Component name(EventTracker.Event event) {
			return Component.translatable("prisonhelper.alert.name", event.name());
		}
	}

	private final Config config;
	private final EventTracker tracker = new EventTracker();
	private @Nullable String server;
	private boolean hidden;
	private @Nullable Text text;
	private long textUntil;

	EventAlerts(Config config) {
		this.config = config;
	}

	static long now() {
		return System.nanoTime() / 1_000_000;
	}

	void read(String message, long now) {
		EventTracker.Event started = tracker.read(message, now);

		if (started != null) {
			hidden = false;
			alert(Text.started(started));
		}
	}

	void tick(long now) {
		for (EventTracker.Event event : tracker.update(now)) {
			if (!hidden) {
				alert(Text.ending(event, now));
			}
		}
	}

	/** The events go on after reconnecting to the same server, but not in another one. */
	void joined(@Nullable String address) {
		if (address == null || !address.equals(server)) {
			tracker.clear();
			text = null;
		}

		server = address;
	}

	/** Hides the events in progress until another one starts, or shows them again. */
	void toggleHidden() {
		hidden = showing();
	}

	boolean showing() {
		return !hidden && !tracker.active().isEmpty();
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
		long now = now();
		List<EventTracker.Event> events = tracker.active();

		if (config.eventVisible && showing()) {
			Panel.events(font, config, events, now).draw(graphics);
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
		List<EventTracker.Event> events = tracker.active();
		return events.isEmpty() ? Panel.events(font, config, List.of(EXAMPLE), 0) : Panel.events(font, config, events, now());
	}
}
