package io.github.mateojm04.prisonhelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.EventType;

/** Chooses which events are shown and announced. */
final class EventChoiceScreen extends Screen {
	private static final int BUTTON_WIDTH = 120;
	private static final int GAP = 4;
	private static final int STEP = 22;

	private final Config config;
	private final Screen parent;

	EventChoiceScreen(Config config, Screen parent) {
		super(Component.translatable("prisonhelper.events.choose"));
		this.config = config;
		this.parent = parent;
	}

	@Override
	protected void init() {
		int left = width / 2 - BUTTON_WIDTH - GAP / 2;
		EventType[] types = EventType.values();
		int rows = (types.length + 1) / 2;

		for (int i = 0; i < types.length; i++) {
			EventType type = types[i];
			addRenderableWidget(Button.builder(text(type), button -> {
				if (!config.disabledEvents.remove(type)) {
					config.disabledEvents.add(type);
				}

				button.setMessage(text(type));
			}).bounds(left + i % 2 * (BUTTON_WIDTH + GAP), top() + i / 2 * STEP, BUTTON_WIDTH, 20).build());
		}

		addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
				.bounds(left, top() + rows * STEP, 2 * BUTTON_WIDTH + GAP, 20).build());
	}

	private int top() {
		return Math.max(30, (height - 4 * STEP) / 2);
	}

	private Component text(EventType type) {
		boolean on = !config.disabledEvents.contains(type);
		return Component.literal((on ? "✔ " : "✘ ") + type.title()).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, top() - 24, 0xFFFFFFFF);
		graphics.centeredText(font, Component.translatable("prisonhelper.events.choose.hint"), width / 2, top() - 12, 0xFFB8C0CC);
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
}
