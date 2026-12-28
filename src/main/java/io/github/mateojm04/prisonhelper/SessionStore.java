package io.github.mateojm04.prisonhelper;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import io.github.mateojm04.prisonhelper.core.Session;

/** The saved sessions, newest first, stored in config/prisonhelper-sessions.json. */
final class SessionStore {
	private static final JsonFile<Session[]> FILE = new JsonFile<>("prisonhelper-sessions.json", Session[].class);

	private final List<Session> sessions = new ArrayList<>();
	private OptionalDouble incomeGrowth = OptionalDouble.empty();
	/** Positions in the list of the two sessions being compared, or -1. */
	private int before = -1;
	private int after = -1;

	SessionStore() {
		Session[] saved = FILE.read();

		if (saved != null) {
			for (Session session : saved) {
				if (session != null) {
					sessions.add(session.name() == null ? session.withName("") : session);
				}
			}
		}

		compareNewest();
		update();
	}

	private void compareNewest() {
		after = sessions.isEmpty() ? -1 : 0;
		before = sessions.size() < 2 ? -1 : 1;
	}

	private void update() {
		incomeGrowth = Session.incomeGrowth(sessions);
	}

	int size() {
		return sessions.size();
	}

	Session get(int index) {
		return sessions.get(index);
	}

	void add(Session session) {
		sessions.addFirst(session);
		compareNewest();
		update();
		save();
	}

	void remove(int index) {
		sessions.remove(index);
		before = shifted(before, index);
		after = shifted(after, index);
		update();
		save();
	}

	private static int shifted(int selected, int removed) {
		return selected == removed ? -1 : selected > removed ? selected - 1 : selected;
	}

	/** The caller saves when the player finishes typing. */
	void rename(int index, String name) {
		sessions.set(index, sessions.get(index).withName(name));
	}

	void save() {
		FILE.write(sessions.toArray(Session[]::new));
	}

	int before() {
		return before;
	}

	int after() {
		return after;
	}

	void setBefore(int index) {
		before = index;
	}

	void setAfter(int index) {
		after = index;
	}

	@Nullable Session beforeSession() {
		return before < 0 ? null : sessions.get(before);
	}

	@Nullable Session afterSession() {
		return after < 0 ? null : sessions.get(after);
	}

	OptionalDouble incomeGrowth() {
		return incomeGrowth;
	}
}
