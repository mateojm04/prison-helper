package io.github.mateojm04.prisonhelper;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Chooses how the events are shown and how their alert looks and sounds. */
final class EventsScreen extends Screen {
	private static final int WIDTH = 170;
	private static final int STEP = 22;
	private static final int ROWS = 8;

	final PrisonHelperClient mod;
	private final Config config;
	private final @Nullable Screen parent;

	EventsScreen(PrisonHelperClient mod, @Nullable Screen parent) {
		super(Component.translatable("prisonhelper.screen.events"));
		this.mod = mod;
		this.config = mod.config();
		this.parent = parent;
	}

	@Override
	protected void init() {
		int left = left();
		int y = top();
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.events.choose"), button -> minecraft.setScreen(new EventChoiceScreen(config, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.events.choose.hint"))).bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(panelText(), button -> {
			config.eventVisible = !config.eventVisible;
			button.setMessage(panelText());
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.events.panel.tooltip", KeyMapping.createNameSupplier("key.prisonhelper.hide_event").get())))
				.bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(alertText(), button -> {
			config.alertVisible = !config.alertVisible;
			button.setMessage(alertText());
		}).bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.events.move"), button -> minecraft.setScreen(new MoveEventsScreen(mod, this)))
				.bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(soundText(), button -> {
			AlertSound[] sounds = AlertSound.values();
			config.alertSound = sounds[(config.alertSound.ordinal() + 1) % sounds.length];
			config.alertSound.play(config.alertVolume);
			button.setMessage(soundText());
		}).bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(new VolumeSlider(left, y));
		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.events.test"), button -> mod.events().test())
				.bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose())
				.bounds(left, y, WIDTH, 20).build());
	}

	/** Left of the middle, where the alert text usually is, so that a test of the alert can be read. */
	private int left() {
		return Math.max(6, width / 2 - 280);
	}

	private int top() {
		return Math.max(20, (height - ROWS * STEP) / 2);
	}

	private Component panelText() {
		return Component.translatable(config.eventVisible ? "prisonhelper.events.panel_on" : "prisonhelper.events.panel_off");
	}

	private Component alertText() {
		return Component.translatable(config.alertVisible ? "prisonhelper.events.text_on" : "prisonhelper.events.text_off");
	}

	private Component soundText() {
		return Component.translatable("prisonhelper.events.sound", config.alertSound.label());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, left() + WIDTH / 2, top() - 12, 0xFFFFFFFF);
		graphics.nextStratum();
		mod.events().drawText(graphics);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Goes from no sound to the loudest one, and plays the alert when it is let go. */
	private final class VolumeSlider extends AbstractSliderButton {
		VolumeSlider(int x, int y) {
			super(x, y, WIDTH, 20, Component.empty(), config.alertVolume / 100d);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(config.alertVolume == 0 ? Component.translatable("prisonhelper.events.mute")
					: Component.translatable("prisonhelper.events.volume", config.alertVolume));
		}

		@Override
		protected void applyValue() {
			config.alertVolume = (int) Math.round(value * 100);
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			config.alertSound.play(config.alertVolume);
		}
	}
}
