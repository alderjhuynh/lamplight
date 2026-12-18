package com.aura.lamplight.courier.client.voice;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;

public final class Microphone {

	public static final int SAMPLE_RATE = 48_000;
	public static final int FRAME_SAMPLES = 960;
	public static final int FRAME_BYTES = FRAME_SAMPLES * 2;

	static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
	private static final List<AudioFormat> INPUT_FORMATS = List.of(
			FORMAT,
			new AudioFormat(44_100.0F, 16, 1, true, false),
			new AudioFormat(16_000.0F, 16, 1, true, false));

	public static volatile int level;

	@FunctionalInterface
	public interface Gain {
		float get();
	}

	private static volatile Thread meter;
	private static volatile AudioInputStream meterLine;

	private Microphone() {
	}

	public static List<String> devices() {
		List<String> devices = new ArrayList<>();
		devices.add("");
		for (Mixer.Info info : AudioSystem.getMixerInfo()) {
			Mixer mixer = AudioSystem.getMixer(info);
			boolean records = INPUT_FORMATS.stream()
					.anyMatch(format -> mixer.isLineSupported(new DataLine.Info(TargetDataLine.class, format)));
			if (records && !devices.contains(info.getName())) {
				devices.add(info.getName());
			}
		}
		return devices;
	}

	public static AudioInputStream open(String deviceName) throws LineUnavailableException {
		Mixer selected = null;
		if (!deviceName.isEmpty()) {
			for (Mixer.Info info : AudioSystem.getMixerInfo()) {
				if (info.getName().equals(deviceName) && AudioSystem.getMixer(info).getTargetLineInfo().length > 0) {
					selected = AudioSystem.getMixer(info);
					break;
				}
			}
			if (selected == null) {
				throw new LineUnavailableException("Selected microphone unavailable");
			}
		}
		for (AudioFormat format : INPUT_FORMATS) {
			DataLine.Info request = new DataLine.Info(TargetDataLine.class, format);
			TargetDataLine line = null;
			try {
				line = (TargetDataLine) (selected == null ? AudioSystem.getLine(request) : selected.getLine(request));
				line.open(format, (int) format.getSampleRate() / 10 * 2);
				AudioInputStream raw = new AudioInputStream(line);
				AudioInputStream pcm = format == FORMAT ? raw : AudioSystem.getAudioInputStream(FORMAT, raw);
				line.start();
				return pcm;
			} catch (IllegalArgumentException | LineUnavailableException e) {
				if (line != null) {
					line.close();
				}
			}
		}
		throw new LineUnavailableException("Microphone unavailable");
	}

	public static int peak(byte[] pcm, int length) {
		int peak = 0;
		for (int i = 1; i < length; i += 2) {
			int sample = (short) (pcm[i] << 8 | pcm[i - 1] & 0xFF);
			peak = Math.max(peak, Math.abs(sample));
		}
		return Math.min(100, peak * 100 / 16384);
	}

	public static void applyGain(byte[] pcm, int length, float gain) {
		if (Math.abs(gain - 1.0F) < 0.01F) {
			return;
		}
		for (int i = 0; i + 1 < length; i += 2) {
			int sample = (short) (pcm[i + 1] << 8 | pcm[i] & 0xFF);
			float scaled = sample / 32768.0F * gain;
			if (scaled > 0.85F) {
				scaled = 0.85F + 0.15F * (float) Math.tanh((scaled - 0.85F) / 0.15F);
			} else if (scaled < -0.85F) {
				scaled = -0.85F + 0.15F * (float) Math.tanh((scaled + 0.85F) / 0.15F);
			}
			int out = Math.max(-32768, Math.min(32767, Math.round(scaled * 32767.0F)));
			pcm[i] = (byte) (out & 0xFF);
			pcm[i + 1] = (byte) (out >> 8 & 0xFF);
		}
	}

	public static synchronized void startMeter(String deviceName, Gain gain) {
		if (meter != null) {
			return;
		}
		Thread thread = Thread.ofVirtual().unstarted(() -> {
			try (AudioInputStream line = open(deviceName)) {
				synchronized (Microphone.class) {
					if (meter != Thread.currentThread()) {
						return;
					}
					meterLine = line;
				}
				byte[] pcm = new byte[FRAME_BYTES];
				while (meter == Thread.currentThread()) {
					int read = line.read(pcm, 0, pcm.length);
					if (read <= 0) {
						return;
					}
					applyGain(pcm, read, gain.get());
					level = peak(pcm, read);
				}
			} catch (Exception ignored) {
			} finally {
				level = 0;
			}
		});
		meter = thread;
		thread.start();
	}

	public static synchronized void stopMeter() {
		meter = null;
		AudioInputStream line = meterLine;
		meterLine = null;
		if (line != null) {
			try {
				line.close();
			} catch (IOException ignored) {
			}
		}
		level = 0;
	}
}
