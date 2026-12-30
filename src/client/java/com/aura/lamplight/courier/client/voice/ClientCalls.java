package com.aura.lamplight.courier.client.voice;

import com.aura.lamplight.courier.client.phone.PhoneKeybindings;
import com.aura.lamplight.courier.client.phone.PhoneScreen;
import com.aura.lamplight.courier.client.phone.PhoneState;
import com.aura.lamplight.courier.voice.CallCommandPayload;
import com.aura.lamplight.courier.voice.CallCommandPayload.Action;
import com.aura.lamplight.courier.voice.CallEventPayload;
import com.aura.lamplight.courier.voice.CallEventPayload.Event;
import com.aura.lamplight.courier.voice.VoiceFramePayload;
import com.aura.lamplight.courier.voice.VoiceRules;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public final class ClientCalls {

	public enum Phase {
		IDLE, DIALING, RINGING, INCOMING, CONNECTED, ENDED
	}

	private static final long ENDED_BANNER_MILLIS = 1_400L;
	private static final long DIAL_GIVE_UP_MILLIS = VoiceRules.RING_TIMEOUT_MILLIS + 5_000L;
	private static final long RING_CYCLE_MILLIS = 2_400L;
	private static final long[] RING_OFFSETS = { 0L, 250L, 500L, 750L };
	private static final float[] RING_PITCH = { 1.5F, 2.0F, 1.5F, 2.0F };
	private static final long REMINDER_MILLIS = 20_000L;

	private static final SystemToast.SystemToastId INCOMING_TOAST = new SystemToast.SystemToastId(60_000L);
	private static final SystemToast.SystemToastId MISSED_TOAST = new SystemToast.SystemToastId(8_000L);

	private static final CallAudio.Settings SETTINGS = new CallAudio.Settings() {
		@Override
		public String microphone() {
			return PhoneState.microphone();
		}

		@Override
		public float micGain() {
			return PhoneState.micGain();
		}

		@Override
		public float callVolume() {
			return PhoneState.callVolume();
		}

		@Override
		public String speaker() {
			return Minecraft.getInstance().options.soundDevice().get();
		}
	};

	private static Phase phase = Phase.IDLE;
	private static UUID callId = CallCommandPayload.NONE;
	private static UUID peer = CallCommandPayload.NONE;
	private static String peerName = "";
	private static boolean muted;
	private static boolean peerMuted;
	private static long cancelPendingUntil;
	private static final long CANCEL_PENDING_MILLIS = 5_000L;
	private static long phaseSince;
	private static long connectedAt;
	private static String endKey = "call_ended";

	private static long ringCycleStart;
	private static int ringIndex;
	private static long lastReminder;

	private static volatile CallAudio audio;

	private ClientCalls() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ClientCalls::tick);
	}

	public static boolean available() {
		return ClientPlayNetworking.canSend(CallCommandPayload.TYPE);
	}

	public static Phase phase() {
		return phase;
	}

	public static boolean isActive() {
		return phase != Phase.IDLE;
	}

	public static boolean isBusy() {
		return phase != Phase.IDLE && phase != Phase.ENDED;
	}

	public static UUID peer() {
		return peer;
	}

	public static String peerName() {
		return peerName;
	}

	public static boolean muted() {
		return muted;
	}

	public static boolean peerMuted() {
		return peerMuted;
	}

	public static String endKey() {
		return endKey;
	}

	public static long connectedSeconds() {
		return phase == Phase.CONNECTED ? Math.max(0L, (System.currentTimeMillis() - connectedAt) / 1000L) : 0L;
	}

	public static String audioProblem() {
		CallAudio current = audio;
		if (current == null) {
			return "";
		}
		return !current.inputError.isEmpty() && !current.muted ? current.inputError : current.outputError;
	}

	public static int signature() {
		return java.util.Objects.hash(phase, peerName, muted, peerMuted, connectedSeconds(), endKey, audioProblem());
	}

	public static boolean dial(UUID target, String name) {
		if (isBusy() || !available() || System.currentTimeMillis() < cancelPendingUntil) {
			return false;
		}
		enter(Phase.DIALING, CallCommandPayload.NONE, target, name);
		ClientPlayNetworking.send(CallCommandPayload.dial(target));
		return true;
	}

	public static void answer() {
		if (phase == Phase.INCOMING) {
			ClientPlayNetworking.send(CallCommandPayload.on(Action.ACCEPT, callId));
			hideIncomingToast();
		}
	}

	public static void decline() {
		if (phase == Phase.INCOMING) {
			ClientPlayNetworking.send(CallCommandPayload.on(Action.DECLINE, callId));
			hideIncomingToast();
			becomeIdle();
		}
	}

	public static void hangUp() {
		switch (phase) {
			case INCOMING -> decline();
			case DIALING -> {
				cancelPendingUntil = System.currentTimeMillis() + CANCEL_PENDING_MILLIS;
				finish("call_cancelled");
			}
			case RINGING, CONNECTED -> {
				ClientPlayNetworking.send(CallCommandPayload.on(Action.HANG_UP, callId));
				finish("call_ended");
			}
			default -> {
			}
		}
	}

	public static void toggleMute() {
		if (phase != Phase.CONNECTED) {
			return;
		}
		muted = !muted;
		CallAudio current = audio;
		if (current != null) {
			current.muted = muted;
		}
		ClientPlayNetworking.send(CallCommandPayload.on(muted ? Action.MUTE : Action.UNMUTE, callId));
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && !(mc.gui.screen() instanceof PhoneScreen)) {
			mc.player.sendOverlayMessage(Component.translatable(muted
					? "gui.lamplight.phone.call.you_muted" : "gui.lamplight.phone.call.you_unmuted"));
		}
	}

	public static void onEvent(CallEventPayload e) {
		Event event = e.event();
		switch (event) {
			case INCOMING -> {
				if (isBusy()) {
					return;
				}
				enter(Phase.INCOMING, e.callId(), e.peer(), e.peerName());
				startRinging();
				showIncomingToast();
			}
			case RINGING -> {
				if (System.currentTimeMillis() < cancelPendingUntil) {
					cancelPendingUntil = 0L;
					ClientPlayNetworking.send(CallCommandPayload.on(Action.HANG_UP, e.callId()));
					return;
				}
				if (phase != Phase.DIALING) {
					return;
				}
				callId = e.callId();
				phase = Phase.RINGING;
				phaseSince = System.currentTimeMillis();
				peerName = e.peerName().isEmpty() ? peerName : e.peerName();
				startRinging();
			}
			case CONNECTED -> {
				if (!isBusy() || !sameCall(e)) {
					return;
				}
				hideIncomingToast();
				peerName = e.peerName().isEmpty() ? peerName : e.peerName();
				phase = Phase.CONNECTED;
				connectedAt = System.currentTimeMillis();
				lastReminder = connectedAt;
				muted = false;
				peerMuted = false;
				startAudio();
			}
			case PEER_MUTED, PEER_UNMUTED -> {
				if (phase == Phase.CONNECTED && sameCall(e)) {
					peerMuted = event == Event.PEER_MUTED;
				}
			}
			default -> {
				if (!event.endsCall() || !(phase == Phase.DIALING || sameCall(e))) {
					return;
				}
				if (phase == Phase.INCOMING && (event == Event.CANCELLED || event == Event.MISSED)) {
					showMissedToast();
				}
				finish(endKeyFor(event));
			}
		}
	}

	public static void onFrame(VoiceFramePayload frame) {
		CallAudio current = audio;
		if (current != null) {
			current.receive(frame.seq(), frame.opus());
		}
	}

	private static boolean sameCall(CallEventPayload e) {
		return e.callId().equals(callId);
	}

	private static String endKeyFor(Event event) {
		return switch (event) {
			case DECLINED -> "call_declined";
			case BUSY -> "call_busy";
			case UNAVAILABLE -> "call_unavailable";
			case NO_ANSWER -> "call_no_answer";
			case MISSED -> "call_missed";
			case CANCELLED -> "call_cancelled";
			case RATE_LIMITED -> "call_rate_limited";
			case SELF -> "call_self";
			default -> "call_ended";
		};
	}

	public static void reset() {
		hideIncomingToast();
		stopAudio();
		becomeIdle();
	}

	private static void enter(Phase next, UUID id, UUID who, String name) {
		stopAudio();
		phase = next;
		callId = id;
		peer = who;
		peerName = name;
		muted = false;
		peerMuted = false;
		phaseSince = System.currentTimeMillis();
		endKey = "call_ended";
	}

	private static void finish(String key) {
		stopAudio();
		hideIncomingToast();
		phase = Phase.ENDED;
		endKey = key;
		phaseSince = System.currentTimeMillis();
		muted = false;
		peerMuted = false;
	}

	private static void becomeIdle() {
		phase = Phase.IDLE;
		callId = CallCommandPayload.NONE;
		peer = CallCommandPayload.NONE;
		peerName = "";
		muted = false;
		peerMuted = false;
	}

	private static void startAudio() {
		stopAudio();
		Microphone.stopMeter();
		CallAudio created = new CallAudio((seq, opus) -> {
			if (phase == Phase.CONNECTED) {
				ClientPlayNetworking.send(new VoiceFramePayload(seq, opus));
			}
		}, SETTINGS);
		audio = created;
		created.start();
	}

	private static void stopAudio() {
		CallAudio current = audio;
		audio = null;
		if (current != null) {
			current.close();
		}
	}

	private static void startRinging() {
		ringCycleStart = System.currentTimeMillis();
		ringIndex = 0;
	}

	private static void tick(Minecraft mc) {
		if (phase == Phase.IDLE) {
			return;
		}
		if (mc.player == null || mc.getConnection() == null) {
			reset();
			return;
		}
		long now = System.currentTimeMillis();
		switch (phase) {
			case ENDED -> {
				if (now - phaseSince >= ENDED_BANNER_MILLIS) {
					becomeIdle();
				}
			}
			case DIALING -> {
				if (now - phaseSince >= DIAL_GIVE_UP_MILLIS) {
					finish("call_no_answer");
				}
			}
			case RINGING, INCOMING -> ring(mc, now);
			case CONNECTED -> remind(mc, now);
			default -> {
			}
		}
	}

	private static void ring(Minecraft mc, long now) {
		boolean incoming = phase == Phase.INCOMING;
		int notes = incoming ? RING_OFFSETS.length : 1;
		if (now - ringCycleStart >= RING_CYCLE_MILLIS) {
			ringCycleStart += RING_CYCLE_MILLIS;
			ringIndex = 0;
		}
		if (ringIndex < notes && now - ringCycleStart >= RING_OFFSETS[ringIndex]) {
			float pitch = incoming ? RING_PITCH[ringIndex] : 1.0F;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, pitch));
			ringIndex++;
		}
	}

	private static void remind(Minecraft mc, long now) {
		if (now - lastReminder < REMINDER_MILLIS || mc.gui.screen() instanceof PhoneScreen) {
			return;
		}
		lastReminder = now;
		mc.player.sendOverlayMessage(Component.translatable("gui.lamplight.phone.call.reminder", peerName,
				PhoneKeybindings.DECLINE_CALL.getTranslatedKeyMessage()));
	}

	private static void showIncomingToast() {
		Minecraft mc = Minecraft.getInstance();
		Component title = Component.translatable("gui.lamplight.phone.call.incoming_title", peerName);
		Component body = Component.translatable("gui.lamplight.phone.call.incoming_hint", PhoneKeybindings.ANSWER_CALL.getTranslatedKeyMessage(),
				PhoneKeybindings.DECLINE_CALL.getTranslatedKeyMessage());
		SystemToast.addOrUpdate(mc.gui.toastManager(), INCOMING_TOAST, title, body);
	}

	private static void showMissedToast() {
		Minecraft mc = Minecraft.getInstance();
		SystemToast.addOrUpdate(mc.gui.toastManager(), MISSED_TOAST,
				Component.translatable("gui.lamplight.phone.call.missed_title"), Component.literal(peerName));
	}

	private static void hideIncomingToast() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.gui != null) {
			SystemToast.forceHide(mc.gui.toastManager(), INCOMING_TOAST);
		}
	}
}
