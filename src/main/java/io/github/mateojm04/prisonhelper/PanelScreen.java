package io.github.mateojm04.prisonhelper;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Chooses which values the main panel shows. */
final class PanelScreen extends MenuScreen {
	private static final List<Row> RATES = List.of(Row.MONEY_MIN, Row.MONEY_HOUR, Row.TOKENS_MIN, Row.TOKENS_HOUR, Row.GEMS_MIN, Row.GEMS_HOUR);
	private static final List<Row> RANK = List.of(Row.RANK, Row.REACHABLE, Row.TARGET, Row.MISSING, Row.ETA);
	/** The preview is left out when the window is narrower than this. */
	private static final int PREVIEW_FROM = 350;
	private static final int PREVIEW = 112;

	private int controls;

	PanelScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.PANEL);
	}

	@Override
	protected void addContent() {
		controls = contentWidth >= PREVIEW_FROM ? contentWidth - PREVIEW - 8 : contentWidth;
		toggle(Component.translatable("prisonhelper.menu.show_panel"), left, top, controls, () -> config.visible, () -> config.visible = !config.visible);
		int column = (controls - 8) / 2;
		addRows("prisonhelper.menu.rates", RATES, left, column);
		addRows("prisonhelper.menu.rank", RANK, left + column + 8, column);
	}

	private void addRows(String title, List<Row> rows, int x, int space) {
		int y = heading(title, x, top + STEP + 4, space);

		for (Row row : rows) {
			toggle(row.label(), x, y, space, () -> !config.hidden.contains(row), () -> {
				if (!config.hidden.remove(row)) {
					config.hidden.add(row);
				}
			});
			y += STEP;
		}
	}

	@Override
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (controls < contentWidth && config.visible) {
			new Panel(font, config, mod.previewData(), PanelKind.MAIN).drawCentered(graphics, left + controls + 8, left + contentWidth, top, bottom);
		}
	}
}
