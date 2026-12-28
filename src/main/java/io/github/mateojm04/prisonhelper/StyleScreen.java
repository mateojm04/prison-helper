package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Lets the player choose the colors and the font of the panel. */
final class StyleScreen extends Screen {
	private static final int WIDTH = 244;
	private static final int MARGIN = 6;
	private static final int PREVIEW_WIDTH = 170;
	private static final int HALF = 120;
	private static final int STEP = 22;
	private static final int[] PALETTE = {0x000000, 0x202020, 0x555555, 0xAAAAAA, 0xFFFFFF, 0xFF5555, 0xAA0000, 0xFFAA00,
			0xFFC83D, 0xFFFF55, 0x55FF55, 0x00AA00, 0x55FFFF, 0x5555FF, 0x1E3A8A, 0xFF55FF};
	private static final int SWATCH = WIDTH / PALETTE.length;
	private static final int SWATCH_HEIGHT = 14;
	private static final Pattern HEX = Pattern.compile("#?([0-9a-fA-F]{6})");

	private final PrisonHelperClient mod;
	private final Config config;
	private final Screen parent;
	private final List<ChannelSlider> sliders = new ArrayList<>();
	private PanelPart part = PanelPart.BACKGROUND;
	private EditBox hex;
	private boolean refreshing;
	private int left;
	private int paletteY;
	private int hexLabelY;

	StyleScreen(PrisonHelperClient mod, Screen parent) {
		super(Component.translatable("prisonhelper.style.title"));
		this.mod = mod;
		this.config = mod.config();
		this.parent = parent;
	}

	@Override
	protected void init() {
		sliders.clear();
		left = Math.max(MARGIN, (width - WIDTH - PREVIEW_WIDTH) / 2);
		int right = left + WIDTH - HALF;
		int y = Math.max(26, (height - 8 * STEP) / 2);
		PanelPart[] parts = PanelPart.values();
		int partWidth = (WIDTH - 4 * (parts.length - 1)) / parts.length;

		for (int i = 0; i < parts.length; i++) {
			PanelPart target = parts[i];
			Component label = target == part ? target.label().copy().withStyle(ChatFormatting.GREEN) : target.label();
			addRenderableWidget(Button.builder(label, button -> {
				part = target;
				rebuildWidgets();
			}).bounds(left + i * (partWidth + 4), y, partWidth, 20).build());
		}

		y += STEP;
		paletteY = y + 2;
		y += STEP - 2;
		addSlider("red", 16, left, y);
		addSlider("green", 8, right, y);
		y += STEP;
		addSlider("blue", 0, left, y);

		// See-through text would be hard to read, so only the background has this one.
		if (part == PanelPart.BACKGROUND) {
			addSlider("opacity", 24, right, y);
		}

		y += STEP;
		hexLabelY = y + 6;
		hex = new EditBox(font, right, y, HALF, 20, Component.translatable("prisonhelper.style.hex"));
		hex.setMaxLength(7);
		hex.setValue(hexText());
		hex.setResponder(text -> {
			var matcher = HEX.matcher(text.strip());

			if (!refreshing && matcher.matches()) {
				setRgb(Integer.parseInt(matcher.group(1), 16));
				sliders.forEach(ChannelSlider::refresh);
			}
		});
		addRenderableWidget(hex);

		y += STEP;
		PanelFont[] fonts = PanelFont.values();
		int fontWidth = (WIDTH - 8) / 3;

		for (int i = 0; i < fonts.length; i++) {
			PanelFont choice = fonts[i];
			Component label = choice == config.font ? choice.title().copy().withStyle(ChatFormatting.GREEN) : choice.title();
			addRenderableWidget(Button.builder(label, button -> {
				config.font = choice;
				rebuildWidgets();
			}).bounds(left + i % 3 * (fontWidth + 4), y + i / 3 * STEP, fontWidth, 20).build());
		}

		y += 2 * STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.style.restore"), button -> {
			config.restoreStyle();
			rebuildWidgets();
		}).bounds(left, y, HALF, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).bounds(right, y, HALF, 20).build());
	}

	private void addSlider(String name, int shift, int x, int y) {
		sliders.add(addRenderableWidget(new ChannelSlider(x, y, "prisonhelper.style." + name, shift)));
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
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, Component.translatable("prisonhelper.style.hint"), left + WIDTH / 2, 10, 0xFFFFFFFF);

		for (int i = 0; i < PALETTE.length; i++) {
			int x = left + i * SWATCH;
			boolean selected = (part.color(config) & 0xFFFFFF) == PALETTE[i];
			graphics.fill(x, paletteY, x + SWATCH - 1, paletteY + SWATCH_HEIGHT, selected ? 0xFFFFFFFF : 0xFF808080);
			graphics.fill(x + 1, paletteY + 1, x + SWATCH - 2, paletteY + SWATCH_HEIGHT - 1, 0xFF000000 | PALETTE[i]);
		}

		Component label = Component.translatable("prisonhelper.style.hex");
		graphics.text(font, label, left + WIDTH / 2 - 4 - font.width(label), hexLabelY, 0xFFFFFFFF, true);
		new Panel(font, config, mod.previewData(), PanelKind.MAIN).drawCentered(graphics, left + WIDTH + MARGIN, width - MARGIN, height);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		int index = (int) Math.floor((event.x() - left) / SWATCH);

		if (event.button() != 0 || index < 0 || index >= PALETTE.length || event.y() < paletteY || event.y() >= paletteY + SWATCH_HEIGHT) {
			return false;
		}

		setRgb(PALETTE[index]);
		refreshHex();
		sliders.forEach(ChannelSlider::refresh);
		return true;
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

	/** Changes one of the four 8-bit channels of the selected color. */
	private final class ChannelSlider extends AbstractSliderButton {
		private final String key;
		private final int shift;

		ChannelSlider(int x, int y, String key, int shift) {
			super(x, y, HALF, 20, Component.empty(), 0);
			this.key = key;
			this.shift = shift;
			refresh();
		}

		void refresh() {
			value = (part.color(config) >>> shift & 0xFF) / 255d;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			long shown = shift == 24 ? Math.round(value * 100) : Math.round(value * 255);
			setMessage(Component.translatable(key, shown));
		}

		@Override
		protected void applyValue() {
			int channel = (int) Math.round(value * 255);
			part.setColor(config, part.color(config) & ~(0xFF << shift) | channel << shift);
			refreshHex();
		}
	}
}
