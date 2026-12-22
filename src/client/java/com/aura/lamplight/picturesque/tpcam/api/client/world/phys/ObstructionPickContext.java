package com.aura.lamplight.picturesque.tpcam.api.client.world.phys;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.util.Couple;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;

public final class ObstructionPickContext extends PickContext {
   private final Vec3 endPos;

   public ObstructionPickContext(Camera camera, Fluid fluidContext, Entity entity, Predicate<Entity> entityFilter, Vec3 endPos) {
      super(camera, fluidContext, entity, entityFilter);
      this.endPos = endPos;
   }

   @Override
   public Block blockContext() {
      return ITpcam.getInstance().isAiming() ? Block.COLLIDER : Block.OUTLINE;
   }

   @Override
   public Couple<Vec3> entityTrace(double interactionRange, float partialTick) {
      return this.calcRay(partialTick);
   }

   @Override
   public Couple<Vec3> blockTrace(double interactionRange, float partialTick) {
      return this.calcRay(partialTick);
   }

   private Couple<Vec3> calcRay(float partialTick) {
      Vec3 startPos = this.entity().getEyePosition(partialTick);
      return new Couple<>(startPos, this.endPos);
   }
}
