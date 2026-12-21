package com.aura.lamplight.mixin.ambrosia.stations;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
   @Invoker("getHurtSound")
   SoundEvent stations$hurtSound(DamageSource var1);

   @Invoker("getSoundVolume")
   float stations$soundVolume();

   @Invoker("getVoicePitch")
   float stations$voicePitch();
}
