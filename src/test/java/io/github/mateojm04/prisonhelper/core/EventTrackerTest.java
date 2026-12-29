package io.github.mateojm04.prisonhelper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class EventTrackerTest {
	private static final long MINUTE = 60_000;
	private static final String ARCHAEOLOGY = "► Archaeology Event Started (ends in 10 minutes)";

	private final EventTracker tracker = new EventTracker();

	@Test
	void readsTheRealMessage() {
		EventTracker.Event event = tracker.read(ARCHAEOLOGY, 1000);
		assertEquals(new EventTracker.Event(EventType.ARCHAEOLOGY, "Archaeology", 1000 + 10 * MINUTE), event);
		assertEquals("10:00", event.clock(1000));
		assertEquals("9:59", event.clock(2000));
		assertEquals("0:01", event.clock(10 * MINUTE + 999));
	}

	@Test
	void readsColorsAndTheWholeMessageAtOnce() {
		assertNotNull(tracker.read("\n§a§l► §2§nArchaeology Event Started§r §7(ends in 10 minutes)\n§eThe top 10 players who find the most artifacts", 0));
	}

	@Test
	void knowsTheEvents() {
		assertEquals(EventType.MINES, type("Mines"));
		assertEquals(EventType.MINES, type("Mining"));
		assertEquals(EventType.DUNGEON, type("Dungeon Slaying"));
		assertEquals(EventType.FARM, type("Farm"));
		assertEquals(EventType.FARM, type("Farming"));
		assertEquals(EventType.FOREST, type("Forest"));
		assertEquals(EventType.ARCHAEOLOGY, type("Archeology"));
		assertEquals(EventType.FISHING, type("Fishing"));
		assertNull(EventType.of("Boss"));
		assertNull(tracker.read("► Boss Event Started (ends in 10 minutes)", 0));
	}

	private EventType type(String name) {
		return new EventTracker().read("► " + name + " Event Started (ends in 10 minutes)", 0).type();
	}

	@Test
	void ignoresPlayersAndOtherMessages() {
		assertNull(tracker.read("[100] Mateo: Archaeology Event Started (ends in 10 minutes)", 0));
		assertNull(tracker.read("[100] Mateo » ► Archaeology Event Started (ends in 10 minutes)", 0));
		assertNull(tracker.read("The top 10 players who find the most artifacts in /digsite will receive rewards", 0));
		assertTrue(tracker.active().isEmpty());
	}

	@Test
	void warnsOnceAndThenForgets() {
		EventTracker.Event event = tracker.read(ARCHAEOLOGY, 0);
		assertEquals(List.of(), tracker.update(8 * MINUTE - 1));
		assertEquals(List.of(event), tracker.update(8 * MINUTE));
		assertEquals(List.of(), tracker.update(8 * MINUTE + 50));
		assertEquals(List.of(event), tracker.active());
		tracker.update(10 * MINUTE);
		assertEquals(List.of(), tracker.active());
	}

	@Test
	void aRepeatedMessageIsTheSameEvent() {
		assertNotNull(tracker.read(ARCHAEOLOGY, 0));
		assertNull(tracker.read(ARCHAEOLOGY, 1000));
		assertNotNull(tracker.read(ARCHAEOLOGY, 11 * MINUTE));
	}

	@Test
	void eventsCanOverlap() {
		tracker.read(ARCHAEOLOGY, MINUTE);
		tracker.read("► Farm Event Started (ends in 10 minutes)", 0);
		assertEquals(List.of("Farm", "Archaeology"), tracker.active().stream().map(EventTracker.Event::name).toList());
	}

	@Test
	void aShortEventIsOnlyAnnounced() {
		tracker.read("► Mines Event Started (ends in 2 minutes)", 0);
		assertEquals(List.of(), tracker.update(1000));
	}
}
