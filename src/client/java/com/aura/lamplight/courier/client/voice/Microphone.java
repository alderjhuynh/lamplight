package com.aura.lamplight.courier.client.voice;

import java.io.IOException;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALUtil;
import org.lwjgl.system.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Microphone {

	public static final int SAMPLE_RATE = 48_000;
	public static final int FRAME_SAMPLES = 960;
	public static final int FRAME_BYTES = FRAME_SAMPLES * 2;

	private static final Logger LOGGER = LoggerFactory.getLogger("lamplight/call");
	private static final long STALL_NANOS = 3_000_000_000L;
	private static final boolean MAC = Platform.get() == Platform.MACOSX;

	private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
	private static final List<AudioFormat> INPUT_FORMATS = List.of(
			FORMAT,
			new AudioFormat(44_100.0F, 16, 1, true, false),
			new AudioFormat(16_000.0F, 16, 1, true, false));

	public static volatile int level;

	@FunctionalInterface
	public interface Gain {
		float get();
	}

	public interface Input extends AutoCloseable {
		boolean read(byte[] frame, BooleanSupplier running) throws IOException, InterruptedException;

		@Override
		void close();
	}

	private static volatile Thread meter;

	private Microphone() {
	}

	public static List<String> devices() {
		List<String> devices = new ArrayList<>();
		devices.add("");
		if (!MAC) {
			List<String> found = ALUtil.getStringList(0L, ALC11.ALC_CAPTURE_DEVICE_SPECIFIER);
			if (found != null) {
				found.stream().filter(name -> !devices.contains(name)).forEach(devices::add);
				return devices;
			}
		}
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

	public static Input open(String deviceName) throws LineUnavailableException {
		if (!MAC) {
			Input input = openAl(deviceName);
			if (input == null && !deviceName.isEmpty()) {
				LOGGER.warn("Microphone '{}' unavailable, trying the system default", deviceName);
				input = openAl("");
			}
			if (input != null) {
				return input;
			}
			LOGGER.warn("OpenAL capture unavailable, falling back to Java Sound");
		}
		return openJava(deviceName);
	}

	private static Input openAl(String deviceName) {
		CharSequence name = deviceName.isEmpty() ? null : deviceName;
		for (int channels = 2; channels >= 1; channels--) {
			int format = channels == 2 ? AL10.AL_FORMAT_STEREO16 : AL10.AL_FORMAT_MONO16;
			long device = ALC11.alcCaptureOpenDevice(name, SAMPLE_RATE, format, SAMPLE_RATE / 2);
			if (device == 0L) {
				continue;
			}
			ALC11.alcCaptureStart(device);
			if (ALC10.alcGetError(device) == ALC10.ALC_NO_ERROR) {
				return new AlInput(device, channels);
			}
			ALC11.alcCaptureCloseDevice(device);
		}
		return null;
	}

	private static final class AlInput implements Input {
		private final long device;
		private final int channels;
		private final ShortBuffer samples;

		AlInput(long device, int channels) {
			this.device = device;
			this.channels = channels;
			this.samples = BufferUtils.createShortBuffer(FRAME_SAMPLES * channels);
		}

		@Override
		public boolean read(byte[] frame, BooleanSupplier running) throws IOException, InterruptedException {
			long start = System.nanoTime();
			while (ALC10.alcGetInteger(device, ALC11.ALC_CAPTURE_SAMPLES) < FRAME_SAMPLES) {
				if (!running.getAsBoolean()) {
					return false;
				}
				if (System.nanoTime() - start > STALL_NANOS) {
					throw new IOException("Microphone stopped delivering audio");
				}
				Thread.sleep(4);
			}
			ALC11.alcCaptureSamples(device, samples, FRAME_SAMPLES);
			for (int i = 0; i < FRAME_SAMPLES; i++) {
				int sample = channels == 2 ? (samples.get(i * 2) + samples.get(i * 2 + 1)) / 2 : samples.get(i);
				frame[i * 2] = (byte) sample;
				frame[i * 2 + 1] = (byte) (sample >> 8);
			}
			return running.getAsBoolean();
		}

		@Override
		public void close() {
			ALC11.alcCaptureStop(device);
			ALC11.alcCaptureCloseDevice(device);
		}
	}

	private static Input openJava(String deviceName) throws LineUnavailableException {
		Mixer selected = null;
		for (Mixer.Info info : AudioSystem.getMixerInfo()) {
			if (info.getName().equals(deviceName) && AudioSystem.getMixer(info).getTargetLineInfo().length > 0) {
				selected = AudioSystem.getMixer(info);
				break;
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
				return javaInput(pcm);
			} catch (IllegalArgumentException | LineUnavailableException e) {
				if (line != null) {
					line.close();
				}
			}
		}
		throw new LineUnavailableException("Microphone unavailable");
	}

	private static Input javaInput(AudioInputStream stream) {
		return new Input() {
			@Override
			public boolean read(byte[] frame, BooleanSupplier running) throws IOException {
				int filled = 0;
				while (filled < frame.length && running.getAsBoolean()) {
					int n = stream.read(frame, filled, frame.length - filled);
					if (n < 0) {
						throw new IOException("Microphone closed");
					}
					filled += n;
				}
				return running.getAsBoolean();
			}

			@Override
			public void close() {
				try {
					stream.close();
				} catch (IOException ignored) {
				}
			}
		};
	}

	public static int peak(byte[] pcm, int length) {
		int peak = 0;
		for (int i = 1; i < length; i += 2) {
			int sample = (short) (pcm[i] << 8 | pcm[i - 1] & 0xFF);
			peak = Math.max(peak, Math.abs(sample));
		}
		return Math.min(100, peak * 100 / 16384);
	}

	public static boolean isDigitalSilence(byte[] pcm) {
		for (byte b : pcm) {
			if (b != 0) {
				return false;
			}
		}
		return true;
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
		Thread thread = new Thread(() -> {
			Thread self = Thread.currentThread();
			try (Input input = open(deviceName)) {
				byte[] pcm = new byte[FRAME_BYTES];
				while (input.read(pcm, () -> meter == self)) {
					applyGain(pcm, pcm.length, gain.get());
					level = peak(pcm, pcm.length);
				}
			} catch (Exception | LinkageError e) {
				LOGGER.warn("Microphone test failed", e);
			} finally {
				level = 0;
			}
		}, "lamplight-mic-meter");
		thread.setDaemon(true);
		meter = thread;
		thread.start();
	}

	public static synchronized void stopMeter() {
		meter = null;
		level = 0;
	}
}
