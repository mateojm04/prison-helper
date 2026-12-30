package io.github.mateojm04.prisonhelper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

/** Drops sound files on the menu and chooses them as alerts. */
@SuppressWarnings("UnstableApiUsage")
public class SoundsGameTest implements FabricClientGameTest {
	private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("prisonhelper-sounds");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientLevel().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			checkOrder();
			Config config = context.computeOnClient(client -> ((MenuScreen) client.screen).config);

			drop(context, "tone.mp3");
			check("tone.mp3".equals(config.rankFile) && config.alertFile == null, "sound of the rank alert");
			context.takeScreenshot("s1-general");

			context.clickScreenButton("prisonhelper.menu.events");
			context.waitTicks(2);
			drop(context, "tone.ogg");
			check("tone.ogg".equals(config.alertFile) && "tone.mp3".equals(config.rankFile), "sound of the event alert");
			context.takeScreenshot("s2-events");
			drop(context, "tone24.wav");
			check("tone24.wav".equals(config.alertFile), "wav");
			check(CustomSounds.names().equals(List.of("tone.mp3", "tone.ogg", "tone24.wav")), "files in the folder");

			drop(context, "opus.ogg");
			check("tone24.wav".equals(config.alertFile) && !Files.exists(FOLDER.resolve("opus.ogg")), "a file that cannot be read is left out");
			context.takeScreenshot("s3-unreadable");

			context.runOnClient(client -> {
				Files.delete(FOLDER.resolve("tone24.wav"));
				config.alertChoice().play(50);
			});
			context.waitTicks(20);
			context.runOnClient(client -> client.getWindow().setWindowed(640, 480));
			context.waitTicks(10);
			context.takeScreenshot("s4-small");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void checkOrder() {
		List<String> files = List.of("a.mp3", "b.ogg");
		AlertChoice first = new AlertChoice(AlertSound.BELL, null);
		AlertChoice last = new AlertChoice(AlertSound.FANFARE, null);
		check(last.next(files).equals(last.withFile("a.mp3")) && last.withFile("a.mp3").next(files).equals(last.withFile("b.ogg")), "files after the sounds");
		check(last.withFile("b.ogg").next(files).equals(first) && last.next(List.of()).equals(first), "back to the first sound");
		check(last.withFile("deleted.mp3").next(files).equals(first), "from a file that is gone");
	}

	private static void drop(ClientGameTestContext context, String name) throws IOException {
		context.runOnClient(client -> {
			try (var in = SoundsGameTest.class.getResourceAsStream("/sounds/" + name)) {
				Path file = Files.createTempDirectory("sounds").resolve(name);
				Files.copy(in, file);
				client.screen.onFilesDrop(List.of(file));
			}
		});
		context.waitTicks(20);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
