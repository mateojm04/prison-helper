package io.github.mateojm04.prisonhelper;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import net.fabricmc.loader.api.FabricLoader;

/** The window of the menu, with the list of sections on the left. Each section is a subclass that fills the rest. */
abstract class MenuScreen extends Screen {
	/** The height of buttons, switches and sliders. */
	static final int CONTROL = 18;
	static final int STEP = CONTROL + 2;
	static final int GAP = 4;
	private static final int MAX_WIDTH = 488;
	private static final int MAX_HEIGHT = 236;
	private static final int SIDEBAR = 106;
	private static final int PADDING = 8;
	private static final int HEADER = 22;
	private static final int HEADING = 14;
	private static final int BACKGROUND = 0xF0191C23;
	private static final int SIDEBAR_BACKGROUND = 0xF0101217;
	private static final int LINE = 0xFF343A46;
	private static final Component NAME = Component.translatable("prisonhelper.title");
	/** The version of the mod, without the one of Minecraft that some builds add after a plus sign. */
	private static final String VERSION = FabricLoader.getInstance().getModContainer(PrisonHelperClient.MOD_ID).orElseThrow()
			.getMetadata().getVersion().getFriendlyString().split("\\+")[0];

	private record Text(Component text, int x, int y, int width, boolean heading) {
	}

	protected final PrisonHelperClient mod;
	protected final Config config;
	private final MenuSection section;
	private final List<Text> texts = new ArrayList<>();
	/** Makes a file of the player the sound of the alert of this section, if it has one. */
	private @Nullable Consumer<String> useFile;
	private int windowX;
	private int windowY;
	private int windowWidth;
	private int windowHeight;
	/** The area that the section can use. */
	protected int left;
	protected int top;
	protected int contentWidth;
	protected int bottom;

	MenuScreen(PrisonHelperClient mod, MenuSection section) {
		super(section.label());
		this.mod = mod;
		this.config = mod.config();
		this.section = section;
	}

	/** Adds the controls of the section. */
	protected abstract void addContent();

	/** Draws what is not a control, on top of the window. */
	protected void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	@Override
	protected final void init() {
		texts.clear();
		windowWidth = Math.min(MAX_WIDTH, width - 8);
		windowHeight = Math.min(MAX_HEIGHT, height - 4);
		windowX = (width - windowWidth) / 2;
		windowY = (height - windowHeight) / 2;
		left = windowX + SIDEBAR + PADDING;
		top = windowY + HEADER + 4;
		contentWidth = windowWidth - SIDEBAR - 2 * PADDING;
		bottom = windowY + windowHeight - 6;
		int y = windowY + HEADER + 4;

		for (MenuSection target : MenuSection.values()) {
			addRenderableWidget(MenuButton.navigation(windowX, y, SIDEBAR, target.label(), target.icon(), target == section, () -> {
				if (target != section) {
					minecraft.setScreen(target.open(mod));
				}
			}));
			y += STEP;
		}

		addRenderableWidget(MenuButton.navigation(windowX, bottom - CONTROL - STEP, SIDEBAR, Component.translatable("prisonhelper.menu.move"), null, false,
				() -> minecraft.setScreen(new MovePanelsScreen(mod, this)))).setTooltip(Tooltip.create(Component.translatable("prisonhelper.menu.move.tooltip")));
		addRenderableWidget(MenuButton.navigation(windowX, bottom - CONTROL, SIDEBAR, CommonComponents.GUI_DONE, null, false, this::onClose));
		addContent();
	}

	/** Adds a title for a group of controls and returns where they start. */
	protected int heading(String key, int x, int y, int space) {
		texts.add(new Text(Component.translatable(key), x, y + 3, space, true));
		return y + HEADING;
	}

	protected void label(String key, int x, int y, int space) {
		texts.add(new Text(Component.translatable(key), x, y + (CONTROL - 8) / 2, space, false));
	}

	protected MenuButton toggle(Component label, int x, int y, int space, BooleanSupplier on, Runnable action) {
		return addRenderableWidget(MenuButton.toggle(x, y, space, label, on, action));
	}

