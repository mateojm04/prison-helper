package io.github.mateojm04.prisonhelper;

import java.util.Locale;
import java.util.function.Function;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The sections of the menu, in the order of the list on its left. */
enum MenuSection {
	GENERAL(Items.COMPASS, GeneralScreen::new),
	PANEL(Items.DIAMOND_PICKAXE, PanelScreen::new),
	BEST(Items.NETHER_STAR, BestScreen::new),
	EVENTS(Items.CLOCK, EventsScreen::new),
	SESSIONS(Items.WRITABLE_BOOK, SessionsScreen::new),
	STYLE(Items.PAINTING, StyleScreen::new);

	private final Item icon;
	private final Function<PrisonHelperClient, MenuScreen> screen;

	MenuSection(Item icon, Function<PrisonHelperClient, MenuScreen> screen) {
		this.icon = icon;
		this.screen = screen;
	}

	Component label() {
		return Component.translatable("prisonhelper.menu." + name().toLowerCase(Locale.ROOT));
	}

	ItemStack icon() {
		return new ItemStack(icon);
	}

	MenuScreen open(PrisonHelperClient mod) {
		return screen.apply(mod);
	}
}
