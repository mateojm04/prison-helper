package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/** A part of the panel that has its own color. */
enum PanelPart {
	BACKGROUND, TITLE, LABELS, VALUES;

	Component label() {
		return Component.translatable("prisonhelper.part." + name().toLowerCase(Locale.ROOT));
	}

	int color(Config config) {
		return switch (this) {
			case BACKGROUND -> config.backgroundColor;
			case TITLE -> config.titleColor;
			case LABELS -> config.labelColor;
			case VALUES -> config.valueColor;
		};
	}

	void setColor(Config config, int argb) {
		switch (this) {
			case BACKGROUND -> config.backgroundColor = argb;
			case TITLE -> config.titleColor = argb;
			case LABELS -> config.labelColor = argb;
			case VALUES -> config.valueColor = argb;
		}
	}
}
