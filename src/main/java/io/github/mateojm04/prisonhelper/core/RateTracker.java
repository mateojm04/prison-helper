package io.github.mateojm04.prisonhelper.core;

import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

/** Turns scoreboard readings into sustained Money, Tokens and Gems rates, ignoring what the player spends. */
public final class RateTracker {
	static final long MAX_GAP_MS = 10_000;
	private static final long MONEY_MINIMUM_MS = 60_000;
	/** From 1Qa on, the scoreboard moves in steps of 100T, which can take longer than the whole window. */
	private static final double COARSE = 1e14;
	private static final long EXACT_MINIMUM_MS = 30_000;
	/** Bursts of gems can only be told apart from the usual rate with a few minutes of data. */
	private static final long GEMS_WINDOW_MS = 5 * 60_000;

	private final MoneyCounter money = new MoneyCounter();
	private final ExactCounter tokens = new ExactCounter();
	private final ExactCounter gems = new ExactCounter();

	public void sample(long now, PrisonSnapshot snapshot, double a, long windowMs) {
		if (snapshot.money() != null) {
			money.sample(now, snapshot.money(), snapshot.rank(), a, windowMs);
		}

		tokens.sample(now, snapshot.tokens(), windowMs);
		gems.sample(now, snapshot.gems(), Math.max(windowMs, GEMS_WINDOW_MS));
	}

	public void reset() {
		money.reset();
		tokens.reset();
		gems.reset();
	}

	/** Empty also when the money on screen is rounded too much to tell. */
	public OptionalDouble moneyPerMinute() {
		return moneyTooRounded() ? OptionalDouble.empty() : money.meter.perMinute(MONEY_MINIMUM_MS);
	}

	public boolean moneyTooRounded() {
		return money.meter.count() == 0 ? money.lastResolution >= COARSE : money.meter.tooRounded(COARSE);
	}

	public OptionalDouble tokensPerMinute() {
		return tokens.meter.perMinute(EXACT_MINIMUM_MS);
	}

	public OptionalDouble gemsPerMinute() {
		return gems.meter.perMinuteWithoutSpikes(EXACT_MINIMUM_MS);
	}

	/** Includes the bursts that {@link #gemsPerMinute} leaves out. */
	OptionalDouble gemsPerMinuteWithSpikes() {
		return gems.meter.perMinute(EXACT_MINIMUM_MS);
	}

	double moneyTotal() {
		return money.meter.total();
	}

	long tokensTotal() {
		return (long) tokens.meter.total();
	}

	long gemsTotal() {
		return (long) gems.meter.total();
	}

	/** Rates that are safe to keep as a record, measured over the shortest of these times that is precise enough. */
	OptionalDouble moneyRecord(long shortestMs, long longestMs) {
		return money.meter.record(shortestMs, longestMs);
	}

	OptionalDouble tokensRecord(long shortestMs, long longestMs) {
		return tokens.meter.record(shortestMs, longestMs);
	}

	OptionalDouble gemsRecord(long shortestMs, long longestMs) {
		return gems.meter.record(shortestMs, longestMs);
	}

	long moneyMeasuredMs() {
		return money.meter.measuredMs();
	}

	private static final class ExactCounter {
		private final Meter meter = new Meter();
		private long lastTime = -1;
		private long lastValue;

		void sample(long now, @Nullable Long value, long windowMs) {
			if (value == null) {
				return;
			}

			// A lower value means that the player spent some, so that interval says nothing about the rate.
			if (lastTime >= 0 && now > lastTime && now - lastTime <= MAX_GAP_MS && value >= lastValue) {
				meter.add(now - lastTime, value - lastValue, 0, windowMs);
			}

			lastTime = now;
			lastValue = value;
		}

		void reset() {
			meter.clear();
			lastTime = -1;
		}
	}

	/** Money needs more care: it is rounded on screen, and buying ranks lowers it without being a loss of income. */
	private static final class MoneyCounter {
		private static final long RANK_SETTLE_MS = 3_000;
		private static final long RANK_SETTLE_MAX_MS = 6_000;
		private static final long DROP_SETTLE_MS = 8_000;

		private final Meter meter = new Meter();
		private long seenTime = -1;
		private int seenRank;
		private long rankChangedAt = -1;
		private long holdingSince = -1;
		private long droppedAt = -1;
		private long lastTime;
		private double lastMoney;
		private double lastResolution;
		private int lastRank;

		void sample(long now, Numbers.Amount money, int rank, double a, long windowMs) {
			boolean interrupted = seenTime < 0 || now - seenTime > MAX_GAP_MS || rank < lastRank;
			boolean rankChanged = rank != seenRank;
			seenTime = now;
			seenRank = rank;

			if (interrupted) {
				restartFrom(now, money, rank);
				return;
			}

			// The rank and the money may update a moment apart, so wait until both have.
			if (rankChanged) {
				rankChangedAt = now;

				if (holdingSince < 0) {
					holdingSince = now;
				}
			}

			if (holdingSince >= 0) {
				if (now - rankChangedAt < RANK_SETTLE_MS && now - holdingSince < RANK_SETTLE_MAX_MS) {
					return;
				}

				holdingSince = -1;
			}

			double spentOnRanks = RankMath.totalCost(lastRank, rank, a);
			double gain = money.value() - lastMoney + spentOnRanks;

			if (gain < -(money.resolution() * 1.01 + spentOnRanks * 0.005)) {
				if (droppedAt < 0) {
					droppedAt = now;
				}

				if (now - droppedAt >= DROP_SETTLE_MS) {
					restartFrom(now, money, rank);
				}

				return;
			}

			droppedAt = -1;

			if (now > lastTime) {
				meter.add(now - lastTime, gain, Math.max(lastResolution, money.resolution()), windowMs);
				lastTime = now;
				lastMoney = money.value();
				lastResolution = money.resolution();
				lastRank = rank;
			}
		}

		private void restartFrom(long now, Numbers.Amount money, int rank) {
			lastTime = now;
			lastMoney = money.value();
			lastResolution = money.resolution();
			lastRank = rank;
			holdingSince = -1;
			droppedAt = -1;
		}

		void reset() {
			meter.clear();
			seenTime = -1;
		}
	}
}
