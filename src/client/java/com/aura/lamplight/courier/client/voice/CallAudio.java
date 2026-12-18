package com.aura.lamplight.courier.client.voice;

import com.aura.lamplight.courier.voice.JitterBuffer;
import com.aura.lamplight.courier.voice.VoiceRules;
import io.github.jaredmdobson.concentus.OpusApplication;
import io.github.jaredmdobson.concentus.OpusBandwidth;
import io.github.jaredmdobson.concentus.OpusDecoder;
import io.github.jaredmdobson.concentus.OpusEncoder;
import io.github.jaredmdobson.concentus.OpusException;
import java.io.IOException;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

public final class CallAudio implements AutoCloseable {

	public interface Sender {
		void send(int sequence, byte[] opus);
	}

	public interface Settings {
		String microphone();

		float micGain();

		float callVolume();
	}

	private static final int BITRATE = 32_000;
	private static final int ENCODE_BUFFER = VoiceRules.MAX_FRAME_BYTES;

	private final Sender sender;
	private final Settings settings;
	private final JitterBuffer queue = new JitterBuffer();
	private volatile boolean closed;
	private volatile AudioInputStream input;
	private volatile SourceDataLine output;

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
			queue.offer(sequence, opus, System.nanoTime());
		}
	}

	private void capture() {
		int sequence = 0;
		byte[] pcm = new byte[Microphone.FRAME_BYTES];
		byte[] compressed = new byte[ENCODE_BUFFER];

		while (!closed) {
			if (muted) {
				pause(30);
				continue;
			}
			String device = settings.microphone();
			try (AudioInputStream line = Microphone.open(device)) {
				input = line;
				OpusEncoder codec = new OpusEncoder(Microphone.SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP);
				codec.setBitrate(BITRATE);
				codec.setUseVBR(true);
				codec.setUseInbandFEC(true);
				codec.setPacketLossPercent(5);
				codec.setUseDTX(true);
				codec.setMaxBandwidth(OpusBandwidth.OPUS_BANDWIDTH_WIDEBAND);
				inputError = "";

				int filled = 0;
				while (!closed && !muted && device.equals(settings.microphone())) {
					int n = line.read(pcm, filled, pcm.length - filled);
					if (n < 0) {
						throw new IOException("Microphone closed");
					}
					filled += n;
					if (filled < pcm.length) {
						continue;
					}
					filled = 0;
					Microphone.applyGain(pcm, pcm.length, settings.micGain());
					Microphone.level = Microphone.peak(pcm, pcm.length);
					int len = codec.encode(pcm, 0, Microphone.FRAME_SAMPLES, compressed, 0, compressed.length);
					if (len > 0 && !closed && !muted) {
						sender.send(sequence++, Arrays.copyOf(compressed, len));
					}
				}
			} catch (Exception e) {
				inputError = "Microphone unavailable";
				pause(1000);
			} finally {
				input = null;
				Microphone.level = 0;
			}
		}
	}

	private void play() {
		while (!closed) {
			try (SourceDataLine line = openSpeaker()) {
				output = line;
				line.start();
				outputError = "";
				int rate = (int) line.getFormat().getSampleRate();
				int frameSamples = rate / 50;
				OpusDecoder codec = new OpusDecoder(rate, 1);
				byte[] pcm = new byte[frameSamples * 2];
				boolean playing = false;

				while (!closed) {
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
							codec.decode(packet, 0, packet == null ? 0 : packet.length, pcm, 0, frameSamples,
									frame.recoverPrevious());
						} catch (OpusException e) {
							codec.decode(null, 0, 0, pcm, 0, frameSamples, false);
						}
					}
					Microphone.applyGain(pcm, pcm.length, settings.callVolume());

					int offset = 0;
					while (offset < pcm.length && !closed) {
						offset += line.write(pcm, offset, pcm.length - offset);
					}
				}
			} catch (Exception e) {
				outputError = "Audio output unavailable";
				pause(1000);
			} finally {
				output = null;
			}
		}
	}

	private static SourceDataLine openSpeaker() throws LineUnavailableException {
		for (int rate : new int[] { 48_000, 16_000 }) {
			AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
			SourceDataLine line = null;
			try {
				line = AudioSystem.getSourceDataLine(format);
				line.open(format, rate / 50 * 2 * 5);
				return line;
			} catch (IllegalArgumentException | LineUnavailableException e) {
				if (line != null) {
					line.close();
				}
			}
		}
		throw new LineUnavailableException("Speaker unavailable");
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
		AudioInputStream mic = input;
		SourceDataLine speakers = output;
		if (mic != null) {
			try {
				mic.close();
			} catch (IOException ignored) {
			}
		}
		if (speakers != null) {
			speakers.close();
		}
		queue.clear();
	}
}
