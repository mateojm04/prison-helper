package io.github.mateojm04.prisonhelper;

import java.util.EnumSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

/** User settings, stored in config/prisonhelper.json. */
public final class Config {
	private static final JsonFile<Config> FILE = new JsonFile<>("prisonhelper.json", Config.class);

	static final int MIN_SCALE = 50;
	static final int MAX_SCALE = 300;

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
	/** Shows what has been earned so far, as it goes up, in place of the values per minute. */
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
		x = Math.clamp(x, 0, 1);
		y = Math.clamp(y, 0, 1);
		scalePercent = Math.clamp(scalePercent, MIN_SCALE, MAX_SCALE);
		bestX = Math.clamp(bestX, 0, 1);
		bestY = Math.clamp(bestY, 0, 1);
		bestScalePercent = Math.clamp(bestScalePercent, MIN_SCALE, MAX_SCALE);
		windowMinutes = Math.clamp(windowMinutes, 1, 60);
		targetRank = Math.clamp(targetRank, 0, PrisonHelperClient.MAX_RANK);
		titleColor |= 0xFF000000;
		labelColor |= 0xFF000000;
		valueColor |= 0xFF000000;

		if (font == null) {
			font = PanelFont.MINECRAFT;
		}

		hidden = known(hidden, Row.class);
		hiddenBest = known(hiddenBest, BestRow.class);
	}

	/** Values that this version does not know are read as null. */
	private static <E extends Enum<E>> Set<E> known(@Nullable Set<E> read, Class<E> type) {
		Set<E> known = EnumSet.noneOf(type);

		if (read != null) {
			read.stream().filter(row -> row != null).forEach(known::add);
		}

		return known;
	}

	public void save() {
		FILE.write(this);
	}
}
