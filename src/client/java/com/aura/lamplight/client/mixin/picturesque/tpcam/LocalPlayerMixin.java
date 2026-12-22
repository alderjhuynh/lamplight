package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.client.TpcamCamera;
import com.mojang.authlib.GameProfile;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LocalPlayer.class, priority = 1500)
abstract class LocalPlayerMixin extends AbstractClientPlayer {
   private LocalPlayerMixin(ClientLevel level, GameProfile gameProfile) {
      super(level, gameProfile);
   }

   @Redirect(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(
         value = "INVOKE",
         target = "net/minecraft/world/entity/projectile/ProjectileUtil.getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"
      )
   )
   private static EntityHitResult getEntityHitResult(
      Entity shooter, Vec3 startPos, Vec3 endPos, AABB boundingBox, Predicate<Entity> filter, double interactionRangeSq
   ) {
      ITpcam instance = ITpcam.getInstance();
      if (instance.isTpcam()) {
         PickContext pickContext = new PickContext.Builder(Minecraft.getInstance().gameRenderer.mainCamera()).withEntity(shooter).build();
         double interactionRange = Math.sqrt(interactionRangeSq);
         float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
         return instance.getObjectPicker().pickEntities(pickContext, interactionRange, partialTick);
      } else {
         return ProjectileUtil.getEntityHitResult(shooter, startPos, endPos, boundingBox, filter, interactionRangeSq);
      }
   }

   public void turn(double yRot, double xRot) {
      Tpcam instance = Tpcam.getInstance();
      TpcamCamera camera = instance.getCamera();
      if (!camera.turn((LocalPlayer)(Object)this, yRot, xRot)) {
         super.turn(yRot, xRot);
         if (instance.isTemporaryFirstPerson()) {
            camera.setXRot(this.getXRot());
            camera.setYRot(this.getYRot());
         }
      }
   }
}
