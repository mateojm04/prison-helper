package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/** A value that the best rate panel can show, in display order. */
public enum BestRow {
	MONEY, TOKENS, GEMS, RANK, TARGET, ETA;

	public Component label() {
		return Component.translatable("prisonhelper.best_row." + name().toLowerCase(Locale.ROOT));
	}
}
