package com.aura.lamplight.courier.client.voice;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.EXTThreadLocalContext;

final class Speaker implements AutoCloseable {

	private static final int QUEUE_FRAMES = 3;
	private static final int ALC_CONNECTED = 0x313;

	private final long device;
	private final long context;
	private final int source;
	private final boolean reportsDisconnect;
	private final ArrayDeque<Integer> free = new ArrayDeque<>();
	private final int[] buffers = new int[QUEUE_FRAMES];
	private final ByteBuffer upload = BufferUtils.createByteBuffer(Microphone.FRAME_BYTES);

	private Speaker(long device, long context) {
		this.device = device;
		this.context = context;
		this.reportsDisconnect = ALC10.alcIsExtensionPresent(device, "ALC_EXT_disconnect");
		this.source = AL10.alGenSources();
		AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
		for (int i = 0; i < QUEUE_FRAMES; i++) {
			buffers[i] = AL10.alGenBuffers();
			free.add(buffers[i]);
		}
	}

	static Speaker open(String deviceName) {
		long device = deviceName.isEmpty() ? 0L : ALC10.alcOpenDevice(deviceName);
		if (device == 0L) {
			device = ALC10.alcOpenDevice((CharSequence) null);
		}
		if (device == 0L) {
			throw new IllegalStateException("No audio output device");
		}
		long context = 0L;
		try {
			ALCCapabilities capabilities = ALC.createCapabilities(device);
			if (!capabilities.ALC_EXT_thread_local_context) {
				throw new IllegalStateException("ALC_EXT_thread_local_context missing");
			}
			context = ALC10.alcCreateContext(device, (int[]) null);
			if (context == 0L || !EXTThreadLocalContext.alcSetThreadContext(context)) {
				throw new IllegalStateException("Could not create call audio context");
			}
			AL.createCapabilities(capabilities);
			return new Speaker(device, context);
		} catch (RuntimeException e) {
			release(device, context);
			throw e;
		}
	}

	boolean ready() {
		for (int done = AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED); done > 0; done--) {
			free.add(AL10.alSourceUnqueueBuffers(source));
		}
		return !free.isEmpty();
	}

	void write(byte[] pcm) {
		int buffer = free.remove();
		upload.clear();
		upload.put(pcm).flip();
		AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, upload, Microphone.SAMPLE_RATE);
		AL10.alSourceQueueBuffers(source, buffer);
		if (free.isEmpty() && AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING) {
			AL10.alSourcePlay(source);
		}
	}

	boolean connected() {
		return !reportsDisconnect || ALC10.alcGetInteger(device, ALC_CONNECTED) != 0;
	}

	@Override
	public void close() {
		AL10.alSourceStop(source);
		AL10.alDeleteSources(source);
		for (int buffer : buffers) {
			AL10.alDeleteBuffers(buffer);
		}
		release(device, context);
	}

	private static void release(long device, long context) {
		EXTThreadLocalContext.alcSetThreadContext(0L);
		AL.setCurrentThread(null);
		if (context != 0L) {
			ALC10.alcDestroyContext(context);
		}
		ALC10.alcCloseDevice(device);
	}
}
