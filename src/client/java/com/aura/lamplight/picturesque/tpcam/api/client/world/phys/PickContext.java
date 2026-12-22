package com.aura.lamplight.picturesque.tpcam.api.client.world.phys;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.renderer.ICrosshairRenderer;
import com.aura.lamplight.picturesque.tpcam.api.config.IObjectPickerConfig;
import com.aura.lamplight.picturesque.tpcam.api.util.Couple;
import com.aura.lamplight.picturesque.tpcam.api.util.EntityHelper;
import com.aura.lamplight.picturesque.tpcam.api.util.Util;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;

public abstract sealed class PickContext permits OffsetPickContext, DynamicPickContext, ObstructionPickContext {
   private final Camera camera;
   private final Fluid fluidContext;
   private final Entity entity;
   private final Predicate<Entity> entityFilter;

   protected PickContext(Camera camera, Fluid fluidContext, Entity entity, Predicate<Entity> entityFilter) {
      this.camera = camera;
      this.fluidContext = fluidContext;
      this.entity = entity;
      this.entityFilter = entityFilter;
   }

   public abstract Block blockContext();

   public abstract Couple<Vec3> entityTrace(double var1, float var3);

   public abstract Couple<Vec3> blockTrace(double var1, float var3);

   public ClipContext toClipContext(double interactionRange, float partialTick) {
      Couple<Vec3> blockTrace = this.blockTrace(interactionRange, partialTick);
      return new ClipContext(blockTrace.left(), blockTrace.right(), this.blockContext(), this.fluidContext(), this.entity());
   }

   public Camera camera() {
      return this.camera;
   }

   public Fluid fluidContext() {
      return this.fluidContext;
   }

   public Entity entity() {
      return this.entity;
   }

   public Predicate<Entity> entityFilter() {
      return this.entityFilter;
   }

   private static boolean isEntityPickable(Entity entity) {
      if (entity.isPickable()) {
         if (entity.isInvisible()) {
            ITpcam instance = ITpcam.getInstance();
            IObjectPickerConfig objectPickerConfig = instance.getClientConfig().getObjectPickerConfig();
            List<? extends String> unpickableInvisibleEntities = objectPickerConfig.getUnpickableInvisibleEntities();
            if (unpickableInvisibleEntities.isEmpty()) {
               return true;
            }

            String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
            return unpickableInvisibleEntities.stream().map(Util::expressionToMatchPredicate).noneMatch(pattern -> pattern.test(entityId));
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static class Builder {
      private final Camera camera;
      private Fluid fluidContext;
      private Entity entity;
      private Boolean offsetTrace = null;
      private Vec3 endPos;
      private PickOrigin entityPickOrigin;
      private PickOrigin blockPickOrigin;
      private PickVector pickVector;
      private Predicate<Entity> entityFilter;

      public Builder(Camera camera) {
         this.camera = camera;
      }

      public PickContext.Builder withFluidContext(Fluid fluidContext) {
         this.fluidContext = fluidContext;
         return this;
      }

      public PickContext.Builder withEntity(Entity entity) {
         this.entity = entity;
         return this;
      }

      public PickContext.Builder withEntityPickOrigin(PickOrigin entityPickOrigin) {
         this.entityPickOrigin = entityPickOrigin;
         return this;
      }

      public PickContext.Builder withBlockPickOrigin(PickOrigin blockPickOrigin) {
         this.blockPickOrigin = blockPickOrigin;
         return this;
      }

      public PickContext.Builder withPickVector(PickVector pickVector) {
         this.pickVector = pickVector;
         return this;
      }

      public PickContext.Builder withEntityFilter(Predicate<Entity> entityFilter) {
         this.entityFilter = entityFilter;
         return this;
      }

      public PickContext.Builder dynamicTrace() {
         this.offsetTrace = false;
         return this;
      }

      public PickContext.Builder offsetTrace() {
         this.offsetTrace = true;
         return this;
      }

      public PickContext.Builder obstructionTrace(Vec3 endPos) {
         this.endPos = endPos;
         return this;
      }

      public PickContext build() {
         Entity entity = this.entity == null ? Minecraft.getInstance().getCameraEntity() : this.entity;
         Fluid fluidContext = this.fluidContext == null ? Fluid.NONE : this.fluidContext;
         Predicate<Entity> entityFilter = this.entityFilter == null ? PickContext::isEntityPickable : this.entityFilter;
         if (EntityHelper.isPlayerSpectatingEntity()) {
            return new DynamicPickContext(this.camera, fluidContext, Minecraft.getInstance().getCameraEntity(), entityFilter, PickVector.PLAYER);
         } else if (this.endPos != null) {
            return new ObstructionPickContext(this.camera, fluidContext, entity, entityFilter, this.endPos);
         } else {
            ICrosshairRenderer crosshairRenderer = ITpcam.getInstance().getCrosshairRenderer();
            boolean offsetTrace = this.offsetTrace == null ? !crosshairRenderer.isCrosshairDynamic() : this.offsetTrace;
            IObjectPickerConfig config = ITpcam.getInstance().getClientConfig().getObjectPickerConfig();
            if (offsetTrace) {
               PickOrigin blockPickOrigin = this.blockPickOrigin == null ? config.getBlockPickOrigin() : this.blockPickOrigin;
               PickOrigin entityPickOrigin = this.entityPickOrigin == null ? config.getEntityPickOrigin() : this.entityPickOrigin;
               return new OffsetPickContext(this.camera, fluidContext, entity, entityFilter, blockPickOrigin, entityPickOrigin);
            } else {
               PickVector pickVector = this.pickVector == null ? config.getPickVector() : this.pickVector;
               return new DynamicPickContext(this.camera, fluidContext, entity, entityFilter, pickVector);
            }
         }
      }
   }
}
