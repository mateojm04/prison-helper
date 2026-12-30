package io.github.mateojm04.prisonhelper.core;

/** Rank cost model: going from rank r to r+1 costs about a * r^2.3. */
public final class RankMath {
	public static final double DEFAULT_A = 180;
	private static final double B = 2.3;
	private static final double MAX_DEVIATION = 0.005;
	private static final int FORMULA_FROM = 100;
	private static final int FORMULA_MIN_LENGTH = 64;

	private RankMath() {
	}

	public static double cost(int rank, double a) {
		return a * Math.pow(rank, B);
	}

	/** Keeps the documented factor while it matches the cost on screen, and fits it to that cost when it does not. */
	public static double calibrate(int rank, double shownCost) {
		if (rank <= 0 || shownCost <= 0) {
			return DEFAULT_A;
		}

		double expected = cost(rank, DEFAULT_A);
		return Math.abs(shownCost - expected) / expected > MAX_DEVIATION ? shownCost / Math.pow(rank, B) : DEFAULT_A;
	}

	/** The factor that fits the cost shown on the scoreboard, or the documented one when there is none. */
	public static double factor(PrisonSnapshot snapshot) {
		return snapshot.nextCost() == null ? DEFAULT_A : calibrate(snapshot.rank(), snapshot.nextCost().value());
	}

	/** Cost of every rank from {@code from} up to {@code to}. */
	public static double totalCost(int from, int to, double a) {
		return a * powerSum(from, to, B);
	}

	/**
	 * Sum of r^exponent for every r from {@code from} up to {@code to}. Long stretches use the Euler-Maclaurin formula,
	 * because the panel needs this often and the target can be hundreds of thousands of ranks away.
	 */
	private static double powerSum(int from, int to, double exponent) {
		double total = 0;
		int rank = from;

		while (rank < to && (rank < FORMULA_FROM || to - rank <= FORMULA_MIN_LENGTH)) {
			total += Math.pow(rank++, exponent);
		}

		if (rank >= to) {
			return total;
		}

		double p = exponent + 1;
		return total + (Math.pow(to, p) - Math.pow(rank, p)) / p
				- (Math.pow(to, exponent) - Math.pow(rank, exponent)) / 2
				+ exponent / 12 * (Math.pow(to, exponent - 1) - Math.pow(rank, exponent - 1));
	}

	/**
	 * Minutes until the money pays for every rank up to {@code to}, buying them along the way, when the income grows
	 * like rank^growth.
	 */
	public static double minutes(int from, int to, double money, double a, double perMinute, double growth) {
		int start = reachable(from, money, a);

		if (start >= to) {
			return 0;
		}

		double left = money - totalCost(from, start, a);
		double scale = Math.pow(from, growth) / perMinute;
		return scale * (a * powerSum(start, to, B - growth) - left / Math.pow(start, growth));
	}

	/** Highest rank that the money can buy. */
	public static int reachable(int from, double money, double a) {
		if (from <= 0) {
			return from;
		}

		double p = B + 1;
		int rank = Math.max(from, (int) Math.pow(Math.pow(from, p) + p * money / a, 1 / p));
		double spent = totalCost(from, rank, a);

		while (rank > from && spent > money) {
			spent -= cost(--rank, a);
		}

		while (spent + cost(rank, a) <= money) {
			spent += cost(rank++, a);
		}

		return rank;
	}
}
