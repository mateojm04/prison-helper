package io.github.mateojm04.prisonhelper;

import java.util.Locale;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.Session;

/** Measures sessions, lists the saved ones and compares two of them. */
final class SessionsScreen extends MenuScreen {
	private static final int SMALL = 18;
	private static final int PER_PAGE = 4;
	private static final int LINE = 11;
	/** Where the columns of the comparison start, as a part of the width. */
	private static final double[] COLUMNS = {0, 0.3, 0.54, 0.78};
	/** Money is rounded on screen, so smaller changes than this one, in percent, may not be real. */
	private static final double RELEVANT_CHANGE = 2;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFAAAAAA;
	private static final int GREEN = 0xFF55FF55;
	private static final int RED = 0xFFFF5555;

	private final SessionStore sessions;
	private MenuButton measure;
	private int page;
	/** The session whose delete button was pressed once, or -1. */
	private int deleting = -1;
	private int shownSessions;

	SessionsScreen(PrisonHelperClient mod) {
		super(mod, MenuSection.SESSIONS);
		this.sessions = mod.sessions();
	}

	private int pages() {
		return Math.max(1, (sessions.size() + PER_PAGE - 1) / PER_PAGE);
	}

	private int navigationY() {
		return top + (PER_PAGE + 1) * STEP;
	}

	@Override
	protected void addContent() {
		shownSessions = sessions.size();
		page = Math.min(page, pages() - 1);
		measure = button(measureText(), left, top, contentWidth, mod::toggleRecording);
		measure.setTooltip(tooltip("prisonhelper.sessions.measure.tooltip"));

		for (int i = page * PER_PAGE; i < Math.min(sessions.size(), (page + 1) * PER_PAGE); i++) {
			addSession(i, top + (1 + i % PER_PAGE) * STEP);
		}

		if (pages() > 1) {
			button(Component.literal("<"), left + contentWidth / 2 - 48, navigationY(), SMALL, () -> turnTo(page - 1)).active = page > 0;
			button(Component.literal(">"), left + contentWidth / 2 + 30, navigationY(), SMALL, () -> turnTo(page + 1)).active = page < pages() - 1;
		}
	}

	private void addSession(int index, int y) {
		addRenderableWidget(MenuButton.choice(left, y, SMALL, Component.literal("A"), index == sessions.before(), () -> {
			sessions.setBefore(index);
			refresh();
		})).setTooltip(tooltip("prisonhelper.sessions.a.tooltip"));
		addRenderableWidget(MenuButton.choice(left + SMALL + 2, y, SMALL, Component.literal("B"), index == sessions.after(), () -> {
			sessions.setAfter(index);
			refresh();
		})).setTooltip(tooltip("prisonhelper.sessions.b.tooltip"));

		int nameX = left + 2 * (SMALL + 2) + 2;
		EditBox name = new EditBox(font, nameX, y, left + contentWidth - SMALL - GAP - nameX, CONTROL, Component.translatable("prisonhelper.sessions.name"));
		name.setMaxLength(40);
		name.setValue(sessions.get(index).name());
		name.moveCursorToStart(false);
		name.setResponder(text -> sessions.rename(index, text));
		addRenderableWidget(name);

		boolean confirm = deleting == index;
		button(Component.literal(confirm ? "?" : "✘"), left + contentWidth - SMALL, y, SMALL, () -> {
			if (deleting == index) {
				sessions.remove(index);
				deleting = -1;
				mod.refreshPanel();
			} else {
				deleting = index;
			}

			rebuildWidgets();
		}).red().setTooltip(tooltip(confirm ? "prisonhelper.sessions.delete.confirm" : "prisonhelper.sessions.delete.tooltip"));
	}

	private void turnTo(int newPage) {
		page = newPage;
		refresh();
	}

	private void refresh() {
		deleting = -1;
		rebuildWidgets();
	}

	private Component measureText() {
		return mod.recordingProgress() == null ? Component.translatable("prisonhelper.sessions.measure")
				: Component.translatable("prisonhelper.sessions.cancel", mod.recordingProgress());
	}

	@Override
	public void tick() {
		super.tick();

		// A measurement can finish while this screen is open.
		if (shownSessions != sessions.size()) {
			page = 0;
			refresh();
		} else {
			measure.setMessage(measureText());
		}
	}

	@Override
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (sessions.size() == 0) {
			graphics.centeredText(font, Component.translatable("prisonhelper.sessions.empty"), left + contentWidth / 2, top + 2 * STEP, GRAY);
		}

		if (pages() > 1) {
			graphics.centeredText(font, page + 1 + " / " + pages(), left + contentWidth / 2, navigationY() + 5, WHITE);
		}

		drawComparison(graphics, navigationY() + STEP + 2);
	}

	private void drawComparison(GuiGraphicsExtractor graphics, int y) {
		Session a = sessions.beforeSession();
		Session b = sessions.afterSession();

		if (a == null || b == null) {
			if (sessions.size() > 0) {
				graphics.centeredText(font, Component.translatable("prisonhelper.sessions.choose"), left + contentWidth / 2, y + LINE, GRAY);
			}

			return;
		}

		cell(graphics, 1, y, Component.literal("A"), GRAY);
		cell(graphics, 2, y, Component.literal("B"), GRAY);
		cell(graphics, 3, y, Component.translatable("prisonhelper.sessions.change"), GRAY);
		y += LINE;
		cell(graphics, 0, y, Row.RANK.label(), GRAY);
		cell(graphics, 1, y, Component.literal(Numbers.integer(a.rank())), WHITE);
		cell(graphics, 2, y, Component.literal(Numbers.integer(b.rank())), WHITE);
		drawRates(graphics, y + LINE, Row.MONEY_MIN, a.money(), b.money(), "", "");
		drawRates(graphics, y + 2 * LINE, Row.TOKENS_MIN, a.tokens(), b.tokens(), "", "");
		drawRates(graphics, y + 3 * LINE, Row.GEMS_MIN, a.gems(), b.gems(), a.gemSpike() ? "*" : "", b.gemSpike() ? "*" : "");
		y += 4 * LINE + 2;

		if (a.gemSpike() || b.gemSpike()) {
			cell(graphics, 0, y, Component.translatable("prisonhelper.sessions.spike"), GRAY);
		}
	}

	private void drawRates(GuiGraphicsExtractor graphics, int y, Row row, @Nullable Double a, @Nullable Double b, String noteA, String noteB) {
		OptionalDouble change = Session.change(a, b);
		cell(graphics, 0, y, row.label(), GRAY);
		cell(graphics, 1, y, rate(a, noteA), WHITE);
		cell(graphics, 2, y, rate(b, noteB), WHITE);

		if (change.isPresent()) {
			double percent = change.getAsDouble();
			int color = Math.abs(percent) < RELEVANT_CHANGE ? GRAY : percent > 0 ? GREEN : RED;
			cell(graphics, 3, y, Component.literal(String.format(Locale.ROOT, "%+.1f%%", percent)), color);
		}
	}

	private static Component rate(@Nullable Double value, String note) {
		return Component.literal(value == null ? "-" : Numbers.format(value) + note);
	}

	private void cell(GuiGraphicsExtractor graphics, int column, int y, Component text, int color) {
		int x = left + (int) (COLUMNS[column] * contentWidth);
		int space = column == COLUMNS.length - 1 || text.getString().startsWith("*") ? left + contentWidth - x : (int) (COLUMNS[column + 1] * contentWidth) + left - x - 4;
		MenuButton.fit(graphics, font, text, x, y, space, color, false);
	}

	@Override
	public void removed() {
		super.removed();
		sessions.save();
	}
}
