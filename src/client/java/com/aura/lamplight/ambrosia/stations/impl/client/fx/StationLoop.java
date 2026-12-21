package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import java.util.function.BooleanSupplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class StationLoop extends AbstractTickableSoundInstance {
   private static final float GLIDE = 0.12F;
   private static final float SILENT = 0.004F;
   private final BooleanSupplier alive;
   private float wantedVolume;
   private float wantedPitch;

   public StationLoop(SoundEvent sound, double x, double y, double z, float pitch, BooleanSupplier alive) {
      super(sound, SoundSource.BLOCKS, RandomSource.create());
      this.alive = alive;
      this.x = x;
      this.y = y;
      this.z = z;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.004F;
      this.pitch = pitch;
      this.wantedPitch = pitch;
   }

   public void want(float newVolume, float newPitch) {
      this.wantedVolume = newVolume;
      this.wantedPitch = newPitch;
   }

   public boolean canStartSilent() {
      return true;
   }

   public void tick() {
      if (!this.alive.getAsBoolean()) {
         this.wantedVolume = 0.0F;
      }

      this.volume = this.volume + (this.wantedVolume - this.volume) * 0.12F;
      this.pitch = this.pitch + (this.wantedPitch - this.pitch) * 0.12F;
      if (this.wantedVolume <= 0.0F && this.volume < 0.004F) {
         this.stop();
      }
   }
}
