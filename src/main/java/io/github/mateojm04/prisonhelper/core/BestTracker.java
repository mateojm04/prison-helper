package io.github.mateojm04.prisonhelper.core;

/**
 * Looks for the best minute. Longer stretches would hide it behind the pauses and slow moments around it. Only when the
 * scoreboard is rounded too much for one minute does it need more, up to five.
 */
public final class BestTracker {
	private static final long RECORD_MS = 60_000;
	private static final long LONGEST_MS = 5 * RECORD_MS;

	private final RateTracker tracker = new RateTracker();
	private BestRates best;

	public BestTracker(BestRates best) {
		this.best = best;
	}

	public BestRates best() {
		return best;
	}

	/** Returns whether a record was beaten. */
	public boolean sample(long now, PrisonSnapshot snapshot, double a) {
		tracker.sample(now, snapshot, a, LONGEST_MS);
		BestRates improved = best.improvedBy(tracker.moneyRecord(RECORD_MS, LONGEST_MS), tracker.tokensRecord(RECORD_MS, LONGEST_MS),
				tracker.gemsRecord(RECORD_MS, LONGEST_MS), snapshot.rank());
		boolean beaten = improved != best;
		best = improved;
		return beaten;
	}

	/** How much of the first minute has been measured, in percent. It stays at 99 until there is a record. */
	public int progressPercent() {
		return (int) Math.min(99, tracker.moneyMeasuredMs() * 100 / RECORD_MS);
	}

	/** Starts measuring again and keeps the records. */
	public void restart() {
		tracker.reset();
	}

	/** Forgets the records too. */
	public void clear() {
		restart();
		best = BestRates.NONE;
	}
}
