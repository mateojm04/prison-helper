package io.github.mateojm04.prisonhelper;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.components.Button;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;

/** Starts events with chat messages from the server, and moves and hides what they show. */
@SuppressWarnings("UnstableApiUsage")
public class EventsGameTest implements FabricClientGameTest {
	private static final String FARM = "► Farm Event Started (ends in 10 minutes)";

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientLevel().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			context.takeScreenshot("9-settings");
			context.clickScreenButton("prisonhelper.screen.events");
			context.waitTicks(3);
			context.takeScreenshot("9a-events");
			PrisonHelperClient mod = context.computeOnClient(client -> ((EventsScreen) client.screen).mod);
			EventAlerts events = mod.events();
			Config config = mod.config();
			context.clickScreenButton("prisonhelper.events.test");
			context.waitTicks(2);
			context.takeScreenshot("9b-test");

			context.clickScreenButton("prisonhelper.events.move");
			context.waitTicks(3);
			context.takeScreenshot("9c-move");
			int[] size = context.computeOnClient(client -> new int[] {client.getWindow().getWidth(), client.getWindow().getHeight()});
			double before = config.alertY;
			context.getInput().setCursorPos(size[0] * 0.5, size[1] * 0.37);
			context.getInput().holdMouse(0);
			context.waitTicks(2);
			context.getInput().setCursorPos(size[0] * 0.5, size[1] * 0.2);
			context.waitTicks(2);
			context.getInput().releaseMouse(0);
			context.getInput().scroll(0, -1);
			context.waitTicks(2);
			context.takeScreenshot("9d-moved");
			check(config.alertY < before - 0.1 && config.alertScalePercent == 195, "text moved and resized");
			context.runOnClient(client -> {
				config.alertY = before;
				config.alertScalePercent = 200;
			});
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);
			context.clickScreenButton("gui.back");
			context.waitTicks(2);
			context.clickScreenButton("gui.done");
			context.waitTicks(2);

			check(!events.showing(), "nothing before an event");
			singleplayer.getServer().runCommand("tellraw @a [{\"text\":\"► \",\"color\":\"green\"},{\"text\":\"Fishing Event Started\",\"color\":\"green\",\"underlined\":true},{\"text\":\" (ends in 10 minutes)\",\"color\":\"gray\"}]");
			context.waitTicks(10);
			check(events.showing(), "event started by the chat");
			context.takeScreenshot("9e-started");

			// An event that began almost eight minutes ago.
			context.runOnClient(client -> events.read(FARM, EventAlerts.now() - 8 * 60_000 + 500));
			context.waitTicks(20);
			context.takeScreenshot("9f-ending");
			context.waitTicks(110);
			context.takeScreenshot("9g-text-gone");
			context.getInput().pressKey(InputConstants.KEY_J);
			context.waitTicks(3);
			check(!events.showing(), "hidden with the key");
			context.takeScreenshot("9h-hidden");
			context.getInput().pressKey(InputConstants.KEY_J);
			context.waitTicks(3);
			check(events.showing(), "shown again");
			evt(context, singleplayer.getServer(), mod);
		}
	}

	/** What /evt answers, the boss bar and the choice of events. */
	private static void evt(ClientGameTestContext context, TestServerContext server, PrisonHelperClient mod) {
		EventAlerts events = mod.events();
		context.runOnClient(client -> {
			events.joined(null);
			events.prison(true, EventAlerts.now());
		});
		// The real check of the scoreboard, once per second, says that this is not Prison, but the reminder stays.
		context.waitTicks(25);
		context.takeScreenshot("9i-reminder");
		check(events.showing(), "reminder");
		server.runCommand("tellraw @a \"[!] No event is running right now. Next: Mines in 13 minutes and 32 seconds at /mine. See every event time in /events\"");
		context.waitTicks(10);
		context.takeScreenshot("9j-next");
		server.runCommand("tellraw @a \"► Mines Event Active (ends in 9 minutes and 53 seconds)\"");
		context.waitTicks(10);
		context.takeScreenshot("9k-active");
		context.runOnClient(client -> {
			events.joined(null);
			check(!events.showing(), "nothing after changing server");
		});
		server.runCommand("bossbar add prisonhelper:test \"Fishing Event in /fish: 7m 5s left (0 participants)\"");
		server.runCommand("bossbar set prisonhelper:test players @a");
		context.waitTicks(50);
		context.takeScreenshot("9l-bar");
		check(events.showing(), "event read from the boss bar");
		server.runCommand("bossbar remove prisonhelper:test");
		context.getInput().pressKey(InputConstants.KEY_K);
		context.waitTicks(3);
		context.clickScreenButton("prisonhelper.screen.events");
		context.waitTicks(3);
		context.takeScreenshot("9n-events");
		context.clickScreenButton("prisonhelper.events.choose");
		context.waitTicks(3);
		int[] fishing = context.computeOnClient(client -> client.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
				.filter(button -> button.getMessage().getString().contains("Fishing"))
				.map(button -> new int[] {(int) ((button.getX() + 60) * client.getWindow().getGuiScale()), (int) ((button.getY() + 10) * client.getWindow().getGuiScale())})
				.findFirst().orElseThrow());
		context.getInput().setCursorPos(fishing[0], fishing[1]);
		context.getInput().pressMouse(0);
		context.waitTicks(3);
		context.takeScreenshot("9o-choose");
		check(!events.showing(), "event turned off");
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
