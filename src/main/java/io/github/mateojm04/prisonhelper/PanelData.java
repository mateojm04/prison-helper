package io.github.mateojm04.prisonhelper;

import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;

/**
 * What the panels show: the last reading, the rates per minute, the steady income that the time left is based on, the
 * best rates the progress of the session being measured, and, when the money
 * is rounded too much to measure it, what the player can do about it.
 */
record PanelData(PrisonSnapshot snapshot, OptionalDouble money, OptionalDouble tokens, OptionalDouble gems, OptionalDouble steadyMoney,
		BestRates best, int bestProgress, OptionalDouble incomeGrowth, @Nullable String recording, @Nullable String balanceHint, boolean example) {
	static final PanelData EXAMPLE = new PanelData(
			new PrisonSnapshot(10250, new Numbers.Amount(27e12, 0), new Numbers.Amount(302e9, 0), 638_944_765L, 7421L),
			OptionalDouble.of(2.7e12), OptionalDouble.of(88_463_353), OptionalDouble.of(397.8),
			OptionalDouble.of(2.7e12),
			new BestRates(new BestRates.Best(2.9e12, 10240), new BestRates.Best(95_120_400, 10240), new BestRates.Best(431, 10180)), 99,
			OptionalDouble.empty(), null, null, true);
}
