package io.github.mateojm04.prisonhelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Lets the player drag and resize the panels, choose its values and set the target rank. */
final class SettingsScreen extends DragScreen {
	private static final int BUTTON_WIDTH = 120;
	private static final int GAP = 4;
	private static final int WIDE = 96;
	private static final int THIRD = 78;
	private static final int STEP = 20 + 1;
	private static final int[] WINDOWS = {1, 2, 5, 10, 15, 30, 60};

	private int targetLabelY;

	SettingsScreen(PrisonHelperClient mod) {
		super(mod, Component.translatable("prisonhelper.title"), PanelKind.MAIN, PanelKind.BEST, PanelKind.EVENT);
	}

	@Override
	protected void init() {
		int left = width / 2 - BUTTON_WIDTH - GAP / 2;
		int right = width / 2 + GAP / 2;
		Row[] rows = Row.values();
		int lines = (rows.length + 1) / 2 + 4;
		int top = Math.max(25, (height - lines * STEP) / 2);

		for (int i = 0; i < rows.length; i++) {
			Row row = rows[i];
			addRenderableWidget(Button.builder(rowText(row), button -> {
				if (!config.hidden.remove(row)) {
					config.hidden.add(row);
				}

				button.setMessage(rowText(row));
			}).bounds(i % 2 == 0 ? left : right, top + i / 2 * STEP, BUTTON_WIDTH, 20).build());
		}

		// The last place of the grid is free because the number of rows is odd.
		addRenderableWidget(Button.builder(visibleText(), button -> {
			config.visible = !config.visible;
			button.setMessage(visibleText());
		}).bounds(right, top + rows.length / 2 * STEP, BUTTON_WIDTH, 20).build());

		int y = top + (rows.length + 1) / 2 * STEP;
		targetLabelY = y + 6;
		EditBox target = new EditBox(font, right, y, BUTTON_WIDTH, 20, Component.translatable("prisonhelper.screen.target"));
		target.setMaxLength(7);
		target.setValue(config.targetRank == 0 ? "" : Integer.toString(config.targetRank));
		target.setResponder(text -> config.targetRank = parseTarget(text));
		addRenderableWidget(target);

		y += STEP;
		addRenderableWidget(Button.builder(liveText(), button -> {
			mod.setLive(!config.live);
			rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.live.tooltip"))).bounds(left, y, BUTTON_WIDTH, 20).build());
		addRenderableWidget(Button.builder(windowText(), button -> {
			config.windowMinutes = next(WINDOWS, config.windowMinutes);
			button.setMessage(windowText());
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.window.tooltip"))).bounds(right, y, BUTTON_WIDTH, 20).build());

		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.best.title"), button -> minecraft.setScreen(new BestScreen(mod, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.best.tooltip")))
				.bounds(left, y, THIRD, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.events"), button -> minecraft.setScreen(new EventsScreen(mod, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.events.tooltip")))
				.bounds(left + THIRD + GAP, y, THIRD, 20).build());
		int thirdX = left + 2 * (THIRD + GAP);
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.sessions"), button -> minecraft.setScreen(new SessionsScreen(mod, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.sessions.tooltip")))
				.bounds(thirdX, y, right + BUTTON_WIDTH - thirdX, 20).build());

		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.style"), button -> minecraft.setScreen(new StyleScreen(mod, this)))
				.bounds(left, y, WIDE, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.reset"), button -> mod.resetRates())
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.reset.tooltip")))
				.bounds(left + WIDE + GAP, y, WIDE, 20).build());
		int doneX = left + 2 * (WIDE + GAP);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(doneX, y, right + BUTTON_WIDTH - doneX, 20).build());
	}

	private Component rowText(Row row) {
		boolean shown = !config.hidden.contains(row);
		return Component.literal(shown ? "✔ " : "✘ ").append(row.label()).withStyle(shown ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	private Component visibleText() {
		return Component.translatable(config.visible ? "prisonhelper.screen.visible" : "prisonhelper.screen.hidden");
	}

	private Component liveText() {
		return Component.translatable(config.live ? "prisonhelper.screen.live_on" : "prisonhelper.screen.live_off");
	}

	private Component windowText() {
		return Component.translatable("prisonhelper.screen.window", config.windowMinutes);
	}

	private static int next(int[] options, int current) {
		for (int option : options) {
			if (option > current) {
				return option;
			}
		}

		return options[0];
	}

	private static int parseTarget(String text) {
		String digits = text.replaceAll("\\D", "");
		return digits.isEmpty() ? 0 : Math.min(Integer.parseInt(digits), PrisonHelperClient.MAX_RANK);
	}

	private void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.centeredText(font, Component.translatable("prisonhelper.screen.hint"), width / 2, 4, 0xFFFFFFFF);
		graphics.centeredText(font, Component.translatable("prisonhelper.screen.hint_size", lastResized.scalePercent(config)), width / 2, 14, 0xFFFFFFFF);
		Component label = Component.translatable("prisonhelper.screen.target");
		graphics.text(font, label, width / 2 - GAP - font.width(label), targetLabelY, 0xFFFFFFFF, true);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// While dragging, only the panels are drawn, so that the player can see where it lands.
		if (dragging == null) {
			super.extractRenderState(graphics, mouseX, mouseY, delta);
			extractLabels(graphics);
		}

		extractPanels(graphics, mouseX, mouseY);
	}
}
