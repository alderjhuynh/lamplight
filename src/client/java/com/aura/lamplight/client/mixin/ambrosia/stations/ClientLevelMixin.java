package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.BlockLooks;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
   @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
   private void stations$blockChanged(BlockPos pos, BlockState before, BlockState now, int flags, CallbackInfo ci) {
      Motions.get().onChange((ClientLevel)(Object)this, pos, before, now);
   }

   @ModifyVariable(method = "doAnimateTick", at = @At("STORE"), ordinal = 0, require = 0)
   private BlockState stations$animateLook(BlockState state, int x, int y, int z, int range, RandomSource random, Block marker, MutableBlockPos pos) {
      return BlockLooks.any() ? BlockLooks.look(pos.asLong(), state) : state;
   }

   @Inject(
      method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void stations$holdSound(
      Entity player, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed, CallbackInfo ci
   ) {
      if (Motions.get().onSound((ClientLevel)(Object)this, x, y, z, sound, source, volume, pitch, seed)) {
         ci.cancel();
      }
   }
}
