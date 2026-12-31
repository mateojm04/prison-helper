package io.github.mateojm04.prisonhelper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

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

	private final Config config = Config.load();
	private final AlertText alertText = new AlertText(config);
	private final EventAlerts events = new EventAlerts(config, alertText);
	private final Rates rates = new Rates(config, this::refreshPanel);
	private int ticks;
	/** Set from the network thread and handled in the next tick, because the game drops queued tasks when leaving a world. */
	private volatile boolean disconnected;
	private @Nullable MenuSection screenToOpen;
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
				rates.disconnected();
			}

			while (settingsKey.consumeClick()) {
				open(MenuSection.GENERAL);
			}

			while (hideEventKey.consumeClick()) {
				events.toggleHidden();
			}

			// The alerts wait until the player is back in the game.
			if (client.level != null) {
				events.tick(now());
			}

			if (screenToOpen != null) {
				client.setScreen(screenToOpen.open(this));
				screenToOpen = null;
			}

			if (++ticks >= SAMPLE_TICKS) {
				ticks = 0;
				sample(client);
			} else {
				rates.sampleLive(client);
			}
		});

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				events.read(message.getString(), now());
				rates.readMessage(message.getString());
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ServerData server = client.getCurrentServer();
			events.joined(server == null ? null : server.ip);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> disconnected = true);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> rates.save());

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("panel"), (graphics, deltaTracker) -> {
			Minecraft client = Minecraft.getInstance();

			if (client.screen instanceof MenuScreen || client.screen instanceof MovePanelsScreen) {
				return;
			}

			if (panels == null) {
				PanelData data = rates.data();
				panels = data == null ? List.of() : Stream.of(PanelKind.MAIN, PanelKind.BEST).filter(kind -> kind.visible(config))
						.map(kind -> Panel.rates(client.font, config, data, kind)).toList();
			}

			panels.forEach(panel -> panel.draw(graphics));
			// After the panels, so that none of them covers the text of an alert.
			events.draw(graphics);
			alertText.draw(graphics);
		});

		PrisonHelperCommand.register(this);
	}

	/** The clock of everything that is measured. */
	static long now() {
		return System.nanoTime() / 1_000_000;
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Called once per second. */
	private void sample(Minecraft client) {
		rates.sample(client);

		if (client.level != null) {
			events.readBars(((BossHealthOverlayAccessor) client.gui.getBossOverlay()).prisonhelper$bars().values().stream()
					.map(bar -> bar.getName().getString()).toList(), now());
			events.prison(rates.inPrison(), now());
		}

		if (rates.targetReached() && config.rankAlert) {
			alertText.show(AlertText.Message.rank(config.targetRank));
			config.rankChoice().play(config.rankVolume);
		}
	}

	/** Opens a section of the menu in the next tick. A command cannot do it at once, because the chat closes right after it. */
	void open(MenuSection section) {
		screenToOpen = section;
	}

	/** Makes the next frame work out the panels again. */
	void refreshPanel() {
		panels = null;
	}

	/** A panel as the settings show it, with made-up values where there are no real ones. */
	Panel previewPanel(Font font, PanelKind kind) {
		return switch (kind) {
			case MAIN, BEST -> Panel.rates(font, config, Objects.requireNonNullElse(rates.data(), PanelData.EXAMPLE), kind);
			case EVENT -> events.previewPanel(font);
			case ALERT -> alertText.example(font);
		};
	}

	Config config() {
		return config;
	}

	EventAlerts events() {
		return events;
	}

	AlertText alertText() {
		return alertText;
	}

	Rates rates() {
		return rates;
	}
}
