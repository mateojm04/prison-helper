package io.github.mateojm04.prisonhelper;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Sets the target rank and how the rates are measured. */
final class GeneralScreen extends MenuScreen {
	private static final int[] WINDOWS = {1, 2, 5, 10, 15, 30, 60};
	private static final int TARGET_WIDTH = 90;

	GeneralScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.GENERAL);
	}

	@Override
	protected void addContent() {
		int y = heading("prisonhelper.menu.goal", left, top, contentWidth);
		label("prisonhelper.row.target", left + 5, y, contentWidth - TARGET_WIDTH - 10);
		EditBox target = new EditBox(font, left + contentWidth - TARGET_WIDTH, y, TARGET_WIDTH, CONTROL, Component.translatable("prisonhelper.row.target"));
		target.setMaxLength(7);
		target.setHint(Component.translatable("prisonhelper.value.no_target"));
		target.setValue(config.targetRank == 0 ? "" : Integer.toString(config.targetRank));
		target.setResponder(text -> config.targetRank = parseTarget(text));
		addRenderableWidget(target);

		y += STEP;
		toggle(Component.translatable("prisonhelper.menu.rank_alert"), left, y, contentWidth, () -> config.rankAlert, () -> config.rankAlert = !config.rankAlert)
				.setTooltip(tooltip("prisonhelper.menu.rank_alert.tooltip"));
		y += STEP;
		soundControls(y, () -> config.rankSound, sound -> config.rankSound = sound, () -> config.rankVolume, volume -> config.rankVolume = volume);

		y = heading("prisonhelper.menu.rates", left, y + STEP + 6, contentWidth);
		toggle(Component.translatable("prisonhelper.menu.live"), left, y, contentWidth, () -> config.live, () -> mod.setLive(!config.live))
				.setTooltip(tooltip("prisonhelper.screen.live.tooltip"));
		y += STEP;
		label("prisonhelper.menu.window", left + 5, y, contentWidth - 10);
		y += STEP - 2;
		int space = (contentWidth - (WINDOWS.length - 1) * GAP) / WINDOWS.length;

		for (int i = 0; i < WINDOWS.length; i++) {
			int minutes = WINDOWS[i];
			addRenderableWidget(MenuButton.choice(left + i * (space + GAP), y, space, Component.literal(Integer.toString(minutes)), config.windowMinutes == minutes, () -> {
				config.windowMinutes = minutes;
				rebuildWidgets();
			})).setTooltip(tooltip("prisonhelper.screen.window.tooltip"));
		}

		button(Component.translatable("prisonhelper.screen.reset"), left, y + STEP + 6, contentWidth, mod::resetRates)
				.setTooltip(tooltip("prisonhelper.screen.reset.tooltip"));
	}

	private static int parseTarget(String text) {
		String digits = text.replaceAll("\\D", "");
		return digits.isEmpty() ? 0 : Math.min(Integer.parseInt(digits), PrisonHelperClient.MAX_RANK);
	}
}
