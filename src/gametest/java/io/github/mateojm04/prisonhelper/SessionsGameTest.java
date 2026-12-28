package io.github.mateojm04.prisonhelper;

import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;

/** Measures two sessions with made-up readings, compares them and deletes one. The best rate is kept meanwhile. */
@SuppressWarnings("UnstableApiUsage")
public class SessionsGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (var singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientLevel().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.takeScreenshot("8-settings");
			context.clickScreenButton("prisonhelper.screen.sessions");
			context.waitTicks(3);
			context.takeScreenshot("8a-sessions-empty");
			measure(context, 8767, 2.04e12, 89_362_715, 394, 0);
			measure(context, 10250, 2.70e12, 88_463_353, 397.8, 1700);
			context.waitTicks(5);
			context.takeScreenshot("8b-comparison");
			context.runOnClient(client -> {
				SessionStore store = ((SessionsScreen) client.screen).mod.sessions();
				check(store.size() == 2, "two sessions");
				check(store.afterSession().rank() == 10250 && store.beforeSession().rank() == 8767, "newest compared with the previous one");
				check(store.afterSession().gemSpike() && !store.beforeSession().gemSpike(), "spike marked");
				check(new SessionStore().size() == 2, "sessions saved to disk");
				check(Math.abs(store.incomeGrowth().getAsDouble() - 1.79) < 0.05, "income growth");
			});

			// The delete button needs two clicks.
			clickDelete(context);
			context.takeScreenshot("8c-confirm");
			context.runOnClient(client -> check(((SessionsScreen) client.screen).mod.sessions().size() == 2, "first click only asks"));
			clickDelete(context);
			context.runOnClient(client -> check(((SessionsScreen) client.screen).mod.sessions().size() == 1, "second click deletes"));

			context.runOnClient(client -> {
				Path folder = FabricLoader.getInstance().getConfigDir();

				try {
					Files.writeString(folder.resolve("prisonhelper-sessions.json"), "[{ broken");
					check(new SessionStore().size() == 0, "broken file ignored");
					check(Files.readString(folder.resolve("prisonhelper-sessions.json.broken")).equals("[{ broken"), "broken file kept");
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}
			});
		}

		// Leaving the world saves the best rates.
		context.waitTicks(5);
		context.runOnClient(client -> {
			BestRates best = new JsonFile<>("prisonhelper-best.json", BestRates.class).read();
			check(best != null && Math.abs(best.money().perMinute() - 2.70e12) < 0.05e12 && best.money().rank() == 10250, "best money saved");
			check(Math.abs(best.tokens().perMinute() - 89_362_715) < 1000 && best.tokens().rank() == 8767, "best tokens saved");
			check(Math.abs(best.gems().perMinute() - 397.8) < 10, "best gems saved without the spike");
		});
	}

	private static void measure(ClientGameTestContext context, int rank, double money, double tokens, double gems, int spike) {
		context.clickScreenButton("prisonhelper.sessions.measure");
		context.runOnClient(client -> {
			PrisonHelperClient mod = ((SessionsScreen) client.screen).mod;
			mod.resetRates();

			for (int s = 0; s <= 300; s++) {
				mod.record(client, s * 1000L, new PrisonSnapshot(rank, new Numbers.Amount(Math.round((13.5e12 + money * s / 60) / 1e11) * 1e11, 1e11),
						null, (long) (tokens * s / 60), (long) (gems * s / 60) + (s >= 150 ? spike : 0)));

				if (s == 192) {
					check("3:12 / 5:00".equals(mod.recordingProgress()), "progress");
				}
			}

			check(mod.recordingProgress() == null, "finished");
		});
		context.waitTicks(3);
	}

	private static void clickDelete(ClientGameTestContext context) {
		double[] point = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			int top = Math.max(4, (client.screen.height - 236) / 2);
			return new double[] {(client.screen.width / 2 + 130) * scale, (top + 12 + 22 + 10) * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.getInput().pressMouse(0);
		context.waitTicks(3);
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
