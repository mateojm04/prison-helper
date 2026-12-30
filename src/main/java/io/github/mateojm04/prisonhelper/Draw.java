package io.github.mateojm04.prisonhelper;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Drawing shared by the panels and the menu. */
final class Draw {
	/** The side of an icon. The game draws items 16 pixels wide. */
	static final int ICON = 12;
	private static final float ICON_SCALE = ICON / 16f;

	private Draw() {
	}

	static void icon(GuiGraphicsExtractor graphics, ItemStack icon, float x, float y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(ICON_SCALE);
		graphics.item(icon, 0, 0);
		graphics.pose().popMatrix();
	}

	/** Draws a text in one line, smaller than usual if it would not fit. */
	static void fit(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int space, int color, boolean centered) {
		int textWidth = font.width(text);
		float scale = Math.min(1, space / (float) Math.max(1, textWidth));
		graphics.pose().pushMatrix();
		graphics.pose().translate(centered ? Math.round(x + (space - textWidth * scale) / 2) : x, y + 4 * (1 - scale));
		graphics.pose().scale(scale);
		graphics.text(font, text, 0, 0, color, true);
		graphics.pose().popMatrix();
	}
}
