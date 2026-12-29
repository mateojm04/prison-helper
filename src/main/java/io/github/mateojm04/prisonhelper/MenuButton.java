package io.github.mateojm04.prisonhelper;

import java.util.function.BooleanSupplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** A flat button of the menu: a plain one, one of several choices, an entry of the list of sections or an on/off switch. */
final class MenuButton extends Button {
	static final int ACCENT = 0xFFFFC83D;
	static final int TEXT = 0xFFE8EBF0;
	static final int MUTED = 0xFF9AA3B2;
	static final int RED = 0xFFFF7070;
	static final int FILL = 0xFF2C313C;
	static final int FILL_HOVERED = 0xFF3D4454;
	private static final int SWITCH_ON = 0xFF43A05B;
	private static final int SWITCH_OFF = 0xFF555B68;
	private static final int SWITCH_WIDTH = 18;
	private static final int SWITCH_HEIGHT = 8;
	private static final int PADDING = 5;

	private enum Look {
		PLAIN, NAVIGATION, SWITCH
	}

	private final Look look;
	private final BooleanSupplier on;
	private final @Nullable ItemStack icon;
	private int color = TEXT;

	private MenuButton(Look look, int x, int y, int width, int height, Component label, BooleanSupplier on, @Nullable ItemStack icon, Runnable action) {
		super(x, y, width, height, label, button -> action.run(), DEFAULT_NARRATION);
		this.look = look;
		this.on = on;
		this.icon = icon;
	}

	static MenuButton plain(int x, int y, int width, Component label, Runnable action) {
		return choice(x, y, width, label, false, action);
	}

	/** One of several buttons, of which the selected one stands out. */
	static MenuButton choice(int x, int y, int width, Component label, boolean selected, Runnable action) {
		return new MenuButton(Look.PLAIN, x, y, width, MenuScreen.CONTROL, label, () -> selected, null, action);
	}

	static MenuButton navigation(int x, int y, int width, Component label, @Nullable ItemStack icon, boolean selected, Runnable action) {
		return new MenuButton(Look.NAVIGATION, x, y, width, MenuScreen.CONTROL, label, () -> selected, icon, action);
	}

	static MenuButton toggle(int x, int y, int width, Component label, BooleanSupplier on, Runnable action) {
		return new MenuButton(Look.SWITCH, x, y, width, MenuScreen.CONTROL, label, on, null, action);
	}

	/** For actions that delete something. */
	MenuButton red() {
		color = RED;
		return this;
	}

	@Override
	protected MutableComponent createNarrationMessage() {
		return look == Look.SWITCH ? wrapDefaultNarrationMessage(CommonComponents.optionStatus(getMessage(), on.getAsBoolean())) : super.createNarrationMessage();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		boolean selected = on.getAsBoolean();
		boolean keyboard = isFocused() && client.getLastInputType().isKeyboard();
		boolean lit = active && (isHovered() || keyboard);
		int x = getX();
		int y = getY();
		int right = x + width;
		int bottom = y + height;
		int middle = y + (height - 8) / 2;

		if (look == Look.PLAIN || lit || look == Look.NAVIGATION && selected) {
			graphics.fill(x, y, right, bottom, lit ? FILL_HOVERED : FILL);
		}

		switch (look) {
			case PLAIN -> {
				if (selected) {
					graphics.outline(x, y, width, height, ACCENT);
				}

				fit(graphics, font, getMessage(), x + 3, middle, width - 6, !active ? SWITCH_OFF : selected ? ACCENT : color, true);
			}
			case NAVIGATION -> {
				if (selected) {
					graphics.fill(x, y, x + 2, bottom, ACCENT);
				}

				int textX = x + PADDING + 1;

				if (icon != null) {
					graphics.pose().pushMatrix();
					graphics.pose().translate(textX, y + (height - 12) / 2f);
					graphics.pose().scale(0.75f);
					graphics.item(icon, 0, 0);
					graphics.pose().popMatrix();
					textX += 16;
				}

				fit(graphics, font, getMessage(), textX, middle, right - 2 - textX, selected ? ACCENT : TEXT, false);
			}
			case SWITCH -> {
				int switchX = right - SWITCH_WIDTH - 3;
				int switchY = y + (height - SWITCH_HEIGHT) / 2;
				int knobX = selected ? switchX + SWITCH_WIDTH - SWITCH_HEIGHT : switchX;
				fit(graphics, font, getMessage(), x + PADDING, middle, switchX - 4 - x - PADDING, selected ? TEXT : MUTED, false);
				graphics.fill(switchX, switchY, switchX + SWITCH_WIDTH, switchY + SWITCH_HEIGHT, selected ? SWITCH_ON : SWITCH_OFF);
				graphics.fill(knobX, switchY - 1, knobX + SWITCH_HEIGHT, switchY + SWITCH_HEIGHT + 1, 0xFFFFFFFF);
			}
		}

		if (keyboard) {
			graphics.outline(x, y, width, height, 0xFFFFFFFF);
		}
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
