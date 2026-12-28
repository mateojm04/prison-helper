package io.github.mateojm04.prisonhelper.core;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads and writes numbers the way the server shows them, such as 13.5T or 638,944,765. */
public final class Numbers {
	static final Pattern NUMBER = Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?)\\s*(qa|qi|[kmbtq])?(?![a-z])", Pattern.CASE_INSENSITIVE);
	private static final String[] SUFFIXES = {"", "K", "M", "B", "T", "Qa", "Qi"};

	private Numbers() {
	}

	/** A number read from the screen. The real value can be up to {@code resolution} away. */
	public record Amount(double value, double resolution) {
	}

	static Amount fromMatch(Matcher matcher) {
		String digits = matcher.group(1).replace(",", "");
		double unit = unit(matcher.group(2));
		// The server drops a trailing ".0", so an abbreviated number is always rounded to one decimal.
		int decimals = digits.contains(".") ? digits.length() - digits.indexOf('.') - 1 : 0;
		double resolution = unit == 1 ? 0 : unit * Math.pow(10, -Math.max(1, decimals));
		return new Amount(Double.parseDouble(digits) * unit, resolution);
	}

	private static double unit(String suffix) {
		if (suffix == null) {
			return 1;
		}

		return switch (suffix.toLowerCase(Locale.ROOT)) {
			case "k" -> 1e3;
			case "m" -> 1e6;
			case "b" -> 1e9;
			case "t" -> 1e12;
			case "q", "qa" -> 1e15;
			default -> 1e18;
		};
	}

	/** Full number below one million, two decimals and a suffix from there on. */
	public static String format(double value) {
		if (value < 999_999.5) {
			return integer(Math.round(value));
		}

		int index = 0;

		while (value >= 999.995 && index < SUFFIXES.length - 1) {
			value /= 1000;
			index++;
		}

		return String.format(Locale.ROOT, "%.2f%s", value, SUFFIXES[index]);
	}

	public static String integer(long value) {
		return String.format(Locale.ROOT, "%,d", value);
	}

	/** Minutes and seconds, such as 3:05. */
	public static String clock(long millis) {
		return String.format(Locale.ROOT, "%d:%02d", millis / 60_000, millis / 1000 % 60);
	}

	public static String duration(double minutes) {
		if (minutes > 60 * 24 * 999) {
			return "> 999 d";
		}

		long total = (long) Math.ceil(minutes);
		long days = total / 1440;
		long hours = total / 60 % 24;

		if (days > 0) {
			return days + " d " + hours + " h";
		}

		return hours > 0 ? hours + " h " + total % 60 + " min" : total + " min";
	}
}
