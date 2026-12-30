package io.github.mateojm04.prisonhelper.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

/** Finds the Prison values in the text lines of the scoreboard. */
public final class ScoreboardParser {
	private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
	private static final String SMALL_CAPS_PLAIN = "abcdefghijklmnopqrstuvwyz";

	private static final Pattern FORMATTING = Pattern.compile("§.");
	private static final Pattern RANK = label("prison\\s*rank");
	private static final Pattern MONEY = label("money");
	private static final Pattern TOKENS = label("tokens");
	private static final Pattern GEMS = label("gems");
	private static final Pattern ANY_LABEL = Pattern.compile("[a-z]{3,}");

	private ScoreboardParser() {
	}

	private static Pattern label(String name) {
		return Pattern.compile("(?<![a-z])" + name + "(?![a-z])");
	}

	/** Returns null when the lines are not the Prison scoreboard. */
	public static @Nullable PrisonSnapshot parse(List<String> rawLines) {
		List<String> lines = rawLines.stream().map(ScoreboardParser::normalize).toList();
		List<Numbers.Amount> rank = valuesOf(lines, RANK);

		if (rank.isEmpty()) {
			return null;
		}

		List<Numbers.Amount> money = valuesOf(lines, MONEY);
		return new PrisonSnapshot(
				(int) rank.getFirst().value(),
				money.isEmpty() ? null : money.getFirst(),
				money.size() < 2 ? null : money.get(1),
				exact(valuesOf(lines, TOKENS)),
				exact(valuesOf(lines, GEMS)));
	}

	private static @Nullable Long exact(List<Numbers.Amount> values) {
		return values.isEmpty() ? null : (long) values.getFirst().value();
	}

	private static List<Numbers.Amount> valuesOf(List<String> lines, Pattern label) {
		for (int i = 0; i < lines.size(); i++) {
			Matcher matcher = label.matcher(lines.get(i));

			if (!matcher.find()) {
				continue;
			}

			List<Numbers.Amount> values = numbers(lines.get(i).substring(matcher.end()));

			// Some scoreboards put the value on the line below its label.
			if (values.isEmpty() && i + 1 < lines.size() && !ANY_LABEL.matcher(lines.get(i + 1)).find()) {
				values = numbers(lines.get(i + 1));
			}

			if (!values.isEmpty()) {
				return values;
			}
		}

		return List.of();
	}

	private static List<Numbers.Amount> numbers(String text) {
		List<Numbers.Amount> found = new ArrayList<>();
		Matcher matcher = Numbers.NUMBER.matcher(text);

		while (matcher.find()) {
			found.add(Numbers.fromMatch(matcher));
		}

		return found;
	}

	/** Removes the formatting codes of the game, such as the colours. */
	static String withoutCodes(String text) {
		return FORMATTING.matcher(text).replaceAll("");
	}

	/** Removes colour codes and turns decorative letters into plain lower case ones. */
	static String normalize(String line) {
		String plain = Normalizer.normalize(withoutCodes(line), Normalizer.Form.NFKC);
		StringBuilder result = new StringBuilder(plain.length());

		for (char c : plain.toCharArray()) {
			int index = SMALL_CAPS.indexOf(c);
			result.append(index < 0 ? c : SMALL_CAPS_PLAIN.charAt(index));
		}

		return result.toString().toLowerCase(Locale.ROOT).strip();
	}
}