	/** A switch for one of several values, which is on while the value is not in the set of those left out. */
	protected <E> MenuButton toggle(Component label, int x, int y, int space, Set<E> leftOut, E value) {
		return toggle(label, x, y, space, () -> !leftOut.contains(value), () -> {
			if (!leftOut.remove(value)) {
				leftOut.add(value);
			}
		});
	}

	protected MenuButton button(Component label, int x, int y, int space, Runnable action) {
		return addRenderableWidget(MenuButton.plain(x, y, space, label, action));
	}

	/** Adds a row with the sound of an alert, a button for the player's own files and the volume. The sound plays when any of them changes. */
	protected void soundControls(int y, Supplier<AlertChoice> sound, Consumer<AlertChoice> setSound, IntSupplier volume, IntConsumer setVolume) {
		int space = (contentWidth - CONTROL - 2 * GAP) / 2;
		Runnable play = () -> sound.get().play(volume.getAsInt());
		button(Component.translatable("prisonhelper.events.sound", sound.get().label()), left, y, space, () -> {
			setSound.accept(sound.get().next(CustomSounds.names()));
			play.run();
			rebuildWidgets();
		}).setTooltip(tooltip("prisonhelper.sound.change"));
		button(Component.literal("+"), left + space + GAP, y, CONTROL, CustomSounds::openFolder).setTooltip(tooltip("prisonhelper.sound.add"));
		addRenderableWidget(new MenuSlider(left + contentWidth - space, y, space, () -> volume.getAsInt() / 100d, value -> setVolume.accept((int) Math.round(value * 100)),
				() -> volume.getAsInt() == 0 ? Component.translatable("prisonhelper.events.mute") : Component.translatable("prisonhelper.events.volume", volume.getAsInt()),
				play));
		useFile = name -> {
			setSound.accept(sound.get().withFile(name));
			play.run();
		};
	}

	/** A file dropped on a section with an alert becomes its sound. */
	@Override
	public void onFilesDrop(List<Path> files) {
		Consumer<String> choose = useFile;

		if (choose != null && !files.isEmpty()) {
			CustomSounds.add(files.getFirst(), name -> {
				choose.accept(name);

				if (minecraft.screen == this) {
					rebuildWidgets();
				} else {
					config.save();
				}
			});
		}
	}

	/** Adds one of several options. The controls are built again when the choice changes. */
	protected MenuButton choice(Component label, int x, int y, int space, boolean selected, Runnable action) {
		return addRenderableWidget(MenuButton.choice(x, y, space, label, selected, () -> {
			action.run();
			rebuildWidgets();
		}));
	}

	protected static Tooltip tooltip(String key) {
		return Tooltip.create(Component.translatable(key));
	}

	/** Shows how a panel looks in the space that the controls leave at their right, if any. */
	protected void drawPreview(GuiGraphicsExtractor graphics, PanelKind kind, int controls) {
		if (controls < contentWidth) {
			mod.previewPanel(font, kind).drawCentered(graphics, left + controls + 8, left + contentWidth, top, bottom);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int right = windowX + windowWidth;
		graphics.fill(windowX, windowY, windowX + SIDEBAR, windowY + windowHeight, SIDEBAR_BACKGROUND);
		graphics.fill(windowX + SIDEBAR, windowY, right, windowY + windowHeight, BACKGROUND);
		graphics.outline(windowX - 1, windowY - 1, windowWidth + 2, windowHeight + 2, LINE);
		graphics.fill(left, windowY + HEADER - 2, right - PADDING, windowY + HEADER - 1, LINE);
		graphics.text(font, NAME, windowX + 7, windowY + 7, MenuButton.ACCENT, true);
		graphics.text(font, VERSION, windowX + 7 + font.width(NAME) + 4, windowY + 7, MenuButton.TEXT, true);
		graphics.text(font, title, left, windowY + 7, 0xFFFFFFFF, true);

		for (Text text : texts) {
			Draw.fit(graphics, font, text.text, text.x, text.y, text.width, text.heading ? MenuButton.ACCENT : MenuButton.TEXT, false);
		}

		super.extractRenderState(graphics, mouseX, mouseY, delta);
		extractContent(graphics, mouseX, mouseY);
	}

	@Override
	public void removed() {
		config.save();
		mod.refreshPanel();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
