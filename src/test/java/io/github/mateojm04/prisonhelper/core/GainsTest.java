package io.github.mateojm04.prisonhelper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class GainsTest {
	private static final double A = RankMath.DEFAULT_A;
	private final GainTracker tracker = new GainTracker();

	private Gains sample(long second, int rank, double money, long tokens, long gems) {
		return tracker.sample(second * 1000, new PrisonSnapshot(rank, new Numbers.Amount(Math.round(money / 1e11) * 1e11, 1e11), null, tokens, gems), A);
	}

	@Test
	void addsUpTheSessionAndWhatRanksCost() {
		Gains total = Gains.NONE;
		double spent = 0;

		for (int s = 0; s <= 605; s++) {
			int rank = 10_250 + s / 60;
			spent = RankMath.totalCost(10_250, rank, A);
			total = total.plus(sample(s, rank, 13.5e12 + 45e9 * s - spent, 1000 + 10L * s, 50 + s / 10));
		}

		assertEquals(tracker.session(), total);
		assertEquals(605_000, total.millis());
		assertEquals(10, total.ranks());
		// The first five seconds only count as time.
		assertEquals(45e9 * 600, total.money(), 0.6e12);
		assertEquals(6000, total.tokens());
		assertEquals(60, total.gems());
	}

	@Test
	void loadingScoreboardIsNotAGain() {
		for (int s = 0; s < 3; s++) {
			sample(s, 1, 0, 0, 0);
		}

		for (int s = 3; s < 30; s++) {
			sample(s, 10_250, 27e12, 638_944_765, 7421);
		}

		assertEquals(new Gains(29_000, 0, 0, 0, 0), tracker.session());
	}

	@Test
	void spendingAndHalfWrittenReadingsAreNotGains() {
		long[] tokens = {1000, 1000, 1000, 1000, 1000, 1000, 5, 1100, 400, 400, 450};

		for (int s = 0; s < tokens.length; s++) {
			sample(s, s == 6 ? 10 : 10_250, 27e12, tokens[s], 7421);
		}

		assertEquals(150, tracker.session().tokens());
		assertEquals(0, tracker.session().ranks());
	}

	@Test
	void shortAbsencesContinueTheSession() {
		for (int s = 0; s <= 20; s++) {
			sample(s, 100, 1e12, s, 0);
		}

		long back = 20 + 300;

		for (int s = 0; s <= 20; s++) {
			sample(back + s, 200, 9e12, 5000 + s, 0);
		}

		assertEquals(new Gains(40_000, 0, 0, 30, 0), tracker.session());
		sample(back + 20 + 601, 200, 9e12, 5000, 0);
		assertEquals(Gains.NONE, tracker.session());
	}

	@Test
	void keepsTheLastDays() {
		LocalDate start = LocalDate.of(2026, 1, 1);
		History history = new History();

		for (int i = 0; i < 400; i++) {
			history.add(start.plusDays(i), new Gains(1, 1, 1, 1, i));
		}

		history.add(start.plusDays(399), new Gains(1, 1, 1, 1, 1));
		assertEquals(365, history.days().size());
		assertEquals(start.plusDays(35), history.first());
		assertEquals(new Gains(2, 2, 2, 2, 400), history.on(start.plusDays(399)));
		assertEquals(Gains.NONE, history.on(start));

		History read = History.of(history.days().toArray(History.Day[]::new));
		assertEquals(history.days(), read.days());
		assertNull(History.of(new History.Day[] {null, new History.Day("nope", Gains.NONE), new History.Day(null, null)}).first());
	}
}
