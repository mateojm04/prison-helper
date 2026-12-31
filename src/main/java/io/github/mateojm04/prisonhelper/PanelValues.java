package io.github.mateojm04.prisonhelper;

import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;
import io.github.mateojm04.prisonhelper.core.RankMath;

/** Works out the text of each value of the main panel and of the one with the best rates. */
final class PanelValues {
	private static final int EXAMPLE_TARGET = 11_000;
	private static final double RELEVANT_DIFFERENCE = 0.95;
	private static final Component UNKNOWN = Component.literal("-");

	private final PanelData data;
	private final PrisonSnapshot snapshot;
	/** The cost factor of the ranks. */
	private final double factor;
	/** Zero means that there is no target. */
	private final int target;

	PanelValues(Config config, PanelData data) {
		this.data = data;
		snapshot = data.snapshot();
		factor = RankMath.factor(snapshot);
		target = config.targetRank == 0 && data.example() ? EXAMPLE_TARGET : config.targetRank;
	}

	Component of(Row row) {
		return switch (row) {
			case RANK -> integer(snapshot.rank());
			case MONEY_MIN -> rate(snapshot.money(), data.money(), 1, measuringMoney());
			case MONEY_HOUR -> rate(snapshot.money(), data.money(), 60, measuringMoney());
			case TOKENS_MIN -> rate(snapshot.tokens(), data.tokens(), 1);
			case TOKENS_HOUR -> rate(snapshot.tokens(), data.tokens(), 60);
			case GEMS_MIN -> rate(snapshot.gems(), data.gems(), 1);
			case GEMS_HOUR -> rate(snapshot.gems(), data.gems(), 60);
			case REACHABLE -> snapshot.money() == null ? UNKNOWN
					: integer(RankMath.reachable(snapshot.rank(), snapshot.money().value(), factor));
			case TARGET -> target();
			case MISSING -> missing();
			case ETA -> eta(data.steadyMoney(), measuringMoney());
		};
	}

	Component of(BestRow row) {
		BestRates.Best money = data.best().money();
		return switch (row) {
			case MONEY -> best(snapshot.money(), money);
			case TOKENS -> best(snapshot.tokens(), data.best().tokens());
			case GEMS -> best(snapshot.gems(), data.best().gems());
			case RANK -> money == null ? UNKNOWN : integer(money.rank());
			case TARGET -> target();
			case ETA -> eta(money == null ? OptionalDouble.empty() : OptionalDouble.of(money.perMinute()), progress());
		};
	}

	/** A record stays on screen even when the scoreboard does not show that value now. */
	private Component best(@Nullable Object shown, BestRates.@Nullable Best best) {
		if (best != null) {
			return Component.literal(Numbers.format(best.perMinute()));
		}

		return shown == null ? UNKNOWN : progress();
	}

	private Component progress() {
		return Component.translatable("prisonhelper.value.measuring_percent", data.bestProgress());
	}

	private Component target() {
		return target == 0 ? translated("no_target") : integer(target);
	}

	private Component measuringMoney() {
		return translated(data.balanceHint() == null ? "measuring" : data.balanceHint());
	}

	private static Component rate(@Nullable Object shown, OptionalDouble perMinute, int minutes) {
		return rate(shown, perMinute, minutes, translated("measuring"));
	}

	private static Component rate(@Nullable Object shown, OptionalDouble perMinute, int minutes, Component measuring) {
		if (shown == null) {
			return UNKNOWN;
		}

		return perMinute.isEmpty() ? measuring : Component.literal(Numbers.format(perMinute.getAsDouble() * minutes));
	}

	private Component missing() {
		if (target == 0 || snapshot.money() == null) {
			return UNKNOWN;
		}

		double missing = missingMoney();
		return missing <= 0 ? translated("done") : Component.literal(Numbers.format(missing));
	}

	private Component eta(OptionalDouble income, Component measuring) {
		if (target == 0 || snapshot.money() == null) {
			return UNKNOWN;
		}

		double missing = missingMoney();

		if (missing <= 0) {
			return translated("done");
		}

		if (income.isEmpty()) {
			return measuring;
		}

		double perMinute = income.getAsDouble();

		if (perMinute <= 0) {
			return translated("never");
		}

		double longest = missing / perMinute;
		String text = Numbers.duration(longest);

		// The saved sessions tell how much the income grows with the rank, which shortens the wait.
		if (data.incomeGrowth().isPresent()) {
			double shortest = RankMath.minutes(snapshot.rank(), target, snapshot.money().value(), factor, perMinute, data.incomeGrowth().getAsDouble());

			if (shortest < longest * RELEVANT_DIFFERENCE) {
				text = Numbers.duration(shortest) + " - " + text;
			}
		}

		return Component.literal(text);
	}

	private double missingMoney() {
		return RankMath.totalCost(snapshot.rank(), target, factor) - snapshot.money().value();
	}

	private static Component integer(int value) {
		return Component.literal(Numbers.integer(value));
	}

	private static Component translated(String key) {
		return Component.translatable("prisonhelper.value." + key);
	}
}
