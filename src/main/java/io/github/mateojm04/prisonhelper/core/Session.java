package io.github.mateojm04.prisonhelper.core;

import java.util.List;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

/** A saved measurement. Rates are per minute, and null when the scoreboard did not show that value. */
public record Session(String name, int rank, @Nullable Double money, @Nullable Double tokens, @Nullable Double gems, boolean gemSpike) {
	private static final double MIN_RANK_SPREAD = 1.05;
	private static final double MAX_GROWTH = 3;

	public Session withName(String newName) {
		return new Session(newName, rank, money, tokens, gems, gemSpike);
	}

	/** Change from one rate to another in percent. */
	public static OptionalDouble change(@Nullable Double before, @Nullable Double after) {
		return before == null || after == null || before <= 0 ? OptionalDouble.empty() : OptionalDouble.of((after / before - 1) * 100);
	}

	/**
	 * Fits income = c * rank^growth to the sessions. Empty when their ranks are too close together to tell,
	 * or when the income did not grow.
	 */
	public static OptionalDouble incomeGrowth(List<Session> sessions) {
		List<Session> usable = sessions.stream().filter(s -> s.rank > 0 && s.money != null && s.money > 0).toList();
		int lowest = usable.stream().mapToInt(Session::rank).min().orElse(0);
		int highest = usable.stream().mapToInt(Session::rank).max().orElse(0);

		if (lowest == 0 || highest < lowest * MIN_RANK_SPREAD) {
			return OptionalDouble.empty();
		}

		double meanX = usable.stream().mapToDouble(s -> Math.log(s.rank)).average().orElseThrow();
		double meanY = usable.stream().mapToDouble(s -> Math.log(s.money)).average().orElseThrow();
		double covariance = 0;
		double variance = 0;

		for (Session s : usable) {
			double dx = Math.log(s.rank) - meanX;
			covariance += dx * (Math.log(s.money) - meanY);
			variance += dx * dx;
		}

		double growth = covariance / variance;
		return growth <= 0 ? OptionalDouble.empty() : OptionalDouble.of(Math.min(growth, MAX_GROWTH));
	}
}
