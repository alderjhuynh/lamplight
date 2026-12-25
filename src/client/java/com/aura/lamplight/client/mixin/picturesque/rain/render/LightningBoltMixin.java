package com.aura.lamplight.client.mixin.picturesque.rain.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.aura.lamplight.picturesque.rain.ParticleRain;

@Mixin(LightningBolt.class)
public class LightningBoltMixin {
   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
      )
   )
   public void scheduleRollingThunder(
      Level level,
      double x,
      double y,
      double z,
      SoundEvent soundEvent,
      SoundSource soundSource,
      float volume,
      float pitch,
      boolean distanceDelay,
      Operation<Void> original
   ) {
      original.call(level, x, y, z, soundEvent, soundSource, volume, pitch, distanceDelay);
      if (soundEvent == SoundEvents.LIGHTNING_BOLT_THUNDER && level instanceof ClientLevel clientLevel) {
         ParticleRain.scheduleRollingThunder(clientLevel, x, y, z);
      }
   }
}
