package io.github.mateojm04.prisonhelper;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import io.github.mateojm04.prisonhelper.core.RankMath;

/** Has more than 1Qa, where the scoreboard is not enough, and receives two answers to /bal. */
@SuppressWarnings("UnstableApiUsage")
public class BalanceGameTest implements FabricClientGameTest {
	private static final String[] LINES = {"Prison Rank: 10,250 (100.0%)", "Money: 1Q / 302B", "Tokens: 196,628,001", "Gems: 5,432"};
	private static final int TARGET = 13_000;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (var singleplayer = context.worldBuilder().create()) {
			var server = singleplayer.getServer();
			singleplayer.getClientLevel().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitTicks(5);
			PrisonHelperClient mod = context.computeOnClient(client -> ((MenuScreen) client.screen).mod);
			int target = mod.config().targetRank;
			mod.config().targetRank = TARGET;
			context.takeScreenshot("b0-version");
			context.clickScreenButton("gui.done");
			server.runCommand("scoreboard objectives add prison dummy \"PRISON\"");
			server.runCommand("scoreboard objectives setdisplay sidebar prison");

			for (int i = 0; i < LINES.length; i++) {
				server.runCommand("scoreboard players set l" + i + " prison " + (LINES.length - i));
				server.runCommand("scoreboard players display name l" + i + " prison \"\"");
				server.runCommand("team add line" + i);
				server.runCommand("team join line" + i + " l" + i);
				server.runCommand("team modify line" + i + " prefix \"" + LINES[i] + "\"");
			}

			context.waitTicks(40);
			context.takeScreenshot("b1-rounded");
			check("type_balance".equals(data(context, mod).balanceHint()), "asks for /bal");

			long start = PrisonHelperClient.now();
			server.runCommand("tellraw @a \"MONEY >> You have $1,033,120,198,786,212.10!\"");
			context.waitTicks(5);
			context.takeScreenshot("b2-first");
			check(Math.abs(data(context, mod).snapshot().money().value() - 1_033_120_198_786_212.10) < 1, "exact money");
			check("repeat_balance".equals(data(context, mod).balanceHint()), "asks for another /bal");

			while (PrisonHelperClient.now() - start < 31_000) {
				context.waitTicks(20);
			}

			server.runCommand("tellraw @a \"MONEY >> You have $1,035,360,198,786,212.10!\"");
			context.waitTicks(5);
			context.takeScreenshot("b3-second");
			double rate = data(context, mod).money().orElse(0);
			// The time between both is not exact in a test.
			check(rate > 3.5e12 && rate < 4.5e12, "rate " + rate);
			check(data(context, mod).steadyMoney().orElse(0) == rate, "time left");
			check(RankMath.totalCost(10_250, TARGET, 180) > 1.04e15, "target out of reach");
			mod.config().targetRank = target;
		}
	}

	private static PanelData data(ClientGameTestContext context, PrisonHelperClient mod) {
		return context.computeOnClient(client -> mod.rates().data());
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
