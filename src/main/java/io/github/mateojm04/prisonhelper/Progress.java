package io.github.mateojm04.prisonhelper;

import java.time.LocalDate;

import io.github.mateojm04.prisonhelper.core.GainTracker;
import io.github.mateojm04.prisonhelper.core.Gains;
import io.github.mateojm04.prisonhelper.core.History;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;

/** What the player has gained since entering Prison and on each day, which is stored in config/prisonhelper-history.json. */
final class Progress {
	/** A crash of the game loses this much at most. */
	private static final long SAVE_MS = 60_000;
	private static final JsonFile<History.Day[]> FILE = new JsonFile<>("prisonhelper-history.json", History.Day[].class);

	private final GainTracker tracker = new GainTracker();
	private final History history = History.of(FILE.read());
	private boolean unsaved;
	private long savedAt = PrisonHelperClient.now();

	void sample(long now, PrisonSnapshot reading, double factor) {
		Gains gained = tracker.sample(now, reading, factor);

		if (!gained.equals(Gains.NONE)) {
			history.add(LocalDate.now(), gained);
			unsaved = true;
		}

		if (now - savedAt >= SAVE_MS) {
			savedAt = now;
			save();
		}
	}

	void save() {
		if (unsaved) {
			unsaved = false;
			FILE.write(history.days().toArray(History.Day[]::new));
		}
	}

	Gains session() {
		return tracker.session();
	}

	History history() {
		return history;
	}
}
