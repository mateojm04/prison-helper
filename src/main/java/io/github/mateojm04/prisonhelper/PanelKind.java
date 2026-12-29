package io.github.mateojm04.prisonhelper;

/** The panels and the text of the event alert, each with its own place and size. */
enum PanelKind {
	MAIN, BEST, EVENT, ALERT;

	boolean visible(Config config) {
		return switch (this) {
			case MAIN -> config.visible;
			case BEST -> config.bestVisible;
			case EVENT -> config.eventVisible;
			case ALERT -> config.alertVisible;
		};
	}

	double x(Config config) {
		return switch (this) {
			case MAIN -> config.x;
			case BEST -> config.bestX;
			case EVENT -> config.eventX;
			case ALERT -> config.alertX;
		};
	}

	double y(Config config) {
		return switch (this) {
			case MAIN -> config.y;
			case BEST -> config.bestY;
			case EVENT -> config.eventY;
			case ALERT -> config.alertY;
		};
	}

	int scalePercent(Config config) {
		return switch (this) {
			case MAIN -> config.scalePercent;
			case BEST -> config.bestScalePercent;
			case EVENT -> config.eventScalePercent;
			case ALERT -> config.alertScalePercent;
		};
	}

	void move(Config config, double x, double y) {
		switch (this) {
			case MAIN -> {
				config.x = x;
				config.y = y;
			}
			case BEST -> {
				config.bestX = x;
				config.bestY = y;
			}
			case EVENT -> {
				config.eventX = x;
				config.eventY = y;
			}
			case ALERT -> {
				config.alertX = x;
				config.alertY = y;
			}
		}
	}

	void resize(Config config, int percent) {
		switch (this) {
			case MAIN -> config.scalePercent = percent;
			case BEST -> config.bestScalePercent = percent;
			case EVENT -> config.eventScalePercent = percent;
			case ALERT -> config.alertScalePercent = percent;
		}
	}
}
