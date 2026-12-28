package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/** A value that the panel can show, in display order. */
public enum Row {
	RANK, MONEY_MIN, MONEY_HOUR, TOKENS_MIN, TOKENS_HOUR, GEMS_MIN, GEMS_HOUR, REACHABLE, TARGET, MISSING, ETA;

	/** While counting live, the values per minute make room for what has been earned so far. */
	public Component label(boolean live) {
		return switch (live ? this : RANK) {
			case MONEY_MIN -> Component.translatable("prisonhelper.row.money_live");
			case TOKENS_MIN -> Component.translatable("prisonhelper.row.tokens_live");
			case GEMS_MIN -> Component.translatable("prisonhelper.row.gems_live");
			default -> label();
		};
	}

	public Component label() {
		return Component.translatable("prisonhelper.row." + name().toLowerCase(Locale.ROOT));
	}
}
