package io.github.mateojm04.prisonhelper.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Shows a copy of the Prison scoreboard in a real game and takes pictures of the panel. */
@SuppressWarnings("UnstableApiUsage")
public class PrisonHelperGameTest implements FabricClientGameTest {
	private static final String[] LINES = {"Rank: [100]", "Prison Rank: 10,250 (4.5%)", "Money: 13.5T / 302B", "Tokens: 196,628,001",
			"Gems: 5,432", "AutoMiner Minutes: 1440", "RankPoints: 43,900", "Gang EXP: 142462"};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getClientLevel().waitForChunksRender();
			server.runCommand("scoreboard objectives add prison dummy \"PRISON\"");
			server.runCommand("scoreboard objectives setdisplay sidebar prison");

			for (int i = 0; i < LINES.length; i++) {
				server.runCommand("team add line" + i);
				server.runCommand("team join line" + i + " l" + i);
				server.runCommand("scoreboard players set l" + i + " prison " + (LINES.length - i));
				server.runCommand("scoreboard players display name l" + i + " prison \"\"");
				setLine(server, i, LINES[i]);
			}

			context.waitTicks(30);
			context.takeScreenshot("1-measuring");
			long start = System.currentTimeMillis();
			long elapsed;

			while ((elapsed = System.currentTimeMillis() - start) < 35_000) {
				double part = elapsed / 300_000d;
				setLine(server, 2, String.format(java.util.Locale.ROOT, "Money: %.1fT / 302B", 13.5 + 13.5 * part));
				setLine(server, 3, String.format(java.util.Locale.ROOT, "Tokens: %,d", 196_628_001L + (long) (442_316_764L * part)));
				setLine(server, 4, String.format(java.util.Locale.ROOT, "Gems: %,d", 5432 + (long) (1989 * part)));
				context.waitTicks(10);
			}

			context.takeScreenshot("2-rates");
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.takeScreenshot("3-settings-en");
			int[] size = context.computeOnClient(client -> new int[] {client.getWindow().getWidth(), client.getWindow().getHeight()});
			// Hide the rank and set a target.
			context.getInput().setCursorPos(size[0] * 0.38, size[1] * 0.148);
			context.getInput().pressMouse(0);
			context.getInput().setCursorPos(size[0] * 0.64, size[1] * 0.698);
			context.getInput().pressMouse(0);
			context.getInput().typeChars("11000");
			context.waitTicks(2);
			context.takeScreenshot("3b-target");
			context.getInput().setCursorPos(size[0] * 0.03, size[1] * 0.4);
			context.getInput().holdMouse(0);
			context.waitTicks(2);
			context.getInput().setCursorPos(size[0] * 0.6, size[1] * 0.7);
			context.waitTicks(2);
			context.takeScreenshot("4-dragging");
			context.getInput().releaseMouse(0);
			context.getInput().scroll(0, -1);
			context.getInput().scroll(0, -1);
			context.getInput().scroll(0, -1);
			context.getInput().scroll(0, -1);
			context.waitTicks(2);
			context.takeScreenshot("4b-smaller");
			context.getInput().setCursorPos(size[0] * 0.6, size[1] * 0.78);
			context.waitTicks(20);
			context.takeScreenshot("4c-tooltip");
			// Drag the best rate panel too, turn on the live count and open the settings of the best rate.
			context.getInput().setCursorPos(size[0] * 0.95, size[1] * 0.05);
			context.getInput().holdMouse(0);
			context.waitTicks(2);
			context.getInput().setCursorPos(size[0] * 0.33, size[1] * 0.08);
			context.waitTicks(2);
			context.getInput().releaseMouse(0);
			context.waitTicks(2);
			context.takeScreenshot("4d-best-moved");
			context.clickScreenButton("prisonhelper.screen.live_off");
			context.waitTicks(3);
			context.takeScreenshot("4e-live-settings");
			context.clickScreenButton("prisonhelper.best.title");
			context.waitTicks(3);
			context.takeScreenshot("4f-best-settings");
			context.clickScreenButton("gui.back");
			context.waitTicks(2);
			context.clickScreenButton("gui.done");
			context.waitTicks(25);

			// The live rates are ready within seconds and follow a change of income.
			double money = 20;

			for (int i = 1; i <= 60; i++) {
				money += i <= 40 ? 0.05 : 0.15;
				setLine(server, 2, String.format(java.util.Locale.ROOT, "Money: %.1fT / 302B", money));
				setLine(server, 3, String.format(java.util.Locale.ROOT, "Tokens: %,d", 400_000_000L + (long) (30e6 * money)));
				setLine(server, 4, String.format(java.util.Locale.ROOT, "Gems: %,d", 9000 + (long) (100 * money)));
				context.waitTicks(5);

				if (i == 40 || i == 46 || i == 60) {
					context.takeScreenshot("4g-live-" + i);
				}
			}

			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.clickScreenButton("prisonhelper.screen.style");
			context.waitTicks(3);

			// Pick a colour for each part and try every font.
			String[] parts = {"background", "title", "labels", "values"};
			double[] swatches = {14, 10, 12, 9};

			for (int i = 0; i < parts.length; i++) {
				context.clickScreenButton("prisonhelper.part." + parts[i]);
				context.waitTicks(1);
				int swatch = (int) swatches[i];
				double[] point = context.computeOnClient(client -> {
					double scale = client.getWindow().getGuiScale();
					int top = Math.max(26, (client.screen.height - 8 * 22) / 2);
					return new double[] {(Math.max(6, (client.screen.width - 244 - 170) / 2) + swatch * 15 + 7) * scale, (top + 22 + 8) * scale};
				});
				context.getInput().setCursorPos(point[0], point[1]);
				context.getInput().pressMouse(0);
				context.waitTicks(1);
			}

			for (int i = 0; i < 6; i++) {
				int index = i;
				double[] point = context.computeOnClient(client -> {
					double scale = client.getWindow().getGuiScale();
					int top = Math.max(26, (client.screen.height - 8 * 22) / 2);
					return new double[] {(Math.max(6, (client.screen.width - 244 - 170) / 2) + index % 3 * 82 + 20) * scale,
							(top + 5 * 22 - 2 + index / 3 * 22 + 10) * scale};
				});
				context.getInput().setCursorPos(point[0], point[1]);
				context.getInput().pressMouse(0);
				context.waitTicks(3);
				context.takeScreenshot("7-font-" + i);
			}

			context.clickScreenButton("gui.back");
			context.waitTicks(2);
			context.clickScreenButton("gui.done");
			context.runOnClient(client -> {
				client.getLanguageManager().setSelected("es_mx");
				client.options.languageCode = "es_mx";
			});
			context.runOnClient(client -> client.reloadResourcePacks());
			context.waitTicks(200);
			context.takeScreenshot("5-moved-es");
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.takeScreenshot("6-settings-es");
		}
	}

	private static void setLine(TestServerContext server, int index, String text) {
		server.runCommand("team modify line" + index + " prefix \"" + text + "\"");
	}
}
