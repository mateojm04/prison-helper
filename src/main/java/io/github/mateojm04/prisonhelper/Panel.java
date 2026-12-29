package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.DoubleUnaryOperator;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;
import io.github.mateojm04.prisonhelper.core.RankMath;

/** Works out the lines of one of the panels and draws them. */
final class Panel {
	private static final int PADDING = 4;
	private static final int LINE = 10;
	private static final int COLUMN_GAP = 10;
	/** Items are 16 pixels wide in the game. */
	private static final float ICON_SCALE = 0.75f;
	private static final int ICON = 12;
	private static final int ICON_GAP = 3;
	private static final int URGENT_COLOR = 0xFFFF5555;
	private static final double RELEVANT_DIFFERENCE = 0.95;

	private record Line(@Nullable Item icon, Component label, Component value, boolean urgent) {
	}

	/**
	 * What the panels show: the last reading, the rates per minute, the steady income that the time left is based on, the
	 * best rates and the progress of the session being measured.
	 */
	record Data(PrisonSnapshot snapshot, OptionalDouble money, OptionalDouble tokens, OptionalDouble gems, OptionalDouble steadyMoney,
			BestRates best, int bestProgress, OptionalDouble incomeGrowth, @Nullable String recording, boolean example) {
		static final Data EXAMPLE = new Data(
				new PrisonSnapshot(10250, new Numbers.Amount(27e12, 0), new Numbers.Amount(302e9, 0), 638_944_765L, 7421L),
				OptionalDouble.of(2.7e12), OptionalDouble.of(88_463_353), OptionalDouble.of(397.8),
				OptionalDouble.of(2.7e12),
				new BestRates(new BestRates.Best(2.9e12, 10240), new BestRates.Best(95_120_400, 10240), new BestRates.Best(431, 10180)), 99,
				OptionalDouble.empty(), null, true);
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

	Panel(Font font, Config config, Data data, PanelKind kind) {
		this(font, config, kind, Component.translatable((kind == PanelKind.MAIN ? "prisonhelper.title" : "prisonhelper.best.title")
				+ (data.example ? ".example" : "")));

		if (kind == PanelKind.MAIN) {
			addMainLines(data);
		} else {
			addBestLines(data);
		}

		measure();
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
				iconWidth = ICON + ICON_GAP;
				lineHeight = ICON + 1;
			}
		}

