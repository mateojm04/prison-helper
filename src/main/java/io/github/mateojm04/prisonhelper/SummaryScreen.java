package io.github.mateojm04.prisonhelper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.Gains;
import io.github.mateojm04.prisonhelper.core.History;

/** Shows what was gained since entering Prison, and a chart with what was gained on each day. */
final class SummaryScreen extends MenuScreen {
	static final int DAYS = 30;
	private static final int SMALL = 18;
	private static final int TILE = 24;
	/** Below this width the values of the session take two lines. */
	private static final int WIDE = 260;
	private static final int TEXT_LINE = 10;
	private static final int BAR = 0xFF4F94E0;
	private static final int BAR_HOVERED = 0xFFA9CDF5;
	private static final int GRID = 0xFF343A46;
	private static final int HOVERED_DAY = 0x20FFFFFF;
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM");
	/** Kept while the game is open. */
	private static Metric metric = Metric.MONEY;

	private final Progress progress;
	/** How many times {@link #DAYS} the chart is back in time. */
	private int page;
	private int tilesY;
	private int columns;
	private int periodY;
	private MenuButton older;

	SummaryScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.SUMMARY);
		this.progress = mod.rates().progress();
	}

	@Override
	protected void addContent() {
		Metric[] metrics = Metric.values();
		tilesY = heading("prisonhelper.summary.session", left, top, contentWidth);
		columns = contentWidth < WIDE ? 3 : metrics.length;
		int y = heading("prisonhelper.summary.days", left, tilesY + (metrics.length + columns - 1) / columns * TILE + 2, contentWidth);
		int space = (contentWidth - (metrics.length - 1) * GAP) / metrics.length;

		for (Metric target : metrics) {
			choice(target.label(), left + target.ordinal() * (space + GAP), y, space, target == metric, () -> metric = target);
		}

		periodY = y + STEP + 2;
		older = button(Component.literal("<"), left, periodY, SMALL, () -> turnTo(page + 1));
		button(Component.literal(">"), left + contentWidth - SMALL, periodY, SMALL, () -> turnTo(page - 1)).active = page > 0;
	}

	private void turnTo(int newPage) {
		page = newPage;
		rebuildWidgets();
	}

	private LocalDate firstDay() {
		return LocalDate.now().minusDays((page + 1L) * DAYS - 1);
	}

	@Override
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int width = contentWidth / columns;

		for (Metric target : Metric.values()) {
			int x = left + target.ordinal() % columns * width;
			int y = tilesY + target.ordinal() / columns * TILE;
			Draw.fit(graphics, font, target.label(), x, y, width - GAP, MenuButton.MUTED, false);
			Draw.fit(graphics, font, target.text(progress.session()), x, y + TEXT_LINE, width - GAP, 0xFFFFFFFF, false);
		}

		drawDays(graphics, mouseX, mouseY);
	}

	private void drawDays(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		History history = progress.history();
		LocalDate firstDay = firstDay();
		LocalDate oldest = history.first();
		older.active = oldest != null && oldest.isBefore(firstDay);
		List<Gains> days = new ArrayList<>();
		Gains total = Gains.NONE;
		Gains best = Gains.NONE;

		for (int i = 0; i < DAYS; i++) {
			Gains day = history.on(firstDay.plusDays(i));
			days.add(day);
			total = total.plus(day);
			best = metric.value(day) > metric.value(best) ? day : best;
		}

		Component period = Component.translatable("prisonhelper.summary.period", date(0), date(DAYS - 1), metric.text(total));
		Draw.fit(graphics, font, period, left + SMALL + GAP, periodY + 5, contentWidth - 2 * (SMALL + GAP), MenuButton.TEXT, true);

		int chartTop = periodY + STEP + TEXT_LINE;
		int baseline = bottom - TEXT_LINE - 2;
		int right = left + contentWidth;

		if (metric.value(best) <= 0) {
			Draw.fit(graphics, font, Component.translatable("prisonhelper.summary.empty"), left, (chartTop + baseline) / 2 - 4, contentWidth, MenuButton.MUTED, true);
		} else {
			// The line at the top is the best day.
			Draw.fit(graphics, font, Component.translatable("prisonhelper.summary.best", metric.text(best)), left, chartTop - TEXT_LINE, contentWidth, MenuButton.MUTED, false);
			graphics.fill(left, chartTop, right, chartTop + 1, GRID);
			int hovered = mouseX >= left && mouseX < right && mouseY >= chartTop && mouseY < bottom ? (mouseX - left) * DAYS / contentWidth : -1;

			for (int i = 0; i < DAYS; i++) {
				int x = left + i * contentWidth / DAYS;
				int next = left + (i + 1) * contentWidth / DAYS;
				double value = metric.value(days.get(i));

				if (i == hovered) {
					graphics.fill(x, chartTop, next, baseline, HOVERED_DAY);
				}

				if (value > 0) {
					int height = Math.max(1, (int) Math.round(value / metric.value(best) * (baseline - chartTop)));
					graphics.fill(x + 1, baseline - height, next - 1, baseline, i == hovered ? BAR_HOVERED : BAR);
				}
			}

			if (hovered >= 0) {
				graphics.setComponentTooltipForNextFrame(font, details(date(hovered), days.get(hovered)), mouseX, mouseY);
			}
		}

		graphics.fill(left, baseline, right, baseline + 1, MenuButton.MUTED);
		Component last = page == 0 ? Component.translatable("prisonhelper.summary.today") : Component.literal(date(DAYS - 1));
		graphics.text(font, date(0), left, baseline + 3, MenuButton.MUTED, true);
		graphics.text(font, last, right - font.width(last), baseline + 3, MenuButton.MUTED, true);
	}

	/** The date of a day of the chart. */
	private String date(int day) {
		return firstDay().plusDays(day).format(DATE);
	}

	private static List<Component> details(String date, Gains day) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.literal(date));

		for (Metric target : Metric.values()) {
			lines.add(Component.empty().append(target.label()).append(": ").append(target.text(day)));
		}

		return lines;
	}

	/** The middle of a day of the chart, for the in-game tests. */
	int[] dayCenter(int day) {
		return new int[] {left + (2 * day + 1) * contentWidth / (2 * DAYS), bottom - TEXT_LINE - 6};
	}
}
