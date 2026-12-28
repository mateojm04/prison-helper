package io.github.mateojm04.prisonhelper;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Reads the text lines of the scoreboard on the right side of the screen, from top to bottom. */
final class SidebarReader {
	private SidebarReader() {
	}

	static List<String> read(Minecraft client) {
		if (client.level == null) {
			return List.of();
		}

		Scoreboard scoreboard = client.level.getScoreboard();
		Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

		if (objective == null) {
			return List.of();
		}

		return scoreboard.listPlayerScores(objective).stream()
				.filter(entry -> !entry.isHidden())
				.sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed()
						.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
				.map(entry -> text(scoreboard, entry))
				.toList();
	}

	private static String text(Scoreboard scoreboard, PlayerScoreEntry entry) {
		Component name = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName());
		return name.getString();
	}
}
