package io.github.mateojm04.prisonhelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.EventType;

/** Chooses which events are followed, how they are shown and how their alert looks and sounds. */
final class EventsScreen extends MenuScreen {
	/** While a test of the alert is on screen, the menu steps aside. */
	private boolean testing;

	EventsScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.EVENTS);
	}

	@Override
	protected void addContent() {
		int half = (contentWidth - GAP) / 2;
		int right = left + contentWidth - half;
		toggle(Component.translatable("prisonhelper.menu.event_panel"), left, top, contentWidth, () -> config.eventVisible, () -> config.eventVisible = !config.eventVisible)
				.setTooltip(Tooltip.create(Component.translatable("prisonhelper.events.panel.tooltip", KeyMapping.createNameSupplier("key.prisonhelper.hide_event").get())));

		int y = heading("prisonhelper.events.choose", left, top + STEP + 2, contentWidth);
		EventType[] types = EventType.values();

		for (int i = 0; i < types.length; i++) {
			EventType type = types[i];
			toggle(Component.literal(type.title()), i % 2 == 0 ? left : right, y + i / 2 * STEP, half, () -> !config.disabledEvents.contains(type), () -> {
				if (!config.disabledEvents.remove(type)) {
					config.disabledEvents.add(type);
				}
			}).setTooltip(tooltip("prisonhelper.events.choose.hint"));
		}

		y = heading("prisonhelper.menu.alert", left, y + (types.length + 1) / 2 * STEP + 2, contentWidth);
		toggle(Component.translatable("prisonhelper.menu.alert_text"), left, y, contentWidth, () -> config.alertVisible, () -> config.alertVisible = !config.alertVisible);
		y += STEP;
		soundControls(y, () -> config.alertSound, sound -> config.alertSound = sound, () -> config.alertVolume, volume -> config.alertVolume = volume);
		y += STEP;
		addRenderableWidget(new MenuSlider(left, y, contentWidth, () -> config.nextAlertMinutes / (double) Config.MAX_NEXT_ALERT,
				value -> config.nextAlertMinutes = (int) Math.round(value * Config.MAX_NEXT_ALERT), this::nextText, () -> {
				})).setTooltip(tooltip("prisonhelper.events.before.tooltip"));
		y += STEP;
		button(Component.translatable("prisonhelper.events.test"), left, y, contentWidth, () -> {
			mod.events().test();
			testing = config.alertVisible;
		});
	}

	private Component nextText() {
		return config.nextAlertMinutes == 0 ? Component.translatable("prisonhelper.events.before.off")
				: Component.translatable("prisonhelper.events.before", config.nextAlertMinutes);
	}

	@Override
	public void tick() {
		super.tick();
		testing &= mod.events().showingText();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (!testing) {
			super.extractBackground(graphics, mouseX, mouseY, delta);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (testing) {
			mod.events().drawText(graphics);
		} else {
			super.extractRenderState(graphics, mouseX, mouseY, delta);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (testing) {
			testing = false;
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		if (testing) {
			testing = false;
		} else {
			super.onClose();
		}
	}
}
