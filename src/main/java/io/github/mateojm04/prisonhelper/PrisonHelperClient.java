package io.github.mateojm04.prisonhelper;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;
import io.github.mateojm04.prisonhelper.core.RankMath;
import io.github.mateojm04.prisonhelper.core.RateTracker;
import io.github.mateojm04.prisonhelper.core.ScoreboardParser;
import io.github.mateojm04.prisonhelper.core.Session;
import io.github.mateojm04.prisonhelper.core.SessionRecorder;

/** Reads the scoreboard once per second and shows the results. It never sends anything to the server. */
public final class PrisonHelperClient implements ClientModInitializer {
	public static final String MOD_ID = "prisonhelper";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	static final int MAX_RANK = 1_000_000;
	private static final int SAMPLE_TICKS = 20;

	private final Config config = Config.load();
	private final RateTracker tracker = new RateTracker();
	private @Nullable PrisonSnapshot snapshot;
	private int ticks;
	private final SessionStore sessions = new SessionStore();
	private final SessionRecorder recorder = new SessionRecorder();
	private @Nullable Supplier<Screen> screenToOpen;
	/** Reused between frames, because the values only change once per second. */
	private @Nullable Panel panel;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping settingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.prisonhelper.settings", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (settingsKey.consumeClick()) {
				screenToOpen = () -> new SettingsScreen(this);
			}

			// A command cannot open a screen directly, because the chat closes right after it.
			if (screenToOpen != null) {
				client.setScreen(screenToOpen.get());
				screenToOpen = null;
			}

			if (++ticks >= SAMPLE_TICKS) {
				ticks = 0;
				sample(client);
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			snapshot = null;
			tracker.reset();
			refreshPanel();
		}));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("panel"), (graphics, deltaTracker) -> {
			Minecraft client = Minecraft.getInstance();

			if (!config.visible || snapshot == null || client.screen instanceof SettingsScreen || client.screen instanceof StyleScreen
					|| client.screen instanceof SessionsScreen) {
				return;
			}

			if (panel == null) {
				panel = new Panel(client.font, config, data());
			}

			panel.draw(graphics);
		});

		registerCommands();
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private void sample(Minecraft client) {
		snapshot = ScoreboardParser.parse(SidebarReader.read(client));

		if (snapshot != null) {
			long now = System.nanoTime() / 1_000_000;
			tracker.sample(now, snapshot, factor(snapshot), config.windowMinutes * 60_000L);
			record(client, now, snapshot);
		}

		refreshPanel();
	}

	void record(Minecraft client, long now, PrisonSnapshot reading) {
		Session session = recorder.sample(now, reading, factor(reading));

		if (session == null) {
			return;
		}

		String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
		sessions.add(session.withName(Component.translatable("prisonhelper.sessions.default_name", Numbers.integer(session.rank()), date).getString()));

		if (client.player != null) {
			client.player.sendSystemMessage(Component.translatable("prisonhelper.sessions.saved"));
		}
	}

	private void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(literal(MOD_ID)
				.executes(context -> {
					screenToOpen = () -> new SettingsScreen(this);
					return 1;
				})
				.then(literal("sessions").executes(context -> {
					screenToOpen = () -> new SessionsScreen(this, null);
					return 1;
				}))
				.then(literal("target")
						.then(literal("clear").executes(context -> {
							setTarget(0);
							context.getSource().sendFeedback(Component.translatable("prisonhelper.command.target_cleared"));
							return 1;
						}))
						.then(argument("rank", IntegerArgumentType.integer(1, MAX_RANK)).executes(context -> {
							setTarget(IntegerArgumentType.getInteger(context, "rank"));
							context.getSource().sendFeedback(Component.translatable("prisonhelper.command.target_set", config.targetRank));
							return 1;
						})))
				.then(literal("reset").executes(context -> {
					resetRates();
					context.getSource().sendFeedback(Component.translatable("prisonhelper.command.reset"));
					return 1;
				}))
				.then(literal("debug").executes(context -> debug(context.getSource())))));
	}

	private int debug(FabricClientCommandSource source) {
		List<String> lines = SidebarReader.read(source.getClient());

		if (lines.isEmpty()) {
			source.sendError(Component.translatable("prisonhelper.command.debug_empty"));
			return 0;
		}

		source.getClient().keyboardHandler.setClipboard(String.join("\n", lines) + "\n---\n" + ScoreboardParser.parse(lines));
		source.sendFeedback(Component.translatable("prisonhelper.command.debug", lines.size()));
		return 1;
	}

	private void setTarget(int rank) {
		config.targetRank = rank;
		config.save();
		refreshPanel();
	}

	void resetRates() {
		tracker.reset();
		refreshPanel();
	}

	/** Makes the next frame work out the panel again. */
	void refreshPanel() {
		panel = null;
	}

	SessionStore sessions() {
		return sessions;
	}

	void toggleRecording() {
		if (recorder.active()) {
			recorder.cancel();
		} else {
			recorder.start();
		}

		refreshPanel();
	}

	/** Measured time and total, such as 3:12 / 5:00, or null when no session is being measured. */
	@Nullable String recordingProgress() {
		return recorder.active() ? Numbers.clock(recorder.elapsedMs()) + " / " + Numbers.clock(SessionRecorder.DURATION_MS) : null;
	}

	Config config() {
		return config;
	}

	/** Null while the Prison scoreboard is not on screen. */
	Panel.@Nullable Data data() {
		return snapshot == null ? null
				: new Panel.Data(snapshot, tracker.moneyPerMinute(), tracker.tokensPerMinute(), tracker.gemsPerMinute(),
						sessions.incomeGrowth(), recordingProgress(), false);
	}

	/** Real data when there is some, and made-up values otherwise. */
	Panel.Data previewData() {
		Panel.Data data = data();
		return data == null ? Panel.Data.EXAMPLE : data;
	}

	static double factor(PrisonSnapshot snapshot) {
		return snapshot.nextCost() == null ? RankMath.DEFAULT_A : RankMath.calibrate(snapshot.rank(), snapshot.nextCost().value());
	}
}
