package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayDeque;
import java.util.OptionalDouble;

/** The rates of the last few seconds, for readings taken as soon as the scoreboard changes. */
public final class LiveRates {
	private final RateTracker tracker = new RateTracker();
	private final Steps money = new Steps();
	private final Steps tokens = new Steps();
	private final Steps gems = new Steps();
	private long lastTime = -1;

	public void sample(long now, PrisonSnapshot snapshot, double a) {
		if (lastTime >= 0 && now - lastTime > RateTracker.MAX_GAP_MS) {
			clearSteps();
		}

		lastTime = now;
		// Only the totals matter here, so there is no need to remember a window.
		tracker.sample(now, snapshot, a, 0);
		money.update(now, tracker.moneyTotal());
		tokens.update(now, tracker.tokensTotal());
		gems.update(now, tracker.gemsTotal());
	}

	public OptionalDouble moneyPerMinute() {
		return money.perMinute(lastTime);
	}

	public OptionalDouble tokensPerMinute() {
		return tokens.perMinute(lastTime);
	}

	public OptionalDouble gemsPerMinute() {
		return gems.perMinute(lastTime);
	}

	public void reset() {
		tracker.reset();
		clearSteps();
		lastTime = -1;
	}

	private void clearSteps() {
		money.clear();
		tokens.clear();
		gems.clear();
	}

	/**
	 * The scoreboard goes up in steps, because the server rounds the money and does not refresh all the time. Measuring
	 * from one step to another gives a good rate within seconds, which the plain difference in a fixed time would not.
	 */
	private static final class Steps {
		private static final long WINDOW_MS = 10_000;
		private static final long IDLE_MS = 60_000;
		private static final int MISSING_STEPS = 5;

		private record Step(long time, double total) {
		}

		private final ArrayDeque<Step> steps = new ArrayDeque<>();
		private double highest = -1;
		private boolean idle;

		void update(long now, double total) {
			if (highest < 0) {
				highest = total;
			} else if (total > highest) {
				highest = total;
				idle = false;
				steps.addLast(new Step(now, total));
			}

			// Slow steps can be further apart than the window, so the last two always stay.
			while (steps.size() > 2 && steps.getFirst().time < now - WINDOW_MS) {
				steps.removeFirst();
			}

			if (!steps.isEmpty() && now - steps.getLast().time > idleLimit()) {
				idle = steps.size() > 1;
				steps.clear();
			}
		}

		/** Several missing steps in a row mean that the income stopped. */
		private long idleLimit() {
			if (steps.size() < 2) {
				return IDLE_MS;
			}

			long usual = (steps.getLast().time - steps.getFirst().time) / (steps.size() - 1);
			return Math.clamp(usual * MISSING_STEPS, WINDOW_MS, IDLE_MS);
		}

		OptionalDouble perMinute(long now) {
			if (steps.size() < 2) {
				return idle ? OptionalDouble.of(0) : OptionalDouble.empty();
			}

			Step first = steps.getFirst();
			Step last = steps.getLast();
			double gained = last.total - first.total;
			double usualStep = gained / (steps.size() - 1);
			// When the next step takes longer than usual, the income has dropped at least this much.
			double limit = (gained + usualStep) / (now - first.time);
			return OptionalDouble.of(Math.min(gained / (last.time - first.time), limit) * 60_000);
		}

		void clear() {
			steps.clear();
			highest = -1;
			idle = false;
		}
	}
}
