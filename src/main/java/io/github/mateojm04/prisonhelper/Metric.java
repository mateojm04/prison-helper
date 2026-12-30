package io.github.mateojm04.prisonhelper;

import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.Gains;
import io.github.mateojm04.prisonhelper.core.Numbers;

/** A value of the summary, in display order. */
enum Metric {
	TIME, RANKS, MONEY, TOKENS, GEMS;

	Component label() {
		return Labels.of("summary", this);
	}

	double value(Gains gains) {
		return switch (this) {
			case TIME -> gains.millis();
			case RANKS -> gains.ranks();
			// The rounding on screen can make a tiny gain negative.
			case MONEY -> Math.max(0, gains.money());
			case TOKENS -> gains.tokens();
			case GEMS -> gains.gems();
		};
	}

	Component text(Gains gains) {
		return Component.literal(this == TIME ? Numbers.duration(gains.millis() / 60_000) : Numbers.format(value(gains)));
	}
}
