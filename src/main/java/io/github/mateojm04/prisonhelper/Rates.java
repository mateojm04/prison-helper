package io.github.mateojm04.prisonhelper;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import io.github.mateojm04.prisonhelper.core.Balance;
import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.BestTracker;
import io.github.mateojm04.prisonhelper.core.LiveRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;
import io.github.mateojm04.prisonhelper.core.RankMath;
import io.github.mateojm04.prisonhelper.core.RateTracker;
import io.github.mateojm04.prisonhelper.core.ScoreboardParser;
import io.github.mateojm04.prisonhelper.core.Session;
import io.github.mateojm04.prisonhelper.core.SessionRecorder;
import io.github.mateojm04.prisonhelper.core.TargetWatch;

/** Everything measured from the scoreboard: the average and live rates, the records, the sessions and the progress. */
final class Rates {
	/** A rate that keeps rising beats the record every second, so it is written to disk less often. */
	private static final long SAVE_BEST_MS = 30_000;
	private static final DateTimeFormatter SESSION_DATE = DateTimeFormatter.ofPattern("dd/MM HH:mm");
	private static final JsonFile<BestRates> BEST_FILE = new JsonFile<>("prisonhelper-best.json", BestRates.class);

	private final Config config;
	/** Called when the panels have to show something else. */
	private final Runnable changed;
	private final RateTracker average = new RateTracker();
	private final Balance balance = new Balance();
	private final LiveRates live = new LiveRates();
	private final BestTracker best = new BestTracker(Objects.requireNonNullElse(BEST_FILE.read(), BestRates.NONE));
	private boolean bestUnsaved;
	private long bestSavedAt = PrisonHelperClient.now();
	private final SessionStore sessions = new SessionStore();
	private final Progress progress = new Progress();
	private final TargetWatch targetWatch = new TargetWatch();
	private final SessionRecorder recorder = new SessionRecorder();
	/** The last lines of the scoreboard and what was read in them. */
	private List<String> lines = List.of();
	private @Nullable PrisonSnapshot reading;
	/** Null while the Prison scoreboard is not on screen. */
	private @Nullable PrisonSnapshot snapshot;

	Rates(Config config, Runnable changed) {
		this.config = config;
		this.changed = changed;
	}

	boolean inPrison() {
		return snapshot != null;
	}

	/** Reads the scoreboard. Returns whether it has changed since the last time. */
	private boolean read(Minecraft client) {
		List<String> now = SidebarReader.read(client);

		if (now.equals(lines)) {
			return false;
		}

		lines = now;
		reading = ScoreboardParser.parse(now);
		return true;
	}

	/** Called once per second. */
	void sample(Minecraft client) {
		read(client);
		snapshot = reading;

		if (snapshot != null) {
			long now = PrisonHelperClient.now();
			average.sample(now, snapshot, RankMath.factor(snapshot), config.windowMinutes * 60_000L);
			balance.sample(now, snapshot);
			record(client, now, snapshot);

			if (config.live) {
				live.sample(now, snapshot, RankMath.factor(snapshot));
			}
		}

		changed.run();
	}

	/** Whether the money has become enough for the target rank since the last call. */
	boolean targetReached() {
		return snapshot != null && snapshot.money() != null
				&& targetWatch.sample(snapshot.rank(), corrected(snapshot).money().value(), config.targetRank, RankMath.factor(snapshot));
	}

	/** Looks for the answer to /bal, which only the player asks for. */
	void readMessage(String message) {
		if (snapshot != null && balance.read(message, PrisonHelperClient.now(), snapshot, RankMath.factor(snapshot))) {
			changed.run();
		}
	}

	private PrisonSnapshot corrected(PrisonSnapshot shown) {
		return balance.correct(shown, RankMath.factor(shown));
	}

	/** Follows the scoreboard between two calls of {@link #sample}, so that the live rates change as soon as it does. */
	void sampleLive(Minecraft client) {
		// The server may be halfway through rewriting the scoreboard. If it is really gone, the next full reading notices.
		if (config.live && read(client) && reading != null) {
			snapshot = reading;
			live.sample(PrisonHelperClient.now(), reading, RankMath.factor(reading));
			changed.run();
		}
	}

	/** Updates what is kept on disk: the best rates, the progress and the session being measured. */
	void record(Minecraft client, long now, PrisonSnapshot reading) {
		double factor = RankMath.factor(reading);
		progress.sample(now, reading, factor);
		bestUnsaved |= best.sample(now, reading, factor);

		if (bestUnsaved && now - bestSavedAt >= SAVE_BEST_MS) {
			bestSavedAt = now;
			saveBest();
		}

		Session session = recorder.sample(now, reading, factor);

		if (session == null) {
			return;
		}

		sessions.add(session.withName(Component.translatable("prisonhelper.sessions.default_name", Numbers.integer(session.rank()),
				LocalDateTime.now().format(SESSION_DATE)).getString()));

		if (client.player != null) {
			//? if >=26.1 {
			client.player.sendSystemMessage(Component.translatable("prisonhelper.sessions.saved"));
			//?} else
			//client.player.displayClientMessage(Component.translatable("prisonhelper.sessions.saved"), false);
		}
	}

	/** Writes what is still unsaved. */
	void save() {
		saveBest();
		progress.save();
	}

	private void saveBest() {
		if (bestUnsaved) {
			bestUnsaved = false;
			BEST_FILE.write(best.best());
		}
	}

	void clearBest() {
		best.clear();
		bestUnsaved = true;
		saveBest();
		changed.run();
	}

	/** Starts measuring again and keeps the records. */
	void reset() {
		average.reset();
		live.reset();
		balance.restart();
		best.restart();
		changed.run();
	}

	void disconnected() {
		snapshot = null;
		balance.clear();
		reset();
		save();
	}

	void setLive(boolean on) {
		config.live = on;
		config.save();
		live.reset();
		changed.run();
	}

	Progress progress() {
		return progress;
	}

	SessionStore sessions() {
		return sessions;
	}

	void toggleRecording() {
		if (recorder.active()) {
			recorder.cancel();
		} else {
			recorder.start();
		}

		changed.run();
	}

	/** Measured time and total, such as 3:12 / 5:00, or null when no session is being measured. */
	@Nullable String recordingProgress() {
		return recorder.active() ? Numbers.clock(recorder.elapsedMs()) + " / " + Numbers.clock(SessionRecorder.DURATION_MS) : null;
	}

	/** The income that the time left is based on. */
	private OptionalDouble steadyMoney() {
		if (average.moneyTooRounded()) {
			return balance.perMinute();
		}

		OptionalDouble active = config.live ? live.activeMoneyPerMinute() : OptionalDouble.empty();
		return active.isPresent() ? active : average.moneyPerMinute();
	}

	/** Null while the Prison scoreboard is not on screen. */
	@Nullable PanelData data() {
		if (snapshot == null) {
			return null;
		}

		boolean rounded = average.moneyTooRounded();
		OptionalDouble money = config.live ? live.moneyPerMinute() : average.moneyPerMinute();
		return new PanelData(corrected(snapshot),
				rounded ? balance.perMinute() : money,
				config.live ? live.tokensPerMinute() : average.tokensPerMinute(),
				config.live ? live.gemsPerMinute() : average.gemsPerMinute(),
				steadyMoney(), best.best(), best.progressPercent(), sessions.incomeGrowth(), recordingProgress(),
				!rounded ? null : balance.measuring() ? "repeat_balance" : "type_balance", false);
	}
}
