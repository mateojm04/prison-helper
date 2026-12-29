package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Lets the player choose the colors and the font of the panels. */
final class StyleScreen extends MenuScreen {
	private static final int PREVIEW_FROM = 290;
	private static final int PREVIEW = 104;
	private static final int[] PALETTE = {0x000000, 0x202020, 0x555555, 0xAAAAAA, 0xFFFFFF, 0xFF5555, 0xAA0000, 0xFFAA00,
			0xFFC83D, 0xFFFF55, 0x55FF55, 0x00AA00, 0x55FFFF, 0x5555FF, 0x1E3A8A, 0xFF55FF};
	private static final int SWATCH_HEIGHT = 12;
	private static final Pattern HEX = Pattern.compile("#?([0-9a-fA-F]{6})");

	private final List<MenuSlider> sliders = new ArrayList<>();
	private PanelPart part = PanelPart.BACKGROUND;
	private EditBox hex;
	private boolean refreshing;
	private int controls;
	private int swatch;
	private int paletteY;

	StyleScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.STYLE);
	}

	@Override
	protected void addContent() {
		sliders.clear();
		controls = contentWidth >= PREVIEW_FROM ? contentWidth - PREVIEW - 8 : contentWidth;
		swatch = controls / PALETTE.length;
		int half = (controls - GAP) / 2;
		int right = left + controls - half;
		int y = heading("prisonhelper.menu.color", left, top - 2, controls);
		PanelPart[] parts = PanelPart.values();
		int partWidth = (controls - GAP * (parts.length - 1)) / parts.length;

		for (int i = 0; i < parts.length; i++) {
			PanelPart target = parts[i];
			choice(target.label(), left + i * (partWidth + GAP), y, partWidth, target == part, () -> part = target);
		}

		y += STEP;
		paletteY = y + 1;
		y += SWATCH_HEIGHT + 4;
		addSlider("red", 16, left, y, half);
		addSlider("green", 8, right, y, half);
		y += STEP;
		addSlider("blue", 0, left, y, half);

		// See-through text would be hard to read, so only the background has this one.
		if (part == PanelPart.BACKGROUND) {
			addSlider("opacity", 24, right, y, half);
		}

		y += STEP;
		label("prisonhelper.style.hex", left + 5, y, half - 5);
		hex = new EditBox(font, right, y, half, CONTROL, Component.translatable("prisonhelper.style.hex"));
		hex.setMaxLength(7);
		hex.setValue(hexText());
		hex.setResponder(text -> {
			var matcher = HEX.matcher(text.strip());

			if (!refreshing && matcher.matches()) {
				setRgb(Integer.parseInt(matcher.group(1), 16));
				sliders.forEach(MenuSlider::refresh);
			}
		});
		addRenderableWidget(hex);

		y = heading("prisonhelper.menu.font", left, y + STEP, controls);
		PanelFont[] fonts = PanelFont.values();
		int fontWidth = (controls - 2 * GAP) / 3;

		for (int i = 0; i < fonts.length; i++) {
			PanelFont target = fonts[i];
			choice(target.title(), left + i % 3 * (fontWidth + GAP), y + i / 3 * STEP, fontWidth, target == config.font, () -> config.font = target);
		}

		button(Component.translatable("prisonhelper.style.restore"), left, y + 2 * STEP + 2, controls, () -> {
			config.restoreStyle();
			rebuildWidgets();
		});
	}

	/** A slider for one of the four 8-bit channels of the selected color. */
	private void addSlider(String name, int shift, int x, int y, int space) {
		sliders.add(addRenderableWidget(new MenuSlider(x, y, space, () -> channel(shift) / 255d, value -> {
			part.setColor(config, part.color(config) & ~(0xFF << shift) | (int) Math.round(value * 255) << shift);
			refreshHex();
		}, () -> Component.translatable("prisonhelper.style." + name, shift == 24 ? Math.round(channel(shift) / 2.55) : channel(shift)), () -> {
		})));
	}

	private int channel(int shift) {
		return part.color(config) >>> shift & 0xFF;
	}

	private String hexText() {
		return String.format(Locale.ROOT, "#%06X", part.color(config) & 0xFFFFFF);
	}

	private void setRgb(int rgb) {
		part.setColor(config, part.color(config) & 0xFF000000 | rgb);
	}

	private void refreshHex() {
		refreshing = true;
		hex.setValue(hexText());
		refreshing = false;
	}

	@Override
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		for (int i = 0; i < PALETTE.length; i++) {
			int x = left + i * swatch;
			boolean selected = (part.color(config) & 0xFFFFFF) == PALETTE[i];
			graphics.fill(x, paletteY, x + swatch - 1, paletteY + SWATCH_HEIGHT, selected ? 0xFFFFFFFF : 0xFF606674);
			graphics.fill(x + 1, paletteY + 1, x + swatch - 2, paletteY + SWATCH_HEIGHT - 1, 0xFF000000 | PALETTE[i]);
		}

		if (controls < contentWidth) {
			new Panel(font, config, mod.previewData(), PanelKind.MAIN).drawCentered(graphics, left + controls + 8, left + contentWidth, top, bottom);
		}
	}

	/** The middle of a color of the palette, for the in-game tests. */
	int[] swatchCenter(int index) {
		return new int[] {left + index * swatch + swatch / 2, paletteY + SWATCH_HEIGHT / 2};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		int index = (int) Math.floor((event.x() - left) / swatch);

		if (event.button() != 0 || index < 0 || index >= PALETTE.length || event.y() < paletteY || event.y() >= paletteY + SWATCH_HEIGHT) {
			return false;
		}

		setRgb(PALETTE[index]);
		refreshHex();
		sliders.forEach(MenuSlider::refresh);
		return true;
	}
}
