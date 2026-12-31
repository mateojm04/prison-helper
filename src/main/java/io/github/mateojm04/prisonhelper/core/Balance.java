package io.github.mateojm04.prisonhelper.core;

import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/**
 * The exact money, which the server only tells when the player types /bal. It matters from 1Qa on, where the scoreboard
 * moves in steps of 100T.
 */
public final class Balance {
	static final long MIN_SPAN_MS = 30_000;
	/** "MONEY >> You have $1,033,120,198,786,212.10!" Nothing may come before it, so that no player can fake it in the chat. */
	private static final Pattern MESSAGE = Pattern.compile("^\\W*MONEY *(?:>>|») *You have \\$(\\d[\\d,]*(?:\\.\\d+)?)!?\\s*$", Pattern.CASE_INSENSITIVE);

	private record Reading(long time, double money, int rank) {
	}

	private @Nullable Reading last;
	/** Where the next rate is measured from. */
	private @Nullable Reading base;
	private OptionalDouble perMinute = OptionalDouble.empty();
	private long seenTime;

	/** Follows the scoreboard. The time out of Prison must not count as time without income. */
	public void sample(long now, PrisonSnapshot snapshot) {
		if (now - seenTime > RateTracker.MAX_GAP_MS) {
			base = null;
		}

		seenTime = now;

		if (last != null && snapshot.rank() < last.rank) {
			clear();
		}
	}

	/** Reads a chat message. Returns whether it was the answer to /bal. */
	public boolean read(String message, long now, PrisonSnapshot snapshot, double a) {
		Matcher matcher = MESSAGE.matcher(ScoreboardParser.withoutCodes(message));

		if (!matcher.find()) {
			return false;
		}

		Reading reading = new Reading(now, Double.parseDouble(matcher.group(1).replace(",", "")), snapshot.rank());
		last = reading;

		if (base == null) {
			base = reading;
		} else if (now - base.time >= MIN_SPAN_MS) {
			double gained = reading.money - base.money + RankMath.totalCost(base.rank, reading.rank, a);

			// Less money than before means that the player spent some, so this time says nothing about the income.
			if (gained >= 0) {
				perMinute = OptionalDouble.of(gained / (now - base.time) * 60_000);
			}

			base = reading;
		}

		return true;
	}

	/** Whether the next answer to /bal can give a rate. */
	public boolean measuring() {
		return base != null;
	}

	/** Income between the last two answers to /bal. */
	public OptionalDouble perMinute() {
		return perMinute;
	}

	/** Puts the exact money in place of the rounded one, as far as the scoreboard does not say otherwise. */
	public PrisonSnapshot correct(PrisonSnapshot snapshot, double a) {
		Numbers.Amount shown = snapshot.money();

		if (last == null || shown == null || snapshot.rank() < last.rank) {
			return snapshot;
		}

		double money = last.money - RankMath.totalCost(last.rank, snapshot.rank(), a);
		// This holds whether the server rounds to the nearest step or always down.
		double value = Math.clamp(money, shown.value() - shown.resolution() / 2, shown.value() + shown.resolution());
		return new PrisonSnapshot(snapshot.rank(), new Numbers.Amount(value, shown.resolution()), snapshot.nextCost(), snapshot.tokens(), snapshot.gems());
	}

	/** Measures the rate again and keeps the money. */
	public void restart() {
		base = null;
		perMinute = OptionalDouble.empty();
	}

	public void clear() {
		restart();
		last = null;
	}
}
