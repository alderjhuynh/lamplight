package com.aura.lamplight.courier.voice;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aura.lamplight.courier.voice.CallBook.Call;
import com.aura.lamplight.courier.voice.CallBook.DialResult;
import com.aura.lamplight.courier.voice.CallBook.Dialed;
import com.aura.lamplight.courier.voice.CallBook.Phase;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public final class VoiceLogicTest {
	private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
	private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");
	private static final UUID CARA = UUID.fromString("00000000-0000-0000-0000-00000000000c");
	private static final UUID DAN = UUID.fromString("00000000-0000-0000-0000-00000000000d");

	private static final long MS = 1_000_000L;

	@Test
	void dialStartsRingingForBothSides() {
		CallBook book = new CallBook();
		Dialed d = book.dial(ALICE, BOB, 100L);
		assertEquals(DialResult.OK, d.result());
		assertEquals(Phase.RINGING, d.call().phase());
		assertEquals(BOB, d.call().peerOf(ALICE));
		assertEquals(ALICE, d.call().peerOf(BOB));
		assertEquals(d.call(), book.callOf(ALICE).orElseThrow());
		assertEquals(d.call(), book.callOf(BOB).orElseThrow());
		assertTrue(book.callOf(CARA).isEmpty());
	}

	@Test
	void cannotCallYourselfOrAnyoneBusy() {
		CallBook book = new CallBook();
		assertEquals(DialResult.SELF, book.dial(ALICE, ALICE, 0L).result());
		book.dial(ALICE, BOB, 0L);
		assertEquals(DialResult.CALLEE_BUSY, book.dial(CARA, BOB, 0L).result());
		assertEquals(DialResult.CALLEE_BUSY, book.dial(CARA, ALICE, 0L).result());
		assertEquals(DialResult.CALLER_BUSY, book.dial(ALICE, CARA, 0L).result());
		assertEquals(DialResult.CALLER_BUSY, book.dial(BOB, CARA, 0L).result());
		assertEquals(1, book.size());
	}

	@Test
	void onlyTheCalleeCanAnswerAndOnlyWhileRinging() {
		CallBook book = new CallBook();
		Call call = book.dial(ALICE, BOB, 0L).call();
		assertTrue(book.accept(ALICE, call.id(), 10L).isEmpty(), "caller cannot answer their own call");
		assertTrue(book.accept(CARA, call.id(), 10L).isEmpty(), "bystander cannot answer");
		assertTrue(book.accept(BOB, UUID.randomUUID(), 10L).isEmpty(), "unknown call id");
		Call active = book.accept(BOB, call.id(), 10L).orElseThrow();
		assertEquals(Phase.ACTIVE, active.phase());
		assertTrue(book.accept(BOB, call.id(), 20L).isEmpty(), "already answered");
	}

	@Test
	void eitherSideCanEndButNobodyElse() {
		CallBook book = new CallBook();
		Call call = book.dial(ALICE, BOB, 0L).call();
		assertTrue(book.end(CARA, call.id()).isEmpty());
		assertEquals(1, book.size());
		assertEquals(call, book.end(BOB, call.id()).orElseThrow());
		assertEquals(0, book.size());
		assertTrue(book.callOf(ALICE).isEmpty());
		assertTrue(book.callOf(BOB).isEmpty());
		assertEquals(DialResult.OK, book.dial(BOB, ALICE, 5L).result());
	}

	@Test
	void endReportsThePhaseItWasEndedIn() {
		CallBook book = new CallBook();
		Call ringing = book.dial(ALICE, BOB, 0L).call();
		assertEquals(Phase.RINGING, book.end(ALICE, ringing.id()).orElseThrow().phase());
		Call second = book.dial(ALICE, BOB, 0L).call();
		book.accept(BOB, second.id(), 1L);
		assertEquals(Phase.ACTIVE, book.end(ALICE, second.id()).orElseThrow().phase());
	}

	@Test
	void ringingCallsExpireButConnectedOnesNever() {
		CallBook book = new CallBook();
		Call ringing = book.dial(ALICE, BOB, 1_000L).call();
		Call connected = book.dial(CARA, DAN, 0L).call();
		book.accept(DAN, connected.id(), 0L);

		assertEquals(List.of(), book.expire(30_999L, 30_000L));
		assertEquals(List.of(ringing), book.expire(31_000L, 30_000L));
		assertEquals(List.of(), book.expire(10_000_000L, 30_000L), "connected call must not time out");
		assertTrue(book.callOf(ALICE).isEmpty());
		assertEquals(Phase.ACTIVE, book.callOf(CARA).orElseThrow().phase());
	}

	@Test
	void audioOnlyRelaysOnceConnected() {
		CallBook book = new CallBook();
		Call call = book.dial(ALICE, BOB, 0L).call();
		assertNull(book.relayTarget(ALICE));
		assertNull(book.relayTarget(BOB));
		book.accept(BOB, call.id(), 1L);
		assertEquals(BOB, book.relayTarget(ALICE));
		assertEquals(ALICE, book.relayTarget(BOB));
		assertNull(book.relayTarget(CARA));
		assertEquals(1, book.activeCalls().size());
	}

	@Test
	void droppingAPlayerEndsTheirCallOnce() {
		CallBook book = new CallBook();
		Call call = book.dial(ALICE, BOB, 0L).call();
		book.accept(BOB, call.id(), 1L);
		assertEquals(call.id(), book.dropPlayer(BOB).orElseThrow().id());
		assertTrue(book.dropPlayer(BOB).isEmpty());
		assertTrue(book.dropPlayer(ALICE).isEmpty());
		assertNull(book.relayTarget(ALICE));
		assertEquals(0, book.size());
	}

	@Test
	void clearForgetsEverything() {
		CallBook book = new CallBook();
		book.dial(ALICE, BOB, 0L);
		book.dial(CARA, DAN, 0L);
		book.clear();
		assertEquals(0, book.size());
		assertTrue(book.callOf(ALICE).isEmpty());
		assertEquals(DialResult.OK, book.dial(ALICE, CARA, 0L).result());
	}

	@Test
	void eventsAfterDeclinedEndTheCall() {
		assertFalse(CallEventPayload.Event.CONNECTED.endsCall());
		assertFalse(CallEventPayload.Event.PEER_MUTED.endsCall());
		assertTrue(CallEventPayload.Event.DECLINED.endsCall());
		assertTrue(CallEventPayload.Event.SELF.endsCall());
	}

	private static byte[] pkt(int n) {
		return new byte[] { (byte) n, (byte) (n >> 8) };
	}

	@Test
	void jitterWaitsForABufferThenPlaysInOrder() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(0, pkt(0), 0L);
		assertNull(buf.poll(10 * MS), "still filling");
		buf.offer(1, pkt(1), 20 * MS);
		buf.offer(2, pkt(2), 40 * MS);
		JitterBuffer.Frame f = buf.poll(40 * MS);
		assertNotNull(f);
		assertArrayEquals(pkt(0), f.packet());
		assertFalse(f.recoverPrevious());
		assertArrayEquals(pkt(1), buf.poll(60 * MS).packet());
		assertArrayEquals(pkt(2), buf.poll(80 * MS).packet());
	}

	@Test
	void jitterReordersPacketsThatArriveSwapped() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(1, pkt(1), 0L);
		buf.offer(0, pkt(0), 5 * MS);
		buf.offer(2, pkt(2), 25 * MS);
		assertArrayEquals(pkt(0), buf.poll(50 * MS).packet());
		assertArrayEquals(pkt(1), buf.poll(70 * MS).packet());
		assertArrayEquals(pkt(2), buf.poll(90 * MS).packet());
	}

	@Test
	void jitterRecoversALostFrameFromTheNextOnesFec() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(0, pkt(0), 0L);
		buf.offer(2, pkt(2), 20 * MS);
		assertArrayEquals(pkt(0), buf.poll(50 * MS).packet());
		JitterBuffer.Frame lost = buf.poll(70 * MS);
		assertTrue(lost.recoverPrevious(), "frame 1 is gone, ask the decoder to recover it from frame 2");
		assertArrayEquals(pkt(2), lost.packet());
		JitterBuffer.Frame next = buf.poll(90 * MS);
		assertFalse(next.recoverPrevious());
		assertArrayEquals(pkt(2), next.packet());
	}

	@Test
	void jitterIgnoresDuplicatesAndPacketsThatAreTooLate() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(0, pkt(0), 0L);
		buf.offer(0, new byte[] { 99 }, 1 * MS);
		buf.offer(1, pkt(1), 20 * MS);
		buf.offer(2, pkt(2), 40 * MS);
		assertArrayEquals(pkt(0), buf.poll(40 * MS).packet(), "first copy wins");
		assertArrayEquals(pkt(1), buf.poll(60 * MS).packet());
		buf.offer(0, pkt(0), 65 * MS);
		buf.offer(1, pkt(1), 65 * MS);
		assertArrayEquals(pkt(2), buf.poll(80 * MS).packet(), "already-played sequence numbers are not replayed");
	}

	@Test
	void jitterStartsAFreshTalkSpurtAfterALongSilence() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(0, pkt(0), 0L);
		buf.offer(1, pkt(1), 20 * MS);
		assertArrayEquals(pkt(0), buf.poll(40 * MS).packet());
		buf.offer(2, pkt(2), 700 * MS);
		assertNull(buf.poll(705 * MS), "must refill the buffer before playing again");
		buf.offer(3, pkt(3), 720 * MS);
		assertArrayEquals(pkt(2), buf.poll(745 * MS).packet());
	}

	@Test
	void jitterNeverQueuesMoreThanItsCap() {
		JitterBuffer buf = new JitterBuffer();
		for (int i = 0; i < 40; i++) {
			buf.offer(i, pkt(i), i * MS);
		}
		JitterBuffer.Frame f = buf.poll(100 * MS);
		assertNotNull(f);
		assertTrue(f.packet()[0] >= 20, "still playing stale audio: " + f.packet()[0]);
	}

	@Test
	void jitterClearEmptiesIt() {
		JitterBuffer buf = new JitterBuffer();
		buf.offer(0, pkt(0), 0L);
		buf.offer(1, pkt(1), 20 * MS);
		buf.clear();
		assertNull(buf.poll(1000 * MS));
	}
}
