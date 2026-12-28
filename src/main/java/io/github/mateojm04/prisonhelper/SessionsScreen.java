package io.github.mateojm04.prisonhelper;

import java.util.Locale;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.Session;

/** Measures sessions, lists the saved ones and compares two of them. */
final class SessionsScreen extends Screen {
	private static final int WIDTH = 280;
	private static final int GAP = 4;
	private static final int STEP = 22;
	private static final int SMALL = 20;
	private static final int PER_PAGE = 4;
	private static final int LINE = 11;
	private static final int[] COLUMNS = {0, 84, 152, 220};
	/** Money is rounded on screen, so smaller changes than this one, in percent, may not be real. */
	private static final double RELEVANT_CHANGE = 2;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFFAAAAAA;
	private static final int GREEN = 0xFF55FF55;
	private static final int RED = 0xFFFF5555;

	final PrisonHelperClient mod;
	private final SessionStore sessions;
	private final @Nullable Screen parent;
	private Button measure;
	private int page;
	/** The session whose delete button was pressed once, or -1. */
	private int deleting = -1;
	private int shownSessions;
	private int left;
	private int top;

	SessionsScreen(PrisonHelperClient mod, @Nullable Screen parent) {
		super(Component.translatable("prisonhelper.sessions.title"));
		this.mod = mod;
		this.sessions = mod.sessions();
		this.parent = parent;
	}

	private int pages() {
		return Math.max(1, (sessions.size() + PER_PAGE - 1) / PER_PAGE);
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = Math.max(4, (height - 236) / 2);
		shownSessions = sessions.size();
		page = Math.min(page, pages() - 1);
		int y = top + 12;

		measure = addRenderableWidget(Button.builder(measureText(), button -> {
			mod.toggleRecording();
			button.setMessage(measureText());
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.sessions.measure.tooltip"))).bounds(left, y, WIDTH, 20).build());

		for (int i = page * PER_PAGE; i < Math.min(sessions.size(), (page + 1) * PER_PAGE); i++) {
			y += STEP;
			addSession(i, y);
		}

		y = top + 12 + (PER_PAGE + 1) * STEP;
		Button previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> turnTo(page - 1)).bounds(left, y, SMALL, 20).build());
		previous.active = page > 0;
		Button next = addRenderableWidget(Button.builder(Component.literal(">"), button -> turnTo(page + 1)).bounds(left + 74, y, SMALL, 20).build());
		next.active = page < pages() - 1;
		addRenderableWidget(Button.builder(parent == null ? CommonComponents.GUI_DONE : CommonComponents.GUI_BACK, button -> onClose())
				.bounds(left + WIDTH - 120, y, 120, 20).build());
	}

	private void addSession(int index, int y) {
		addRenderableWidget(Button.builder(mark("A", index == sessions.before()), button -> {
			sessions.setBefore(index);
			refresh();
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.sessions.a.tooltip"))).bounds(left, y, SMALL, 20).build());
		addRenderableWidget(Button.builder(mark("B", index == sessions.after()), button -> {
			sessions.setAfter(index);
			refresh();
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.sessions.b.tooltip"))).bounds(left + SMALL + 2, y, SMALL, 20).build());

		int nameX = left + 2 * (SMALL + 2) + 2;
		EditBox name = new EditBox(font, nameX, y, left + WIDTH - SMALL - GAP - nameX, 20, Component.translatable("prisonhelper.sessions.name"));
		name.setMaxLength(40);
		name.setValue(sessions.get(index).name());
		name.moveCursorToStart(false);
		name.setResponder(text -> sessions.rename(index, text));
		addRenderableWidget(name);

		boolean confirm = deleting == index;
		addRenderableWidget(Button.builder(Component.literal(confirm ? "?" : "✘").withStyle(ChatFormatting.RED), button -> {
			if (deleting == index) {
				sessions.remove(index);
				deleting = -1;
				mod.refreshPanel();
			} else {
				deleting = index;
			}

			rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable(confirm ? "prisonhelper.sessions.delete.confirm" : "prisonhelper.sessions.delete.tooltip")))
				.bounds(left + WIDTH - SMALL, y, SMALL, 20).build());
	}

	private static Component mark(String letter, boolean selected) {
		return Component.literal(letter).withStyle(selected ? ChatFormatting.GREEN : ChatFormatting.GRAY);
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
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, top, WHITE);

		if (sessions.size() == 0) {
			graphics.centeredText(font, Component.translatable("prisonhelper.sessions.empty"), width / 2, top + 12 + 2 * STEP, GRAY);
		}

		int y = top + 12 + (PER_PAGE + 1) * STEP;
		graphics.centeredText(font, page + 1 + " / " + pages(), left + 47, y + 6, WHITE);
		drawComparison(graphics, y + STEP + 3);
	}

	private void drawComparison(GuiGraphicsExtractor graphics, int y) {
		Session a = sessions.beforeSession();
		Session b = sessions.afterSession();

		if (a == null || b == null) {
			if (sessions.size() > 0) {
				graphics.centeredText(font, Component.translatable("prisonhelper.sessions.choose"), width / 2, y + LINE, GRAY);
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
		graphics.text(font, text, left + COLUMNS[column], y, color, true);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		sessions.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
