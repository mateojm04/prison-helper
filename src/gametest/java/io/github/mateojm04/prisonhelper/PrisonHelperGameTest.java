package io.github.mateojm04.prisonhelper;

import java.util.function.Function;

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
			// Set a target and look at the help of the average.
			click(context, screen -> new int[] {screen.left + screen.contentWidth - 20, screen.top + 14 + 9});
			context.getInput().typeChars("11000");
			context.waitTicks(2);
			context.clickScreenButton("prisonhelper.menu.live");
			context.waitTicks(2);
			context.clickScreenButton("10");
			context.waitTicks(20);
			context.takeScreenshot("3b-target");
			Config config = context.computeOnClient(client -> ((MenuScreen) client.screen).config);
			check(config.targetRank == 11_000 && config.live && config.windowMinutes == 10, "target, live data and average");
			context.clickScreenButton("5");

			// Hide the rank.
			context.clickScreenButton("prisonhelper.menu.panel");
			context.waitTicks(2);
			context.clickScreenButton("prisonhelper.row.rank");
			context.waitTicks(2);
			context.takeScreenshot("3c-panel");
			check(config.hidden.contains(Row.RANK), "rank hidden");
			context.clickScreenButton("prisonhelper.menu.best");
			context.waitTicks(2);
			context.takeScreenshot("3d-best");

			context.clickScreenButton("prisonhelper.menu.move");
			context.waitTicks(3);
			context.takeScreenshot("4-move");
			context.getInput().setCursorPos(size[0] * 0.03, size[1] * 0.4);
			context.getInput().holdMouse(0);
			context.waitTicks(2);
			context.getInput().setCursorPos(size[0] * 0.6, size[1] * 0.7);
			context.waitTicks(2);
			context.takeScreenshot("4a-dragging");
			context.getInput().releaseMouse(0);

			for (int i = 0; i < 4; i++) {
				context.getInput().scroll(0, -1);
			}

			context.waitTicks(2);
			check(config.x > 0.3 && config.scalePercent == 80, "panel moved and resized");
			context.getInput().setCursorPos(size[0] * 0.95, size[1] * 0.05);
			context.getInput().holdMouse(0);
			context.waitTicks(2);
			context.getInput().setCursorPos(size[0] * 0.33, size[1] * 0.08);
			context.waitTicks(2);
			context.getInput().releaseMouse(0);
			context.waitTicks(2);
			check(config.bestX < 0.8, "best rate panel moved");
			context.takeScreenshot("4b-moved");
			context.clickScreenButton("gui.done");
			context.waitTicks(2);
			context.runOnClient(client -> check(client.screen instanceof BestScreen, "back in the section it came from"));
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
			context.clickScreenButton("prisonhelper.menu.style");
			context.waitTicks(3);

			// Pick a colour for each part and try every font.
			String[] parts = {"background", "title", "labels", "values"};
			int[] swatches = {14, 10, 12, 9};

			for (int i = 0; i < parts.length; i++) {
				context.clickScreenButton("prisonhelper.part." + parts[i]);
				context.waitTicks(1);
				int swatch = swatches[i];
				click(context, screen -> ((StyleScreen) screen).swatchCenter(swatch));
				context.waitTicks(1);
			}

			check(config.titleColor == 0xFF55FF55 && config.valueColor == 0xFFFFFF55, "colors of the palette");
			context.takeScreenshot("7-style");

			for (PanelFont font : PanelFont.values()) {
				context.clickScreenButton(font.title().getString());
				context.waitTicks(3);
				check(config.font == font, "font chosen");
				context.takeScreenshot("7-font-" + font.ordinal());
			}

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
			screenshotAll(context, "6-es-");

			// The smallest window that the game supports.
			context.runOnClient(client -> client.getWindow().setWindowed(640, 480));
			context.waitTicks(10);
			screenshotAll(context, "6-small-");
			context.runOnClient(client -> client.getWindow().setWindowed(1920, 1080));
			context.waitTicks(10);
			screenshotAll(context, "6-large-");
		}
	}

	private static void screenshotAll(ClientGameTestContext context, String name) {
		for (MenuSection section : MenuSection.values()) {
			context.runOnClient(client -> client.setScreen(section.open(((MenuScreen) client.screen).mod)));
			context.waitTicks(3);
			context.takeScreenshot(name + section.ordinal());
		}
	}

	private static void click(ClientGameTestContext context, Function<MenuScreen, int[]> place) {
		double[] point = context.computeOnClient(client -> {
			int[] position = place.apply((MenuScreen) client.screen);
			double scale = client.getWindow().getGuiScale();
			return new double[] {position[0] * scale, position[1] * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.getInput().pressMouse(0);
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}

	private static void setLine(TestServerContext server, int index, String text) {
		server.runCommand("team modify line" + index + " prefix \"" + text + "\"");
	}
}
