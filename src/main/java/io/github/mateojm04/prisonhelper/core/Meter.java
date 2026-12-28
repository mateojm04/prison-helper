package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.OptionalDouble;

/** Average gain per minute over the most recent stretch of measured time. */
final class Meter {
	private static final long BUCKET_MS = 30_000;
	private static final int MIN_BUCKETS = 5;
	private static final double SPIKE_FACTOR = 1.5;
	/** A record needs a gain of this many times the rounding, which keeps the error below 10%. */
	private static final int MIN_STEPS = 10;

	private record Gain(long millis, double amount, double resolution) {
	}

	private final ArrayDeque<Gain> gains = new ArrayDeque<>();
	private long measured;
	private double total;

	/** The real gain can be up to {@code resolution} away from the amount. */
	void add(long millis, double amount, double resolution, long windowMs) {
		gains.addLast(new Gain(millis, amount, resolution));
		measured += millis;
		total += amount;

		while (gains.size() > 1 && measured - gains.getFirst().millis >= windowMs) {
			measured -= gains.removeFirst().millis;
		}
	}

	void clear() {
		gains.clear();
		measured = 0;
		total = 0;
	}

	/** Everything gained since the start, also what is older than the window. */
	double total() {
		return total;
	}

	int count() {
		return gains.size();
	}

	long measuredMs() {
		return measured;
	}

	OptionalDouble perMinute(long minimumMs) {
		if (measured < minimumMs) {
			return OptionalDouble.empty();
		}

		double gained = 0;

		for (Gain gain : gains) {
			gained += gain.amount;
		}

		return OptionalDouble.of(Math.max(0, gained) / measured * 60_000);
	}

	/** Like {@link #perMinute} but leaves out short bursts that would inflate the sustained rate. */
	OptionalDouble perMinuteWithoutSpikes(long minimumMs) {
		OptionalDouble sustained = sustained(minimumMs);
		return sustained.isPresent() ? sustained : perMinute(minimumMs);
	}

	/**
	 * A rate that is safe to keep as a record. Empty when most of the gain came in a few bursts, or when the number on
	 * screen is rounded too much to tell.
	 */
	OptionalDouble record(long minimumMs) {
		double gained = 0;
		double resolution = 0;

		for (Gain gain : gains) {
			gained += gain.amount;
			resolution = Math.max(resolution, gain.resolution);
		}

		return gained < resolution * MIN_STEPS ? OptionalDouble.empty() : sustained(minimumMs);
	}

	private OptionalDouble sustained(long minimumMs) {
		int count = (int) (measured / BUCKET_MS);

		if (measured < minimumMs || count < MIN_BUCKETS) {
			return OptionalDouble.empty();
		}

		double[] amounts = new double[count + 1];
		long[] millis = new long[count + 1];
		long elapsed = 0;

		for (Gain gain : gains) {
			int bucket = (int) (elapsed / BUCKET_MS);
			amounts[bucket] += gain.amount;
			millis[bucket] += gain.millis;
			elapsed += gain.millis;
		}

		double[] rates = new double[count];

		for (int i = 0; i < count; i++) {
			rates[i] = millis[i] == 0 ? 0 : amounts[i] / millis[i];
		}

		double[] sorted = rates.clone();
		Arrays.sort(sorted);
		double limit = sorted[count / 2] * SPIKE_FACTOR;

		if (limit <= 0) {
			return OptionalDouble.empty();
		}

		double kept = 0;
		long time = 0;

		for (int i = 0; i < count; i++) {
			if (rates[i] <= limit) {
				kept += amounts[i];
				time += millis[i];
			}
		}

		return OptionalDouble.of(kept / time * 60_000);
	}
}
