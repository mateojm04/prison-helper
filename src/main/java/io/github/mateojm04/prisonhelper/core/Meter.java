package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.OptionalDouble;

/** Average gain per minute over the most recent stretch of measured time. */
final class Meter {
	private static final long BUCKET_MS = 30_000;
	private static final int MIN_BUCKETS = 5;
	private static final double SPIKE_FACTOR = 1.5;

	private record Gain(long millis, double amount) {
	}

	private final ArrayDeque<Gain> gains = new ArrayDeque<>();
	private long measured;

	void add(long millis, double amount, long windowMs) {
		gains.addLast(new Gain(millis, amount));
		measured += millis;

		while (gains.size() > 1 && measured - gains.getFirst().millis >= windowMs) {
			measured -= gains.removeFirst().millis;
		}
	}

	void clear() {
		gains.clear();
		measured = 0;
	}

	OptionalDouble perMinute(long minimumMs) {
		if (measured < minimumMs) {
			return OptionalDouble.empty();
		}

		double total = 0;

		for (Gain gain : gains) {
			total += gain.amount;
		}

		return OptionalDouble.of(Math.max(0, total) / measured * 60_000);
	}

	/** Like {@link #perMinute} but leaves out short bursts that would inflate the sustained rate. */
	OptionalDouble perMinuteWithoutSpikes(long minimumMs) {
		int count = (int) (measured / BUCKET_MS);

		if (measured < minimumMs || count < MIN_BUCKETS) {
			return perMinute(minimumMs);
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
			return perMinute(minimumMs);
		}

		double total = 0;
		long time = 0;

		for (int i = 0; i < count; i++) {
			if (rates[i] <= limit) {
				total += amounts[i];
				time += millis[i];
			}
		}

		return OptionalDouble.of(total / time * 60_000);
	}
}
