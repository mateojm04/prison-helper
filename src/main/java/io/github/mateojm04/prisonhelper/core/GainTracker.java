package io.github.mateojm04.prisonhelper.core;

import org.jspecify.annotations.Nullable;

/** Adds up what the player gains, reading by reading, and in total since they entered Prison. */
public final class GainTracker {
	/** A shorter absence, such as a visit to the lobby or a lost connection, continues the same session. */
	static final long NEW_SESSION_MS = 10 * 60_000;
	/** The scoreboard may show zeros while the server loads the player, which must not count as a huge gain. */
	static final long SETTLE_MS = 5_000;

	private final RateTracker money = new RateTracker();
	private final Counter ranks = new Counter();
	private final Counter tokens = new Counter();
	private final Counter gems = new Counter();
	private double moneyTotal;
	private long lastTime = -1;
	private long arrivedAt;
	private Gains session = Gains.NONE;

	/** Returns what was gained since the previous reading. */
	public Gains sample(long now, PrisonSnapshot snapshot, double a) {
		long millis = now - lastTime;

		if (lastTime < 0 || millis < 0 || millis > RateTracker.MAX_GAP_MS) {
			if (millis > NEW_SESSION_MS) {
				session = Gains.NONE;
			}

			money.reset();
			moneyTotal = 0;
			ranks.reset();
			tokens.reset();
			gems.reset();
			arrivedAt = now;
			millis = 0;
		}

		lastTime = now;
		Gains gained = now - arrivedAt < SETTLE_MS ? new Gains(millis, 0, 0, 0, 0)
				: new Gains(millis, (int) ranks.sample((long) snapshot.rank()), moneyGain(now, snapshot, a), tokens.sample(snapshot.tokens()), gems.sample(snapshot.gems()));
		session = session.plus(gained);
		return gained;
	}

	private double moneyGain(long now, PrisonSnapshot snapshot, double a) {
		double before = moneyTotal;
		money.sample(now, snapshot, a, 0);
		moneyTotal = money.moneyTotal();
		return Math.rint(moneyTotal - before);
	}

	public Gains session() {
		return session;
	}

	/** Adds up the rises of a number that is shown in full. */
	private static final class Counter {
		private long base = -1;
		private boolean lower;

		long sample(@Nullable Long value) {
			if (value == null) {
				return 0;
			}

			if (base >= 0 && value >= base) {
				long gained = value - base;
				base = value;
				lower = false;
				return gained;
			}

			// A single lower reading may be a scoreboard that is half written. The second one means that the player spent some.
			if (base < 0 || lower) {
				base = value;
				lower = false;
			} else {
				lower = true;
			}

			return 0;
		}

		void reset() {
			base = -1;
			lower = false;
		}
	}
}
