package io.github.mateojm04.prisonhelper;

import net.minecraft.network.chat.Component;

/** A value that the best rate panel can show, in display order. */
public enum BestRow {
	MONEY, TOKENS, GEMS, RANK, TARGET, ETA;

	public Component label() {
		return Labels.of("best_row", this);
	}
}
