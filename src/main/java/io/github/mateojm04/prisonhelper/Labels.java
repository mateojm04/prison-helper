package io.github.mateojm04.prisonhelper;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/** The translated names of the options that are enums. */
final class Labels {
	private Labels() {
	}

	/** The text of prisonhelper.group.value, with the value in lower case. */
	static Component of(String group, Enum<?> value) {
		return Component.translatable("prisonhelper." + group + "." + value.name().toLowerCase(Locale.ROOT));
	}
}
