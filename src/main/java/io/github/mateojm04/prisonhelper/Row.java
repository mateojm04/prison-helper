package io.github.mateojm04.prisonhelper;

import net.minecraft.network.chat.Component;

/** A value that the panel can show, in display order. */
public enum Row {
	RANK, MONEY_MIN, MONEY_HOUR, TOKENS_MIN, TOKENS_HOUR, GEMS_MIN, GEMS_HOUR, REACHABLE, TARGET, MISSING, ETA;

	public Component label() {
		return Labels.of("row", this);
	}
}
