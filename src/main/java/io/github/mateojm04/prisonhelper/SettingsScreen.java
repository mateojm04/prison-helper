package io.github.mateojm04.prisonhelper;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Lets the player drag and resize the panels, choose its values and set the target rank. */
final class SettingsScreen extends Screen {
	private static final int BUTTON_WIDTH = 120;
	private static final int GAP = 4;
	private static final int RESET_WIDTH = 96;
	private static final int SESSIONS_WIDTH = 76;
	private static final int STEP = 20 + 1;
	private static final int SCALE_STEP = 5;
	private static final int OUTLINE_COLOR = 0xFFFFC83D;
	private static final int[] WINDOWS = {1, 2, 5, 10, 15, 30, 60};

	private final PrisonHelperClient mod;
	private final Config config;
	/** The panel being dragged, or null. */
	private @Nullable PanelKind dragging;
	private PanelKind lastResized = PanelKind.MAIN;
	private double grabX;
	private double grabY;
	private int targetLabelY;

	SettingsScreen(PrisonHelperClient mod) {
		super(Component.translatable("prisonhelper.title"));
		this.mod = mod;
		this.config = mod.config();
	}

	@Override
	protected void init() {
		int left = width / 2 - BUTTON_WIDTH - GAP / 2;
		int right = width / 2 + GAP / 2;
		Row[] rows = Row.values();
		int lines = (rows.length + 1) / 2 + 4;
		int top = Math.max(25, (height - lines * STEP) / 2);

		for (int i = 0; i < rows.length; i++) {
			Row row = rows[i];
			addRenderableWidget(Button.builder(rowText(row), button -> {
				if (!config.hidden.remove(row)) {
					config.hidden.add(row);
				}

				button.setMessage(rowText(row));
			}).bounds(i % 2 == 0 ? left : right, top + i / 2 * STEP, BUTTON_WIDTH, 20).build());
		}

		// The last place of the grid is free because the number of rows is odd.
		addRenderableWidget(Button.builder(visibleText(), button -> {
			config.visible = !config.visible;
			button.setMessage(visibleText());
		}).bounds(right, top + rows.length / 2 * STEP, BUTTON_WIDTH, 20).build());

		int y = top + (rows.length + 1) / 2 * STEP;
		targetLabelY = y + 6;
		EditBox target = new EditBox(font, right, y, BUTTON_WIDTH, 20, Component.translatable("prisonhelper.screen.target"));
		target.setMaxLength(7);
		target.setValue(config.targetRank == 0 ? "" : Integer.toString(config.targetRank));
		target.setResponder(text -> config.targetRank = parseTarget(text));
		addRenderableWidget(target);

		y += STEP;
		addRenderableWidget(Button.builder(liveText(), button -> {
			mod.setLive(!config.live);
			rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.live.tooltip"))).bounds(left, y, BUTTON_WIDTH, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.best.title"), button -> minecraft.setScreen(new BestScreen(mod, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.best.tooltip")))
				.bounds(right, y, BUTTON_WIDTH, 20).build());

		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.style"), button -> minecraft.setScreen(new StyleScreen(mod, this)))
				.bounds(left, y, BUTTON_WIDTH, 20).build());
		addRenderableWidget(Button.builder(windowText(), button -> {
			config.windowMinutes = next(WINDOWS, config.windowMinutes);
			button.setMessage(windowText());
		}).tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.window.tooltip"))).bounds(right, y, BUTTON_WIDTH, 20).build());

		y += STEP;
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.reset"), button -> mod.resetRates())
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.reset.tooltip")))
				.bounds(left, y, RESET_WIDTH, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("prisonhelper.screen.sessions"), button -> minecraft.setScreen(new SessionsScreen(mod, this)))
				.tooltip(Tooltip.create(Component.translatable("prisonhelper.screen.sessions.tooltip")))
				.bounds(left + RESET_WIDTH + GAP, y, SESSIONS_WIDTH, 20).build());
		int doneX = left + RESET_WIDTH + SESSIONS_WIDTH + 2 * GAP;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(doneX, y, right + BUTTON_WIDTH - doneX, 20).build());
	}

	private Component rowText(Row row) {
		boolean shown = !config.hidden.contains(row);
		return Component.literal(shown ? "✔ " : "✘ ").append(row.label(config.live)).withStyle(shown ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	private Component visibleText() {
		return Component.translatable(config.visible ? "prisonhelper.screen.visible" : "prisonhelper.screen.hidden");
	}

	private Component liveText() {
		return Component.translatable(config.live ? "prisonhelper.screen.live_on" : "prisonhelper.screen.live_off");
	}

	private Component windowText() {
		return Component.translatable("prisonhelper.screen.window", config.windowMinutes);
	}

	private static int next(int[] options, int current) {
		for (int option : options) {
			if (option > current) {
				return option;
			}
		}

		return options[0];
	}

	private static int parseTarget(String text) {
		String digits = text.replaceAll("\\D", "");
		return digits.isEmpty() ? 0 : Math.min(Integer.parseInt(digits), PrisonHelperClient.MAX_RANK);
	}

	private void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.centeredText(font, Component.translatable("prisonhelper.screen.hint"), width / 2, 4, 0xFFFFFFFF);
		graphics.centeredText(font, Component.translatable("prisonhelper.screen.hint_size", lastResized.scalePercent(config)), width / 2, 14, 0xFFFFFFFF);
		Component label = Component.translatable("prisonhelper.screen.target");
		graphics.text(font, label, width / 2 - GAP - font.width(label), targetLabelY, 0xFFFFFFFF, true);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// While dragging, only the panels are drawn, so that the player can see where it lands.
		if (dragging == null) {
			super.extractRenderState(graphics, mouseX, mouseY, delta);
			extractLabels(graphics);
		}

		graphics.nextStratum();
		PanelKind active = dragging != null ? dragging : kindAt(mouseX, mouseY);

		for (Panel panel : mod.visiblePanels(font, mod.previewData())) {
			Panel.Bounds bounds = panel.bounds(width, height);
			// A solid backing keeps the panel readable on top of the buttons.
			graphics.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(), 0xFF202020);
			panel.draw(graphics);

			if (panel.kind() == active) {
				graphics.outline(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2, OUTLINE_COLOR);
			}

			graphics.nextStratum();
		}
	}

	private Panel.Bounds bounds(PanelKind kind) {
		return new Panel(font, config, mod.previewData(), kind).bounds(width, height);
	}

	/** The panel under the cursor. Where they overlap, it is the one drawn last. */
	private @Nullable PanelKind kindAt(double x, double y) {
		PanelKind found = null;

		for (PanelKind kind : PanelKind.values()) {
			if (kind.visible(config) && bounds(kind).contains(x, y)) {
				found = kind;
			}
		}

		return found;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		PanelKind kind = kindAt(event.x(), event.y());

		if (event.button() == 0 && kind != null) {
			Panel.Bounds bounds = bounds(kind);
			dragging = kind;
			grabX = event.x() - bounds.x();
			grabY = event.y() - bounds.y();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragging == null) {
			return super.mouseDragged(event, deltaX, deltaY);
		}

		moveTo(dragging, event.x() - grabX, event.y() - grabY);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			return true;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		PanelKind kind = dragging != null ? dragging : kindAt(mouseX, mouseY);

		if (scrollY == 0 || kind == null) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}

		lastResized = kind;
		Panel.Bounds before = bounds(kind);
		kind.resize(config, Math.clamp(kind.scalePercent(config) + (scrollY > 0 ? SCALE_STEP : -SCALE_STEP), Config.MIN_SCALE, Config.MAX_SCALE));
		// Keep the same point of the panel under the cursor.
		Panel.Bounds after = bounds(kind);
		grabX = (mouseX - before.x()) * after.width() / before.width();
		grabY = (mouseY - before.y()) * after.height() / before.height();
		moveTo(kind, mouseX - grabX, mouseY - grabY);
		return true;
	}

	private void moveTo(PanelKind kind, double x, double y) {
		Panel.Bounds bounds = bounds(kind);
		kind.move(config, fraction(x, width - bounds.width()), fraction(y, height - bounds.height()));
	}

	private static double fraction(double position, int space) {
		return space <= 0 ? 0 : Math.clamp(position / space, 0, 1);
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
}
