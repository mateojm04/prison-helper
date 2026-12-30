package io.github.mateojm04.prisonhelper;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;

import net.minecraft.client.sounds.JOrbisAudioStream;

/** The start of an mp3, ogg (Vorbis) or wav file, as 16-bit samples that the game can play. */
record SoundFile(AudioFormat format, byte[] samples) {
	/** Alerts are short. This keeps a whole song from playing. The tooltip of the menu says it too. */
	static final int MAX_SECONDS = 15;
	private static final double FADE_SECONDS = 0.5;

	/** Tells the kind of file by its content, because the extension may be wrong. */
	static SoundFile read(Path path) throws IOException {
		try (InputStream in = new BufferedInputStream(Files.newInputStream(path))) {
			in.mark(4);
			String start = new String(in.readNBytes(4), StandardCharsets.ISO_8859_1);
			in.reset();
			Output out = switch (start) {
				case "OggS" -> ogg(in);
				case "RIFF" -> wav(in);
				default -> mp3(in);
			};
			return out.finish();
		} catch (JavaLayerException | UnsupportedAudioFileException | RuntimeException e) {
			// The decoders throw all sorts of exceptions with damaged files.
			throw new IOException("Not a sound that can be read: " + path, e);
		}
	}

	private static Output ogg(InputStream in) throws IOException {
		try (JOrbisAudioStream stream = new JOrbisAudioStream(in)) {
			Output out = new Output(stream.getFormat());

			while (!out.full() && stream.readChunk(sample -> out.add(Math.round(sample * Short.MAX_VALUE)))) {
			}

			return out;
		}
	}

	private static Output wav(InputStream in) throws IOException, UnsupportedAudioFileException {
		try (AudioInputStream file = AudioSystem.getAudioInputStream(in)) {
			Output out = new Output(file.getFormat());

			try (AudioInputStream stream = AudioSystem.getAudioInputStream(out.format, file)) {
				out.bytes.write(stream.readNBytes(out.limit));
			}

			return out;
		}
	}

	private static Output mp3(InputStream in) throws IOException, JavaLayerException {
		Bitstream stream = new Bitstream(in);
		Decoder decoder = new Decoder();
		Output out = null;

		while (out == null || !out.full()) {
			SampleBuffer frame;

			try {
				Header header = stream.readFrame();

				if (header == null) {
					break;
				}

				frame = (SampleBuffer) decoder.decodeFrame(header, stream);
				stream.closeFrame();
			} catch (JavaLayerException | RuntimeException e) {
				if (out == null) {
					throw e;
				}

				// What comes before the damage is still good.
				break;
			}

			if (out == null) {
				out = new Output(new AudioFormat(frame.getSampleFrequency(), 16, frame.getChannelCount(), true, false));
			}

			for (int i = 0; i < frame.getBufferLength(); i++) {
				out.add(frame.getBuffer()[i]);
			}
		}

		if (out == null) {
			throw new IOException("No sound in the file");
		}

		return out;
	}

	private static final class Output {
		private final AudioFormat format;
		private final int limit;
		private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

		Output(AudioFormat source) throws IOException {
			if (source.getChannels() < 1 || source.getChannels() > 2) {
				throw new IOException(source.getChannels() + " channels");
			}

			format = new AudioFormat(source.getSampleRate(), 16, source.getChannels(), true, false);
			limit = (int) (MAX_SECONDS * format.getSampleRate()) * format.getFrameSize();
		}

		boolean full() {
			return bytes.size() >= limit;
		}

		void add(int sample) {
			int clamped = Math.clamp(sample, Short.MIN_VALUE, Short.MAX_VALUE);
			bytes.write(clamped);
			bytes.write(clamped >> 8);
		}

		SoundFile finish() throws IOException {
			byte[] all = bytes.toByteArray();
			int length = Math.min(all.length - all.length % format.getFrameSize(), limit);

			if (length == 0) {
				throw new IOException("No sound in the file");
			}

			byte[] samples = Arrays.copyOf(all, length);

			if (length == limit) {
				fadeOut(samples, (int) (FADE_SECONDS * format.getSampleRate()) * format.getChannels());
			}

			return new SoundFile(format, samples);
		}

		private static void fadeOut(byte[] samples, int count) {
			for (int left = 0; left < count; left++) {
				int i = samples.length - 2 * (left + 1);
				int sample = (samples[i] & 0xFF | samples[i + 1] << 8) * left / count;
				samples[i] = (byte) sample;
				samples[i + 1] = (byte) (sample >> 8);
			}
		}
	}
}
