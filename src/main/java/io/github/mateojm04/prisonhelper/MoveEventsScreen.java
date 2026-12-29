package io.github.mateojm04.prisonhelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen without buttons, so that nothing is in the way of the event panel and the alert text. */
final class MoveEventsScreen extends DragScreen {
	private final Screen parent;

	MoveEventsScreen(PrisonHelperClient mod, Screen parent) {
		super(mod, Component.translatable("prisonhelper.events.move"), PanelKind.EVENT, PanelKind.ALERT);
		this.parent = parent;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, Component.translatable("prisonhelper.events.move.hint"), width / 2, 4, 0xFFFFFFFF);
		graphics.centeredText(font, Component.translatable("prisonhelper.screen.hint_size", lastResized.scalePercent(config)), width / 2, 14, 0xFFFFFFFF);
		extractPanels(graphics, mouseX, mouseY);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
