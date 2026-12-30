package io.github.mateojm04.prisonhelper.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TargetWatchTest {
	private static final double COST = RankMath.totalCost(10_250, 10_300, 180);

	private final TargetWatch watch = new TargetWatch();

	private boolean sample(double money) {
		return watch.sample(10_250, money, 10_300, 180);
	}

	@Test
	void alertsOnceWhenTheMoneyIsEnough() {
		assertFalse(sample(COST * 0.5));
		assertFalse(sample(COST * 0.99));
		assertTrue(sample(COST * 1.01));
		assertFalse(sample(COST * 1.02));
		// The rounding of the scoreboard does not repeat it, but spending the money does.
		assertFalse(sample(COST * 0.99));
		assertFalse(sample(COST * 1.01));
		assertFalse(sample(COST * 0.5));
		assertTrue(sample(COST * 1.01));
	}

	@Test
	void rankingUpTowardsTheTargetDoesNotRepeatIt() {
		sample(0);
		assertTrue(sample(COST));
		double left = COST - RankMath.totalCost(10_250, 10_299, 180);
		assertFalse(watch.sample(10_299, left, 10_300, 180));
		assertFalse(watch.sample(10_300, 0, 10_300, 180));
	}

	@Test
	void aTargetAlreadyWithinReachIsNotNews() {
		assertFalse(sample(COST * 2));
		assertFalse(sample(COST * 2));
	}

	@Test
	void doesNothingWithoutATarget() {
		assertFalse(watch.sample(10_250, 0, 0, 180));
		assertFalse(watch.sample(10_250, COST, 0, 180));
	}
}
