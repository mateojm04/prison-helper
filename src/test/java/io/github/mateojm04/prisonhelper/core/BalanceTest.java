package io.github.mateojm04.prisonhelper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BalanceTest {
	private static final String REAL = "§a§lMONEY >> §fYou have §a$1,033,120,198,786,212.10§f!";

	private static PrisonSnapshot shown(int rank, double money) {
		return new PrisonSnapshot(rank, new Numbers.Amount(money, money < 1e15 ? 1e11 : 1e14), null, 5L, 5L);
	}

	private static String answer(double money) {
		return String.format(java.util.Locale.ROOT, "MONEY >> You have $%,.2f!", money);
	}

	@Test
	void readsTheAnswerToBal() {
		Balance balance = new Balance();
		PrisonSnapshot snapshot = shown(10250, 1e15);
		assertEquals(1e15, balance.correct(snapshot, 180).money().value());
		assertTrue(balance.read(REAL, 0, snapshot, 180));
		assertEquals(1_033_120_198_786_212.10, balance.correct(snapshot, 180).money().value(), 1);
		assertFalse(balance.read("[100] Player: MONEY >> You have $5!", 0, snapshot, 180));
		assertFalse(balance.read("MONEY >> You received $5!", 0, snapshot, 180));
		assertEquals(1_033_120_198_786_212.10, balance.correct(snapshot, 180).money().value(), 1);
	}

	@Test
	void followsRankUpsAndTheScoreboard() {
		Balance balance = new Balance();
		balance.read(REAL, 0, shown(10250, 1e15), 180);
		assertEquals(1_033_120_198_786_212.10 - RankMath.totalCost(10250, 10300, 180), balance.correct(shown(10300, 1e15), 180).money().value(), 1);
		// The scoreboard has moved on since then.
		assertEquals(1.15e15, balance.correct(shown(10250, 1.2e15), 180).money().value(), 1);
		assertEquals(500.1e12, balance.correct(shown(10250, 500e12), 180).money().value(), 1);
		// Another season.
		balance.sample(1000, shown(5, 1000));
		assertEquals(1e15, balance.correct(shown(10250, 1e15), 180).money().value());
	}

	@Test
	void measuresBetweenTwoAnswers() {
		Balance balance = new Balance();
		PrisonSnapshot snapshot = shown(10250, 1e15);

		for (int s = 0; s <= 120; s++) {
			balance.sample(s * 1000L, snapshot);

			if (s == 0 || s == 10) {
				balance.read(answer(1.01e15 + 4.24e12 * s / 60), s * 1000L, snapshot, 180);
				assertTrue(balance.perMinute().isEmpty());
			}
		}

		// Ten ranks bought in between are not a loss.
		balance.read(answer(1.01e15 + 4.24e12 * 2 - RankMath.totalCost(10250, 10260, 180)), 120_000, shown(10260, 1e15), 180);
		assertEquals(4.24e12, balance.perMinute().getAsDouble(), 1e6);
		// Spending keeps the last rate.
		balance.read(answer(0.99e15), 180_000, shown(10260, 1e15), 180);
		assertEquals(4.24e12, balance.perMinute().getAsDouble(), 1e6);
		// After some time out of Prison, two new answers are needed.
		balance.sample(900_000, shown(10260, 1e15));
		assertFalse(balance.measuring());
		balance.restart();
		assertTrue(balance.perMinute().isEmpty());
	}

	@Test
	void roundedMoneyGivesNoRate() {
		RateTracker tracker = new RateTracker();
		SessionRecorder recorder = new SessionRecorder();
		recorder.start();
		Session session = null;

		for (int s = 0; s <= 1800; s++) {
			PrisonSnapshot snapshot = shown(10250, Math.rint((1e15 + 4.24e12 * s / 60) / 1e14) * 1e14);
			tracker.sample(s * 1000L, snapshot, 180, 300_000);
			assertTrue(tracker.moneyTooRounded() && tracker.moneyPerMinute().isEmpty(), "second " + s);
			Session done = recorder.sample(s * 1000L, snapshot, 180);
			session = done == null ? session : done;
		}

		assertNull(session.money());

		// Back below 1Qa, the scoreboard is enough again.
		for (int s = 1801; s <= 2400; s++) {
			tracker.sample(s * 1000L, shown(10250, Math.rint((500e12 + 4.24e12 * (s - 1800) / 60) / 1e11) * 1e11), 180, 300_000);
		}

		assertEquals(4.24e12, tracker.moneyPerMinute().getAsDouble(), 0.05e12);
	}
}
