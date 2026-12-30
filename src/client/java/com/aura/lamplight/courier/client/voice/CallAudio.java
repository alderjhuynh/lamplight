package com.aura.lamplight.courier.client.voice;

import com.aura.lamplight.courier.voice.JitterBuffer;
import com.aura.lamplight.courier.voice.VoiceRules;
import io.github.jaredmdobson.concentus.OpusApplication;
import io.github.jaredmdobson.concentus.OpusBandwidth;
import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusEncoder;
import io.github.jaredmdobson.concentus.OpusException;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CallAudio implements AutoCloseable {

	public interface Sender {
		void send(int sequence, byte[] opus);
	}

	public interface Settings {
		String microphone();

		float micGain();

		float callVolume();

		String speaker();
	}

	private static final Logger LOGGER = LoggerFactory.getLogger("lamplight/call");
	private static final int SILENT_FRAMES_BEFORE_WARNING = 150;

	private static final int BITRATE = 32_000;
	private static final int ENCODE_BUFFER = VoiceRules.MAX_FRAME_BYTES;

	private final Sender sender;
	private final Settings settings;
	private final JitterBuffer queue = new JitterBuffer();
	private volatile boolean closed;
	private volatile int sent;
	private volatile int received;
	private volatile int loudest;

	public volatile boolean muted;
	public volatile String inputError = "";
	public volatile String outputError = "";

	public CallAudio(Sender sender, Settings settings) {
		this.sender = sender;
		this.settings = settings;
	}

	public void start() {
		Thread.ofPlatform().daemon(true).priority(7).name("lamplight-call-input").start(this::capture);
		Thread.ofPlatform().daemon(true).priority(7).name("lamplight-call-output").start(this::play);
	}

	public void receive(int sequence, byte[] opus) {
		if (!closed && opus.length > 0 && opus.length <= VoiceRules.MAX_FRAME_BYTES) {
			received++;
			queue.offer(sequence, opus, System.nanoTime());
		}
	}

	private void capture() {
		int sequence = 0;
		byte[] pcm = new byte[Microphone.FRAME_BYTES];
		byte[] compressed = new byte[ENCODE_BUFFER];
		boolean logged = false;

		while (!closed) {
			if (muted) {
				pause(30);
				continue;
			}
			String device = settings.microphone();
			try (Microphone.Input input = Microphone.open(device)) {
				OpusEncoder codec = new OpusEncoder(Microphone.SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP);
				codec.setBitrate(BITRATE);
				codec.setUseVBR(true);
				codec.setUseInbandFEC(true);
				codec.setPacketLossPercent(5);
				codec.setUseDTX(true);
				codec.setMaxBandwidth(OpusBandwidth.OPUS_BANDWIDTH_WIDEBAND);
				inputError = "";
				int silent = 0;

				while (input.read(pcm, () -> !closed && !muted && device.equals(settings.microphone()))) {
					silent = Microphone.isDigitalSilence(pcm) ? silent + 1 : 0;
					inputError = silent >= SILENT_FRAMES_BEFORE_WARNING ? "call_mic_silent" : "";
					Microphone.applyGain(pcm, pcm.length, settings.micGain());
					Microphone.level = Microphone.peak(pcm, pcm.length);
					loudest = Math.max(loudest, Microphone.level);
					int len = codec.encode(pcm, 0, Microphone.FRAME_SAMPLES, compressed, 0, compressed.length);
					if (len > 0 && !closed && !muted) {
						sender.send(sequence++, Arrays.copyOf(compressed, len));
						sent++;
					}
				}
			} catch (Exception | LinkageError e) {
				if (!logged) {
					LOGGER.warn("Call microphone failed", e);
					logged = true;
				}
				inputError = "call_mic_unavailable";
				pause(1000);
			} finally {
				Microphone.level = 0;
			}
		}
	}

	private void play() {
		byte[] pcm = new byte[Microphone.FRAME_BYTES];
		boolean logged = false;

		while (!closed) {
			String device = settings.speaker();
			try (Speaker speaker = Speaker.open(device)) {
				OpusDecoder codec = new OpusDecoder(Microphone.SAMPLE_RATE, 1);
				outputError = "";
				boolean playing = false;

				while (!closed && device.equals(settings.speaker()) && speaker.connected()) {
					if (!speaker.ready()) {
						pause(4);
						continue;
					}
					JitterBuffer.Frame frame = queue.poll(System.nanoTime());
					if (frame == null) {
						if (playing) {
							codec.resetState();
						}
						playing = false;
						Arrays.fill(pcm, (byte) 0);
					} else {
						playing = true;
						byte[] packet = frame.packet();
						try {
							codec.decode(packet, 0, packet == null ? 0 : packet.length, pcm, 0, Microphone.FRAME_SAMPLES,
									frame.recoverPrevious());
						} catch (OpusException e) {
							codec.decode(null, 0, 0, pcm, 0, Microphone.FRAME_SAMPLES, false);
						}
					}
					Microphone.applyGain(pcm, pcm.length, settings.callVolume());
					speaker.write(pcm);
				}
			} catch (Exception | LinkageError e) {
				if (!logged) {
					LOGGER.warn("Call audio output failed", e);
					logged = true;
				}
				outputError = "call_speaker_unavailable";
				pause(1000);
			}
		}
	}

	private static void pause(int millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public void close() {
		closed = true;
		queue.clear();
		LOGGER.info("Call audio ended: {} frames sent, {} received, loudest mic level {}/100", sent, received, loudest);
	}
}
