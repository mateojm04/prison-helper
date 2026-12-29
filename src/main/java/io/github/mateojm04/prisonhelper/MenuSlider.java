package io.github.mateojm04.prisonhelper;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A flat slider of the menu, for a setting that goes from 0 to 1. */
final class MenuSlider extends AbstractSliderButton {
	private static final int FILLED = 0xFF4A4330;
	private static final int HANDLE = 4;

	private final DoubleSupplier getter;
	private final DoubleConsumer setter;
	private final Supplier<Component> text;
	private final Runnable released;

	MenuSlider(int x, int y, int width, DoubleSupplier getter, DoubleConsumer setter, Supplier<Component> text, Runnable released) {
		super(x, y, width, MenuScreen.CONTROL, Component.empty(), 0);
		this.getter = getter;
		this.setter = setter;
		this.text = text;
		this.released = released;
		refresh();
	}

	/** Takes the value again after something else has changed it. */
	void refresh() {
		value = getter.getAsDouble();
		updateMessage();
	}

	@Override
	protected void updateMessage() {
		setMessage(text.get());
	}

	@Override
	protected void applyValue() {
		setter.accept(value);
	}

	@Override
	public void onRelease(MouseButtonEvent event) {
		super.onRelease(event);
		released.run();
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int handleX = getX() + (int) Math.round(value * (width - HANDLE));
		int bottom = getY() + height;
		graphics.fill(getX(), getY(), getX() + width, bottom, isHovered() ? MenuButton.FILL_HOVERED : MenuButton.FILL);
		graphics.fill(getX(), getY(), handleX, bottom, FILLED);
		// Along the bottom, so that it never covers the text.
		graphics.fill(getX(), bottom - 2, handleX, bottom, MenuButton.ACCENT);
		graphics.fill(handleX, bottom - 5, handleX + HANDLE, bottom, 0xFFFFFFFF);
		MenuButton.fit(graphics, Minecraft.getInstance().font, getMessage(), getX() + 4, getY() + (height - 8) / 2, width - 8, MenuButton.TEXT, true);

		if (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
			graphics.outline(getX(), getY(), width, height, 0xFFFFFFFF);
		}

		handleCursor(graphics);
	}
}
