package io.github.mateojm04.prisonhelper.core;

/** What was gained during some time in Prison. What the player spends is not taken away. */
public record Gains(long millis, int ranks, double money, long tokens, long gems) {
	public static final Gains NONE = new Gains(0, 0, 0, 0, 0);

	public Gains plus(Gains other) {
		return new Gains(millis + other.millis, ranks + other.ranks, money + other.money, tokens + other.tokens, gems + other.gems);
	}
}
