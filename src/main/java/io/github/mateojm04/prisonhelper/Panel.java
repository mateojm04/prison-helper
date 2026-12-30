package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The lines of one of the panels, ready to be drawn. Nothing changes in it, except its place and its size. */
final class Panel {
	private static final int PADDING = 4;
	private static final int LINE = 10;
	private static final int COLUMN_GAP = 10;
	private static final int ICON_GAP = 3;
	private static final int URGENT_COLOR = 0xFFFF5555;

	private record Line(@Nullable ItemStack icon, Component label, Component value, boolean urgent) {
	}

	record Bounds(int x, int y, int width, int height) {
		boolean contains(double px, double py) {
			return px >= x && px < x + width && py >= y && py < y + height;
		}
	}

	private final Component title;
	private final List<Line> lines = new ArrayList<>();
	private int labelWidth;
	/** Space for the icons at the left of the labels, or zero when no line has one. */
	private int iconWidth;
	private int lineHeight = LINE;
	private int width;
	private int height;
	private final Font font;
	private final Config config;
	private final PanelKind kind;

	private Panel(Font font, Config config, PanelKind kind, Component title) {
		this.font = font;
		this.config = config;
		this.kind = kind;
		this.title = config.font.apply(title);
	}

	/** The main panel or the one with the best rates. */
	static Panel rates(Font font, Config config, PanelData data, PanelKind kind) {
		boolean main = kind == PanelKind.MAIN;
		Panel panel = new Panel(font, config, kind, Component.translatable((main ? "prisonhelper.title" : "prisonhelper.best.title") + (data.example() ? ".example" : "")));
		PanelValues values = new PanelValues(config, data);

		if (main) {
			for (Row row : Row.values()) {
				if (!config.hidden.contains(row)) {
					panel.addLine(null, row.label(), values.of(row), false);
				}
			}

			if (data.recording() != null) {
				panel.addLine(null, Component.translatable("prisonhelper.row.session"), Component.literal(data.recording()), false);
			}
		} else {
			for (BestRow row : BestRow.values()) {
				if (!config.hiddenBest.contains(row)) {
					panel.addLine(null, row.label(), values.of(row), false);
				}
			}
		}

		panel.measure();
		return panel;
	}

	/** A line of the event panel. The icon is null when the event is not a known one. */
	record EventLine(@Nullable Item icon, Component label, Component value, boolean urgent) {
	}

	static Panel events(Font font, Config config, List<EventLine> events) {
		Panel panel = new Panel(font, config, PanelKind.EVENT, Component.translatable("prisonhelper.events.title"));

		for (EventLine event : events) {
			panel.addLine(event.icon, event.label, event.value, event.urgent);
		}

		panel.measure();
		return panel;
	}

	/** The text of an alert, in two centered lines without a background. */
	static Panel alert(Font font, Config config, EventAlerts.Text text) {
		Panel panel = new Panel(font, config, PanelKind.ALERT, text.name());
		panel.addLine(null, text.status(), Component.empty(), text.urgent());
		panel.width = PADDING * 2 + Math.max(font.width(panel.title), font.width(panel.lines.getFirst().label));
		panel.height = PADDING * 2 + LINE * 2;
		return panel;
	}

	private void measure() {
		int values = 0;

		for (Line line : lines) {
			labelWidth = Math.max(labelWidth, font.width(line.label));
			values = Math.max(values, font.width(line.value));

			if (line.icon != null) {
				iconWidth = Draw.ICON + ICON_GAP;
				lineHeight = Draw.ICON + 1;
			}
		}

		width = PADDING * 2 + Math.max(font.width(title), lines.isEmpty() ? 0 : iconWidth + labelWidth + COLUMN_GAP + values);
		height = PADDING * 2 + LINE + lineHeight * lines.size();
	}

	private void addLine(@Nullable Item icon, Component label, Component value, boolean urgent) {
		lines.add(new Line(icon == null ? null : new ItemStack(icon), config.font.apply(label), config.font.apply(value), urgent));
	}

	Bounds bounds(int screenWidth, int screenHeight) {
		float scale = scale(screenWidth);
		int scaledWidth = Math.round(width * scale);
		int scaledHeight = Math.round(height * scale);
		int x = (int) Math.round(kind.x(config) * Math.max(0, screenWidth - scaledWidth));
		int y = (int) Math.round(kind.y(config) * Math.max(0, screenHeight - scaledHeight));
		return new Bounds(x, y, scaledWidth, scaledHeight);
	}

	/** The alert is big, so it shrinks when it would not fit in a small window. */
	private float scale(int screenWidth) {
		float chosen = kind.scalePercent(config) / 100f;
		return kind == PanelKind.ALERT ? Math.min(chosen, screenWidth / (float) width) : chosen;
	}

	/** Draws the panel at the place the player chose. */
	void draw(GuiGraphicsExtractor graphics) {
		Bounds bounds = bounds(graphics.guiWidth(), graphics.guiHeight());
		draw(graphics, bounds.x, bounds.y, scale(graphics.guiWidth()));
	}

	/** Draws the panel in the middle of an area, smaller than usual if it would not fit. */
	void drawCentered(GuiGraphicsExtractor graphics, int left, int right, int top, int bottom) {
		float fitting = Math.min(scale(graphics.guiWidth()), Math.min((right - left) / (float) width, (bottom - top) / (float) height));
		draw(graphics, (left + right - width * fitting) / 2, (top + bottom - height * fitting) / 2, fitting);
	}

	private void draw(GuiGraphicsExtractor graphics, float left, float top, float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(left, top);
		graphics.pose().scale(scale);

		if (kind == PanelKind.ALERT) {
			drawAlert(graphics);
			graphics.pose().popMatrix();
			return;
		}

		graphics.fill(0, 0, width, height, config.backgroundColor);
		graphics.text(font, title, PADDING, PADDING, config.titleColor, true);
		int y = PADDING + LINE;

		for (Line line : lines) {
			int textY = y + (lineHeight - LINE) / 2 + (iconWidth == 0 ? 0 : 1);

			if (line.icon != null) {
				Draw.icon(graphics, line.icon, PADDING, y);
			}

			graphics.text(font, line.label, PADDING + iconWidth, textY, config.labelColor, true);
			graphics.text(font, line.value, PADDING + iconWidth + labelWidth + COLUMN_GAP, textY, line.urgent ? URGENT_COLOR : config.valueColor, true);
			y += lineHeight;
		}

		graphics.pose().popMatrix();
	}

	private void drawAlert(GuiGraphicsExtractor graphics) {
		Line status = lines.getFirst();
		graphics.text(font, title, (width - font.width(title)) / 2, PADDING, config.titleColor, true);
		graphics.text(font, status.label, (width - font.width(status.label)) / 2, PADDING + LINE, status.urgent ? URGENT_COLOR : config.valueColor, true);
	}
}
