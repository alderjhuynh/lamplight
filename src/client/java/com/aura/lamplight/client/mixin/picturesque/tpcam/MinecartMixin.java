package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcamCamera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecart.class)
abstract class MinecartMixin extends AbstractMinecart {
   @Shadow
   private float rotationOffset;
   @Shadow
   private float playerRotationOffset;

   private MinecartMixin(EntityType<?> entityType, Level level) {
      super(entityType, level);
   }

   @Inject(
      method = "positionRider",
      at = @At(
         value = "INVOKE",
         target = "net/minecraft/world/entity/vehicle/minecart/AbstractMinecart.positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
         shift = Shift.AFTER
      )
   )
   private void positionRider(Entity rider, MoveFunction moveFunction, CallbackInfo ci) {
      ITpcam instance = ITpcam.getInstance();
      if (instance.isTpcam()
         && this.level().isClientSide()
         && rider instanceof Player player
         && player.shouldRotateWithMinecart()
         && AbstractMinecart.useExperimentalMovement(this.level())) {
         ITpcamCamera camera = instance.getCamera();
         float f = (float)Mth.rotLerp(0.5, this.playerRotationOffset, this.rotationOffset);
         camera.setYRot(camera.getYRot() - (f - this.playerRotationOffset));
      }
   }
}
