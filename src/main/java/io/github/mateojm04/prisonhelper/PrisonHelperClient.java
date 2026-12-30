package io.github.mateojm04.prisonhelper;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import io.github.mateojm04.prisonhelper.core.BestRates;
import io.github.mateojm04.prisonhelper.core.BestTracker;
import io.github.mateojm04.prisonhelper.core.LiveRates;
import io.github.mateojm04.prisonhelper.core.Numbers;
import io.github.mateojm04.prisonhelper.core.PrisonSnapshot;
import io.github.mateojm04.prisonhelper.core.RankMath;
import io.github.mateojm04.prisonhelper.core.RateTracker;
import io.github.mateojm04.prisonhelper.core.ScoreboardParser;
import io.github.mateojm04.prisonhelper.core.Session;
import io.github.mateojm04.prisonhelper.core.SessionRecorder;
import io.github.mateojm04.prisonhelper.core.TargetWatch;
import io.github.mateojm04.prisonhelper.mixin.BossHealthOverlayAccessor;

/**
 * Reads the scoreboard once per second, or every tick for the live rates, and the events of the chat and the boss bars, and shows the results.
 * It never sends anything to the server.
 */
public final class PrisonHelperClient implements ClientModInitializer {
	public static final String MOD_ID = "prisonhelper";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	static final int MAX_RANK = 1_000_000;
	private static final int SAMPLE_TICKS = 20;
	/** A rate that keeps rising beats the record every second, so it is written to disk less often. */
	private static final long SAVE_BEST_MS = 30_000;
	private static final JsonFile<BestRates> BEST_FILE = new JsonFile<>("prisonhelper-best.json", BestRates.class);

