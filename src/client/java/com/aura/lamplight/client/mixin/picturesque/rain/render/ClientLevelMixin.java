package com.aura.lamplight.client.mixin.picturesque.rain.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.aura.lamplight.picturesque.rain.ParticleRain;
import com.aura.lamplight.picturesque.rain.ParticleSpawner;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
   @Inject(method = "doAnimateTick", at = @At("TAIL"))
   public void hookDoAnimateTick(
      int posX,
      int posY,
      int posZ,
      int range,
      RandomSource random,
      Block markerParticleTarget,
      MutableBlockPos blockPos,
      CallbackInfo ci,
      @Local BlockState state
   ) {
      ParticleSpawner.tickBlockFX(blockPos, state, random);
   }

   @WrapOperation(
      method = "tickWeatherEffects",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
      )
   )
   public Precipitation overridePrecipitation(ClientLevel instance, BlockPos blockPos, Operation<Precipitation> original) {
      return Precipitation.RAIN;
   }

   @Inject(
      method = "tickWeatherEffects",
      at = @At(value = "FIELD", opcode = 181, shift = Shift.AFTER, ordinal = 1, target = "Lnet/minecraft/client/multiplayer/ClientLevel;rainSoundTime:I"),
      cancellable = true
   )
   public void hookWeatherSounds(
      CallbackInfo ci, @Local(name = "cameraPosition") BlockPos cameraPosition, @Local(name = "rainParticlePosition") BlockPos rainPos
   ) {
      ParticleRain.doAdditionalWeatherSounds((ClientLevel)(Object)this, cameraPosition, rainPos, ci);
   }

   @WrapOperation(
      method = "tickWeatherEffects",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"
      )
   )
   public BlockPos alterHeightmapPos(ClientLevel instance, Types types, BlockPos blockPos, Operation<BlockPos> original) {
      int newY = ParticleSpawner.getHeight(instance, blockPos.getX(), blockPos.getZ());
      return new BlockPos(blockPos.getX(), newY, blockPos.getZ());
   }

   @WrapOperation(
      method = "tickWeatherEffects",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
      )
   )
   public void adjustRainVolume(
      ClientLevel instance,
      BlockPos blockPos,
      SoundEvent soundEvent,
      SoundSource soundSource,
      float volume,
      float pitch,
      boolean distanceDelay,
      Operation<Void> original
   ) {
      original.call(new Object[]{instance, blockPos, soundEvent, soundSource, ConfigManager.getConfig().sound.rainVolume, pitch, distanceDelay});
   }

   @WrapOperation(
      method = "tickWeatherEffects",
      at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;")
   )
   public <T> T tickRainParticles(OptionInstance instance, Operation<T> original) {
      return (T)(!ConfigManager.getConfig().compat.doDefaultSplashing ? ParticleStatus.MINIMAL : original.call(new Object[]{instance}));
   }
}
