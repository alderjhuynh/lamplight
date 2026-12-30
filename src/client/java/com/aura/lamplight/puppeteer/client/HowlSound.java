package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.Puppeteer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import org.lwjgl.BufferUtils;

public class HowlSound extends AbstractTickableSoundInstance {

    // Read straight from the mod jar: resource ids can't contain capital letters, and the file keeps its name.
    private static final String FILE = "/assets/lamplight/easter_egg/AUUUUUUUU.ogg";

    private final Entity entity;

    public HowlSound(final Entity entity) {
        super(SoundEvent.createVariableRangeEvent(Puppeteer.id("howl")), SoundSource.PLAYERS,
            entity.level().getRandom().fork());
        this.entity = entity;
        this.follow();
    }

    @Override
    public boolean canPlaySound() {
        return !this.entity.isSilent();
    }

    @Override
    public void tick() {
        if (this.entity.isRemoved()) {
            this.stop();
        } else {
            this.follow();
        }
    }

    private void follow() {
        this.x = this.entity.getX();
        this.y = this.entity.getY();
        this.z = this.entity.getZ();
    }

    @Override
    public CompletableFuture<AudioStream> getAudioStream(
        final SoundBufferLibrary library, final Identifier id, final boolean repeatInstantly
    ) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                InputStream input = HowlSound.class.getResourceAsStream(FILE);
                if (input == null) {
                    throw new IOException("Missing " + FILE);
                }
                return mono(new JOrbisAudioStream(input));
            } catch (IOException e) {
                Puppeteer.LOGGER.error("Could not load the howl sound", e);
                throw new CompletionException(e);
            }
        }, Util.nonCriticalIoPool());
    }

    // Stereo sounds aren't positioned in the world, so mix down to mono for distance falloff and direction.
    private static AudioStream mono(final AudioStream source) {
        AudioFormat format = source.getFormat();
        int channels = format.getChannels();
        if (channels == 1) {
            return source;
        }
        AudioFormat monoFormat = new AudioFormat(format.getSampleRate(), 16, 1, true, false);
        return new AudioStream() {
            @Override
            public AudioFormat getFormat() {
                return monoFormat;
            }

            @Override
            public ByteBuffer read(final int expectedSize) throws IOException {
                ByteBuffer in = source.read(expectedSize * channels);
                ByteBuffer out = BufferUtils.createByteBuffer(in.remaining() / channels);
                while (out.hasRemaining()) {
                    int sum = 0;
                    for (int channel = 0; channel < channels; channel++) {
                        sum += in.getShort();
                    }
                    out.putShort((short) (sum / channels));
                }
                out.flip();
                return out;
            }

            @Override
            public void close() throws IOException {
                source.close();
            }
        };
    }
}
