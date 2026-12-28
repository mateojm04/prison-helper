package io.github.mateojm04.prisonhelper.core;

import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

/** The highest sustained rates so far. A value without a record is null. */
public record BestRates(@Nullable Best money, @Nullable Best tokens, @Nullable Best gems) {
	public static final BestRates NONE = new BestRates(null, null, null);

	/** A rate per minute and the rank the player had when it was reached. */
	public record Best(double perMinute, int rank) {
	}

	/** Returns this same object when nothing was beaten. */
	BestRates improvedBy(OptionalDouble newMoney, OptionalDouble newTokens, OptionalDouble newGems, int rank) {
		Best bestMoney = higher(money, newMoney, rank);
		Best bestTokens = higher(tokens, newTokens, rank);
		Best bestGems = higher(gems, newGems, rank);
		return bestMoney == money && bestTokens == tokens && bestGems == gems ? this : new BestRates(bestMoney, bestTokens, bestGems);
	}

	private static @Nullable Best higher(@Nullable Best best, OptionalDouble rate, int rank) {
		return rate.isPresent() && rate.getAsDouble() > (best == null ? 0 : best.perMinute) ? new Best(rate.getAsDouble(), rank) : best;
	}
}
