package io.github.mateojm04.prisonhelper.core;

import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

/** Measures the rates for five minutes. Time without the Prison scoreboard on screen is not counted. */
public final class SessionRecorder {
	public static final long DURATION_MS = 5 * 60_000;
	private static final double SPIKE_RATIO = 1.05;

	private final RateTracker tracker = new RateTracker();
	private boolean active;
	private long elapsed;
	private long lastTime;

	public void start() {
		tracker.reset();
		active = true;
		elapsed = 0;
		lastTime = -1;
	}

	public void cancel() {
		active = false;
	}

	public boolean active() {
		return active;
	}

	public long elapsedMs() {
		return elapsed;
	}

	/** Returns the unnamed session once it is complete, and null until then. */
	public @Nullable Session sample(long now, PrisonSnapshot snapshot, double a) {
		if (!active) {
			return null;
		}

		if (lastTime >= 0 && now - lastTime <= RateTracker.MAX_GAP_MS) {
			elapsed += now - lastTime;
		}

		lastTime = now;
		tracker.sample(now, snapshot, a, DURATION_MS);

		if (elapsed < DURATION_MS) {
			return null;
		}

		active = false;
		OptionalDouble gems = tracker.gemsPerMinute();
		boolean spike = gems.isPresent() && tracker.gemsPerMinuteWithSpikes().orElse(0) > gems.getAsDouble() * SPIKE_RATIO;
		return new Session("", snapshot.rank(), orNull(tracker.moneyPerMinute()), orNull(tracker.tokensPerMinute()), orNull(gems), spike);
	}

	private static @Nullable Double orNull(OptionalDouble value) {
		return value.isPresent() ? value.getAsDouble() : null;
	}
}
