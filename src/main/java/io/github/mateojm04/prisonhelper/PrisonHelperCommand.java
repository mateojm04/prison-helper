package io.github.mateojm04.prisonhelper;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.util.List;
import java.util.function.Function;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import io.github.mateojm04.prisonhelper.core.ScoreboardParser;

/** The /prisonhelper command. The game handles it and the server never sees it. */
final class PrisonHelperCommand {
	private PrisonHelperCommand() {
	}

	static void register(PrisonHelperClient mod) {
		Config config = mod.config();
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(literal(PrisonHelperClient.MOD_ID)
				.executes(open(mod, MenuSection.GENERAL))
				.then(literal("summary").executes(open(mod, MenuSection.SUMMARY)))
				.then(literal("sessions").executes(open(mod, MenuSection.SESSIONS)))
				.then(literal("events").executes(open(mod, MenuSection.EVENTS)))
				.then(literal("target")
						.then(literal("clear").executes(answer(context -> {
							setTarget(mod, 0);
							return Component.translatable("prisonhelper.command.target_cleared");
						})))
						.then(argument("rank", IntegerArgumentType.integer(1, PrisonHelperClient.MAX_RANK)).executes(answer(context -> {
							setTarget(mod, IntegerArgumentType.getInteger(context, "rank"));
							return Component.translatable("prisonhelper.command.target_set", config.targetRank);
						}))))
				.then(literal("live").executes(answer(context -> {
					mod.rates().setLive(!config.live);
					return Component.translatable(config.live ? "prisonhelper.command.live_on" : "prisonhelper.command.live_off");
				})))
				.then(literal("reset").executes(answer(context -> {
					mod.rates().reset();
					return Component.translatable("prisonhelper.command.reset");
				})))
				.then(literal("debug").executes(context -> debug(context.getSource())))));
	}

	private static Command<FabricClientCommandSource> open(PrisonHelperClient mod, MenuSection section) {
		return context -> {
			mod.open(section);
			return Command.SINGLE_SUCCESS;
		};
	}

	/** Does something and shows the text that it returns. */
	private static Command<FabricClientCommandSource> answer(Function<CommandContext<FabricClientCommandSource>, Component> action) {
		return context -> {
			context.getSource().sendFeedback(action.apply(context));
			return Command.SINGLE_SUCCESS;
		};
	}

	private static void setTarget(PrisonHelperClient mod, int rank) {
		mod.config().targetRank = rank;
		mod.config().save();
		mod.refreshPanel();
	}

	private static int debug(FabricClientCommandSource source) {
		List<String> lines = SidebarReader.read(source.getClient());

		if (lines.isEmpty()) {
			source.sendError(Component.translatable("prisonhelper.command.debug_empty"));
			return 0;
		}

		source.getClient().keyboardHandler.setClipboard(String.join("\n", lines) + "\n---\n" + ScoreboardParser.parse(lines));
		source.sendFeedback(Component.translatable("prisonhelper.command.debug", lines.size()));
		return Command.SINGLE_SUCCESS;
	}
}