	private final Config config = Config.load();
	private final EventAlerts events = new EventAlerts(config);
	private final TargetWatch targetWatch = new TargetWatch();
	private final RateTracker tracker = new RateTracker();
	private final LiveRates live = new LiveRates();
	private final BestTracker best = new BestTracker(Objects.requireNonNullElse(BEST_FILE.read(), BestRates.NONE));
	private boolean bestUnsaved;
	private long bestSavedAt = System.nanoTime() / 1_000_000;
	private List<String> liveLines = List.of();
	private @Nullable PrisonSnapshot snapshot;
	private int ticks;
	/** Set from the network thread and handled in the next tick, because the game drops queued tasks when leaving a world. */
	private volatile boolean disconnected;
	private final SessionStore sessions = new SessionStore();
	private final SessionRecorder recorder = new SessionRecorder();
	private @Nullable Supplier<Screen> screenToOpen;
	/** Reused between frames, because the values change less often. */
	private @Nullable List<Panel> panels;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping settingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.prisonhelper.settings", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));
		KeyMapping hideEventKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.prisonhelper.hide_event", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (disconnected) {
				disconnected = false;
				snapshot = null;
				resetRates();
				saveBest();
			}

			while (settingsKey.consumeClick()) {
				screenToOpen = () -> new GeneralScreen(this);
			}

			while (hideEventKey.consumeClick()) {
				events.toggleHidden();
			}

			// The alerts wait until the player is back in the game.
			if (client.level != null) {
				events.tick(EventAlerts.now());
			}

			// A command cannot open a screen directly, because the chat closes right after it.
			if (screenToOpen != null) {
				client.setScreen(screenToOpen.get());
				screenToOpen = null;
			}

			if (++ticks >= SAMPLE_TICKS) {
				ticks = 0;
				sample(client);
			} else if (config.live) {
				sampleLive(client);
			}
		});

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				events.read(message.getString(), EventAlerts.now());
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ServerData server = client.getCurrentServer();
			events.joined(server == null ? null : server.ip);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> disconnected = true);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveBest());

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("panel"), (graphics, deltaTracker) -> {
			Minecraft client = Minecraft.getInstance();

			if (client.screen instanceof MenuScreen || client.screen instanceof MovePanelsScreen) {
				return;
			}

			events.draw(graphics);

			if (snapshot == null) {
				return;
			}

			if (panels == null) {
				Panel.Data data = data();
				panels = Stream.of(PanelKind.MAIN, PanelKind.BEST).filter(kind -> kind.visible(config))
						.map(kind -> new Panel(client.font, config, data, kind)).toList();
			}

			panels.forEach(panel -> panel.draw(graphics));
		});

		registerCommands();
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private void sample(Minecraft client) {
		snapshot = ScoreboardParser.parse(SidebarReader.read(client));

		if (client.level != null) {
			events.readBars(((BossHealthOverlayAccessor) client.gui.getBossOverlay()).prisonhelper$bars().values().stream()
					.map(bar -> bar.getName().getString()).toList(), EventAlerts.now());
			events.prison(snapshot != null, EventAlerts.now());
		}

		if (snapshot != null) {
			long now = System.nanoTime() / 1_000_000;
			tracker.sample(now, snapshot, factor(snapshot), config.windowMinutes * 60_000L);
			record(client, now, snapshot);

			if (snapshot.money() != null && targetWatch.sample(snapshot.rank(), snapshot.money().value(), config.targetRank, factor(snapshot))
					&& config.rankAlert) {
				events.rankReady(config.targetRank);
			}

			if (config.live) {
				live.sample(now, snapshot, factor(snapshot));
			}
		}

		refreshPanel();
	}

	/** Follows the scoreboard between two readings of {@link #sample}, so that the rates change as soon as it does. */
	private void sampleLive(Minecraft client) {
		List<String> lines = SidebarReader.read(client);

		if (lines.equals(liveLines)) {
			return;
		}

		liveLines = lines;
		PrisonSnapshot reading = ScoreboardParser.parse(lines);

		// The server may be halfway through rewriting the scoreboard. If it is really gone, the next full reading notices.
		if (reading != null) {
			snapshot = reading;
			live.sample(System.nanoTime() / 1_000_000, reading, factor(reading));
			refreshPanel();
		}
	}

	private void saveBest() {
		if (bestUnsaved) {
			bestUnsaved = false;
			BEST_FILE.write(best.best());
		}
	}

	/** Updates what is kept on disk: the best rates and the session being measured. */
	void record(Minecraft client, long now, PrisonSnapshot reading) {
		bestUnsaved |= best.sample(now, reading, factor(reading));

		if (bestUnsaved && now - bestSavedAt >= SAVE_BEST_MS) {
			bestSavedAt = now;
			saveBest();
		}

		Session session = recorder.sample(now, reading, factor(reading));

		if (session == null) {
			return;
		}

		String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
		sessions.add(session.withName(Component.translatable("prisonhelper.sessions.default_name", Numbers.integer(session.rank()), date).getString()));

		if (client.player != null) {
			//? if >=26.1 {
			client.player.sendSystemMessage(Component.translatable("prisonhelper.sessions.saved"));
			//?} else
			//client.player.displayClientMessage(Component.translatable("prisonhelper.sessions.saved"), false);
		}
	}

	private void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(literal(MOD_ID)
				.executes(context -> {
					screenToOpen = () -> new GeneralScreen(this);
					return 1;
				})
				.then(literal("sessions").executes(context -> {
					screenToOpen = () -> new SessionsScreen(this);
					return 1;
				}))
				.then(literal("events").executes(context -> {
					screenToOpen = () -> new EventsScreen(this);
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
				.then(literal("live").executes(context -> {
					setLive(!config.live);
					context.getSource().sendFeedback(Component.translatable(config.live ? "prisonhelper.command.live_on" : "prisonhelper.command.live_off"));
					return 1;
				}))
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
		live.reset();
		best.restart();
		refreshPanel();
	}

	void setLive(boolean on) {
		config.live = on;
		config.save();
		live.reset();
		refreshPanel();
	}

	void clearBest() {
		best.clear();
		bestUnsaved = true;
		saveBest();
		refreshPanel();
	}

	/** A panel as the settings show it, with made-up values where there are no real ones. */
	Panel previewPanel(Font font, PanelKind kind) {
		return switch (kind) {
			case MAIN, BEST -> new Panel(font, config, previewData(), kind);
			case EVENT -> events.previewPanel(font);
			case ALERT -> Panel.alert(font, config, EventAlerts.Text.EXAMPLE);
		};
	}

	EventAlerts events() {
		return events;
	}

	/** Makes the next frame work out the panels again. */
	void refreshPanel() {
		panels = null;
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

	/** The income that the time left is based on. */
	private OptionalDouble steadyMoney() {
		OptionalDouble active = config.live ? live.activeMoneyPerMinute() : OptionalDouble.empty();
		return active.isPresent() ? active : tracker.moneyPerMinute();
	}

	/** Null while the Prison scoreboard is not on screen. */
	Panel.@Nullable Data data() {
		return snapshot == null ? null
				: new Panel.Data(snapshot, config.live ? live.moneyPerMinute() : tracker.moneyPerMinute(),
						config.live ? live.tokensPerMinute() : tracker.tokensPerMinute(),
						config.live ? live.gemsPerMinute() : tracker.gemsPerMinute(), steadyMoney(),
						best.best(), best.progressPercent(), sessions.incomeGrowth(), recordingProgress(), false);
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
