package io.github.mateojm04.prisonhelper;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.EventTracker;
import io.github.mateojm04.prisonhelper.core.Numbers;

/** The text that every alert shows in front of the player for a few seconds. */
final class AlertText {
	private static final long SHOWN_MS = 5_000;

	/** What the text says, in two lines: what it is about and what happens to it. */
	record Message(Component name, Component status, boolean urgent) {
		static final Message EXAMPLE = started("Archaeology");

		static Message started(String event) {
			return new Message(event(event), Component.translatable("prisonhelper.alert.started"), false);
		}

		static Message ending(EventTracker.Event event, long now) {
			return new Message(event(event.name()), Component.translatable("prisonhelper.alert.ending", event.clock(now)), event.urgent(now));
		}

		static Message next(EventTracker.Next next, long now) {
			return new Message(event(next.name()), Component.translatable("prisonhelper.alert.next", next.clock(now)), false);
		}

		static Message rank(int target) {
			return new Message(Component.translatable("prisonhelper.alert.rank", Numbers.integer(target)), Component.translatable("prisonhelper.alert.rank_ready"), false);
		}

		private static Component event(String name) {
			return Component.translatable("prisonhelper.alert.name", name);
		}
	}

	private final Config config;
	private @Nullable Panel panel;
	private long until;

	AlertText(Config config) {
		this.config = config;
	}

	void show(Message message) {
		panel = panel(Minecraft.getInstance().font, message);
		until = PrisonHelperClient.now() + SHOWN_MS;
	}

	void clear() {
		panel = null;
	}

	boolean showing() {
		return panel != null && PrisonHelperClient.now() < until;
	}

	void draw(GuiGraphicsExtractor graphics) {
		if (showing()) {
			panel.draw(graphics);
		}
	}

	Panel example(Font font) {
		return panel(font, Message.EXAMPLE);
	}

	private Panel panel(Font font, Message message) {
		return Panel.alert(font, config, message);
	}
}
