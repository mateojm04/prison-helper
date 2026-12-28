package io.github.mateojm04.prisonhelper.core;

import org.jspecify.annotations.Nullable;

/** The values shown on the scoreboard at one moment. A value that could not be read is null. */
public record PrisonSnapshot(int rank, Numbers.@Nullable Amount money, Numbers.@Nullable Amount nextCost,
		@Nullable Long tokens, @Nullable Long gems) {
}
