package io.github.mateojm04.prisonhelper;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

import io.github.mateojm04.prisonhelper.core.Gains;
import io.github.mateojm04.prisonhelper.core.History;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;

/** Plays a made-up session, fills the history of a year and looks at the summary. */
@SuppressWarnings("UnstableApiUsage")
public class SummaryGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PrisonHelperClient mod;

		try (var singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientLevel().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.clickScreenButton("prisonhelper.menu.summary");
			context.waitTicks(3);
			context.takeScreenshot("9-summary-empty");
			mod = context.computeOnClient(client -> ((SummaryScreen) client.screen).mod);
			context.runOnClient(client -> play(mod, client));
			context.waitTicks(3);
			context.takeScreenshot("9a-first-day");

			context.runOnClient(client -> {
				History history = mod.rates().progress().history();

				for (int i = 1; i < 380; i++) {
					// Some days without playing.
					if (i % 7 != 3) {
						double part = 0.6 + 0.4 * Math.sin(i * 1.7);
						history.add(LocalDate.now().minusDays(i), new Gains((long) (9_000_000 * part), (int) (140 * part), Math.rint(410.5e12 * part), (long) (13.4e9 * part), (long) (59_321 * part)));
					}
				}
			});
			context.waitTicks(2);
			hover(context, 20);
			context.takeScreenshot("9b-days");
			context.clickScreenButton("prisonhelper.summary.time");
			context.waitTicks(2);
			context.clickScreenButton("<");
			context.waitTicks(2);
			context.takeScreenshot("9c-older");
			context.clickScreenButton(">");
			context.runOnClient(client -> client.getWindow().setWindowed(640, 480));
			context.waitTicks(10);
			context.takeScreenshot("9d-small");
			context.runOnClient(client -> client.getWindow().setWindowed(1920, 1080));
			context.waitTicks(10);
			context.clickScreenButton("prisonhelper.summary.money");
			hover(context, 20);
			context.takeScreenshot("9e-large");
		}

		// Leaving the world saves the history.
		context.waitTicks(5);
		context.runOnClient(client -> {
			History.Day[] saved = new JsonFile<>("prisonhelper-history.json", History.Day[].class).read();
			check(saved != null && History.of(saved).days().equals(mod.rates().progress().history().days()), "history saved");

			try {
				long size = Files.size(FabricLoader.getInstance().getConfigDir().resolve("prisonhelper-history.json"));
				PrisonHelperClient.LOGGER.info("History of {} days: {} bytes", saved.length, size);
				check(size < 100_000, "small file");
			} catch (IOException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static void play(PrisonHelperClient mod, net.minecraft.client.Minecraft client) {
		// The other tests also gain something, so this one starts long after them.
		Gains before = mod.rates().progress().history().on(LocalDate.now());

		for (int s = 0; s <= 3725; s++) {
			mod.rates().record(client, 10_000_000 + s * 1000L, new PrisonSnapshot(10_250, new Numbers.Amount(Math.round((13.5e12 + 45e9 * s) / 1e11) * 1e11, 1e11),
					null, 638_944_765L + 1_474_389L * s, 7421L + 6L * s));
		}

		Gains session = mod.rates().progress().session();
		check(session.millis() == 3_725_000 && session.tokens() == 1_474_389L * 3720 && Math.abs(session.money() - 45e9 * 3720) < 0.3e12, "session " + session);
		check(mod.rates().progress().history().on(LocalDate.now()).equals(before.plus(session)), "today");
	}

	private static void hover(ClientGameTestContext context, int day) {
		double[] point = context.computeOnClient(client -> {
			int[] center = ((SummaryScreen) client.screen).dayCenter(day);
			double scale = client.getWindow().getGuiScale();
			return new double[] {center[0] * scale, center[1] * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
