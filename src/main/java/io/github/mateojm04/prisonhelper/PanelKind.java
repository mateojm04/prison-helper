package io.github.mateojm04.prisonhelper;

/** The two panels, each with its own place and size. */
enum PanelKind {
	MAIN, BEST;

	boolean visible(Config config) {
		return this == MAIN ? config.visible : config.bestVisible;
	}

	double x(Config config) {
		return this == MAIN ? config.x : config.bestX;
	}

	double y(Config config) {
		return this == MAIN ? config.y : config.bestY;
	}

	int scalePercent(Config config) {
		return this == MAIN ? config.scalePercent : config.bestScalePercent;
	}

	void move(Config config, double x, double y) {
		if (this == MAIN) {
			config.x = x;
			config.y = y;
		} else {
			config.bestX = x;
			config.bestY = y;
		}
	}

	void resize(Config config, int percent) {
		if (this == MAIN) {
			config.scalePercent = percent;
		} else {
			config.bestScalePercent = percent;
		}
	}
}
