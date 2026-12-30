package io.github.mateojm04.prisonhelper;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;

/** What an alert plays: a file of the player or, without one, a sound of the game. The latter also stands in for a file that cannot be read. */
record AlertChoice(AlertSound sound, @Nullable String file) {
	AlertChoice withFile(String name) {
		return new AlertChoice(sound, name);
	}

	/** Goes through the sounds of the game, then through the files, and starts again. */
	AlertChoice next(List<String> files) {
		AlertSound[] sounds = AlertSound.values();

		if (file == null && sound.ordinal() + 1 < sounds.length) {
			return new AlertChoice(sounds[sound.ordinal() + 1], null);
		}

		int next = file == null ? 0 : files.indexOf(file) + 1;
		boolean gone = file != null && next == 0;
		return gone || next == files.size() ? new AlertChoice(sounds[0], null) : withFile(files.get(next));
	}

	Component label() {
		return file == null ? sound.label() : Component.literal(file.substring(0, Math.max(1, file.lastIndexOf('.'))));
	}

	void play(int volumePercent) {
		if (file == null) {
			CustomSounds.stop();
			sound.play(volumePercent);
		} else if (volumePercent > 0) {
			CustomSounds.play(file, volumePercent, () -> sound.play(volumePercent));
		}
	}
}