		width = PADDING * 2 + Math.max(font.width(title), lines.isEmpty() ? 0 : iconWidth + labelWidth + COLUMN_GAP + values);
		height = PADDING * 2 + LINE + lineHeight * lines.size();
	}

	private void addLine(Component label, Component value) {
		addLine(null, label, value, false);
	}

	private void addLine(@Nullable Item icon, Component label, Component value, boolean urgent) {
		lines.add(new Line(icon, config.font.apply(label), config.font.apply(value), urgent));
	}

	private void addMainLines(Data data) {
		for (Row row : Row.values()) {
			if (!config.hidden.contains(row)) {
				addLine(row.label(), value(row, data));
			}
		}

		if (data.recording != null) {
			addLine(Component.translatable("prisonhelper.row.session"), Component.literal(data.recording));
		}
	}

	private void addBestLines(Data data) {
		for (BestRow row : BestRow.values()) {
			if (!config.hiddenBest.contains(row)) {
				addLine(row.label(), value(row, data));
			}
		}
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
				drawIcon(graphics, line.icon, y);
			}

			graphics.text(font, line.label, PADDING + iconWidth, textY, config.labelColor, true);
			graphics.text(font, line.value, PADDING + iconWidth + labelWidth + COLUMN_GAP, textY, line.urgent ? URGENT_COLOR : config.valueColor, true);
			y += lineHeight;
		}

		graphics.pose().popMatrix();
	}

	private static void drawIcon(GuiGraphicsExtractor graphics, Item icon, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(PADDING, y);
		graphics.pose().scale(ICON_SCALE);
		graphics.item(new ItemStack(icon), 0, 0);
		graphics.pose().popMatrix();
	}

	private void drawAlert(GuiGraphicsExtractor graphics) {
		Line status = lines.getFirst();
		graphics.text(font, title, (width - font.width(title)) / 2, PADDING, config.titleColor, true);
		graphics.text(font, status.label, (width - font.width(status.label)) / 2, PADDING + LINE, status.urgent ? URGENT_COLOR : config.valueColor, true);
	}

	private Component value(Row row, Data data) {
		return switch (row) {
			case RANK -> Component.literal(Numbers.integer(data.snapshot.rank()));
			case MONEY_MIN -> rate(data.snapshot.money(), data.money, v -> v);
			case MONEY_HOUR -> rate(data.snapshot.money(), data.money, v -> v * 60);
			case TOKENS_MIN -> rate(data.snapshot.tokens(), data.tokens, v -> v);
			case TOKENS_HOUR -> rate(data.snapshot.tokens(), data.tokens, v -> v * 60);
			case GEMS_MIN -> rate(data.snapshot.gems(), data.gems, v -> v);
			case GEMS_HOUR -> rate(data.snapshot.gems(), data.gems, v -> v * 60);
			case REACHABLE -> data.snapshot.money() == null ? unknown() : Component.literal(Numbers.integer(
					RankMath.reachable(data.snapshot.rank(), data.snapshot.money().value(), PrisonHelperClient.factor(data.snapshot))));
			case TARGET -> targetText(data);
			case MISSING -> missing(data);
			case ETA -> eta(data, data.steadyMoney, translated("measuring"));
		};
	}

	private Component value(BestRow row, Data data) {
		BestRates.Best money = data.best.money();
		return switch (row) {
			case MONEY -> best(data.snapshot.money(), money, data);
			case TOKENS -> best(data.snapshot.tokens(), data.best.tokens(), data);
			case GEMS -> best(data.snapshot.gems(), data.best.gems(), data);
			case RANK -> money == null ? unknown() : Component.literal(Numbers.integer(money.rank()));
			case TARGET -> targetText(data);
			case ETA -> eta(data, money == null ? OptionalDouble.empty() : OptionalDouble.of(money.perMinute()), progress(data));
		};
	}

	/** A record stays on screen even when the scoreboard does not show that value now. */
	private static Component best(@Nullable Object shown, BestRates.@Nullable Best best, Data data) {
		if (best != null) {
			return Component.literal(Numbers.format(best.perMinute()));
		}

		return shown == null ? unknown() : progress(data);
	}

	private static Component progress(Data data) {
		return Component.translatable("prisonhelper.value.measuring_percent", data.bestProgress);
	}

	private Component targetText(Data data) {
		return target(data) == 0 ? translated("no_target") : Component.literal(Numbers.integer(target(data)));
	}

	private int target(Data data) {
		return config.targetRank == 0 && data.example ? 11_000 : config.targetRank;
	}

	private static Component rate(@Nullable Object shown, OptionalDouble perMinute, DoubleUnaryOperator conversion) {
		if (shown == null) {
			return unknown();
		}

		return perMinute.isEmpty() ? translated("measuring") : Component.literal(Numbers.format(conversion.applyAsDouble(perMinute.getAsDouble())));
	}

	private Component missing(Data data) {
		if (target(data) == 0 || data.snapshot.money() == null) {
			return unknown();
		}

		double missing = missingMoney(data);
		return missing <= 0 ? translated("done") : Component.literal(Numbers.format(missing));
	}

	private Component eta(Data data, OptionalDouble income, Component measuring) {
		if (target(data) == 0 || data.snapshot.money() == null) {
			return unknown();
		}

		double missing = missingMoney(data);

		if (missing <= 0) {
			return translated("done");
		}

		if (income.isEmpty()) {
			return measuring;
		}

		double perMinute = income.getAsDouble();

		if (perMinute <= 0) {
			return translated("never");
		}

		double longest = missing / perMinute;
		String text = Numbers.duration(longest);

		// The saved sessions tell how much the income grows with the rank, which shortens the wait.
		if (data.incomeGrowth.isPresent()) {
			double shortest = RankMath.minutes(data.snapshot.rank(), target(data), data.snapshot.money().value(),
					PrisonHelperClient.factor(data.snapshot), perMinute, data.incomeGrowth.getAsDouble());

			if (shortest < longest * RELEVANT_DIFFERENCE) {
				text = Numbers.duration(shortest) + " - " + text;
			}
		}

		return Component.literal(text);
	}

	private double missingMoney(Data data) {
		return RankMath.totalCost(data.snapshot.rank(), target(data), PrisonHelperClient.factor(data.snapshot)) - data.snapshot.money().value();
	}

	private static Component unknown() {
		return Component.literal("-");
	}

	private static Component translated(String key) {
		return Component.translatable("prisonhelper.value." + key);
	}
}
