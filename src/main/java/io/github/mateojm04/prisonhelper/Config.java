package io.github.mateojm04.prisonhelper;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import io.github.mateojm04.prisonhelper.core.EventType;

/** User settings, stored in config/prisonhelper.json. */
public final class Config {
	private static final JsonFile<Config> FILE = new JsonFile<>("prisonhelper.json", Config.class);

	static final int MIN_SCALE = 50;
	static final int MAX_SCALE = 300;
	static final int MAX_NEXT_ALERT = 15;

	public boolean visible = true;
	/** Position as a fraction of the free space, so the panel stays on screen at any window size. */
	public double x = 0.01;
	public double y = 0.3;
	public int scalePercent = 100;
	/** The panel with the best rate. */
	public boolean bestVisible = true;
	public double bestX = 0.99;
	public double bestY = 0.01;
	public int bestScalePercent = 100;
	/** The panel with the events in progress. */
	public boolean eventVisible = true;
	public double eventX = 0.01;
	public double eventY = 0.01;
	public int eventScalePercent = 100;
	/** The text that announces an event. By default it is in front of the player, just above the crosshair. */
	public boolean alertVisible = true;
	public double alertX = 0.5;
	public double alertY = 0.35;
	public int alertScalePercent = 200;
	public AlertSound alertSound = AlertSound.BELL;
	/** The name of a file of the player that plays in place of the sound, or null. See {@link CustomSounds}. */
	public @Nullable String alertFile;
	/** Zero means that there is no sound. */
	public int alertVolume = 60;
	/** How long before the next event the alert goes off. Zero means never. */
	public int nextAlertMinutes = 2;
	/** The alert for when the money is enough for the target rank. */
	public boolean rankAlert = true;
	public AlertSound rankSound = AlertSound.LEVEL_UP;
	public @Nullable String rankFile;
	public int rankVolume = 60;
	public Set<EventType> disabledEvents = EnumSet.noneOf(EventType.class);
	/** Shows the rates of the last few seconds in place of the average ones. */
	public boolean live = false;
	public int windowMinutes = 5;
	/** Zero means that there is no target. */
	public int targetRank = 0;
	/** Colors are ARGB. Only the background can be see-through. */
	public int backgroundColor;
	public int titleColor;
	public int labelColor;
	public int valueColor;
	public PanelFont font;
	public Set<Row> hidden = EnumSet.noneOf(Row.class);
	public Set<BestRow> hiddenBest = EnumSet.noneOf(BestRow.class);

	private Config() {
		restoreStyle();
	}

	void restoreStyle() {
		backgroundColor = 0x90000000;
		titleColor = 0xFFFFC83D;
		labelColor = 0xFFB8C0CC;
		valueColor = 0xFFFFFFFF;
		font = PanelFont.MINECRAFT;
	}

	public static Config load() {
		Config config = FILE.read();

		if (config == null) {
			return new Config();
		}

		config.fix();
		return config;
	}

	private void fix() {
		for (PanelKind kind : PanelKind.values()) {
			kind.move(this, Math.clamp(kind.x(this), 0, 1), Math.clamp(kind.y(this), 0, 1));
			kind.resize(this, Math.clamp(kind.scalePercent(this), MIN_SCALE, MAX_SCALE));
		}

		alertVolume = Math.clamp(alertVolume, 0, 100);
		nextAlertMinutes = Math.clamp(nextAlertMinutes, 0, MAX_NEXT_ALERT);
		rankVolume = Math.clamp(rankVolume, 0, 100);
		windowMinutes = Math.clamp(windowMinutes, 1, 60);
		targetRank = Math.clamp(targetRank, 0, PrisonHelperClient.MAX_RANK);
		titleColor |= 0xFF000000;
		labelColor |= 0xFF000000;
		valueColor |= 0xFF000000;

		if (font == null) {
			font = PanelFont.MINECRAFT;
		}

		if (alertSound == null) {
			alertSound = AlertSound.BELL;
		}

		if (rankSound == null) {
			rankSound = AlertSound.LEVEL_UP;
		}

		disabledEvents = known(disabledEvents, EventType.class);
		hidden = known(hidden, Row.class);
		hiddenBest = known(hiddenBest, BestRow.class);
	}

	/** Values that this version does not know are read as null. */
	private static <E extends Enum<E>> Set<E> known(@Nullable Set<E> read, Class<E> type) {
		Set<E> known = EnumSet.noneOf(type);

		if (read != null) {
			read.stream().filter(Objects::nonNull).forEach(known::add);
		}

		return known;
	}

	AlertChoice alertChoice() {
		return new AlertChoice(alertSound, alertFile);
	}

	void setAlertChoice(AlertChoice choice) {
		alertSound = choice.sound();
		alertFile = choice.file();
	}

	AlertChoice rankChoice() {
		return new AlertChoice(rankSound, rankFile);
	}

	void setRankChoice(AlertChoice choice) {
		rankSound = choice.sound();
		rankFile = choice.file();
	}

	public void save() {
		FILE.write(this);
	}
}
