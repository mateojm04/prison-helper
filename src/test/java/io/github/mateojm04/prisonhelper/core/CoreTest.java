package io.github.mateojm04.prisonhelper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class CoreTest {
	private static final long WINDOW = 5 * 60_000;

	@Test
	void costsMatchTheObservedOnes() {
		assertEquals(136.2e9, RankMath.cost(7250, 180), 0.06e9);
		assertEquals(171e9, RankMath.cost(8004, 180), 0.06e9);
		assertEquals(210.8e9, RankMath.cost(8767, 180), 0.06e9);
		assertEquals(211.4e9, RankMath.cost(8779, 180), 0.06e9);
		assertEquals(302e9, RankMath.cost(10250, 180), 0.06e9);
	}

	/** The document rounds these totals with a closed formula, which is up to 0.02% above the exact sum. */
	@Test
	void blocksMatchTheDocument() {
		assertEquals(377.86e12, RankMath.totalCost(8767, 10250, 180), 0.05e12);
		assertEquals(246.13e12, RankMath.totalCost(10250, 11000, 180), 0.05e12);
		double anchored = 302e9 / Math.pow(10250, 2.3);
		assertEquals(246.17e12, RankMath.totalCost(10250, 11000, anchored), 0.05e12);
	}

	@Test
	void reachableIsTheExactInverse() {
		double cost = RankMath.totalCost(8767, 10250, 180);
		assertEquals(10250, RankMath.reachable(8767, cost + 1, 180));
		assertEquals(10249, RankMath.reachable(8767, cost - 1e6, 180));
		assertEquals(8767, RankMath.reachable(8767, 0, 180));
	}

	@Test
	void calibratesOnlyWhenTheModelIsOff() {
		assertEquals(180, RankMath.calibrate(10250, 302e9));
		assertEquals(198, RankMath.calibrate(10250, 1.1 * RankMath.cost(10250, 180)), 1e-6);
	}

	@Test
	void parsesTheDocumentedFormat() {
		PrisonSnapshot s = ScoreboardParser.parse(List.of("Rank: [100]", "Prison Rank: 8,767 (100.0%)", "Money: 13.5T / 302B",
				"Tokens: 638,944,765", "Gems: 7,421", "AutoMiner Minutes: 1440", "RankPoints: 43,900", "Gang EXP: 142462"));
		assertNotNull(s);
		assertEquals(8767, s.rank());
		assertEquals(13.5e12, s.money().value(), 1);
		assertEquals(0.1e12, s.money().resolution(), 1);
		assertEquals(302e9, s.nextCost().value(), 1);
		assertEquals(638_944_765L, s.tokens());
		assertEquals(7421L, s.gems());
	}

	/** Copied from the server, which puts invisible codes in the middle of words and numbers. */
	@Test
	void parsesTheRealScoreboard() {
		PrisonSnapshot s = ScoreboardParser.parse(List.of("+-----------§r§c§r----------+", "Rank: [100§r§b§r] ", "§r§a§r",
				"RankPoints: §r§9§r4,594,100", "§r§8§r", "Prison Rank: §r§7§r10,250 (100.0%)", "Money: 38.9T§r§6§r / 302B", "§r§5§r",
				"Tokens: 1,07§r§4§r3,788,630", "Gems: 9,478 §r§3§r⛂", "AutoMiner Minu§r§2§rtes: 1439", "Gang EXP: 10§r§1§r4823980",
				"+-----------§r§0§r----------+"));
		assertNotNull(s);
		assertEquals(10250, s.rank());
		assertEquals(38.9e12, s.money().value(), 1);
		assertEquals(302e9, s.nextCost().value(), 1);
		assertEquals(1_073_788_630L, s.tokens());
		assertEquals(9478L, s.gems());
		assertEquals(10377, RankMath.reachable(s.rank(), s.money().value(), 180));
	}

	@Test
	void parsesDecoratedAndSplitLines() {
		PrisonSnapshot s = ScoreboardParser.parse(List.of("§6§l| §fᴘʀɪꜱᴏɴ ʀᴀɴᴋ", " §e10,250 §7(4.5%)", "§a▪ ᴍᴏɴᴇʏ§7: §a27T§8/§c302B", "ᴛᴏᴋᴇɴꜱ » 5", "ɢᴇᴍꜱ » 9"));
		assertNotNull(s);
		assertEquals(10250, s.rank());
		assertEquals(27e12, s.money().value(), 1);
		assertEquals(302e9, s.nextCost().value(), 1);
		assertEquals(5L, s.tokens());
		assertEquals(9L, s.gems());
	}

	@Test
	void ignoresOtherScoreboards() {
		assertNull(ScoreboardParser.parse(List.of("Rank: Member", "Money: 500", "Tokens: 3")));
	}

	@Test
	void formats() {
		assertEquals("23,489", Numbers.format(23489.2));
		assertEquals("88.46M", Numbers.format(88_463_353));
		assertEquals("5.31B", Numbers.format(5_307_801_168d));
		assertEquals("162.00T", Numbers.format(162e12));
		assertEquals("1.00B", Numbers.format(999_999_999));
		assertEquals("1 h 31 min", Numbers.duration(90.2));
		assertEquals("2 d 1 h", Numbers.duration(49 * 60));
	}

	/** Money as the scoreboard rounds it. */
	private static Numbers.Amount shown(double money) {
		double unit = money >= 1e12 ? 1e12 : 1e9;
		return new Numbers.Amount(Math.round(money / unit * 10) / 10d * unit, unit / 10);
	}

	private static PrisonSnapshot at(int rank, double money, long tokens, long gems) {
		return new PrisonSnapshot(rank, shown(money), null, tokens, gems);
	}

	@Test
	void measuresTheDocumentedSession() {
		RateTracker tracker = new RateTracker();

		for (int s = 0; s <= 300; s++) {
			tracker.sample(s * 1000L, at(10250, 13.5e12 + 13.5e12 * s / 300, 196_628_001L + 442_316_764L * s / 300, 5432 + 1989L * s / 300), 180, WINDOW);
		}

		assertEquals(2.70e12, tracker.moneyPerMinute().getAsDouble(), 0.03e12);
		assertEquals(88_463_353, tracker.tokensPerMinute().getAsDouble(), 10);
		assertEquals(397.8, tracker.gemsPerMinute().getAsDouble(), 1);
	}

	@Test
	void waitsBeforeShowingARate() {
		RateTracker tracker = new RateTracker();

		for (int s = 0; s < 30; s++) {
			tracker.sample(s * 1000L, at(10250, 1e12, 1, 1), 180, WINDOW);
		}

		assertTrue(tracker.moneyPerMinute().isEmpty());
		assertTrue(tracker.tokensPerMinute().isEmpty());
	}

	@Test
	void buyingRanksDoesNotLowerIncome() {
		// Money and rank are updated two seconds apart, in either order.
		for (int lag : new int[] {-2, 0, 2}) {
			RateTracker tracker = new RateTracker();

			for (int s = 0; s <= 300; s++) {
				int bought = s >= 100 ? 40 : 0;
				int shownRank = 10250 + (s >= 100 + lag ? 40 : 0);
				double money = 20e12 + 2.7e12 * s / 60 - RankMath.totalCost(10250, 10250 + bought, 180);
				tracker.sample(s * 1000L, at(shownRank, money, 0, 0), 180, WINDOW);
			}

			assertEquals(2.7e12, tracker.moneyPerMinute().getAsDouble(), 0.06e12, "lag " + lag);
		}
	}

	@Test
	void continuousRankUpsKeepTheRate() {
		RateTracker tracker = new RateTracker();
		int rank = 10250;
		double money = 0;

		for (int s = 0; s <= 600; s++) {
			money += 2.7e12 / 60;

			while (money >= RankMath.cost(rank, 180)) {
				money -= RankMath.cost(rank++, 180);
			}

			tracker.sample(s * 1000L, at(rank, money, 0, 0), 180, WINDOW);
		}

		assertEquals(2.7e12, tracker.moneyPerMinute().getAsDouble(), 0.1e12);
	}

	@Test
	void otherSpendingIsIgnored() {
		RateTracker tracker = new RateTracker();

		for (int s = 0; s <= 300; s++) {
			double money = 50e12 + 2.7e12 * s / 60 - (s >= 150 ? 30e12 : 0);
			long tokens = 1_000_000L * s + (s >= 150 ? 0 : 900_000_000L);
			long gems = 7L * s + (s >= 150 ? 0 : 5000);
			tracker.sample(s * 1000L, at(10250, money, tokens, gems), 180, WINDOW);
		}

		assertEquals(2.7e12, tracker.moneyPerMinute().getAsDouble(), 0.06e12);
		assertEquals(60_000_000, tracker.tokensPerMinute().getAsDouble(), 1);
		assertEquals(420, tracker.gemsPerMinute().getAsDouble(), 0.01);
	}

	@Test
	void gemSpikesAreLeftOut() {
		RateTracker tracker = new RateTracker();

		for (int s = 0; s <= 300; s++) {
			tracker.sample(s * 1000L, at(8767, 1e12, 0, 55_343 + 1952L * s / 300 + (s >= 130 ? 1700 : 0)), 180, WINDOW);
		}

		assertEquals(390.4, tracker.gemsPerMinute().getAsDouble(), 5);
	}

	@Test
	void timeAwayIsNotCounted() {
		RateTracker tracker = new RateTracker();

		for (int s = 0; s <= 100; s++) {
			long pause = s > 50 ? 600_000 : 0;
			tracker.sample(s * 1000L + pause, at(10250, 1e12, 1000L * s, 0), 180, WINDOW);
		}

		assertEquals(60_000, tracker.tokensPerMinute().getAsDouble(), 1);
	}

	@Test
	void farTargetsMatchTheExactSum() {
		for (int[] range : new int[][] {{1, 2}, {1, 5000}, {99, 163}, {99, 300}, {7250, 7400}, {10250, 100_000}, {10250, 1_000_000}}) {
			double exact = 0;

			for (int rank = range[0]; rank < range[1]; rank++) {
				exact += RankMath.cost(rank, 180);
			}

			assertEquals(1, RankMath.totalCost(range[0], range[1], 180) / exact, 1e-9, range[0] + " to " + range[1]);
		}

		assertEquals(0, RankMath.totalCost(200, 100, 180));
	}

	@Test
	void timeLeftWithGrowingIncome() {
		double perMinute = 2.04e12;
		double money = 13.5e12;
		double constant = (RankMath.totalCost(8767, 10250, 180) - money) / perMinute;
		assertEquals(constant, RankMath.minutes(8767, 10250, money, 180, perMinute, 0), 1e-6);
		assertEquals(0, RankMath.minutes(8767, 8800, 1e15, 180, perMinute, 2));

		// Earn and buy rank by rank.
		double growth = 1.79;
		double left = money;
		double minutes = 0;

		for (int rank = 8767; rank < 10250; rank++) {
			double cost = RankMath.cost(rank, 180);

			if (left < cost) {
				minutes += (cost - left) / (perMinute * Math.pow(rank / 8767d, growth));
				left = cost;
			}

			left -= cost;
		}

		assertEquals(minutes, RankMath.minutes(8767, 10250, money, 180, perMinute, growth), 0.05);
		assertTrue(minutes < constant);
	}

	@Test
	void incomeGrowthNeedsDifferentRanks() {
		Session low = new Session("", 8767, 2.04e12, 1d, 1d, false);
		Session high = new Session("", 10250, 2.70e12, 1d, 1d, false);
		assertEquals(1.79, Session.incomeGrowth(List.of(low, high)).getAsDouble(), 0.01);
		assertTrue(Session.incomeGrowth(List.of()).isEmpty());
		assertTrue(Session.incomeGrowth(List.of(low)).isEmpty());
		assertTrue(Session.incomeGrowth(List.of(low, new Session("", 8800, 9e12, 1d, 1d, false))).isEmpty());
		assertTrue(Session.incomeGrowth(List.of(low, new Session("", 10250, 1e12, 1d, 1d, false))).isEmpty());
		assertTrue(Session.incomeGrowth(List.of(low, new Session("", 10250, null, 1d, 1d, false))).isEmpty());
	}

	@Test
	void gemSpikesAreLeftOutOfShortAverages() {
		for (int minutes : new int[] {1, 2}) {
			RateTracker tracker = new RateTracker();

			for (int s = 0; s <= 400; s++) {
				tracker.sample(s * 1000L, at(8767, 1e12, 0, 55_343 + 1952L * s / 300 + (s >= 380 ? 1700 : 0)), 180, minutes * 60_000L);
			}

			assertEquals(390.4, tracker.gemsPerMinute().getAsDouble(), 5);
		}
	}

	private static Session record(int spikeAt, int pauseAt) {
		SessionRecorder recorder = new SessionRecorder();
		assertNull(recorder.sample(0, at(10250, 1, 1, 1), 180));
		recorder.start();

		for (int s = 0; s < 1000; s++) {
			long pause = s >= pauseAt ? 600_000 : 0;
			Session session = recorder.sample(s * 1000L + pause,
					at(10250, 13.5e12 + 13.5e12 * s / 300, 442_316_764L * s / 300, 1989L * s / 300 + (s >= spikeAt ? 1700 : 0)), 180);

			if (session != null) {
				assertEquals(pauseAt < 300 ? 301 : 300, s);
				assertTrue(!recorder.active());
				return session;
			}
		}

		throw new AssertionError("never finished");
	}

	@Test
	void recordsTheDocumentedSession() {
		for (Session session : List.of(record(9999, 9999), record(9999, 100))) {
			assertEquals(10250, session.rank());
			assertEquals(2.70e12, session.money(), 0.03e12);
			assertEquals(88_463_353, session.tokens(), 10);
			assertEquals(397.8, session.gems(), 1);
			assertTrue(!session.gemSpike());
		}

		Session spike = record(150, 9999);
		assertEquals(397.8, spike.gems(), 5);
		assertTrue(spike.gemSpike());
	}

	@Test
	void comparesRates() {
		assertEquals(32.35, Session.change(2.04e12, 2.70e12).getAsDouble(), 0.01);
		assertTrue(Session.change(null, 1d).isEmpty());
		assertTrue(Session.change(0d, 1d).isEmpty());
		assertEquals("3:05", Numbers.clock(185_900));
	}

	/** Twenty readings per second with an income that starts at 2.7T and doubles after a minute. */
	@Test
	void liveRatesFollowTheIncome() {
		LiveRates live = new LiveRates();
		double earned = 0;

		for (int tick = 0; tick <= 3400; tick++) {
			double perMinute = tick <= 1200 ? 2.7e12 : tick <= 2400 ? 5.4e12 : 0;
			earned += perMinute / 1200;
			live.sample(tick * 50L, at(10250, 13.5e12 + earned, (long) (earned / 1e6), (long) (earned / 1e10)), 180);

			if (tick == 20) {
				assertTrue(live.moneyPerMinute().isEmpty());
			}

			// Ready after a few seconds, and settled ten seconds after the change.
			if (tick >= 140 && tick <= 1200 || tick >= 1420 && tick <= 2400) {
				assertEquals(perMinute, live.moneyPerMinute().getAsDouble(), perMinute * 0.05, "money at tick " + tick);
				assertEquals(perMinute / 1e6, live.tokensPerMinute().getAsDouble(), perMinute / 1e6 * 0.05, "tokens at tick " + tick);
				assertEquals(perMinute / 1e10, live.gemsPerMinute().getAsDouble(), perMinute / 1e10 * 0.05, "gems at tick " + tick);
			}

			// The first seconds of the higher income already show.
			if (tick == 1260) {
				assertTrue(live.moneyPerMinute().getAsDouble() > 3.1e12);
			}

			if (tick == 2700) {
				assertTrue(live.moneyPerMinute().getAsDouble() < 2.7e12);
			}
		}

		assertEquals(0, live.moneyPerMinute().getAsDouble());
		live.reset();
		assertTrue(live.moneyPerMinute().isEmpty());
	}

	/** Mines, stops for a while and mines again. The income behind the time left must not notice the pause. */
	@Test
	void pausesDoNotChangeTheActiveIncome() {
		for (int pause : new int[] {8, 30, 300, 1800}) {
			LiveRates live = new LiveRates();
			double earned = 0;

			for (int tick = 0; tick <= (240 + pause) * 20; tick++) {
				boolean mining = tick < 2400 || tick >= 2400 + pause * 20;
				earned += mining ? 2.7e12 / 1200 : 0;
				live.sample(tick * 50L, at(10250, 13.5e12 + earned, 0, 0), 180);

				if (tick > 400) {
					assertEquals(2.7e12, live.activeMoneyPerMinute().getAsDouble(), 0.1e12, "pause " + pause + " at tick " + tick);
				}
			}
		}
	}

	@Test
	void activeIncomeFollowsRealChanges() {
		for (double factor : new double[] {0.1, 0.25, 4}) {
			LiveRates live = new LiveRates();
			double earned = 0;

			for (int tick = 0; tick <= 6000; tick++) {
				earned += 2.7e12 / 1200 * (tick < 2400 ? 1 : factor);
				live.sample(tick * 50L, at(10250, 13.5e12 + earned, 0, 0), 180);
			}

			assertEquals(2.7e12 * factor, live.activeMoneyPerMinute().getAsDouble(), 2.7e11 * factor, "factor " + factor);
		}
	}

	@Test
	void timeAwayDoesNotChangeTheActiveIncome() {
		LiveRates live = new LiveRates();

		for (int tick = 0; tick <= 4800; tick++) {
			live.sample(tick * 50L + (tick > 2400 ? 600_000 : 0), at(10250, 13.5e12 + 2.7e12 * tick / 1200, 0, 0), 180);

			if (tick > 400) {
				assertEquals(2.7e12, live.activeMoneyPerMinute().getAsDouble(), 0.1e12);
			}
		}
	}

	@Test
	void liveRatesSurviveRankUpsAndSpending() {
		LiveRates live = new LiveRates();
		int rank = 10250;
		double money = 0;
		double worst = 0;

		for (int tick = 0; tick <= 6000; tick++) {
			money += 2.7e12 / 1200;

			while (money >= RankMath.cost(rank, 180)) {
				money -= RankMath.cost(rank++, 180);
			}

			long tokens = 1000L * tick + (tick >= 3000 ? 0 : 9_000_000);
			live.sample(tick * 50L, at(rank, money, tokens, 0), 180);

			if (tick > 600) {
				assertEquals(2.7e12, live.activeMoneyPerMinute().getAsDouble(), 0.27e12);
				worst = Math.max(worst, Math.abs(live.moneyPerMinute().getAsDouble() / 2.7e12 - 1));
				assertEquals(1_200_000, live.tokensPerMinute().getAsDouble(), 12_000);
			}
		}

		assertTrue(worst < 0.35, "error " + worst);
	}

	/** Earns at the given rate per minute for some seconds, continuing from the last call. */
	private static final class Miner {
		private final BestTracker tracker;
		private long second;
		private double earned;

		Miner(BestTracker tracker) {
			this.tracker = tracker;
		}

		void mine(int seconds, double perMinute, int rank, double start) {
			for (int i = 0; i < seconds; i++) {
				earned += perMinute / 60;
				tracker.sample(second++ * 1000, at(rank, start + earned, (long) (earned / 1e6), (long) (earned / 1e10)), 180);
			}
		}
	}

	@Test
	void keepsTheBestRate() {
		BestTracker tracker = new BestTracker(BestRates.NONE);
		Miner miner = new Miner(tracker);
		miner.mine(58, 2e12, 9000, 13.5e12);
		assertEquals(BestRates.NONE, tracker.best());
		assertEquals(95, tracker.progressPercent());
		miner.mine(60, 2e12, 9000, 13.5e12);
		assertEquals(2e12, tracker.best().money().perMinute(), 0.05e12);
		miner.mine(400, 3e12, 9000, 13.5e12);
		miner.mine(900, 1e12, 9100, 13.5e12);
		assertEquals(3e12, tracker.best().money().perMinute(), 0.08e12);
		assertEquals(3e6, tracker.best().tokens().perMinute(), 0.03e6);
		assertEquals(300, tracker.best().gems().perMinute(), 3);
		assertEquals(9000, tracker.best().money().rank());

		// The records outlive a restart, but not a deletion.
		tracker.restart();
		assertEquals(0, tracker.progressPercent());
		assertEquals(9000, tracker.best().money().rank());
		tracker.clear();
		assertEquals(BestRates.NONE, tracker.best());
	}

	/** What was reported from the game: slow moments and pauses around a good stretch must not lower the record. */
	@Test
	void theBestMinuteIsNotLoweredByWhatSurroundsIt() {
		BestTracker tracker = new BestTracker(new BestRates(new BestRates.Best(3.62e12, 12016), null, null));
		Miner miner = new Miner(tracker);

		for (int i = 0; i < 10; i++) {
			miner.mine(70, 4.2e12, 12016, 300e12);
			miner.mine(20, 0, 12016, 300e12);
			miner.mine(60, 3.2e12, 12016, 300e12);
		}

		assertEquals(4.2e12, tracker.best().money().perMinute(), 0.06e12);
	}

	/** Hours of steady mining must not add up the luck of the rounding. The lowest income moves the scoreboard only every 20 seconds. */
	@Test
	void roundingDoesNotInflateTheRecord() {
		for (double income : new double[] {0.3e12, 0.7e12, 1.3e12, 2.1e12, 4.24e12, 9e12}) {
			BestTracker tracker = new BestTracker(BestRates.NONE);
			new Miner(tracker).mine(7200, income, 9000, 101e12);
			assertEquals(income, tracker.best().money().perMinute(), income * (income < 0.5e12 ? 0.05 : 0.015), "income " + income);
		}
	}

	@Test
	void burstsAreNotRecords() {
		BestTracker tracker = new BestTracker(BestRates.NONE);
		Miner miner = new Miner(tracker);
		miner.mine(400, 2e12, 9000, 13.5e12);
		miner.mine(1, 50e12 * 60, 9000, 13.5e12);
		miner.mine(400, 2e12, 9000, 13.5e12);
		assertEquals(2e12, tracker.best().money().perMinute(), 0.1e12);

		// A prize while doing nothing else.
		BestTracker idle = new BestTracker(BestRates.NONE);
		miner = new Miner(idle);
		miner.mine(400, 0, 9000, 13.5e12);
		miner.mine(1, 50e12 * 60, 9000, 13.5e12);
		miner.mine(400, 0, 9000, 13.5e12);
		assertNull(idle.best().money());
	}

	/** From 1Qa on, the scoreboard moves in steps of 100T, which says nothing about five minutes of income. */
	@Test
	void roundedMoneyIsNotARecord() {
		BestTracker tracker = new BestTracker(BestRates.NONE);

		for (int s = 0; s <= 2000; s++) {
			double money = 1e15 + 20e12 * s / 60;
			Numbers.Amount shown = new Numbers.Amount(Math.round(money / 1e14) * 1e14, 1e14);
			tracker.sample(s * 1000L, new PrisonSnapshot(10250, shown, null, 1000L * s, null), 180);
		}

		assertNull(tracker.best().money());
		assertNull(tracker.best().gems());
		assertEquals(60_000, tracker.best().tokens().perMinute(), 1);
	}
}
