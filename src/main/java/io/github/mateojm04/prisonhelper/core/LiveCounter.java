package io.github.mateojm04.prisonhelper.core;

/** Adds up what the player earns from the moment it starts. Spending does not lower the totals. */
public final class LiveCounter {
	private final RateTracker tracker = new RateTracker();
	private long elapsed;
	private long lastTime = -1;
	/** Money is rounded on screen, so the counted total can wobble. This one never goes down. */
	private double money;

	public record Gains(long elapsedMs, double money, long tokens, long gems) {
	}

	public void sample(long now, PrisonSnapshot snapshot, double a) {
		if (lastTime >= 0 && now - lastTime <= RateTracker.MAX_GAP_MS) {
			elapsed += now - lastTime;
		}

		lastTime = now;
		// Only the totals matter here, so there is no need to remember a window.
		tracker.sample(now, snapshot, a, 0);
		money = Math.max(money, tracker.moneyTotal());
	}

	public Gains gains() {
		return new Gains(elapsed, money, tracker.tokensTotal(), tracker.gemsTotal());
	}

	public void reset() {
		tracker.reset();
		elapsed = 0;
		lastTime = -1;
		money = 0;
	}
}
