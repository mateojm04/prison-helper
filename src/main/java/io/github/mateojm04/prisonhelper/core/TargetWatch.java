package io.github.mateojm04.prisonhelper.core;

/** Notices the moment when the money is enough for the target rank. */
public final class TargetWatch {
	/** After an alert, the player has to be this far from the target again before another one. The scoreboard rounds the money. */
	private static final double AWAY = 0.1;

	private int target;
	private boolean ready;

	/** Returns whether the target has just come within reach. A target that already was when it was set does not count. */
	public boolean sample(int rank, double money, int newTarget, double a) {
		double total = newTarget <= rank ? 0 : RankMath.totalCost(rank, newTarget, a);
		boolean enough = money >= total;

		if (newTarget != target) {
			target = newTarget;
			ready = enough;
			return false;
		}

		if (ready) {
			ready = total - money <= total * AWAY;
			return false;
		}

		ready = enough;
		return ready && target > 0;
	}
}
