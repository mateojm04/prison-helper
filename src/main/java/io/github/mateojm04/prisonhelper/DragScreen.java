package io.github.mateojm04.prisonhelper;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A screen where the player can drag some of the panels and resize them with the mouse wheel. */
abstract class DragScreen extends Screen {
	private static final int SCALE_STEP = 5;
	private static final int OUTLINE_COLOR = 0xFFFFC83D;

	protected final PrisonHelperClient mod;
	protected final Config config;
	private final PanelKind[] kinds;
	/** The panel being dragged, or null. */
	protected @Nullable PanelKind dragging;
	protected PanelKind lastResized;
	private double grabX;
	private double grabY;

	DragScreen(PrisonHelperClient mod, Component title, PanelKind... kinds) {
		super(title);
		this.mod = mod;
		this.config = mod.config();
		this.kinds = kinds;
		lastResized = kinds[0];
	}

	/** Draws the panels on top of everything else. */
	protected void extractPanels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.nextStratum();
		PanelKind active = dragging != null ? dragging : kindAt(mouseX, mouseY);

		for (PanelKind kind : kinds) {
			if (!kind.visible(config)) {
				continue;
			}

			Panel panel = mod.previewPanel(font, kind);
			Panel.Bounds bounds = panel.bounds(width, height);
			// A solid backing keeps the panel readable on top of the buttons.
			graphics.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(), 0xFF202020);
			panel.draw(graphics);

			if (kind == active) {
				graphics.outline(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2, OUTLINE_COLOR);
			}

			graphics.nextStratum();
		}
	}

	private Panel.Bounds bounds(PanelKind kind) {
		return mod.previewPanel(font, kind).bounds(width, height);
	}

	/** The panel under the cursor. Where they overlap, it is the one drawn last. */
	private @Nullable PanelKind kindAt(double x, double y) {
		PanelKind found = null;

		for (PanelKind kind : kinds) {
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
