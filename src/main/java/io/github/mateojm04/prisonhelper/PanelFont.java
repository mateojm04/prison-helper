package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** The fonts that the panel can use. All but the first are bundled in assets/prisonhelper/font. */
public enum PanelFont {
	MINECRAFT("Minecraft"),
	POPPINS("Poppins"),
	COMIC_NEUE("Comic Neue"),
	SHARE_TECH_MONO("Tech Mono"),
	FJALLA_ONE("Fjalla One"),
	VT323("VT323");

	private final String title;
	private final FontDescription description;

	PanelFont(String title) {
		this.title = title;
		description = ordinal() == 0 ? FontDescription.DEFAULT
				: new FontDescription.Resource(Identifier.fromNamespaceAndPath(PrisonHelperClient.MOD_ID, name().toLowerCase(Locale.ROOT)));
	}

	Component title() {
		return apply(Component.literal(title));
	}

	Component apply(Component text) {
		return text.copy().withStyle(style -> style.withFont(description));
	}
}
