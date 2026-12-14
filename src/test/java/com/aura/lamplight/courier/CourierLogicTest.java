package com.aura.lamplight.courier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public final class CourierLogicTest {
	private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
	private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");
	private static final UUID CARA = UUID.fromString("00000000-0000-0000-0000-00000000000c");

	@Test
	void sanitizeDropsSectionSignControlsAndCollapsesSpace() {
		assertFalse(CourierRules.sanitize("§ared").contains("§"));
		assertEquals("chello world", CourierRules.sanitize("  §chello\n\t  world \u0007 "));
		assertEquals("a", CourierRules.sanitize("§a \n "));
		assertEquals("", CourierRules.sanitize(" \n\t "));
		assertEquals("", CourierRules.sanitize(null));
	}

	@Test
	void throttleAllowsBurstThenRefills() {
		CourierRules.Throttle t = new CourierRules.Throttle(3, 1000L, 0L);
		assertTrue(t.tryAcquire(0));
		assertTrue(t.tryAcquire(0));
		assertTrue(t.tryAcquire(0));
		assertFalse(t.tryAcquire(0));
		assertFalse(t.tryAcquire(500));
		assertTrue(t.tryAcquire(1000));
		assertFalse(t.tryAcquire(1001));
		// Refill never exceeds capacity.
		assertTrue(t.tryAcquire(1_000_000));
		assertTrue(t.tryAcquire(1_000_000));
		assertTrue(t.tryAcquire(1_000_000));
		assertFalse(t.tryAcquire(1_000_000));
	}

	@Test
	void ledgerPutsSameMessageInBothMailboxesWithIncreasingSeq() {
		MailLedger ledger = new MailLedger(100);
		CourierMessage a = ledger.append(ALICE, "Alice", BOB, "Bob", 10L, "hi");
		CourierMessage b = ledger.append(BOB, "Bob", ALICE, "Alice", 20L, "hey");
		assertEquals(1L, a.seq());
		assertEquals(2L, b.seq());
		assertEquals(List.of(a, b), ledger.since(ALICE, 0, 50));
		assertEquals(List.of(a, b), ledger.since(BOB, 0, 50));
		assertEquals(List.of(), ledger.since(CARA, 0, 50));
		assertEquals(List.of(b), ledger.since(ALICE, 1, 50));
		assertEquals(List.of(a), ledger.since(ALICE, 0, 1));
	}

	@Test
	void ledgerRejectsSelfMessage() {
		MailLedger ledger = new MailLedger(10);
		assertThrows(IllegalArgumentException.class, () -> ledger.append(ALICE, "A", ALICE, "A", 0L, "x"));
	}

	@Test
	void ledgerCapDropsOldestPerMailbox() {
		MailLedger ledger = new MailLedger(3);
		for (int i = 0; i < 5; i++) {
			ledger.append(ALICE, "Alice", BOB, "Bob", i, "m" + i);
		}
		List<CourierMessage> box = ledger.since(BOB, 0, 50);
		assertEquals(3, box.size());
		assertEquals("m2", box.get(0).text());
		assertEquals("m4", box.get(2).text());
		assertEquals(6L, ledger.nextSeq());
	}

	@Test
	void ledgerSurvivesSnapshotRoundTripAndKeepsCounter() {
		MailLedger ledger = new MailLedger(100);
		ledger.append(ALICE, "Alice", BOB, "Bob", 1L, "one");
		ledger.append(BOB, "Bob", CARA, "Cara", 2L, "two");
		MailLedger restored = new MailLedger(100, 1L, ledger.snapshot());
		assertEquals(3L, restored.nextSeq());
		assertEquals(ledger.since(BOB, 0, 50), restored.since(BOB, 0, 50));
		CourierMessage next = restored.append(CARA, "Cara", ALICE, "Alice", 3L, "three");
		assertEquals(3L, next.seq());
	}

	@Test
	void ledgerRestoreTolerantOfLowStoredCounter() {
		MailLedger ledger = new MailLedger(100);
		CourierMessage m = ledger.append(ALICE, "Alice", BOB, "Bob", 1L, "x");
		MailLedger restored = new MailLedger(100, 0L, Map.of(ALICE, List.of(m)));
		assertEquals(2L, restored.nextSeq());
	}

	@Test
	void indexDedupesOrdersAndGroupsByPeer() {
		ConversationIndex index = new ConversationIndex(ALICE);
		CourierMessage m1 = new CourierMessage(1, ALICE, "Alice", BOB, "Bob", 1, "a");
		CourierMessage m2 = new CourierMessage(2, CARA, "Cara", ALICE, "Alice", 2, "b");
		CourierMessage m3 = new CourierMessage(3, BOB, "Bob", ALICE, "Alice", 3, "c");
		assertTrue(index.add(m3));
		assertTrue(index.add(m1));
		assertTrue(index.add(m2));
		assertFalse(index.add(m2));
		assertFalse(index.add(m3));
		assertEquals(3L, index.lastSeq());
		assertEquals(List.of(m1, m3), index.conversation(BOB));
		assertEquals(List.of(m2), index.conversation(CARA));
		assertEquals(List.of(BOB, CARA), index.peersByRecency());
		assertEquals("Bob", m1.peerNameOf(ALICE));
		assertEquals("Cara", m2.peerNameOf(ALICE));
	}
}
