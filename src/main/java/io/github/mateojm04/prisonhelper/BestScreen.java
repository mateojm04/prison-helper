package io.github.mateojm04.prisonhelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Chooses what the best rate panel shows and forgets the records. */
final class BestScreen extends Screen {
	private static final int WIDTH = 170;
	private static final int PREVIEW_WIDTH = 190;
	private static final int MARGIN = 6;
	private static final int STEP = 22;

	private final PrisonHelperClient mod;
	private final Config config;
	private final Screen parent;
	private boolean confirming;
	private int left;
	private int top;

	BestScreen(PrisonHelperClient mod, Screen parent) {
		super(Component.translatable("prisonhelper.best.title"));
		this.mod = mod;
		this.config = mod.config();
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = Math.max(MARGIN, (width - WIDTH - PREVIEW_WIDTH) / 2);
		top = Math.max(20, (height - (BestRow.values().length + 3) * STEP) / 2);
		int y = top;

		addRenderableWidget(Button.builder(Component.translatable(config.bestVisible ? "prisonhelper.screen.visible" : "prisonhelper.screen.hidden"), button -> {
			config.bestVisible = !config.bestVisible;
			rebuildWidgets();
		}).bounds(left, y, WIDTH, 20).build());

		for (BestRow row : BestRow.values()) {
			y += STEP;
			boolean shown = !config.hiddenBest.contains(row);
			Component text = Component.literal(shown ? "✔ " : "✘ ").append(row.label()).withStyle(shown ? ChatFormatting.GREEN : ChatFormatting.GRAY);
			addRenderableWidget(Button.builder(text, button -> {
				if (!config.hiddenBest.remove(row)) {
					config.hiddenBest.add(row);
				}

				rebuildWidgets();
			}).bounds(left, y, WIDTH, 20).build());
		}

		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable(confirming ? "prisonhelper.best.clear.confirm" : "prisonhelper.best.clear").withStyle(ChatFormatting.RED), button -> {
			if (confirming) {
				mod.clearBest();
			}

			confirming = !confirming;
			rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.best.clear.tooltip"))).bounds(left, y, WIDTH, 20).build());
		y += STEP;
		addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(left, y, WIDTH, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, left + WIDTH / 2, top - 12, 0xFFFFFFFF);
		new Panel(font, config, mod.previewData(), PanelKind.BEST).drawCentered(graphics, left + WIDTH + MARGIN, width - MARGIN, height);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		config.save();
		mod.refreshPanel();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
