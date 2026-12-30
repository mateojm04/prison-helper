package io.github.mateojm04.prisonhelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The files have a tone of 440 Hz that lasts one second, or twenty in the long one. */
class SoundFileTest {
	@TempDir
	Path folder;

	private static Path file(String name) throws URISyntaxException {
		return Path.of(SoundFileTest.class.getResource("/sounds/" + name).toURI());
	}

	private static int sample(SoundFile sound, int index) {
		return sound.samples()[2 * index] & 0xFF | sound.samples()[2 * index + 1] << 8;
	}

	private static void checkTone(String name, int rate, int channels) throws Exception {
		SoundFile sound = SoundFile.read(file(name));
		assertEquals(rate, sound.format().getSampleRate(), name);
		assertEquals(channels, sound.format().getChannels(), name);
		int frames = sound.samples().length / 2 / channels;
		assertEquals(1, frames / (double) rate, 0.1, name);
		// Half a second in the middle goes up through zero 220 times.
		int crossings = 0;

		for (int i = frames / 4; i < frames / 4 + rate / 2; i++) {
			if (sample(sound, i * channels) < 0 && sample(sound, (i + 1) * channels) >= 0) {
				crossings++;
			}
		}

		assertEquals(220, crossings, 1, name);
	}

	@Test
	void readsEachFormat() throws Exception {
		checkTone("tone.mp3", 44_100, 1);
		checkTone("tone.ogg", 48_000, 2);
		checkTone("tone24.wav", 8_000, 1);
	}

	@Test
	void goesByTheContentAndNotTheExtension() throws Exception {
		Path renamed = Files.copy(file("tone.mp3"), folder.resolve("tone.wav"));
		assertEquals(44_100, SoundFile.read(renamed).format().getSampleRate());
	}

	@Test
	void cutsLongFilesWithAFade() throws Exception {
		SoundFile sound = SoundFile.read(file("long.wav"));
		int samples = sound.samples().length / 2;
		assertEquals(SoundFile.MAX_SECONDS * 8_000, samples);

		for (int i = samples - 20; i < samples; i++) {
			assertTrue(Math.abs(sample(sound, i)) < 100);
		}
	}

	@Test
	void keepsTheStartOfADamagedFile() throws Exception {
		byte[] whole = Files.readAllBytes(file("tone.mp3"));
		Path cut = Files.write(folder.resolve("cut.mp3"), Arrays.copyOf(whole, whole.length / 2));
		assertTrue(SoundFile.read(cut).samples().length > 30_000);
	}

	@Test
	void rejectsWhatIsNotASound() throws Exception {
		assertThrows(IOException.class, () -> SoundFile.read(file("opus.ogg")));
		assertThrows(IOException.class, () -> SoundFile.read(folder.resolve("missing.mp3")));

		for (String text : List.of("", "Not a sound", "RIFF and nothing else", "OggS and nothing else")) {
			Path path = Files.writeString(folder.resolve("bad.mp3"), text);
			assertThrows(IOException.class, () -> SoundFile.read(path), text);
		}
	}
}
