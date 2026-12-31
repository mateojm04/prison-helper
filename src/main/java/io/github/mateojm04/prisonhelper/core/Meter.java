package io.github.mateojm04.prisonhelper.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.OptionalDouble;

/** Average gain per minute over the most recent stretch of measured time. */
final class Meter {
	private static final long BUCKET_MS = 30_000;
	private static final int MIN_BUCKETS = 5;
	private static final double SPIKE_FACTOR = 1.5;
	/** A record needs a gain of this many times the rounding, which keeps the error below 10%. */
	private static final int MIN_STEPS = 10;
	/** The same for a record that could still wait for more data. */
	private static final int MIN_STEPS_EARLY = 20;
	/** The readings at each end of a record that are averaged. */
	private static final long END_MS = 10_000;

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

	/** Whether the number on screen moves in such big steps that the gain says little about the rate. */
	boolean tooRounded(double coarse) {
		double gained = 0;
		double resolution = 0;

		for (Gain gain : gains) {
			gained += gain.amount;
			resolution = Math.max(resolution, gain.resolution);
		}

		return resolution >= coarse && gained < resolution * MIN_STEPS;
	}

	/** Like {@link #perMinute} but leaves out short bursts that would inflate the sustained rate. */
	OptionalDouble perMinuteWithoutSpikes(long minimumMs) {
		OptionalDouble sustained = sustained(minimumMs);
		return sustained.isPresent() ? sustained : perMinute(minimumMs);
	}

	/**
	 * A rate that is safe to keep as a record: the one of the last {@code shortestMs}, or of a longer stretch, up to
	 * {@code longestMs}, when the number on screen is rounded too much to tell sooner. Empty when that is not enough
	 * either, or when most of the gain came in a few bursts.
	 */
	OptionalDouble record(long shortestMs, long longestMs) {
		for (long span = shortestMs; span <= longestMs && span <= measured; span += shortestMs) {
			OptionalDouble rate = latest(span, span < longestMs ? MIN_STEPS_EARLY : MIN_STEPS);

			if (rate.isPresent()) {
				return rate;
			}
		}

		return OptionalDouble.empty();
	}

	private OptionalDouble latest(long span, int minSteps) {
		ArrayDeque<Gain> recent = new ArrayDeque<>();
		long time = 0;
		double gained = 0;
		double resolution = 0;

		for (Iterator<Gain> newest = gains.descendingIterator(); time < span && newest.hasNext();) {
			Gain gain = newest.next();
			recent.addFirst(gain);
			time += gain.millis;
			gained += gain.amount;
			resolution = Math.max(resolution, gain.resolution);
		}

		if (gained < resolution * minSteps) {
			return OptionalDouble.empty();
		}

		List<Gain> steady = withoutSpikes(recent, time, Math.max(END_MS, span / 10));
		return steady.isEmpty() ? OptionalDouble.empty() : OptionalDouble.of(slope(steady) * 60_000);
	}

	/**
	 * Gain per millisecond between the average total of the first seconds and the one of the last seconds. The plain
	 * difference would be off by up to one step of the rounding, and a record always keeps the luckiest one.
	 */
	private static double slope(List<Gain> gains) {
		long end = 0;

		for (Gain gain : gains) {
			end += gain.millis;
		}

		Point first = new Point();
		Point last = new Point();
		long time = 0;
		double total = 0;

		for (Gain gain : gains) {
			time += gain.millis;
			total += gain.amount;

			if (time <= END_MS) {
				first.add(time, total, gain.millis);
			}

			if (time > end - END_MS) {
				last.add(time, total, gain.millis);
			}
		}

		// Readings too far apart to average the ends.
		if (first.weight == 0 || last.time() <= first.time()) {
			return total / end;
		}

		return (last.total() - first.total()) / (last.time() - first.time());
	}

	/** An average of several readings. */
	private static final class Point {
		private double times;
		private double totals;
		private long weight;

		void add(long time, double total, long millis) {
			times += (double) time * millis;
			totals += total * millis;
			weight += millis;
		}

		double time() {
			return times / weight;
		}

		double total() {
			return totals / weight;
		}
	}

	private OptionalDouble sustained(long minimumMs) {
		if (measured < minimumMs || measured < BUCKET_MS * MIN_BUCKETS) {
			return OptionalDouble.empty();
		}

		double kept = 0;
		long time = 0;

		for (Gain gain : withoutSpikes(gains, measured, BUCKET_MS)) {
			kept += gain.amount;
			time += gain.millis;
		}

		return time == 0 ? OptionalDouble.empty() : OptionalDouble.of(kept / time * 60_000);
	}

	/** Leaves out the parts that gained much more than usual, and an incomplete one at the end. Empty when the usual is nothing. */
	private static List<Gain> withoutSpikes(Collection<Gain> gains, long duration, long bucketMs) {
		int count = (int) (duration / bucketMs);
		double[] amounts = new double[count + 1];
		long[] millis = new long[count + 1];
		long elapsed = 0;

		for (Gain gain : gains) {
			int bucket = (int) (elapsed / bucketMs);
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
		List<Gain> kept = new ArrayList<>();

		if (limit <= 0) {
			return kept;
		}

		elapsed = 0;

		for (Gain gain : gains) {
			int bucket = (int) (elapsed / bucketMs);
			elapsed += gain.millis;

			if (bucket < count && rates[bucket] <= limit) {
				kept.add(gain);
			}
		}

		return kept;
	}
}
