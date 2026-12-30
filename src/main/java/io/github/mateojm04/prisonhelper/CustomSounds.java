package io.github.mateojm04.prisonhelper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

import javax.sound.sampled.AudioFormat;

import org.jspecify.annotations.Nullable;
import org.lwjgl.BufferUtils;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

/** The sound files of the player, in config/prisonhelper-sounds. They are read again each time, away from the game thread. */
final class CustomSounds {
	private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("prisonhelper-sounds");
	private static final List<String> EXTENSIONS = List.of(".mp3", ".ogg", ".wav");
	/** So that the notice fits on the screen. */
	private static final int MAX_NAME = 20;
	private static final Identifier EVENT = Identifier.fromNamespaceAndPath("prisonhelper", "custom");
	private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

	/** Goes up with each sound, so that one that is still being read gives way to a later one. Only used in the game thread. */
	private static int turn;
	private static @Nullable SoundInstance playing;

	private CustomSounds() {
	}

	/** The files that can be chosen, in order. */
	static List<String> names() {
		try (Stream<Path> files = Files.list(FOLDER)) {
			return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString()).filter(CustomSounds::supported)
					.sorted(String.CASE_INSENSITIVE_ORDER).toList();
		} catch (IOException e) {
			// Most likely there is no folder yet.
			return List.of();
		}
	}

	private static boolean supported(String name) {
		return EXTENSIONS.stream().anyMatch(name.toLowerCase(Locale.ROOT)::endsWith);
	}

	static void openFolder() {
		try {
			Files.createDirectories(FOLDER);
			Util.getPlatform().openPath(FOLDER);
		} catch (IOException e) {
			PrisonHelperClient.LOGGER.warn("Could not create {}", FOLDER, e);
		}
	}

	/** Copies a file to the folder if it can be played, and then passes the name of the copy on. */
	static void add(Path file, Consumer<String> added) {
		String name = file.getFileName().toString();
		CompletableFuture.supplyAsync(() -> {
			try {
				if (!supported(name)) {
					throw new IOException("Not an mp3, ogg or wav file");
				}

				SoundFile.read(file);
				return copy(file, name);
			} catch (IOException e) {
				PrisonHelperClient.LOGGER.warn("Could not add the sound {}", file, e);
				return null;
			}
		}, Util.ioPool()).thenAcceptAsync(copy -> {
			if (copy == null) {
				warn(name);
			} else {
				added.accept(copy);
			}
		}, Minecraft.getInstance());
	}

	/** Another file with the same name is left alone. */
	private static String copy(Path file, String name) throws IOException {
		Files.createDirectories(FOLDER);
		int dot = name.lastIndexOf('.');
		String free = name;

		for (int i = 2; Files.exists(FOLDER.resolve(free)); i++) {
			if (Files.mismatch(file, FOLDER.resolve(free)) == -1) {
				return free;
			}

			free = name.substring(0, dot) + " (" + i + ")" + name.substring(dot);
		}

		Files.copy(file, FOLDER.resolve(free));
		return free;
	}

	/** Plays a file in place of the one that is playing. If it cannot be read, says so and runs the fallback. */
	static void play(String name, int volumePercent, Runnable fallback) {
		stop();
		int ours = turn;
		CompletableFuture.supplyAsync(() -> {
			try {
				return SoundFile.read(FOLDER.resolve(name));
			} catch (IOException e) {
				PrisonHelperClient.LOGGER.warn("Could not play the sound {}", name, e);
				return null;
			}
		}, Util.ioPool()).thenAcceptAsync(sound -> {
			if (ours != turn) {
				return;
			}

			if (sound == null) {
				warn(name);
				fallback.run();
			} else {
				playing = new Instance(sound, volumePercent / 100f);
				Minecraft.getInstance().getSoundManager().play(playing);
			}
		}, Minecraft.getInstance());
	}

	static void stop() {
		turn++;

		if (playing != null) {
			Minecraft.getInstance().getSoundManager().stop(playing);
			playing = null;
		}
	}

	private static void warn(String name) {
		SystemToast.addOrUpdate(Minecraft.getInstance().getToastManager(), TOAST, Component.translatable("prisonhelper.sound.problem"),
				Component.translatable("prisonhelper.sound.unreadable", name.length() > MAX_NAME ? name.substring(0, MAX_NAME) + "…" : name));
	}

	/** Like the sounds of the menus, it is heard the same anywhere. */
	private static final class Instance extends AbstractSoundInstance {
		private final SoundFile file;

		Instance(SoundFile file, float volume) {
			super(EVENT, SoundSource.UI, SoundInstance.createUnseededRandom());
			this.file = file;
			this.volume = volume;
			this.relative = true;
			this.attenuation = Attenuation.NONE;
		}

		/** From Fabric API: what plays in place of the empty sound of sounds.json. */
		@Override
		public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary library, Identifier id, boolean looping) {
			return CompletableFuture.completedFuture(new Samples(file));
		}
	}

	private static final class Samples implements AudioStream {
		private final SoundFile file;
		private int position;

		Samples(SoundFile file) {
			this.file = file;
		}

		@Override
		public AudioFormat getFormat() {
			return file.format();
		}

		@Override
		public @Nullable ByteBuffer read(int size) {
			int length = Math.min(size - size % file.format().getFrameSize(), file.samples().length - position);

			if (length <= 0) {
				return null;
			}

			ByteBuffer buffer = BufferUtils.createByteBuffer(length).put(file.samples(), position, length).flip();
			position += length;
			return buffer;
		}

		@Override
		public void close() {
		}
	}
}
