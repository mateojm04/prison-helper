package io.github.mateojm04.prisonhelper.core;

/** Looks for the best rates, always over five minutes so that every record is measured the same way. */
public final class BestTracker {
	private static final long WINDOW_MS = SessionRecorder.DURATION_MS;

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
		tracker.sample(now, snapshot, a, WINDOW_MS);
		BestRates improved = best.improvedBy(tracker.moneyRecord(WINDOW_MS), tracker.tokensRecord(WINDOW_MS),
				tracker.gemsRecord(WINDOW_MS), snapshot.rank());
		boolean beaten = improved != best;
		best = improved;
		return beaten;
	}

	/** How much of the five minutes has been measured, in percent. It stays at 99 until there is a record. */
	public int progressPercent() {
		return (int) Math.min(99, tracker.moneyMeasuredMs() * 100 / WINDOW_MS);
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
