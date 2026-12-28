package io.github.mateojm04.prisonhelper;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.jspecify.annotations.Nullable;

import net.fabricmc.loader.api.FabricLoader;

/** Reads and writes a JSON file of the config folder without ever leaving it half written. */
final class JsonFile<T> {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;
	private final Class<T> type;

	JsonFile(String name, Class<T> type) {
		this.file = FabricLoader.getInstance().getConfigDir().resolve(name);
		this.type = type;
	}

	/** Returns null when there is no usable file. An unreadable one is kept as a copy, because the next save replaces it. */
	@Nullable T read() {
		if (!Files.exists(file)) {
			return null;
		}

		try {
			return GSON.fromJson(Files.readString(file), type);
		} catch (IOException | JsonParseException e) {
			PrisonHelperClient.LOGGER.warn("Could not read {}, a copy is kept next to it", file, e);

			try {
				Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException copyError) {
				PrisonHelperClient.LOGGER.warn("Could not copy {}", file, copyError);
			}

			return null;
		}
	}

	void write(T value) {
		Path temporary = file.resolveSibling(file.getFileName() + ".tmp");

		try {
			Files.writeString(temporary, GSON.toJson(value));

			try {
				Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			PrisonHelperClient.LOGGER.warn("Could not save {}", file, e);
		}
	}
}
