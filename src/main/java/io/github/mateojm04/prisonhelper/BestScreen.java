package io.github.mateojm04.prisonhelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Chooses what the best rate panel shows and forgets the records. */
final class BestScreen extends MenuScreen {
	private static final int PREVIEW_FROM = 260;

	private boolean confirming;
	private int controls;

	BestScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.BEST);
	}

	@Override
	protected void addContent() {
		controls = contentWidth >= PREVIEW_FROM ? contentWidth / 2 : contentWidth;
		toggle(Component.translatable("prisonhelper.menu.show_panel"), left, top, controls, () -> config.bestVisible, () -> config.bestVisible = !config.bestVisible)
				.setTooltip(tooltip("prisonhelper.screen.best.tooltip"));
		int y = heading("prisonhelper.menu.values", left, top + STEP + 4, controls);

		for (BestRow row : BestRow.values()) {
			toggle(row.label(), left, y, controls, () -> !config.hiddenBest.contains(row), () -> {
				if (!config.hiddenBest.remove(row)) {
					config.hiddenBest.add(row);
				}
			});
			y += STEP;
		}

		button(Component.translatable(confirming ? "prisonhelper.best.clear.confirm" : "prisonhelper.best.clear"), left, y + 4, controls, () -> {
			if (confirming) {
				mod.clearBest();
			}

			confirming = !confirming;
			rebuildWidgets();
		}).red().setTooltip(tooltip("prisonhelper.best.clear.tooltip"));
	}

	@Override
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (controls < contentWidth && config.bestVisible) {
			new Panel(font, config, mod.previewData(), PanelKind.BEST).drawCentered(graphics, left + controls + 8, left + contentWidth, top, bottom);
		}
	}
}
