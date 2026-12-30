package io.github.mateojm04.prisonhelper;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** A screen without the menu, where the player can drag the panels and the alert text and resize them with the mouse wheel. */
final class MovePanelsScreen extends Screen {
	private static final int SCALE_STEP = 5;
	private static final int DONE_WIDTH = 80;
	private static final int OUTLINE_COLOR = 0xFFFFC83D;

	private final PrisonHelperClient mod;
	private final Config config;
	private final Screen parent;
	/** The panel being dragged, or null. */
	private @Nullable PanelKind dragging;
	private PanelKind lastResized = PanelKind.MAIN;
	private double grabX;
	private double grabY;
	/** The panels on screen, built once per frame and used until the next one. */
	private final Map<PanelKind, Panel> panels = new EnumMap<>(PanelKind.class);

	MovePanelsScreen(PrisonHelperClient mod, Screen parent) {
		super(Component.translatable("prisonhelper.menu.move"));
		this.mod = mod;
		this.config = mod.config();
		this.parent = parent;
	}

	@Override
	protected void init() {
		buildPanels();
		addRenderableWidget(MenuButton.plain(width / 2 - DONE_WIDTH / 2, height - 24, DONE_WIDTH, CommonComponents.GUI_DONE, this::onClose));
	}

	/** Leaves the game in plain view, without the usual blur. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		Component drag = Component.translatable("prisonhelper.move.drag");
		Component resize = Component.translatable("prisonhelper.move.resize", lastResized.scalePercent(config));
		int half = Math.min(width, Math.max(font.width(drag), font.width(resize)) + 12) / 2;
		graphics.fill(width / 2 - half, height - 54, width / 2 + half, height - 28, 0xF0101217);
		graphics.centeredText(font, drag, width / 2, height - 50, 0xFFFFFFFF);
		graphics.centeredText(font, resize, width / 2, height - 39, 0xFFFFFFFF);
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		extractPanels(graphics, mouseX, mouseY);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	private void buildPanels() {
		panels.clear();

		for (PanelKind kind : PanelKind.values()) {
			if (kind.visible(config)) {
				panels.put(kind, mod.previewPanel(font, kind));
			}
		}
	}

	/** Draws the panels on top of everything else. */
	private void extractPanels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		buildPanels();
		graphics.nextStratum();
		PanelKind active = dragging != null ? dragging : kindAt(mouseX, mouseY);

		for (PanelKind kind : panels.keySet()) {
			panels.get(kind).draw(graphics);

			if (kind == active) {
				Panel.Bounds bounds = bounds(kind);
				graphics.outline(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2, OUTLINE_COLOR);
			}

			graphics.nextStratum();
		}
	}

	private Panel.Bounds bounds(PanelKind kind) {
		return panels.get(kind).bounds(width, height);
	}

	/** The panel under the cursor. Where they overlap, it is the one drawn last. */
	private @Nullable PanelKind kindAt(double x, double y) {
		PanelKind found = null;

		for (PanelKind kind : panels.keySet()) {
			if (bounds(kind).contains(x, y)) {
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
