package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
   @Inject(method = "extractEntity", at = @At("HEAD"))
   private <E extends Entity> void stations$turnToStation(E entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
      BodyAnimator.get().beforeDraw(entity);
      if (entity instanceof LivingEntity living) {
         EntityPoses.get().beginDraw(living, partialTick);
      }
   }

   @Inject(method = "extractEntity", at = @At("RETURN"))
   private <E extends Entity> void stations$standAtStation(E entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
      BodyAnimator.get().afterDraw(entity);
      BodyAnimator.get().extracted(entity, (EntityRenderState)cir.getReturnValue());
      Motions.get().extracted(entity, (EntityRenderState)cir.getReturnValue());
      EntityPoses.get().extracted(entity, cir.getReturnValue(), partialTick);
   }

   @Inject(method = "submit", at = @At("RETURN"))
   private <S extends EntityRenderState> void stations$stoolUnderIt(
      S state, CameraRenderState camera, double x, double y, double z, PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci
   ) {
      BodyAnimator.get().drawStool(state, poseStack, collector, x, y, z);
      BodyAnimator.get().drawBook(state, poseStack, collector, x, y, z);
   }

   @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
   private <E extends Entity> void stations$seenWhereDrawn(
      E entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir
   ) {
      if (cir.getReturnValueZ()) {
         if (Motions.get().hides(entity)) {
            cir.setReturnValue(false);
         }
      } else {
         Vec3 offset = BodyAnimator.get().offset(entity);
         if (offset != null && offset.lengthSqr() > 1.0E-4 && frustum.isVisible(entity.getBoundingBox().move(offset).inflate(0.5))) {
            cir.setReturnValue(true);
         }
      }
   }
}
