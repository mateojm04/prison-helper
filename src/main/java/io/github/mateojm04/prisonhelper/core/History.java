package io.github.mateojm04.prisonhelper.core;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

/** What was gained on each day. Only one total per day is kept, and only for the last days played, so that it stays small. */
public final class History {
	public static final int MAX_DAYS = 365;

	/** A day as it is stored, with a date such as 2026-12-30. */
	public record Day(@Nullable String date, @Nullable Gains gains) {
	}

	private final TreeMap<LocalDate, Gains> days = new TreeMap<>();

	/** Leaves out the days that cannot be read. */
	public static History of(Day @Nullable [] saved) {
		History history = new History();

		if (saved != null) {
			for (Day day : saved) {
				if (day != null && day.date != null && day.gains != null) {
					try {
						history.add(LocalDate.parse(day.date), day.gains);
					} catch (DateTimeParseException e) {
						// Only possible when somebody edits the file.
					}
				}
			}
		}

		return history;
	}

	public void add(LocalDate date, Gains gains) {
		days.merge(date, gains, Gains::plus);

		while (days.size() > MAX_DAYS) {
			days.pollFirstEntry();
		}
	}

	public Gains on(LocalDate date) {
		return days.getOrDefault(date, Gains.NONE);
	}

	/** Null when there are no days. */
	public @Nullable LocalDate first() {
		return days.isEmpty() ? null : days.firstKey();
	}

	public List<Day> days() {
		return days.entrySet().stream().map(entry -> new Day(entry.getKey().toString(), entry.getValue())).toList();
	}
}
