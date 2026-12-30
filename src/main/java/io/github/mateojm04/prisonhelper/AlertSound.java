package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** The game sounds that the event alert can use. */
public enum AlertSound {
	BELL(SoundEvents.BELL_BLOCK),
	PLING(SoundEvents.NOTE_BLOCK_PLING.value()),
	CHIME(SoundEvents.NOTE_BLOCK_CHIME.value()),
	LEVEL_UP(SoundEvents.PLAYER_LEVELUP),
	FANFARE(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);

	private final SoundEvent sound;

	AlertSound(SoundEvent sound) {
		this.sound = sound;
	}

	Component label() {
		return Component.translatable("prisonhelper.sound." + name().toLowerCase(Locale.ROOT));
	}

	AlertSound next() {
		return values()[(ordinal() + 1) % values().length];
	}

	void play(int volumePercent) {
		if (volumePercent > 0) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1, volumePercent / 100f));
		}
	}
}
